import android.bluetooth.*;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Looper;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Consulta somente servicos e informacoes publicas de aparelhos Rexton ja conectados.
// Nao pede pareamento, nao le numero de serie e nao escreve em caracteristicas.
public final class LerRexton extends BluetoothGattCallback {
    private static final String[] CAMPOS = {"2a29", "2a24", "2a26", "2a27", "2a28"};
    private static final String[] NOMES = {"Fabricante", "Modelo", "Firmware", "Hardware", "Software"};
    private final CountDownLatch fim = new CountDownLatch(1);
    private int indice;

    private static UUID id(String codigo) {
        return UUID.fromString("0000" + codigo + "-0000-1000-8000-00805f9b34fb");
    }

    private void erro(String etapa, int status) {
        System.out.println(etapa + " falhou (" + status + ")");
        fim.countDown();
    }

    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int estado) {
        if (status != 0 || estado == BluetoothProfile.STATE_DISCONNECTED) {
            erro("Conexao", status);
        } else if (estado == BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) {
            erro("Descoberta", -1);
        }
    }

    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        if (status != 0) { erro("Descoberta", status); return; }
        System.out.println("Servicos: " + g.getServices().size());
        for (String codigo : new String[]{"fdf0","184e","1850","1854"}) {
            System.out.println(codigo + " presente: " + (g.getService(id(codigo)) != null));
        }
        proximo(g);
    }

    private void proximo(BluetoothGatt g) {
        BluetoothGattService info = g.getService(id("180a"));
        if (info == null) { erro("Informacoes", -1); return; }
        while (indice < CAMPOS.length) {
            BluetoothGattCharacteristic c = info.getCharacteristic(id(CAMPOS[indice]));
            if (c != null && g.readCharacteristic(c)) return;
            indice++;
        }
        fim.countDown();
    }

    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c,
                                               byte[] valor, int status) {
        if (indice >= CAMPOS.length || !c.getUuid().equals(id(CAMPOS[indice]))) return;
        if (status == 0) {
            String v = new String(valor, java.nio.charset.StandardCharsets.UTF_8);
            System.out.println(NOMES[indice] + ": " + v.replaceAll("[^ -~]", "").trim());
        } else System.out.println(NOMES[indice] + " indisponivel (" + status + ")");
        indice++;
        proximo(g);
    }

    private void consultar(Context ctx, BluetoothDevice d) throws InterruptedException {
        BluetoothGatt g = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        if (g == null) { erro("GATT", -1); return; }
        try {
            if (!fim.await(8, TimeUnit.SECONDS)) erro("Tempo de leitura", -1);
        } finally {
            g.close();
        }
    }

    public static void main(String[] args) throws Exception {
        Looper.prepareMainLooper();
        // app_process nao herda a inicializacao Bluetooth do Zygote. So afeta este processo.
        Class<?> init = Class.forName("android.bluetooth.BluetoothFrameworkInitializer");
        Class<?> manager = Class.forName("android.os.BluetoothServiceManager");
        if (init.getMethod("getBluetoothServiceManager").invoke(null) == null) {
            init.getMethod("setBluetoothServiceManager", manager)
                .invoke(null, manager.getConstructor().newInstance());
        }
        Class<?> thread = Class.forName("android.app.ActivityThread");
        Object at = thread.getMethod("systemMain").invoke(null);
        Context base = (Context) thread.getMethod("getSystemContext").invoke(at);
        Context ctx = base.createPackageContext("com.android.shell", 0);
        BluetoothManager bt = ctx.getSystemService(BluetoothManager.class);
        int n = 0;
        for (BluetoothDevice d : bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState() != BluetoothDevice.BOND_BONDED || d.getName() == null
                    || !d.getName().startsWith("Rexton")) continue;
            System.out.println("Rexton " + (++n));
            new LerRexton().consultar(ctx, d);
        }
        System.out.println("Rexton conectados: " + n);
        AudioManager audio = ctx.getSystemService(AudioManager.class);
        for (AudioDeviceInfo out : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int tipo = out.getType();
            if (tipo == AudioDeviceInfo.TYPE_HEARING_AID || tipo == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    tipo == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
                System.out.println("Saida Bluetooth: " + tipo + " Rexton=" +
                        out.getProductName().toString().contains("Rexton"));
        }
        System.out.println("Fim da consulta");
        System.exit(0);
    }
}
