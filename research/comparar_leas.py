"""Compara o caminho ACL de dois controladores BLE com a hipótese da figura 10
de US9712266B2. Leitura estática de fontes públicas fixadas. Não usa Bluetooth.
"""
import re
from urllib.request import urlopen

NIMBLE = "https://raw.githubusercontent.com/apache/mynewt-nimble/afc98b41118294eab80338a009d7c4acd722d816/nimble/controller/"
ZEPHYR = "https://raw.githubusercontent.com/zephyrproject-rtos/zephyr/21c3c749db7548a5811bfdeab5c8cb96ad87fae7/subsys/bluetooth/controller/"
LLID_EXEMPLO_LEAS = 0b00


def ler(url):
    with urlopen(url, timeout=12) as resposta:
        return " ".join(resposta.read().decode("utf-8").split())


def extrair(padrao, codigo):
    trecho = re.search(padrao, codigo)
    if not trecho:
        raise RuntimeError("Mapeamento não encontrado. Comparação inconclusiva.")
    return trecho.groups()


def nimble():
    cab = ler(NIMBLE + "include/controller/ble_ll.h")
    tx = ler(NIMBLE + "src/ble_ll_conn.c")
    inicio, continuacao = extrair(
        r"pb = handle & 0x3000; if \(pb == 0\) \{ hdr_byte = (\w+); "
        r"\} else \{ hdr_byte = (\w+); \}", tx)
    return tuple(int(extrair(r"#define " + nome + r" \((\d+)\)", cab)[0])
                 for nome in (inicio, continuacao))


def zephyr():
    cab = ler(ZEPHYR + "ll_sw/pdu.h")
    tx = ler(ZEPHYR + "hci/hci.c")
    inicio, continuacao = extrair(
        r"switch \(bt_acl_flags_pb\(flags\)\) \{ case BT_ACL_START_NO_FLUSH: "
        r"pdu_data->ll_id = (\w+); break; case BT_ACL_CONT: "
        r"pdu_data->ll_id = (\w+); break; default: .{0,170}?return -EINVAL;", tx)
    return tuple(int(extrair(r"\b" + nome + r" = (0x[0-9A-Fa-f]+),", cab)[0], 16)
                 for nome in (inicio, continuacao))


def testar():
    # LL Data PDUs no transporte LE ACL. BIS/CIS têm formatos e semântica próprios.
    resultados = {"NimBLE": nimble(), "Zephyr": zephyr()}
    for nome, (inicio, continuacao) in resultados.items():
        print(f"{nome}: inicio={inicio:02b}, continuacao={continuacao:02b}")
        if (inicio, continuacao) != (0b10, 0b01):
            raise RuntimeError("Divergência da tabela LLID de dados ACL do Bluetooth SIG.")
    alcancaveis = {valor for par in resultados.values() for valor in par}
    print(f"LLID do exemplo LEAS={LLID_EXEMPLO_LEAS:02b}. "
          f"Disponivel pelos dois tipos de fragmento ACL? {LLID_EXEMPLO_LEAS in alcancaveis}")
    print("Escopo: fontes de referencia, sem medir o controlador Samsung ou o iOS.")


if __name__ == "__main__":
    testar()
