# O que o Bluetooth Qualcomm do Galaxy oferece ao par Rexton

22/12/2026 · Galaxy SM-S948B com Android 17 · dois Rexton M-Core R312 40 com firmware 7.50.94.0

**A saída de áudio para aparelhos auditivos existe no Galaxy. Ela não ficou disponível para estes Rexton.** O Galaxy aceita áudio em 16 e 24 kHz nessa saída e tem ASHA habilitado. Ambos os Rexton responderam por MFi e nenhum apresentou o serviço ASHA exigido pelo Android para essa conexão.

## Identificação

- O Galaxy informou plataforma SM8850, fornecedor QTI, família Bluetooth Ganges, produto 30 e firmware da série BTFW.GANGES.2.0.1.c1. O controlador informou fabricante 29, HCI 6.0 e subversão LMP 0x919A. A [Qualcomm confirma o FastConnect 7900 no S26 Ultra](https://www.qualcomm.com/news/releases/2026/02/qualcomm-unveils-the-snapdragon-8-elite-gen-5-for-galaxy--drivin). O código SM8850 identifica a plataforma do telefone. Não deduzi o part number do módulo físico a partir dele.
- Os perfis A2DP de origem, ASHA central, LE Audio unicast e transmissão LE Audio estão habilitados. Os [recursos divulgados para o FastConnect 7900](https://www.qualcomm.com/wi-fi/products/fastconnect/fastconnect-7900) não identificam uma API para transmitir MFi LEA. A pesquisa por uma implementação pública para Ganges também não encontrou uma demonstração funcional com estes aparelhos.
- O sistema informa extensibilidade de codecs A2DP e LE Audio desativada nas propriedades consultadas. A propriedade do fornecedor vsc_enabled também aparece como falsa. Nenhuma delas identifica um modo MFi. Nenhuma foi alterada. A interface de comandos de fabricante é uma [API de sistema](https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/BluetoothAdapter.java#5967). Mesmo o acesso a ela dependeria de uma implementação transmissora de áudio no controlador.

## Como o Android escolhe a saída

O arquivo bluetooth_qti_hearing_aid_audio_policy_configuration.xml do fornecedor declara PCM estéreo de 16 bits em 24.000 e 16.000 Hz. A política de áudio em execução confirmou o mesmo par de taxas na porta hearing aid output. A declaração da porta indica formatos aceitos pelo sistema. O receptor só vira uma saída selecionável após a conexão do perfil.

O método HearingAidService.connect da versão instalada consulta os identificadores remotos e verifica BluetoothUuid.HEARING_AID, como na [implementação pública do Android](https://android.googlesource.com/platform/packages/modules/Bluetooth/%2B/80c4bfeb512959a18a96fa0cc7e80e81d030b178/android/app/src/com/android/bluetooth/hearingaid/HearingAidService.java). O [perfil ASHA](https://source.android.com/docs/core/connect/bluetooth/asha) usa o serviço FDF0 e prevê o campo LE_PSM_OUT para obter o canal de áudio. A taxa PCM que o Android aceita na entrada não define sozinha o codec ou o formato transmitido.

| Consulta | Resultado nos dois Rexton |
| --- | --- |
| Lista em cache da API BluetoothDevice.getUuids | Um identificador por aparelho, 180F, [serviço de bateria](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html) |
| Descoberta GATT após conexão | MFi presente, 16 características. Leitura de estado respondeu em cada lado |
| ASHA e LE_PSM_OUT | Ausentes também na descoberta GATT |
| ASCS e PACS do LE Audio | Conjunto ausente |

As duas consultas retornam conjuntos diferentes. O cache resumido não lista todos os serviços GATT. Uma correção apenas na lista de perfis não implementaria o receptor de áudio nos aparelhos. O [estudo do caminho MFi no iOS](Radio-Apple-no-Galaxy.md) descreve a comunicação que ainda precisaria ser implementada.

## Teste reproduzido no Galaxy

O [verificador](verificar_qualcomm.py) compila uma variante temporária de [PonteRexton.java](PonteRexton.java) com os recursos locais do Android SDK. Usa dois segundos de silêncio estéreo por taxa, volume local zero e recusa reprodução sem um destino correspondente ao par. O arquivo original é preservado. O resultado é 3 quando não se comprova uma rota, 0 quando pelo menos uma é confirmada em silêncio e 1 em erro de execução.

| Taxa | Bytes aceitos no AudioTrack | Saídas individuais Bluetooth de mídia | Reprodução |
| --- | ---: | ---: | --- |
| 16 kHz | 128.000 | 0 | Não iniciada |
| 24 kHz | 192.000 | 0 | Não iniciada |
| 48 kHz, referência | 384.000 | 0 | Não iniciada |

Resultado 3, com os quatro testes de conversão concluídos. O Android indicou o alto-falante interno como destino de música. Nenhum som foi emitido. Não houve escrita de parâmetros nos Rexton, alteração de pareamento, instalação de APK ou comando de fabricante.

## Decisão

Trocar apenas a taxa de áudio não abriu uma rota. Não há evidência de que um aplicativo Android comum possa usar este controlador como transmissor MFi. Não testamos firmware modificado nem a capacidade física do silício sob outro firmware. Para retomar o caminho direto, a evidência útil seria uma implementação ou interface para Ganges capaz de negociar e transportar áudio MFi LEA como origem. Para investigar a alternativa de hardware, o teste mais informativo continua sendo uma transmissão de referência por um acessório compatível emprestado, antes de especificar peças.
