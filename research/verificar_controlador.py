"""Confere as capacidades declaradas pelo controlador, sem enviar comandos HCI."""
import os
from pathlib import Path
import re
import subprocess

# Bluetooth Core 6.0, vol. 6, parte B, 4.6 e vol. 4, parte E, 6.27.
# Os campos abaixo testam LE Audio padrao. Nao sao indicadores de MFi.
COMANDOS = {
    "LE Set CIG Parameters": (41, 7),
    "LE Create CIS": (42, 1),
    "LE Setup ISO Data Path": (43, 3),
    "LE Remove ISO Data Path": (43, 4),
}


def comandos_ativos(octetos):
    if len(octetos) != 64:
        raise ValueError("Mapa de comandos HCI incompleto.")
    return [nome for nome, (i, bit) in COMANDOS.items() if octetos[i] & (1 << bit)]


def campo(dados, padrao):
    valor = re.search(padrao, dados, re.M)
    if not valor:
        raise ValueError("Dados do controlador incompletos. Verificar formato do dumpsys.")
    return valor[1]


def analisar(texto):
    dados = texto.partition("HCI ControllerImpl Dumpsys:")[2]
    hci = campo(dados, r"^\s*hci_version: V_(\d+_\d+)").replace("_", ".")
    fabricante = campo(dados, r"^\s*manufacturer_name: (\d+)")
    mapa = campo(dados, r"le_local_supported_features:\s+page0:\s*(0x[0-9a-fA-F]+)")
    codigos = campo(dados, r"local_supported_commands:\s*\[([^\]]+)\]")
    octetos = bytes(int(x,16) for x in re.findall(r"0x[0-9a-fA-F]{2}\b", codigos))
    ativos = comandos_ativos(octetos)
    iso = campo(dados, r"^\s*iso_data_packet_length: (\d+)")
    print("Versao HCI:", hci, "Fabricante SIG:", fabricante)
    print("CIS central:", bool(int(mapa,16) & (1 << 28)), "Pacote ISO em bytes:", iso)
    for nome in COMANDOS:
        print(nome, "=", nome in ativos)
    print("Servicos de audio Bluetooth listados:", ", ".join(sorted(set(
        re.findall(r"^Profile: ((?:HearingAid|HapClient|LeAudio|A2dp|Mfi|Leap|Leas)Service)\s*$",
                   texto, re.I | re.M)))))
    print("Os campos padrao acima nao testam extensoes proprietarias da Apple.")


def conferir():
    # Vetores com bits vizinhos deliberadamente desligados, para detectar troca de indice.
    vetor = bytearray(64)
    vetor[42], vetor[43] = 2, 16
    assert comandos_ativos(vetor) == ["LE Create CIS", "LE Remove ISO Data Path"]
    vetor[41], vetor[42], vetor[43] = 128, 0, 8
    assert comandos_ativos(vetor) == ["LE Set CIG Parameters", "LE Setup ISO Data Path"]
    try:
        comandos_ativos(vetor[:48])
    except ValueError:
        pass
    else:
        raise AssertionError("Mapa parcial aceito")
    adb = str(Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe")
    lista = subprocess.check_output([adb, "devices", "-l"], text=True)
    alvos = [l.split()[0] for l in lista.splitlines() if "model:SM_S948B " in l and " device " in l]
    if len(alvos) != 1:
        raise RuntimeError("Esperado um unico Galaxy SM-S948B autorizado.")
    # Processar em memoria. Nao registrar enderecos nem historico de dispositivos.
    dados = subprocess.run([adb, "-s", alvos[0], "exec-out", "dumpsys bluetooth_manager"],
                           capture_output=True, timeout=15)
    if dados.returncode:
        raise RuntimeError("O controlador nao respondeu.")
    analisar(dados.stdout.decode(errors="replace"))


if __name__ == "__main__":
    conferir()
