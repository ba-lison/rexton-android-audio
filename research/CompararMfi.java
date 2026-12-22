import android.bluetooth.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Looper;
import java.util.*;
import java.util.concurrent.*;

// UUIDs de AXHearingAidDevice.characteristicsUUIDs no levantamento publico de iOS 26.1.
// Nenhuma leitura de valor, escrita ou inscricao em notificacao.
public final class CompararMfi extends BluetoothGattCallback {
    private static final UUID MFI = UUID.fromString("7d74f4bd-c74a-4431-862c-cce884371592");
    private static final Set<String> IOS = Set.of(
        "24e1dff3-ae90-41bf-bfbd-2cf8df42bf87",
        "8d17ac2f-1d54-4742-a49a-ef4b20784eb3",
        "c97d21d3-d79d-4df8-9230-bb33fa805f4e",
        "497eeb9e-b194-4f35-bc82-36fd300482a6",
        "f3f594f9-e210-48f3-85e2-4b0cf235a9d3",
        "6ac46200-24ea-46d8-a136-81133c65840a",
        "21ff4275-c41d-4486-a0e3-dc11138bcde6",
        "a391c6f1-20bb-495a-abbf-2017098fbc61",
        "a28b6be1-2fa4-42f8-aeb2-b15a1dbd837a",
        "7be94a55-8d91-4592-bc0f-ea3664ccd3a9",
        "9c12a3db-9ce8-4865-a217-d394b3bc9311",
        "adc3023d-bfd2-43fd-86f6-7ae05a619092",
        "16438c66-e95a-4c6f-8117-a6b745bd86fc",
        "aea12a32-60ed-43ba-be6f-ba6092000fdb",
        "eaf6fb18-090c-4ef7-aab8-06518e16d502",
        "76b3db1f-44c4-46cc-a7b5-e9ce7dfbef50",
        "98924a39-6559-40a8-b302-3c8e40dbf834",
        "066e7e7f-93e9-4d26-89ac-aeccdbafa825",
        "4656d3ac-c2df-4096-96e7-713580b69ccd",
        "f6e6ac8d-248e-433f-bc2c-e51e47df3eca",
        "c60e7c73-203b-4b7c-afc5-2fe79c5f2f01",
        "4603580d-3c15-4fec-93be-b86b243ada64",
        "e893c687-7c43-4999-8fd0-6cb11d0f88cd",
        "61d1b37d-94d5-4281-a88f-9b67f8f96314",
        "ce9cdc7e-7d7a-4135-9f3f-ca1e2eb2c8d5",
        "8e750bb1-40c1-48df-b450-97f245c57e0c");
    private final CountDownLatch fim = new CountDownLatch(1);
    private final Map<String,Integer> campos = new TreeMap<>();
    private boolean completo;

    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int state) {
        if (status != 0 || state == BluetoothProfile.STATE_DISCONNECTED) fim.countDown();
        else if (state == BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) fim.countDown();
    }

    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        BluetoothGattService s = status == 0 ? g.getService(MFI) : null;
        if (s != null) {
            for (BluetoothGattCharacteristic c : s.getCharacteristics())
                campos.put(c.getUuid().toString(), c.getProperties());
            completo = !campos.isEmpty() && campos.size() == s.getCharacteristics().size();
        }
        fim.countDown();
    }

    private Map<String,Integer> consultar(Context ctx, BluetoothDevice d) throws Exception {
        BluetoothGatt g = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        if (g == null) return null;
        try {
            if (!fim.await(7,TimeUnit.SECONDS) || !completo) return null;
            return campos;
        } finally { g.close(); }
    }

    private static void comparar(Context ctx, BluetoothManager bt) throws Exception {
        List<Map<String,Integer>> par = new ArrayList<>();
        for (BluetoothDevice d : bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if (d.getBondState()!=BluetoothDevice.BOND_BONDED || !"Rexton".equalsIgnoreCase(d.getName())) continue;
            Map<String,Integer> m = new CompararMfi().consultar(ctx,d);
            if (m == null) continue;
            par.add(m);
            int encontrados=0, escrita=0, semResposta=0;
            StringJoiner ids = new StringJoiner(", ");
            for (Map.Entry<String,Integer> item : m.entrySet()) {
                if (IOS.contains(item.getKey())) encontrados++;
                int p = item.getValue();
                if ((p & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0) semResposta++;
                if ((p & (BluetoothGattCharacteristic.PROPERTY_WRITE |
                          BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE |
                          BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE))!=0) {
                    escrita++;
                    ids.add(item.getKey().substring(0,8));
                }
            }
            System.out.println("Rexton "+par.size()+" MFi em comum="+encontrados+"/"+m.size()+
              " escrita="+escrita+" sem resposta="+semResposta+" campos="+ids);
        }
        if (par.size()!=2) {
            System.out.println("Par incompleto");
            System.exit(2);
        }
        boolean iguais = par.get(0).equals(par.get(1));
        System.out.println("Mesmo mapa de servico MFi nos dois="+iguais);
        System.exit(iguais && IOS.containsAll(par.get(0).keySet()) ? 0 : 3);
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
        System.out.println("Rexton App BLUETOOTH_PRIVILEGED="+(ctx.getPackageManager().checkPermission(
            "android.permission.BLUETOOTH_PRIVILEGED","com.connexx.rta")==PackageManager.PERMISSION_GRANTED));
        comparar(ctx,bt);
    }
}
