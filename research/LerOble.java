import android.bluetooth.*;
import android.content.Context;
import android.os.Looper;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Somente leitura. ActiveProgramInfo v2, Rexton App 2.8.11.16438.
public final class LerOble extends BluetoothGattCallback {
    private static final UUID HI = UUID.fromString("c8f777d0-21b2-45b8-87f8-bd49a13eff49");
    private static final UUID INFO = UUID.fromString("c8f7fac0-21b2-45b8-87f8-bd49a13eff49");
    private final CountDownLatch fim = new CountDownLatch(1);
    private String resultado = "indeterminado";
    static String estado(byte[] v) {
        if (v == null || v.length != 20) return "indeterminado";
        // ToStreamingSource (v2) usa os cinco bits baixos do byte 6.
        // O valor zero representa ausencia de fluxo nas tabelas D10 a D13.
        return (v[6] & 31) == 0 ? "sem fluxo" : "fonte a identificar";
    }
    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
        if (status != 0 || state == BluetoothProfile.STATE_DISCONNECTED) fim.countDown();
        else if (state == BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) fim.countDown();
    }
    private final java.util.ArrayDeque<BluetoothGattCharacteristic> pendentes = new java.util.ArrayDeque<>();
    private String propriedades(BluetoothGatt g, String srv, String campo) {
        BluetoothGattService s = g.getService(UUID.fromString(srv));
        BluetoothGattCharacteristic c = s == null ? null : s.getCharacteristic(UUID.fromString(campo));
        if (c == null) return "ausente";
        int p = c.getProperties();
        if ((p & BluetoothGattCharacteristic.PROPERTY_READ)!=0) pendentes.add(c);
        return String.format("0x%02x[ler=%b escrever=%b semResposta=%b assinada=%b notificar=%b indicar=%b]",
            p,(p & 2)!=0,(p & 8)!=0,(p & 4)!=0,(p & 64)!=0,(p & 16)!=0,(p & 32)!=0);
    }
    private String controles = " GATT indeterminado";
    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        if (status == BluetoothGatt.GATT_SUCCESS) {
            String campoA = propriedades(g, "56772eaf-2153-4f74-acf3-4368d99fbf5a", "50632720-4c0f-4bc4-960a-2404bdfdfbca");
            String campoB = propriedades(g, HI.toString(), "8b820c6d-0f0c-40bb-b422-3770fa72a864");
            controles = " ObleVolume A=" + campoA + " B=" + campoB;
            int total=0, direct=0, ack=0;
            for (BluetoothGattService serv : g.getServices()) {
                for (BluetoothGattCharacteristic ch : serv.getCharacteristics()) {
                    total++;
                    if ((ch.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0) direct++;
                    if ((ch.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE)!=0) ack++;
                }
            }
            controles += " GATT total="+total+" WRITE="+ack+" WRITE_NO_RESPONSE="+direct;
            for (String id : new String[]{"fdf0","184e","184f","1850","1854"}) {
                controles += " "+id+"="+(g.getService(UUID.fromString("0000"+id+"-0000-1000-8000-00805f9b34fb"))!=null);
            }
        }
        BluetoothGattService s = status == 0 ? g.getService(HI) : null;
        BluetoothGattCharacteristic c = s == null ? null : s.getCharacteristic(INFO);
        if (c == null || (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ) == 0
                || !g.readCharacteristic(c)) fim.countDown();
    }
    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] v, int status) {
        if (INFO.equals(c.getUuid()) && HI.equals(c.getService().getUuid())) {
            if (status == BluetoothGatt.GATT_SUCCESS) resultado=estado(v);
            else resultado="indeterminado (GATT " + status + ")";
        } else {
            controles += " "+c.getUuid().toString().substring(0,8)+"="+
                (status==0 && v!=null ? v.length+" bytes" : "erro GATT "+status);
        }
        while(!pendentes.isEmpty()) {
            BluetoothGattCharacteristic prox = pendentes.removeFirst();
            if(g.readCharacteristic(prox)) return;
            controles += " leitura recusada";
        }
        fim.countDown();
    }
    private String consultar(Context ctx, BluetoothDevice d) throws Exception {
        BluetoothGatt g = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        if (g == null) return "indeterminado";
        try { return fim.await(6,TimeUnit.SECONDS) ? resultado + controles : "tempo esgotado"; }
        finally { g.close(); }
    }
    public static void main(String[] args) throws Exception {
        byte[] teste = new byte[20];
        teste[6]=(byte)0xe0;
        if (!estado(teste).equals("sem fluxo") || !estado(new byte[0]).equals("indeterminado"))
            throw new AssertionError();
        teste[6]=1;
        if (!estado(teste).equals("fonte a identificar")) throw new AssertionError();
        Looper.prepareMainLooper();
        // app_process nao herda a inicializacao Bluetooth do Zygote. So afeta este processo.
        Class<?> init = Class.forName("android.bluetooth.BluetoothFrameworkInitializer");
        Class<?> manager = Class.forName("android.os.BluetoothServiceManager");
        if (init.getMethod("getBluetoothServiceManager").invoke(null) == null) {
            init.getMethod("setBluetoothServiceManager", manager)
                .invoke(null, manager.getConstructor().newInstance());
        }
        Class<?> at=Class.forName("android.app.ActivityThread");
        Object t=at.getMethod("systemMain").invoke(null);
        Context ctx=((Context)at.getMethod("getSystemContext").invoke(t)).createPackageContext("com.android.shell",0);
        BluetoothManager bt=ctx.getSystemService(BluetoothManager.class);
        System.out.println("Galaxy LE: anunciante="+bt.getAdapter().isMultipleAdvertisementSupported()
            +" ext="+bt.getAdapter().isLeExtendedAdvertisingSupported()
            +" periodico="+bt.getAdapter().isLePeriodicAdvertisingSupported()
            +" broadcastSource="+bt.getAdapter().isLeAudioBroadcastSourceSupported()
            +" (suportado="+BluetoothStatusCodes.FEATURE_SUPPORTED+")");
        int n=0;
        boolean completo=true;
        for (BluetoothDevice d:bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState()!=BluetoothDevice.BOND_BONDED || !"Rexton".equalsIgnoreCase(d.getName())) continue;
            String resultado=new LerOble().consultar(ctx,d);
            completo &= !resultado.contains("indeterminado") && !resultado.contains("tempo esgotado")
                && !resultado.contains("erro GATT") && !resultado.contains("leitura recusada")
                && resultado.contains("50632720=") && resultado.contains("8b820c6d=");
            System.out.println("Rexton "+(++n)+" "+resultado);
        }
        System.out.println("Rexton consultados: "+n);
        System.exit(n==2 && completo ? 0 : 2);
    }
}
