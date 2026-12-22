import android.bluetooth.*;
import android.content.Context;
import android.os.Looper;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Rexton App 2.8.11.16438, ActiveProgramInfo v2. A leitura só informa detecção, não o programa ativo.
public final class LerBobina extends BluetoothGattCallback {
    private static final UUID HI = UUID.fromString("c8f777d0-21b2-45b8-87f8-bd49a13eff49");
    private static final UUID INFO = UUID.fromString("c8f7fac0-21b2-45b8-87f8-bd49a13eff49");
    private final CountDownLatch fim = new CountDownLatch(1);
    private String resultado = "indeterminado";
    static String estado(byte[] v) {
        if (v == null || v.length != 20) return "indeterminado";
        return (v[1] & 0x20) != 0 ? "detectada" : "nao detectada";
    }
    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
        if (status != 0 || state == BluetoothProfile.STATE_DISCONNECTED) fim.countDown();
        else if (state == BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) fim.countDown();
    }
    private static boolean tem(BluetoothGatt g, String srv, String campo) {
        BluetoothGattService s = g.getService(UUID.fromString(srv));
        return s != null && s.getCharacteristic(UUID.fromString(campo)) != null;
    }
    private String controles = " GATT indeterminado";
    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        if (status == BluetoothGatt.GATT_SUCCESS) {
            boolean campoA = tem(g, "56772eaf-2153-4f74-acf3-4368d99fbf5a", "50632720-4c0f-4bc4-960a-2404bdfdfbca");
            boolean campoB = tem(g, HI.toString(), "8b820c6d-0f0c-40bb-b422-3770fa72a864");
            controles = " ObleVolume A=" + campoA + " B=" + campoB;
        }
        BluetoothGattService s = status == 0 ? g.getService(HI) : null;
        BluetoothGattCharacteristic c = s == null ? null : s.getCharacteristic(INFO);
        if (c == null || (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ) == 0
                || !g.readCharacteristic(c)) fim.countDown();
    }
    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] v, int status) {
        if (!INFO.equals(c.getUuid()) || !HI.equals(c.getService().getUuid())) return;
        if (status == BluetoothGatt.GATT_SUCCESS) resultado=estado(v);
        else resultado="indeterminado (GATT " + status + ")";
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
        teste[1]=0x20;
        if (!estado(teste).equals("detectada") || !estado(new byte[20]).equals("nao detectada")
                || !estado(new byte[0]).equals("indeterminado")) throw new AssertionError();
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
        int n=0;
        for (BluetoothDevice d:bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState()!=BluetoothDevice.BOND_BONDED || !"Rexton".equalsIgnoreCase(d.getName())) continue;
            String resultado=new LerBobina().consultar(ctx,d);
            System.out.println("Rexton "+(++n)+" bobina T: "+resultado);
        }
        System.out.println("Rexton consultados: "+n);
        System.exit(0);
    }
}
