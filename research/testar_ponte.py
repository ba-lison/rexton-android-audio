"""Teste de musica no Galaxy via ADB. Saida 0 = rota silenciosa, 3 = sem rota, 1 = erro."""
import base64
import os
from pathlib import Path
import subprocess
import tempfile


def testar():
    raiz = Path(__file__).resolve().parent
    sdk = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk"
    adb = str(sdk / "platform-tools/adb.exe")
    jdk = next((Path.home() / ".gradle/jdks").glob("eclipse_adoptium-17-amd64-windows.*/bin"))
    api = str(sdk / "platforms/android-36/android.jar")
    d8 = str(sdk / "build-tools/36.0.0/lib/d8.jar")
    lista = subprocess.check_output([adb, "devices", "-l"], text=True)
    alvos = [linha.split()[0] for linha in lista.splitlines()
             if "model:SM_S948B " in linha and " device " in linha]
    if len(alvos) != 1:
        raise RuntimeError("A consulta exige um único SM-S948B autorizado e online.")
    with tempfile.TemporaryDirectory(dir=raiz) as pasta:
        subprocess.run([jdk / "javac.exe", "-encoding", "UTF-8", "--release", "11",
                        "-cp", api, "-d", pasta, raiz / "PonteRexton.java"], check=True)
        subprocess.run([jdk / "java.exe", "-cp", d8, "com.android.tools.r8.D8",
                        "--min-api", "33", "--lib", api, "--output", pasta,
                        *Path(pasta).glob("PonteRexton*.class")], check=True)
        dex = base64.b64encode((Path(pasta) / "classes.dex").read_bytes())
    # O shell do Android gerencia o arquivo temporário do próprio heredoc.
    comando = b"""(
tmp=$(readlink /proc/self/fd/0)
case "$tmp" in /data/local/tmp/sh*.tmp) ;; *) exit 1;; esac
[ -f "$tmp" ] && [ ! -L "$tmp" ] && [ "$(cat "$tmp")" = "ponte-rexton" ] || exit 2
echo '%s' | base64 -d > "$tmp" && chmod 400 "$tmp" && CLASSPATH="$tmp" timeout 24 app_process /system/bin PonteRexton
) <<'EOF'
ponte-rexton
EOF
""" % dex
    processo = subprocess.run([adb, "-s", alvos[0], "shell", "-T"], input=comando,
                              stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
    resultado = processo.stdout.decode(errors="replace").replace("\r", "")
    print(resultado, end="")
    if processo.returncode not in (0, 3):
        for linha in processo.stderr.decode(errors="replace").splitlines():
            if linha.startswith(("Teste interrompido: ", "PonteRexton.")):
                print(linha)
        raise RuntimeError("Falha na execução. Verificar os testes e o Android.")
    if ("PCM testes=4 OK" not in resultado or "Rexton 1: MFi=" not in resultado
            or "Rexton 2: MFi=" not in resultado
            or "PCM16: quadros=96000 canais=2 ativos=2" not in resultado
            or "Buffer AudioTrack: 384000 bytes" not in resultado):
        raise RuntimeError("Teste incompleto.")
    if processo.returncode == 0 and "ROTA_REXTON_CONFIRMADA_EM_SILENCIO" not in resultado:
        raise RuntimeError("Faltou comprovar a rota.")
    if processo.returncode == 3 and not any(s in resultado for s in
            ("SEM_SAIDA_REXTON", "DESTINO_RECUSADO", "ROTA_NAO_CONFIRMADA")):
        raise RuntimeError("Destino do áudio indeterminado.")
    return processo.returncode


if __name__ == "__main__":
    raise SystemExit(testar())
