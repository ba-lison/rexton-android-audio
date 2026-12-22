# Firmware Qualcomm e transmissão MFi no Galaxy

22/12/2026 · SM-S948B, região ZTO · Android 17 · dois Rexton M-Core R312 40

**Não encontrei como transmitir música diretamente para este par pelo firmware instalado.** O celular tem suporte a ASHA e LE Audio. Os dois aparelhos responderam por MFi e não ofereceram os serviços necessários para os caminhos de áudio padrão testados. Nenhuma atualização pública que examinei documenta a inclusão de um transmissor MFi LEA para o telefone.

## Identificação no aparelho

| Consulta de leitura | Resultado |
| --- | --- |
| Versão Samsung | S948BXXS6BZK1 |
| Família e produto Bluetooth | Ganges, 30 |
| Versão reportada pelo Android | BTFW.GANGES.2.0.1.c1-00051-PATCHZ-1.140803.16_C |
| Arquivo indicado pela propriedade de firmware | gngbtfw20.mbn |
| Arquivos verificados em /vendor/firmware | gngbtfw20.ver, 47 bytes. gngbtfw20.tlv, 336.994 bytes. gngbtfw20.mbn, 350.134 bytes |
| Cabeçalho TLV | Tipo 1, produto 30, ROM 0x0200, revisão 0x919A |
| Controlador em execução | Subversão LMP 0x919A |

O [verificador de firmware](conferir_firmware.py) leu os arquivos em memória pelo ADB. Validou a estrutura básica do TLV pelo [formato usado pelo driver Qualcomm no Linux](https://github.com/torvalds/linux/blob/master/drivers/bluetooth/btqca.h#L112-L134). A versão declarada coincide nos três arquivos, na propriedade do telefone e no relatório Bluetooth. A identificação do produto e da revisão também confere. Isso não estabelece que os pacotes sejam idênticos nem revela todas as funções da ROM.

A [Qualcomm identifica o FastConnect 7900 no S26 Ultra](https://www.qualcomm.com/news/releases/2026/02/qualcomm-unveils-the-snapdragon-8-elite-gen-5-for-galaxy--drivin). A [Samsung Brasil lista ASHA](https://www.samsung.com/br/business/smartphones/galaxy-s/galaxy-s26-ultra-sm-s948bzkuzto/). Na consulta ao [histórico brasileiro da Samsung](https://doc.samsungmobile.com/SM-S948B/037441260313/por-br.html), a primeira versão listada foi a instalada. A nota menciona segurança. O histórico do sistema não detalha todas as alterações internas do rádio.

## O que a inspeção permite afirmar

- A busca textual em MBN e TLV não encontrou identificadores específicos de transmissão Apple LEA. A ocorrência de LEAS estava dentro de RELEASE. A busca também não encontrou identificadores de vários recursos padrão, então um resultado negativo não prova ausência de suporte. O verificador foi testado com cabeçalho válido, tamanhos inválidos e falsos positivos em palavras maiores.
- A biblioteca Bluetooth do Android contém 20 nomes de rotas de áudio, incluindo HEARING_AID_SOFTWARE_ENCODING_DATAPATH, A2DP e LE Audio. O [contrato de áudio Bluetooth do Android](https://android.googlesource.com/platform/hardware/interfaces/%2B/6a88f79b6426e80e0f72a8eaf429b010b183c12e/bluetooth/audio/aidl/android/hardware/bluetooth/audio/SessionType.aidl) descreve esses tipos de sessão. Não identifiquei uma sessão transmissora MFi na biblioteca examinada. A lista inclui nomes de código e não representa 20 saídas ativas.
- O serviço do fornecedor não retornou um relatório de rotas pela consulta disponível e o ADB não permitiu ler as bibliotecas privadas de áudio da Qualcomm. A inspeção não avaliou toda a implementação interna. Não houve alteração de permissões, instalação, gravação no rádio ou envio de comandos proprietários.
- O [estudo da camada da Apple](Radio-Apple-no-Galaxy.md) explica a diferença entre uma escrita GATT e a entrega dos quadros ao controlador. A identificação atual do firmware não forneceu uma interface equivalente para o Galaxy.

## Verificação prática

O [teste de áudio](verificar_qualcomm.py) encontrou os dois Rexton conectados e recebeu resposta MFi de ambos. O identificador ASHA, o campo LE_PSM_OUT e o conjunto ASCS/PACS continuaram ausentes. Em 16, 24 e 48 kHz, o Android aceitou os buffers locais, listou zero saídas Bluetooth individuais de mídia e indicou o alto-falante interno. Resultado 3. A reprodução parou antes de emitir qualquer som.

**Decisão técnica.** Não há base para trocar o firmware, alterar propriedades da Qualcomm ou comprar componentes. O dado que justificaria retomar o caminho direto é uma implementação transmissora MFi LEA compatível com Ganges e acessível pelo Android, ou uma atualização que habilite uma rota compatível no par. Em uma atualização futura, repetir primeiro a identificação e depois o teste de rota. O verificador de firmware retorna sucesso quando as versões conferem. Somente o teste de áudio verifica a rota.
