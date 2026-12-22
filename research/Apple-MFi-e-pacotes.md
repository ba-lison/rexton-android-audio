# O que dá para aprender com a implementação da Apple

22/12/2026 · Galaxy SM-S948B e Rexton M-Core R312 40

**A Apple implementa o caminho de áudio no sistema.** No iPhone, o usuário escolhe os aparelhos em Ajustes → Acessibilidade → Dispositivos Auditivos. Um reprodutor usa a saída que o sistema oferece. O [guia da Apple](https://support.apple.com/pt-br/108780) descreve esse fluxo e a [lista de compatibilidade](https://support.apple.com/pt-br/106341) inclui o M-Core R312.

## O que foi possível examinar

- A [documentação do Bluetooth SIG, seção 1.2.1](https://www.bluetooth.com/wp-content/uploads/2022/01/Introducing-Bluetooth-LE-Audio-book.pdf#page=20) explica que a Apple desenvolveu extensões do Bluetooth LE com um parceiro de silício para levar som a um ou dois aparelhos. A Apple inclui a tecnologia de aparelhos auditivos no [programa MFi](https://mfi.apple.com/en/how-it-works).
- Nas comparações públicas de versões do iOS, aparecem referências a MFi LEA no [serviço bluetoothd](https://github.com/blacktop/ipsw-diffs/blob/f2051b9dfd7c5dd8f5112e6a86f5e054bf6db99a/iOS/18_5_22F76__vs_26_0_23A5260n/MACHOS/bluetoothd.md#L1070) e à renegociação de codec no [HearingUtilities](https://github.com/blacktop/ipsw-diffs/blob/f2051b9dfd7c5dd8f5112e6a86f5e054bf6db99a/iOS/27_0_24A5390f_vs_27_0_24A5408d/DYLIBS/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities.md#L551). Os [cabeçalhos antigos de AXHearingAidDevice](https://github.com/MP0w/iOS-Headers/blob/67da653b7f8b72a93af4db40d45acb639954a777/iOS8.1/PrivateFrameworks/AXHearingAidSupport/AXHearingAidDevice.h) descrevem controles de áudio. São indícios da divisão de tarefas, sem o código integral do transmissor.
- No Galaxy, o app Rexton contém referências de controle OBLE. A nova busca em 106 módulos do aplicativo encontrou AudioEncoder no componente de videochamadas e WlsAudioTransmissionScheme no módulo FAPI. Esses nomes, isoladamente, não demonstram um codificador de áudio para o M-Core. A conexão ADB ficou indisponível antes da análise detalhada desse último campo. Nenhum parâmetro foi alterado.
- A nova consulta de [recursos LE](Receptor-RFM002.md) encontrou novamente duas conexões e uma única resposta de capacidades. Não foi obtida uma segunda confirmação. A falta de LE 2M em uma conexão não exclui uma implementação proprietária MFi.

## Hipótese testada

Seria possível escrever pelo GATT ou enviar pelo canal L2CAP comum um bloco com bytes iguais aos de um quadro Apple e obter o mesmo pacote no ar?

A [patente US9712266B2, figuras 6 a 10](https://patents.google.com/patent/US9712266B2/en) descreve **uma implementação possível**. O protocolo LEAP negocia codec, tamanho e intervalo. O LEAS entrega os quadros ao rádio na camada de enlace. No exemplo da figura 10, o identificador LLID de dois bits vale 00 para um quadro de áudio. O campo fica antes dos dados enviados pelo aplicativo. A patente não comprova o formato usado na versão de iOS e no firmware deste par. MFi e OBLE continuam hipóteses de transporte separadas.

O [teste local](comparar_leas.py) leu revisões fixas de dois controladores abertos e extraiu a regra que converte o tipo de fragmento recebido do sistema em LLID. Consultou apenas código-fonte e não executou código baixado.

| Origem | Início ou pacote L2CAP completo | Continuação | LLID 00 no caminho comum |
| --- | --- | --- | --- |
| [Apache NimBLE](https://github.com/apache/mynewt-nimble/blob/afc98b41118294eab80338a009d7c4acd722d816/nimble/controller/src/ble_ll_conn.c#L4233-L4239) e [constantes](https://github.com/apache/mynewt-nimble/blob/afc98b41118294eab80338a009d7c4acd722d816/nimble/controller/include/controller/ble_ll.h#L458-L461) | 10 | 01 | Não |
| [Zephyr](https://github.com/zephyrproject-rtos/zephyr/blob/21c3c749db7548a5811bfdeab5c8cb96ad87fae7/subsys/bluetooth/controller/hci/hci.c#L5950-L5963) e [constantes](https://github.com/zephyrproject-rtos/zephyr/blob/21c3c749db7548a5811bfdeab5c8cb96ad87fae7/subsys/bluetooth/controller/ll_sw/pdu.h#L526-L530) | 10 | 01 | Não |

Os números estão em binário. O resultado está de acordo com a [especificação Bluetooth, seção 2.4 de Link Layer](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/low-energy-controller/link-layer-specification.html). No transporte BLE ACL, 00 é reservado. A tabela não se aplica aos pacotes isócronos BIS e CIS. O teste é análise estática de duas implementações independentes. Não executa o iOS nem o firmware da Samsung e não representa uma medição de rádio no Galaxy.

**O que fica descartado nesse desenho.** Colocar 00 no começo dos dados que o app escreve não substitui o LLID. Variar o arquivo, o codec ou o volume não altera esse campo. Também não há evidência de que escrever no campo desconhecido 6d5758a1 produza quadros de áudio.

## Quando vale repetir o experimento

1. Uma documentação ou implementação para o controlador do Galaxy que ofereça transporte MFi LEA mudaria a conclusão. Conferir se transmite para dois receptores, quais parâmetros negocia e se a função pode ser chamada pelo Android.
2. Uma referência real do R312 com Apple permitiria conferir se a sequência da patente se aplica. Um registro apenas do app de música não revela os cabeçalhos gerados pelo controlador. Para observá-los diretamente seria necessária uma medição de rádio ou uma instrumentação equivalente no controlador.
3. Sem essa evidência, os testes de formato e temporização ficam no computador. Ainda não há um transmissor validado para conectar aos aparelhos.

Nenhum iPhone foi usado. Não houve escrita nos Rexton, instalação, compra ou reprodução de áudio nesta etapa.
