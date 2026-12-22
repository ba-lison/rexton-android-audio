"""Diagnóstico do Galaxy. Compila uma variante temporária de PonteRexton para avaliar três taxas.
Saída 0 = rota comprovada em silêncio, 3 = sem rota comprovada, 1 = falha no teste.
"""
import base64
import os
from pathlib import Path
import re
import subprocess as sp
import tempfile


def galaxy():
    sdk = Path(os.environ['LOCALAPPDATA']) / 'Android/Sdk'
    adb = str(sdk / 'platform-tools/adb.exe')
    lista = sp.check_output([adb, 'devices', '-l'], text=True)
    alvos = [l.split()[0] for l in lista.splitlines()
             if 'model:SM_S948B ' in l and ' device ' in l]
    if len(alvos) != 1:
        raise RuntimeError('Esperado um único Galaxy SM-S948B online.')
    return sdk, [adb, '-s', alvos[0]]


def relatar(celular):
    def ler(cmd):
        processo = sp.run(celular + ['exec-out', cmd], capture_output=True, timeout=15)
        if processo.returncode:
            raise RuntimeError('Consulta ADB incompleta.')
        return processo.stdout.decode(errors='replace')

    for chave in ('ro.soc.model', 'persist.vendor.qcom.bluetooth.soc',
                  'persist.vendor.qcom.bluetooth.soc.productid',
                  'bluetooth.profile.asha.central.enabled'):
        valor = ler('getprop ' + chave).strip()
        print(chave, valor if re.fullmatch(r'[A-Za-z0-9_-]{1,30}', valor) else 'indeterminado')
    audio = ler('dumpsys media.audio_policy')
    porta = audio.partition('"hearing aid output"')[2][:400]
    taxas = re.search(r'sampling rates: ([0-9, ]+)', porta)
    print('Taxas da porta de aparelho auditivo:', taxas[1] if taxas else 'indeterminadas')


def variante(raiz):
    fonte = (raiz / 'PonteRexton.java').read_text(encoding='utf-8')
    def trocar(antes, depois):
        nonlocal fonte
        if fonte.count(antes) != 1:
            raise RuntimeError('PonteRexton mudou. Conferir o teste antes de compilar.')
        fonte = fonte.replace(antes, depois)

    trocar('Set<String> alvos, short[] pcm)', 'Set<String> alvos, short[] pcm, int taxa)')
    trocar('.setSampleRate(48000)', '.setSampleRate(taxa)')
    trocar('return testarSaida(ctx,alvos,musica());', '''boolean resultado=false;
        for (int hz : new int[]{16000,24000,48000}) {
            System.out.println("AudioTrack Hz="+hz);
            resultado |= testarSaida(ctx,alvos,new short[4*hz],hz);
        }
        return resultado;''')
    marcador = 'System.out.println("Rexton "+alvos.size()+'
    trocar(marcador, '''android.os.ParcelUuid[] ids=d.getUuids();
            if (ids == null) throw new IllegalStateException("Cache indisponivel");
            java.util.List<android.os.ParcelUuid> cache=java.util.Arrays.asList(ids);
            String base="-0000-1000-8000-00805f9b34fb";
            boolean asha=cache.contains(android.os.ParcelUuid.fromString("0000fdf0"+base));
            boolean bateria=cache.contains(android.os.ParcelUuid.fromString("0000180f"+base));
            System.out.println("Cache Android total="+cache.size()+" ASHA="+asha+" bateria="+bateria);
            ''' + marcador)
    return fonte


def executar():
    sdk, celular = galaxy()
    relatar(celular)
    raiz = Path(__file__).resolve().parent
    jdk = next((Path.home()/'.gradle/jdks').glob('eclipse_adoptium-17-amd64-windows.*/bin'))
    api = str(sdk/'platforms/android-36/android.jar')
    with tempfile.TemporaryDirectory(dir=raiz) as build:
        src = Path(build) / 'PonteRexton.java'
        src.write_text(variante(raiz), encoding='utf-8')
        sp.run([jdk/'javac.exe', '-encoding', 'UTF-8', '--release', '11',
                '-cp', api, '-d', build, src], check=True)
        sp.run([jdk/'java.exe', '-cp', sdk/'build-tools/36.0.0/lib/d8.jar',
                'com.android.tools.r8.D8', '--min-api', '33', '--lib', api, '--output', build,
                *Path(build).glob('PonteRexton*.class')], check=True)
        data = base64.b64encode((Path(build)/'classes.dex').read_bytes()).decode()
    cmd = """(
tmp=$(readlink /proc/self/fd/0)
case "$tmp" in /data/local/tmp/sh*.tmp) ;; *) exit 1;; esac
[ -f "$tmp" ] && [ ! -L "$tmp" ] && [ "$(cat "$tmp")" = "ler-rexton" ] || exit 2
echo '%s' | base64 -d > "$tmp" && chmod 400 "$tmp" && CLASSPATH="$tmp" timeout 21 app_process /system/bin PonteRexton
) <<'EOF'
ler-rexton
EOF
""" % data
    r = sp.run(celular + ['shell', '-T'], input=cmd.encode(), capture_output=True, timeout=28)
    saida = r.stdout.decode(errors='replace').replace('\r','')
    if r.returncode not in (0, 3) or saida.count('Cache Android total=') != 2:
        raise RuntimeError('Falha ao consultar o par.')
    for hz in (16000, 24000, 48000):
        if f'AudioTrack Hz={hz}' not in saida or f'Buffer AudioTrack: {hz*8} bytes' not in saida:
            raise RuntimeError('Teste parcial.')
    if (r.returncode == 0) != ('ROTA_REXTON_CONFIRMADA_EM_SILENCIO' in saida):
        raise RuntimeError('Resultado de rota inconsistente.')
    print(saida)
    return r.returncode


if __name__ == '__main__':
    raise SystemExit(executar())
