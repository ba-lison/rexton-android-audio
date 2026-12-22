# OBLE direto do Galaxy para os Rexton

22/12/2026 · Galaxy SM-S948B com Android 17 · dois M-Core R312 40 com firmware 7.50.94.0 · Rexton App 2.8.11.16438

**Resultado.** A comunicação de controle está demonstrada. Não encontrei um caminho para um aplicativo Android transmitir áudio OBLE a este par. O que falta é identificar onde e como enviar o áudio, incluindo formato e temporização, e comprovar que o rádio do Galaxy oferece esse caminho. O teste não determina o que o chip faria com outro firmware.

## Evidência nos dois aparelhos

O diagnóstico [LerOble.java](LerOble.java) foi compilado com JDK 17 e D8 e executado temporariamente no Galaxy via ADB. A classe usa o mesmo procedimento de compilação e app_process de [consultar.py](consultar.py), com LerOble como nome de classe e arquivo. A saída 0 indica que os dois responderam às leituras, 2 indica consulta incompleta. Nenhum APK foi instalado. O teste não escreve campos, não inicia notificações e não grava valores de volume ou identificação pessoal.

| Verificação | Resultado em cada Rexton |
| --- | --- |
| ActiveProgramInfo v2 | Sem transmissão ativa no momento da leitura |
| 50632720 e 8b820c6d, prefixos dos campos ObleVolume | Ambos devolveram 2 bytes. Propriedades 0x1E, leitura, escrita com e sem resposta e notificações |
| Inventário GATT | 67 campos. 21 permitem escrita com resposta e 15 sem resposta. Há sobreposição |
| ASHA, ASCS, BASS, PACS, HAS | Ausentes da lista de serviços disponível após conexão |
| MFi | Leitura de estado confirmada nos dois |

A informação de serviços pode vir do cache. Os comprimentos são de leituras reais. Dois bytes lidos não definem o tamanho máximo permitido de escrita. O vínculo com o volume foi confirmado pelo código do app.

No Galaxy, as consultas de suporte a anúncios múltiplos, estendidos e periódicos retornaram verdadeiro. A API de [transmissão LE Audio](https://developer.android.com/reference/android/bluetooth/BluetoothAdapter#isLeAudioBroadcastSourceSupported()) devolveu [10, FEATURE_SUPPORTED](https://developer.android.com/reference/android/bluetooth/BluetoothStatusCodes#FEATURE_SUPPORTED). O serviço de assistência a recepção de broadcast, [BASS 0x184F](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html), não apareceu nos Rexton. A ausência de BASS isoladamente não exclui todos os receptores de broadcast. Não encontrei evidência de que o par receba Auracast.

O [teste da rota](testar_ponte.py) repetido logo após as leituras passou nos quatro testes de conversão. Preparou 384.000 bytes de áudio estéreo a 48 kHz e encontrou zero saídas Bluetooth de mídia. Encerrou com código 3 sem iniciar a reprodução. Esse resultado vale para a rota nativa do Android. Um transmissor próprio ainda precisaria de um transporte comprovado para ser testado.

## O que o aplicativo faz com OBLE

Leitura dos métodos de WSA.Foundation.Bluetooth.dll e das enumerações em WSA.Foundation.Bluetooth.Abstractions.dll na versão instalada.

- IsObleStream classifica TvBox, PhoneClipMusic, PhoneClipMicrophone, PhoneClipCall e TvStreamer como fontes OBLE. MfiDevice, AndroidDevice e LeAudio ficam fora desse grupo.
- SupportsObleProtocol consulta a presença de ObleVolume. FromObleVolume exige dois bytes. WriteStreamingVolumeAsync prepara dois bytes para o ajuste do volume. StartStreamingVolumeUpdatesAsync assina notificações de variação desse controle.
- EnableDisablePhoneClipAsync e EnableDisableTvBoxAsync consultam a disponibilidade de acessórios vinculados antes de emitir comandos. A variante AdvancedCommandProtocol envia um comando de cinco bytes. A variante FAPI seleciona o microfone remoto ou a TV. Nenhuma dessas rotinas examinadas envia blocos de música.
- Na versão 2 de ActiveProgramInfo, ToStreamingSource usa os cinco bits inferiores do byte de índice 6. Zero corresponde a ausência de fluxo nas tabelas D10 a D13 inspecionadas. O diagnóstico evita interpretar fontes não nulas sem confirmar a tabela.
- Dos 15 campos com escrita sem resposta, nove têm identificação no módulo. São os dois de volume OBLE, BasicControlCommand, ControlRequest, DataRequest, FapiRequest, BondedDeviceInfoAccess, DeviceTypeInput e PairingState. O canal de dados também aparece em rotinas de programação. O [mapeamento público de controles](https://github.com/sk408/hearing_aid_control/blob/main/docs/ble_reference.md) atribui funções de controle, volume e vínculo a outros cinco prefixos, 535442f7, 1454e9d6, 9215a295, 51939bb6 e 786ff607. Essas atribuições externas são provisórias. A função de 6d5758a1-d4af-4b32-b95e-1e6992454f4f segue em aberto. Nenhum recebeu escrita experimental.

## O que o Bluetooth da Samsung oferece

- O serviço de sistema usa o UUID MFi em LeAudioService.checkIfHearingAidDevice e BluetoothDevice.hasBleInterestingUuids. Essas referências ajudam a classificar os aparelhos. A identificação MFi não colocou o par na lista de saídas de música.
- As menções a Oticon e Demant no Bluetooth.apk apareceram em tratamento do Music Share. AOBLE apareceu na enumeração de capacidades do fornecedor. A [documentação de patente sobre AoBLE](https://patents.google.com/patent/US20240267960A1/en) descreve transmissão por CIS. A semelhança dos nomes não comprova suporte a Oticon BLE.
- Inspeção parcial de Bluetooth.apk, framework-bluetooth.jar e libbluetooth_jni.so. Não encontrei uma interface OBLE nesses componentes. A biblioteca libbluetooth.so não pôde ser examinada no caminho consultado. A busca por nomes não permite descartar código interno sem símbolos.
- A [API L2CAP](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#createL2capChannel(int)) exige obter do receptor o número do canal de serviço, chamado PSM. Não foi identificado PSM para OBLE. Ainda é desconhecido se o transporte usa L2CAP, eventos próprios do rádio ou outro mecanismo.

## O que falta para construir o transmissor

A [Demant, páginas 22 e 24](https://www.demant.com/-/media/demant/main/media-documents/investor-relations/cmd/cmd-2018-innovation-as-a-competitive-advantage.pdf#page=22), distingue Oticon BLE proprietário do transporte Apple. A [ficha do TV Sound, página 2](https://cdn.signia-pro.com/-/media/signia/us/files/government-services/resources/fall-2025-b2b/tv-sound-en-d00335442_d00335442_v1_ia_07_10__data-sheet-connexx.pdf?rev=94c0f8365b804f008f01df63bc07817d%2F#page=2) documenta OBLE e LE Audio como modos diferentes. O registro [SGI-TV03](https://fccid.io/SGI-TV03) remete ao adaptador [2ACAHTVA3](https://fccid.io/2ACAHTVA3). As faixas de rádio publicadas não especificam o formato de áudio nem comprovam interoperabilidade entre marcas.

A busca por OBLE, ConnectClip, TV Adapter, pelos UUIDs e pelos nomes dos métodos encontrou controles remotos e transmissores ASHA. Não encontrei um transmissor OBLE aberto demonstrado para o R312. Uma nova implementação depende de dados que identifiquem o transporte, o início da sessão, os quadros de áudio e o sincronismo. Se houver um exemplo documentado de GATT ou L2CAP, testar a respectiva API do Galaxy. Se a transmissão depender de agendamento próprio do controlador, verificar suporte da Samsung antes de escrever o aplicativo. Um registro Bluetooth do Galaxy sozinho não mostra a comunicação de rádio de um acessório com os Rexton.

Sem alteração de pareamento, firmware, programas ou volume dos aparelhos. Nenhuma compra ou contato externo.
