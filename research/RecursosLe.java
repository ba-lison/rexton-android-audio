import android.bluetooth.*;
import android.content.Context;
import android.os.Looper;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.InflaterInputStream;

// Le apenas o resumo de eventos ja existente, sem alterar perfil ou iniciar captura.
public final class RecursosLe {
    static byte[] resumo() throws Exception {
        Process p = new ProcessBuilder("dumpsys","bluetooth_manager").start();
        StringBuilder s = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            boolean dentro = false;
            String l;
            while ((l=r.readLine())!=null) {
                if (l.contains("END:BTSNOOP_LOG_SUMMARY")) dentro=false;
                if (dentro) s.append(l.trim());
                if (l.contains("BEGIN:BTSNOOP_LOG_SUMMARY")) dentro=true;
            }
        }
        if (p.waitFor()!=0 || s.length()==0) throw new IOException("Resumo indisponivel");
        byte[] z=Base64.getDecoder().decode(s.toString());
        if (z.length<10 || z[0]!=2) throw new IOException("Versao desconhecida");
        try (InflaterInputStream f=new InflaterInputStream(new ByteArrayInputStream(z,9,z.length-9))) {
            return f.readAllBytes();
        }
    }

    static int analisar(byte[] dados, Map<Long,Integer> alvos, Map<Integer,Integer> ativos) {
        Map<Integer,Integer> vinculos = new HashMap<>();
        Map<Integer,Integer> recursos = new HashMap<>();
        ByteBuffer b=ByteBuffer.wrap(dados).order(ByteOrder.LITTLE_ENDIAN);
        while (b.hasRemaining()) {
            int n=Short.toUnsignedInt(b.getShort())-1;
            b.getShort(); b.getInt();
            int tipo=b.get()&255, o=b.position();
            if(n<0 || n>b.remaining()) throw new IllegalArgumentException();
            b.position(o+n);
            if(tipo!=16 || n<5 || (b.get(o+1)&255)+2!=n) continue;
            if(b.get(o)==5 && b.get(o+2)==0) {
                int h=b.getShort(o+3)&4095;
                vinculos.remove(h); recursos.remove(h);
            }
            if(b.get(o)!=62 || n<6 || b.get(o+3)!=0) continue;
            int sub=b.get(o+2)&255, h=b.getShort(o+4)&4095;
            if((sub==1 || sub==10 || sub==41) && n>=14) {
                vinculos.remove(h); recursos.remove(h);
                long a=0;
                for(int j=13;j>=8;j--) a=a*256+(b.get(o+j)&255);
                if(alvos.containsKey(a)) vinculos.put(h,alvos.get(a));
            }
            if(sub==4 && n==14) recursos.put(h,b.getInt(o+6));
        }
        Set<Integer> vistos=new HashSet<>();
        for(int h:recursos.keySet()) {
            Integer i=vinculos.get(h);
            if(i!=null && ativos.containsKey(h) && !ativos.get(h).equals(i)) continue;
            if(i!=null && ativos.containsValue(i) && !ativos.containsKey(h)) continue;
            if(i==null) i=ativos.get(h);
            if(i==null || !vistos.add(i)) continue;
            int v=recursos.get(h);
            System.out.println("Rexton "+i+" identidade="+vinculos.containsKey(h)+" conexaoAtual="+ativos.containsKey(h)
               +" LE2M="+((v&256)!=0)+" LEcoded="+((v&2048)!=0)
               +" CISperiferico="+((v&(1<<29))!=0)+" ISOrx="+((v&(1<<31))!=0));
        }
        System.out.println("Recursos confirmados "+vistos.size()+"/"+alvos.size());
        return vistos.size();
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
        Map<Long,Integer> alvos = new HashMap<>();
        Map<Integer,Integer> ativos = new HashMap<>();
        for(BluetoothDevice d:bt.getConnectedDevices(BluetoothProfile.GATT)) {
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED || !"Rexton".equalsIgnoreCase(d.getName())) continue;
            int i=alvos.size()+1;
            alvos.put(Long.parseLong(d.getAddress().replace(":",""),16),i);
            try {
                int h=(int)BluetoothDevice.class.getMethod("getConnectionHandle",int.class)
                        .invoke(d,BluetoothDevice.TRANSPORT_LE);
                if(h>=0 && h<=0xeff) ativos.put(h,i);
            } catch(ReflectiveOperationException | SecurityException e) { /* usa o evento de conexao */ }
        }
        System.out.println("Conexoes identificadas "+ativos.size());
        int n=analisar(resumo(),alvos,ativos);
        System.exit(n==2 && alvos.size()==2 ? 0 : 2);
    }
}
