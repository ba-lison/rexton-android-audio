import android.bluetooth.*;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.AttributionSource;
import android.media.*;
import android.os.Looper;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;

// Teste sem som, sem parear e sem enviar comandos de ajuste aos aparelhos.
public final class PonteRexton extends BluetoothGattCallback {
    private static final UUID MFI = UUID.fromString("7d74f4bd-c74a-4431-862c-cce884371592");
    // Estado de bateria identificado em receptores MFi. So conferir a resposta, sem guardar o valor.
    private static final UUID ESTADO = UUID.fromString("24e1dff3-ae90-41bf-bfbd-2cf8df42bf87");
    private static final UUID ASHA = UUID.fromString("0000fdf0-0000-1000-8000-00805f9b34fb");
    private static final UUID ASCS = UUID.fromString("0000184e-0000-1000-8000-00805f9b34fb");
    private static final UUID PACS = UUID.fromString("00001850-0000-1000-8000-00805f9b34fb");
    private static final UUID PSM = UUID.fromString("2d410339-82b6-42aa-b34e-e2e01df8cc1a");
    private static final String AMOSTRA = "/system/media/audio/ringtones/SoundTheme/Calm/ACH_Bach_Cello_Suite_1.ogg";
    private final CountDownLatch fim = new CountDownLatch(1);
    private String servicos;

    // app_process precisa inicializar o contexto Android neste processo temporario.
    private static Context contexto() throws Exception {
        Looper.prepareMainLooper();
        Class<?> init = Class.forName("android.bluetooth.BluetoothFrameworkInitializer");
        Class<?> manager = Class.forName("android.os.BluetoothServiceManager");
        if (init.getMethod("getBluetoothServiceManager").invoke(null) == null) {
            init.getMethod("setBluetoothServiceManager", manager)
                .invoke(null, manager.getConstructor().newInstance());
        }
        Class<?> at = Class.forName("android.app.ActivityThread");
        Object thread = at.getMethod("systemMain").invoke(null);
        Context base = (Context) at.getMethod("getSystemContext").invoke(thread);
        return base.createPackageContext("com.android.shell", 0);
    }

    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int estado) {
        if (status != 0 || estado == BluetoothProfile.STATE_DISCONNECTED) fim.countDown();
        else if (estado == BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) fim.countDown();
    }

    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        if (status == 0) {
            BluetoothGattService asha = g.getService(ASHA);
            boolean psm = asha != null && asha.getCharacteristic(PSM) != null;
            boolean le = g.getService(ASCS) != null && g.getService(PACS) != null;
            BluetoothGattService mfi = g.getService(MFI);
            servicos = "MFi=" + (mfi != null) + " ASHA=" + (asha != null)
                + " LE_PSM_OUT=" + psm + " ASCS+PACS=" + le;
            if (mfi != null) {
                int escrita = 0, semResposta = 0;
                for (BluetoothGattCharacteristic c : mfi.getCharacteristics()) {
                    int p = c.getProperties();
                    if ((p & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) escrita++;
                    if ((p & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) semResposta++;
                }
                servicos += " MFi_campos=" + mfi.getCharacteristics().size()
                    + " escrita=" + escrita + " escrita_sem_resposta=" + semResposta;
                BluetoothGattCharacteristic estado = mfi.getCharacteristic(ESTADO);
                if (estado != null && (estado.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ)!=0
                        && g.readCharacteristic(estado)) return;
                servicos += " leitura_MFi=indisponivel";
            }
        }
        fim.countDown();
    }

    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c,
                                                byte[] dados, int status) {
        if (!ESTADO.equals(c.getUuid()) || !MFI.equals(c.getService().getUuid())) return;
        servicos += (status == BluetoothGatt.GATT_SUCCESS && dados != null && dados.length > 0)
            ? " leitura_MFi=ok bytes=" + dados.length : " leitura_MFi=falhou status=" + status;
        fim.countDown();
    }

    private String verificar(Context ctx, BluetoothDevice d) throws Exception {
        BluetoothGatt g = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        if (g == null) throw new IllegalStateException("Falha ao consultar GATT");
        try {
            if (!fim.await(5, TimeUnit.SECONDS) || servicos == null)
                throw new IllegalStateException("Consulta GATT incompleta");
            return servicos;
        } finally { g.close(); }
    }

    // PCM16 intercalado. Os canais tatil e de audio nao podem ser misturados.
    static void estereo(ShortBuffer entrada, int canais, int tateis, ShortBuffer saida) {
        int musica = canais - tateis;
        if (tateis < 0 || musica < 1 || musica > 2 || entrada.remaining() % canais != 0)
            throw new IllegalArgumentException("Formato PCM inesperado");
        while (entrada.hasRemaining() && saida.remaining() >= 2) {
            short e = entrada.get();
            short d = musica == 2 ? entrada.get() : e;
            saida.put(e).put(d);
            entrada.position(entrada.position() + tateis);
        }
    }

    static void testar() {
        short[] v = new short[4];
        estereo(ShortBuffer.wrap(new short[]{3,-7,32000,-9,5,-32000}),3,1,ShortBuffer.wrap(v));
        if (!Arrays.equals(v, new short[]{3,-7,-9,5})) throw new AssertionError("Canal tatil");
        estereo(ShortBuffer.wrap(new short[]{-75,90}),1,0,ShortBuffer.wrap(v));
        if (!Arrays.equals(v, new short[]{-75,-75,90,90})) throw new AssertionError("Mono");
        estereo(ShortBuffer.wrap(new short[]{1,-2,3,-4}),2,0,ShortBuffer.wrap(v));
        if (!Arrays.equals(v, new short[]{1,-2,3,-4})) throw new AssertionError("Estereo");
        try {
            estereo(ShortBuffer.wrap(new short[]{1}),2,0,ShortBuffer.wrap(v));
            throw new AssertionError("Quadro incompleto");
        } catch (IllegalArgumentException ok) { }
        System.out.println("PCM testes=4 OK");
    }

    private static short[] decodificar(MediaExtractor fonte, MediaCodec codec, MediaFormat in) {
        int hz = in.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        int canais = in.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        int tatil = in.getInteger(MediaFormat.KEY_HAPTIC_CHANNEL_COUNT, 0);
        System.out.println("Fonte: "+in.getString(MediaFormat.KEY_MIME)+" Hz="+hz+
            " canais="+canais+" tateis="+tatil);
        if (hz != 48000) throw new IllegalStateException("A amostra exige 48 kHz");
        ShortBuffer pcm = ShortBuffer.allocate(2 * hz * 2);
        codec.configure(in, null, null, 0);
        codec.start();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean eof = false;
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (pcm.hasRemaining() && System.nanoTime() < limite) {
            int idx = eof ? -1 : codec.dequeueInputBuffer(5000);
            if (idx >= 0) {
                int tam = fonte.readSampleData(codec.getInputBuffer(idx), 0);
                eof = tam < 0;
                if (eof) codec.queueInputBuffer(idx,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                else {
                    codec.queueInputBuffer(idx,0,tam,fonte.getSampleTime(),0);
                    fonte.advance();
                }
            }
            int out = codec.dequeueOutputBuffer(info, 5000);
            if (out < 0) continue;
            try {
                if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0) {
                    MediaFormat f = codec.getOutputFormat(out);
                    int n = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if (f.getInteger(MediaFormat.KEY_SAMPLE_RATE) != hz || n != canais
                        || f.getInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT)
                            != AudioFormat.ENCODING_PCM_16BIT)
                        throw new IllegalStateException("Formato do decodificador inesperado");
                    ByteBuffer bytes = codec.getOutputBuffer(out);
                    bytes.position(info.offset).limit(info.offset + info.size);
                    estereo(bytes.order(ByteOrder.nativeOrder()).asShortBuffer(), n, tatil, pcm);
                }
            } finally { codec.releaseOutputBuffer(out, false); }
            if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
        }
        if (pcm.hasRemaining()) throw new IllegalStateException("Amostra incompleta");
        short[] v = pcm.array();
        for (int canal=0;canal<2;canal++) {
            long energia=0;
            for (int i=canal;i<v.length;i+=2) energia+=(long)v[i]*v[i];
            if (energia==0) throw new IllegalStateException("Canal vazio");
        }
        System.out.println("PCM16: quadros="+v.length/2+" canais=2 ativos=2");
        return v;
    }

    private static short[] musica() throws Exception {
        MediaExtractor fonte = new MediaExtractor();
        try {
            fonte.setDataSource(AMOSTRA);
            fonte.selectTrack(0);
            MediaFormat in = fonte.getTrackFormat(0);
            MediaCodec codec = MediaCodec.createDecoderByType(in.getString(MediaFormat.KEY_MIME));
            try { return decodificar(fonte,codec,in); }
            finally { codec.release(); }
        } finally { fonte.release(); }
    }

    private static boolean testarSaida(Context ctx, Set<String> alvos, short[] pcm)
            throws InterruptedException {
        AudioManager audio = ctx.getSystemService(AudioManager.class);
        AudioAttributes media = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        AudioDeviceInfo alvo = null;
        int candidatas = 0;
        for (AudioDeviceInfo d: audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int t = d.getType();
            if (t!=AudioDeviceInfo.TYPE_HEARING_AID && t!=AudioDeviceInfo.TYPE_BLE_HEADSET &&
                t!=AudioDeviceInfo.TYPE_BLUETOOTH_A2DP && t!=AudioDeviceInfo.TYPE_BLE_SPEAKER) continue;
            candidatas++;
            if (alvos.contains(d.getAddress())) alvo=d;
        }
        System.out.println("Saidas Bluetooth de midia individuais="+candidatas);
        for (AudioDeviceInfo d: audio.getAudioDevicesForAttributes(media))
            System.out.println("Saida atual de musica: tipo="+d.getType()+" Rexton="+alvos.contains(d.getAddress()));
        // O contexto criado por app_process pode dizer "android". Atribuir ao proprio UID do ADB.
        int uid=android.os.Process.myUid();
        String pacote=ctx.getPackageName();
        if (!"com.android.shell".equals(pacote) || ctx.getApplicationInfo().uid!=uid)
            throw new IllegalStateException("Contexto ADB inconsistente");
        AttributionSource origem = new AttributionSource.Builder(uid).setPackageName(pacote).build();
        Context executor = new ContextWrapper(ctx) {
            @Override public AttributionSource getAttributionSource() { return origem; }
        };
        AudioTrack track = new AudioTrack.Builder().setContext(executor).setAudioAttributes(media)
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(48000)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(2*pcm.length).build();
        try {
            if (track.setVolume(0f)!=AudioTrack.SUCCESS) throw new IllegalStateException("Sem silencio");
            int n=track.write(pcm,0,pcm.length);
            if (n!=pcm.length) throw new IllegalStateException("Buffer PCM incompleto: "+n);
            System.out.println("Buffer AudioTrack: "+n*2+" bytes, volume local zero");
            if (alvo==null) {
                System.out.println(candidatas==0 ? "SEM_SAIDA_REXTON: reproducao nao iniciada"
                    : "ROTA_NAO_CONFIRMADA: nenhum endereco coincide com os Rexton");
                return false;
            }
            if (!track.setPreferredDevice(alvo)) {
                System.out.println("DESTINO_RECUSADO");
                return false;
            }
            // A preferencia e apenas uma solicitacao. Conferir a rota efetiva em silencio.
            track.play();
            for (int i=0;i<12;i++) {
                Thread.sleep(40);
                List<AudioDeviceInfo> rotas=track.getRoutedDevices();
                if (rotas.size()==1 && rotas.get(0).getId()==alvo.getId()
                        && track.getPlaybackHeadPosition()>0) {
                    System.out.println("ROTA_REXTON_CONFIRMADA_EM_SILENCIO");
                    return true;
                }
            }
            System.out.println("ROTA_NAO_CONFIRMADA");
            return false;
        } finally { track.release(); }
    }

    private static boolean executar() throws Exception {
        testar();
        Context ctx=contexto();
        BluetoothManager bt=ctx.getSystemService(BluetoothManager.class);
        Set<String> alvos=new HashSet<>();
        for (BluetoothDevice d: bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState()!=BluetoothDevice.BOND_BONDED || d.getName()==null ||
                    !d.getName().startsWith("Rexton") || !alvos.add(d.getAddress())) continue;
            System.out.println("Rexton "+alvos.size()+": "+new PonteRexton().verificar(ctx,d));
        }
        if (alvos.size()!=2) throw new IllegalStateException("Esperados dois Rexton conectados");
        return testarSaida(ctx,alvos,musica());
    }

    public static void main(String[] args) {
        try { System.exit(executar()?0:3); }
        catch (Exception | AssertionError e) {
            System.err.println("Teste interrompido: "+e.getClass().getSimpleName());
            for (StackTraceElement frame: e.getStackTrace())
                if ("PonteRexton".equals(frame.getClassName())) System.err.println(frame);
            System.exit(1);
        }
    }
}
