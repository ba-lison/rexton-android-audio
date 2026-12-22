"""Compara a identificação do rádio ativo e os pacotes Ganges. Somente leitura.
Não copia firmware para disco, não envia comandos HCI e não salva o dumpsys.
O código de saída indica consistência da leitura, sem avaliar compatibilidade MFi.
"""
import re
import struct
import subprocess

from verificar_qualcomm import galaxy

VERSAO = rb'BTFW\.GANGES\.[A-Za-z0-9._-]{1,64}'
TERMOS = (b'MFI_LEA', b'MFI_HAS', b'LEAP', b'LEAS', b'OBLE', b'ASHA', b'A2DP', b'G722', b'LC3')


def cabecalho(tlv):
    # Layout de btqca.h do Linux. O comprimento declarado exclui o primeiro dword.
    if len(tlv) < 28 or tlv[0] != 1 or int.from_bytes(tlv[1:4], 'little') != len(tlv) - 4:
        raise ValueError('Arquivo TLV incompleto ou fora do formato conhecido.')
    return struct.unpack_from('<HHH', tlv, 16)  # produto, ROM, revisão


def termos(dados):
    # Ex.: RELEASE não conta como LEAS. Aceitar também símbolos como LEAP_version.
    texto = dados.upper()
    return [t.decode() for t in TERMOS if re.search(rb'(?<![A-Z0-9])' + t + rb'(?![A-Z0-9])', texto)]


def verificar():
    _, celular = galaxy()

    def ler(cmd):
        r = subprocess.run(celular + ['exec-out', cmd], capture_output=True, timeout=25)
        if r.returncode or not r.stdout.strip() or r.stdout.startswith(b'cat:'):
            raise RuntimeError('Consulta sem dados. Não concluir ausência de suporte.')
        return r.stdout

    def propriedade(chave, formato):
        valor = ler('getprop ' + chave).strip()
        if not re.fullmatch(formato, valor):
            raise ValueError('Propriedade fora do padrão esperado: ' + chave)
        return valor

    sistema = propriedade('ro.build.PDA', rb'S948B[A-Z0-9]{5,18}')
    ativo = propriedade('vendor.bluetooth_fw_ver', VERSAO + rb'\s*\|\s*gngbtfw20\.mbn')
    versao = ativo.split(b'|')[0].strip()
    id_ativo = int(propriedade('persist.vendor.qcom.bluetooth.soc.productid', rb'\d{1,5}'))
    bt = ler('dumpsys bluetooth_manager')
    hci = bt.partition(b'HCI ControllerImpl Dumpsys:')[2]
    sub = re.search(rb'(?im)^\s*lmp_subversion:\s*(0x[0-9a-f]+)\s*$', hci)
    if not sub or versao not in bt:
        raise ValueError('Versão ou revisão ativa não confirmada pelo Android.')

    pacotes = {ext: ler('cat /vendor/firmware/gngbtfw20.' + ext) for ext in ('ver', 'tlv', 'mbn')}
    if not pacotes['mbn'].startswith(b'\x7fELF'):
        raise ValueError('MBN não reconhecido.')
    produto, rom, rev = cabecalho(pacotes['tlv'])
    print('Samsung', sistema.decode(), 'Bluetooth', versao.decode())
    print(f'Produto TLV {produto}, Android {id_ativo}. ROM 0x{rom:04x}. '
          f'Revisão TLV 0x{rev:04x}, LMP 0x{int(sub[1],16):04x}.')
    for ext, conteudo in pacotes.items():
        print(ext, len(conteudo), 'bytes. Mesma versão declarada:', versao in conteudo)
    if (id_ativo != produto or rev != int(sub[1],16) or pacotes['ver'].strip() != versao
            or any(versao not in v for v in pacotes.values())):
        raise ValueError('Identificação divergente. Reavaliar o diagnóstico.')

    for ext in ('mbn', 'tlv'):
        labels = termos(pacotes[ext])
        print(ext, 'rótulos de áudio pesquisados:', ', '.join(labels) or 'nenhum')
    jni = ler('cat /apex/com.android.bt/lib64/libbluetooth_jni.so')
    if not jni.startswith(b'\x7fELF'):
        raise ValueError('Biblioteca Bluetooth não reconhecida.')
    rotas = set(re.findall(rb'\b[A-Z][A-Z0-9_]{2,62}_DATAPATH\b', jni))
    print('Rótulos de rotas na biblioteca Android:', len(rotas))
    for nome in sorted(rotas):
        if nome.startswith((b'HEARING_AID_', b'MFI_', b'OBLE_', b'LEAS_', b'LEAP_')):
            print(nome.decode())
    print('Nomes de rotas não provam que estejam ativas. Firmware sem rótulos é inconclusivo.')


if __name__ == '__main__':
    verificar()
