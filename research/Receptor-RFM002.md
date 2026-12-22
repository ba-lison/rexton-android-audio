# O receptor do M-Core R312 e o Bluetooth do Galaxy

22/12/2026 · SM-S948B · dois Rexton M-Core R312 40 · firmware 7.50.94.0

**A hipótese de usar um aplicativo para trocar a conexão de controle de 1M para 2M perdeu força.** O Galaxy suporta LE 2M. Um dos Rexton não declarou esse recurso na conexão BLE. A documentação do receptor separa o Bluetooth LE dos modos proprietários de recepção. Mudar a velocidade da conexão pelo Android não implementa esses modos.

## Evidência específica do modelo

A [página 33 do manual da Rexton](https://www.rexton.com/-/media/rexton/fr/files/m-core-r-312/mode-demploi--mcore-r-312.pdf#page=33) identifica o RFM002 e o registro SGI-RFM002 na seção de certificação para Estados Unidos e Canadá. A identificação vem do manual do modelo. Não houve abertura dos aparelhos para verificar a variante física.

Na primeira página do [relatório 1-8708/19-01-05-A do RFM002](https://device.report/m/c16ec953794597a4791aac0c8589ccc8739b28169616e1687c1f14a0ec5deb6f), o laboratório lista Bluetooth LE e três modos de recepção proprietários, de 2, 3 e 4 Mb/s. RX significa recepção. Essa lista descreve o módulo, sem indicar qual modo o firmware usa para cada acessório ou para MFi.

Nos [ensaios dos transmissores](Radio-e-campo-6d5758a1.md), há modos de 2 e 4 Mb/s. A coincidência das taxas e frequências é uma pista. Ainda faltam a associação ao OBLE e a especificação do fluxo de áudio. A [ficha do TV Sound](https://cdn.signia-pro.com/-/media/signia/us/files/government-services/resources/fall-2025-b2b/tv-sound-en-d00335442_d00335442_v1_ia_07_10__data-sheet-connexx.pdf?rev=94c0f8365b804f008f01df63bc07817d%2F#page=2) distingue os modos LE Audio e OBLE por largura de banda de áudio. O [índice de certificação do TVS](https://fccid.io/2AXDT-TVS) lista um ensaio Bluetooth LE. O relatório integral desse transmissor não ficou acessível nesta consulta. O título do ensaio não identifica o transporte do OBLE.

## Verificação local

[RecursosLe.java](RecursosLe.java) lê o resumo Bluetooth que o Galaxy já mantém em memória. O leitor processa apenas eventos HCI relevantes para a conexão e para os recursos LE, sem registrar endereços, conteúdo de mídia ou o resumo bruto. Usa o [formato de resumo do Android](https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/system/tools/scripts/btsnooz.py), os [eventos HCI](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/host-controller-interface/host-controller-interface-functional-specification.html) e o [mapa de recursos LE do Bluetooth SIG](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/low-energy-controller/link-layer-specification.html).

| Resultado | Alcance |
| --- | --- |
| Conexões atuais identificadas pelo Galaxy | 2 de 2 |
| Resposta de recursos remotos associada ao identificador da conexão ativa | 1 de 2, sem confirmação independente pelo endereço completo |
| LE 2M e LE Coded, bits 8 e 11 | Ambos desmarcados na resposta disponível |
| CIS periférico e receptor sincronizado, bits 29 e 31 | Ambos desmarcados na resposta disponível |
| Modo de controle medido por [LerRadio.java](LerRadio.java) | LE 1M nos dois sentidos em ambos os aparelhos |

A numeração é local a cada consulta. Não identifica o ouvido. A falta de uma resposta no histórico do outro aparelho é inconclusiva. O resumo tem duração limitada. O teste não mede os modos proprietários, que não são representados por esses quatro bits.

A classe foi compilada com JDK 17 e D8 e executada temporariamente via ADB. O código de saída 2 registra o resultado parcial. O código 0 exige respostas dos dois. Vetores sintéticos verificaram reconhecimento dos bits, exclusão de conexão alheia, resposta com erro, desconexão e reutilização de identificador. Os testes passaram. Para repetir após uma reconexão natural dos dois aparelhos, usar o procedimento de compilação e execução temporária de [consultar.py](consultar.py) com a classe RecursosLe e verificar a contagem. Não houve desconexão forçada, ativação de captura, instalação de aplicativo ou alteração de configuração.

## O que justificaria escrever um transmissor

A [preferência de PHY do Android](https://developer.android.com/reference/android/bluetooth/BluetoothGatt#setPreferredPhy(int,int,int)) escolhe entre modos BLE negociados. Não encontrei uma interface no Galaxy para reproduzir o enlace proprietário. Uma especificação ou implementação de transmissão que identifique o transporte e o formato dos quadros seria decisiva. Se aparecer um transmissor compatível emprestado, o teste útil é comparar o estado dos Rexton em repouso e recebendo música e obter uma medição independente do rádio. O Galaxy sozinho só registra suas próprias conexões. Nenhuma compra se justifica com os dados atuais.
