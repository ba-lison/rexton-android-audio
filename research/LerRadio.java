import android.bluetooth.*;
import android.content.Context;
import android.os.Looper;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Diagnostico de metadados e do enlace de controle. Nenhum comando de escrita.
public final class LerRadio extends BluetoothGattCallback {
    private static final UUID ALVO = UUID.fromString("6d5758a1-d4af-4b32-b95e-1e6992454f4f");
    private final CountDownLatch fim = new CountDownLatch(1);
    private String campo;
    private String enlace;

    private static String modo(int phy) {
        switch (phy) {
            case BluetoothDevice.PHY_LE_1M: return "LE 1M";
            case BluetoothDevice.PHY_LE_2M: return "LE 2M";
            case BluetoothDevice.PHY_LE_CODED: return "LE Coded";
            default: return "outro (" + phy + ")";
        }
    }

    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
        if (status != BluetoothGatt.GATT_SUCCESS || state == BluetoothProfile.STATE_DISCONNECTED)
            fim.countDown();
        else if (state == BluetoothProfile.STATE_CONNECTED && !g.discoverServices())
            fim.countDown();
    }

    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            fim.countDown();
            return;
        }
        for (BluetoothGattService s : g.getServices()) {
            BluetoothGattCharacteristic c = s.getCharacteristic(ALVO);
            if (c == null) continue;
            campo = "servico=" + s.getUuid() + " propriedades=0x" + Integer.toHexString(c.getProperties())
                + " descritores=" + c.getDescriptors().size();
            break;
        }
        g.readPhy();
    }

    @Override public void onPhyRead(BluetoothGatt g, int tx, int rx, int status) {
        if (status == BluetoothGatt.GATT_SUCCESS) enlace = "TX " + modo(tx) + " RX " + modo(rx);
        fim.countDown();
    }

    private boolean consultar(Context ctx, BluetoothDevice d) throws Exception {
        BluetoothGatt g = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        if (g == null) return false;
        try {
            if (!fim.await(7,TimeUnit.SECONDS)) return false;
            System.out.println((campo == null ? "campo nao confirmado" : campo)
                + " " + (enlace == null ? "PHY indeterminado" : enlace));
            return campo != null && enlace != null;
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
        Class<?> at=Class.forName("android.app.ActivityThread");
        Object t=at.getMethod("systemMain").invoke(null);
        Context ctx=((Context)at.getMethod("getSystemContext").invoke(t)).createPackageContext("com.android.shell",0);
        BluetoothManager bt=ctx.getSystemService(BluetoothManager.class);
        System.out.println("Galaxy suporta LE 2M=" + bt.getAdapter().isLe2MPhySupported());
        int total=0, ok=0;
        for (BluetoothDevice d:bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState()!=BluetoothDevice.BOND_BONDED || !"Rexton".equalsIgnoreCase(d.getName())) continue;
            System.out.print("Rexton " + (++total) + " ");
            if (new LerRadio().consultar(ctx,d)) ok++;
            else System.out.println("incompleto");
        }
        System.out.println("Consultas completas " + ok + "/" + total);
        System.exit(total == 2 && ok == 2 ? 0 : 2);
    }
}
