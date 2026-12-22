"""Repete a consulta no S26 Ultra autorizado via ADB, sem instalar APK."""
import base64
import os
from pathlib import Path
import subprocess
import tempfile


def consultar():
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
                        "-cp", api, "-d", pasta, raiz / "LerRexton.java"], check=True)
        subprocess.run([jdk / "java.exe", "-cp", d8, "com.android.tools.r8.D8",
                        "--min-api", "33", "--lib", api, "--output", pasta,
                        Path(pasta) / "LerRexton.class"], check=True)
        dex = base64.b64encode((Path(pasta) / "classes.dex").read_bytes())
    # O shell do Android gerencia o arquivo temporário do próprio heredoc.
    comando = b"""(
tmp=$(readlink /proc/self/fd/0)
case "$tmp" in /data/local/tmp/sh*.tmp) ;; *) exit 1;; esac
[ -f "$tmp" ] && [ ! -L "$tmp" ] && [ "$(cat "$tmp")" = "ler-rexton" ] || exit 2
echo '%s' | base64 -d > "$tmp" && chmod 400 "$tmp" && CLASSPATH="$tmp" timeout 21 app_process /system/bin LerRexton
) <<'EOF'
ler-rexton
EOF
""" % dex
    processo = subprocess.run([adb, "-s", alvos[0], "shell", "-T"], input=comando,
                              stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
    resultado = processo.stdout.decode(errors="replace").replace("\r", "")
    if processo.returncode or "Fim da consulta" not in resultado:
        raise RuntimeError("Leitura interrompida. Verificar a conexão e a versão do Android.")
    print(resultado)
    if (resultado.count("Modelo: ") != 2 or resultado.count("Firmware: ") != 2
            or resultado.count("fdf0 presente: ") != 2 or resultado.count("184e presente: ") != 2
            or "Rexton conectados: 2" not in resultado):
        raise RuntimeError("Consulta incompleta. Não concluir compatibilidade com dados parciais.")


if __name__ == "__main__":
    consultar()
