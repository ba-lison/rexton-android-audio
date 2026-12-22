# Dá para transmitir música só com o Galaxy?

**Não encontrei uma ponte de áudio que funcione no Galaxy S26 Ultra com os Rexton M-Core R312 40 testados.** O celular reconhece o serviço Made for iPhone (MFi) dos aparelhos. O Android não oferece uma saída de música por esse serviço. O [catálogo da Rexton](<https://cdn.rexton.com/-/media/rexton/global/files/brochures/rexton_product-catalogue_2025-04.pdf?rev=a99c086c1eb7486abb65b3d6b9f7b994#page=60>) indica Made for iPhone na linha de transmissão direta desse modelo, inclusive na coluna 40.

## Teste de 22/12/2026

Consulta por ADB no Galaxy SM-S948B com Android 17. Os dois Rexton estavam conectados ao mesmo tempo, ambos com firmware 7.50.94.0. Uma versão temporária do [leitor local](LerRexton.java) consultou o serviço MFi, os perfis e a saída para música. A consulta não tocou áudio, não escreveu nos aparelhos e não instalou aplicativo.

| Verificação | Resultado |
| --- | --- |
| Identificador MFI_HAS lido do Android | `7d74f4bd-c74a-4431-862c-cce884371592`, igual ao [identificador do Android](<https://android.googlesource.com/platform/prebuilts/fullsdk/sources/+/refs/heads/androidx-leanback-release/android-35/android/bluetooth/BluetoothUuid.java#267>) |
| Serviço MFi nos aparelhos | Presente nos dois, com 16 características cada |
| ASHA | Serviço FDF0 ausente. Nenhuma das [cinco características de áudio ASHA](https://source.android.com/docs/core/connect/bluetooth/asha) entre as 67 registradas no cache Bluetooth de cada lado |
| LE Audio | Ausentes os serviços 184E e 1850 para transmissão individual |
| Perfis Bluetooth do celular | [A2DP, HEARING_AID e LE_AUDIO](https://developer.android.com/reference/android/bluetooth/BluetoothProfile) desconectados no momento da consulta |
| Saída indicada pelo [AudioManager](https://developer.android.com/reference/android/media/AudioManager) para USAGE_MEDIA e CONTENT_TYPE_MUSIC | Alto-falante interno, tipo 2 |

## O que faltaria para escrever a ponte

O [Bluetooth SIG, seção 1.2.1](https://www.bluetooth.com/wp-content/uploads/2025/01/Introduction-to-LE-Audio-2.0.pdf#page=23), descreve as extensões proprietárias do MFi. A [Apple](https://mfi.apple.com/faqs) inclui os aparelhos auditivos no programa de licenciamento. O identificador do serviço permite reconhecê-lo. Para transmitir, o Galaxy também precisaria estabelecer o canal de áudio, enviar os quadros no formato aceito e manter os dois lados sincronizados. Não encontrei uma interface pública para isso no Galaxy.

Também examinei o caminho usado pelos acessórios. No Rexton App 2.8.11.16438, os símbolos `GetStreamingSource`, `HasObleStreamingStartedAsync`, `FromObleVolume` e `StartStopPhoneClipAsync` indicam consulta de estado e controle de fontes externas. Não encontrei nos módulos examinados um transmissor que envie as amostras de música como o Smart Mic. Essa inspeção foi parcial. Não tratei comandos de volume ou de ativação como entrada de áudio.

O [hearing_aid_control](https://github.com/sk408/hearing_aid_control) documenta controles Bluetooth. O [Pico ASHA](https://shermp.github.io/Pico-ASHA/) precisa de um receptor ASHA. O [mac-audio-streamer](https://github.com/hatinshemet/mac-audio-streamer) depende de um iPhone para transmitir por MFi. Nenhum dos três atende à condição de usar só o Galaxy.

## Dúvida que ainda depende do fabricante

Texto para o [suporte da Rexton](https://www.rexton.com/pt-br/support/), sem envio realizado.

> Tenho dois M-Core R312 40, hardware 1.0 e firmware 7.50.94.0. Há uma atualização oficial ou configuração disponível para essa revisão que habilite a recepção de música via ASHA ou LE Audio? Se houver, qual a versão mínima e como confirmar a compatibilidade? Caso contrário, existe um SDK para um aplicativo Android transmitir áudio diretamente aos dois aparelhos sem acessório, além das funções de controle remoto?

Sem uma dessas opções ou uma implementação demonstrada para esse modelo, não há base para prometer transmissão direta com um novo aplicativo. Ver também o [diagnóstico inicial](Diagnostico.md).
