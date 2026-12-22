# Rádio da Apple no Galaxy S26 Ultra

22/12/2026 · Galaxy SM-S948B, Android 17 · dois M-Core R312 40, firmware 7.50.94.0

**Não encontrei um caminho de transmissão MFi por aplicativo comum no Galaxy testado.** O Galaxy consegue consultar os controles dos Rexton. O envio de música no iOS depende de um serviço do sistema e da interação com o controlador. A capacidade do chip com outro firmware permanece em aberto.

## Retorno do celular e medição do par

O ADB por Wi‑Fi voltou. Os dois Rexton estavam pareados e inicialmente desconectados. Uma conexão temporária de leitura recebeu resposta dos dois, e o Android voltou a mostrar ambos ativos ao mesmo tempo. Nenhum pareamento foi refeito.

- [RecursosLe.java](RecursosLe.java) obteve 2 de 2 respostas bem-sucedidas no resumo HCI, associadas às duas conexões ativas pelo identificador de conexão. Não houve conferência independente pelo endereço completo. Isso atualiza a medição parcial de [Receptor-RFM002.md](Receptor-RFM002.md). Nos dois, os bits de LE 2M, LE Coded, CIS periférico e receptor sincronizado estavam desmarcados. A medição de controle mostrou LE 1M nas duas direções. Esses recursos padrão não medem a recepção proprietária MFi.
- [CompararMfi.java](CompararMfi.java) comparou UUIDs e propriedades do serviço MFi, sem ler valores nem enviar comandos aos aparelhos. Os dois mapas eram iguais. Cada aparelho apresentou 16 das 26 características da tabela pública examinada, 7 com escrita e nenhuma com escrita sem resposta. O Android pode usar dados da descoberta em cache. O teste não representa uma sessão real de um iPhone.
- [Teste de áudio](testar_ponte.py) com os dois ativos. Cada lado respondeu à leitura MFi. ASHA e ASCS/PACS continuaram ausentes. Os quatro testes de conversão passaram. O Galaxy preparou 384.000 bytes estéreo em volume local zero, encontrou zero saídas Bluetooth de mídia e parou antes de iniciar a reprodução, código 3.

## O que significam os sete campos

A referência é a [tabela de características do AXHearingAidDevice](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L95-L155) em uma reconstrução pública de iOS 26.1, compilação 23B85. Ela fornece indícios de como o sistema usa as propriedades. Não é a especificação oficial da Apple. As funções abaixo foram inferidas do código e não foram testadas por escrita.

| Prefixo do UUID | Uso observado na reconstrução |
| --- | --- |
| f3f594f9 | [Volume de microfone](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L3906-L3959) |
| 6ac46200 | [Volume durante a transmissão](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L3962-L4013) |
| a391c6f1 | [Seleção do programa auditivo](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L3257-L3262) |
| 4656d3ac | [Seleção do programa de transmissão](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L3238-L3255) |
| a28b6be1 | [Índice usado na consulta dos programas](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L6426-L6448) |
| 7be94a55 | [Nome do programa](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L6295-L6415) |
| 9c12a3db | [Categoria do programa](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/System/Library/PrivateFrameworks/HearingUtilities.framework/HearingUtilities/AXHearingAidDevice.mm#L6445-L6491) |

Isso cobre os sete campos graváveis **do serviço MFi**. O campo 6d5758a1 pertence a um serviço diferente. A existência de escrita com confirmação não implica que o campo aceite áudio.

## Onde o iOS envia o áudio

1. O processo bluetoothd trata a [lista de codecs e a indicação de prontidão](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/usr/sbin/bluetoothd/bluetoothd_87.mm#L6106-L6258) e considera o [limite de pacote do firmware](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/usr/sbin/bluetoothd/bluetoothd_87.mm#L5597-L5628). Os tamanhos encontrados no código não identificam o codec e o limite negociados por estes Rexton.
2. A [rotina de envio do áudio](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/usr/sbin/bluetoothd/bluetoothd_87.mm#L9653-L9736) chama uma [função com dois caminhos](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/usr/sbin/bluetoothd/bluetoothd_45.mm#L691-L764). Em um deles, o código [marca o identificador de conexão antes de entregar os dados](https://github.com/EthanArbuckle/iPhone18-3_26.1_23B85_Restore/blob/90aa0cfe59d9682b4265e1354c8b19ec3c7823ab/usr/sbin/bluetoothd/bluetoothd_34.mm#L2825-L2845). A operação é compatível com um uso específico dos bits PB do cabeçalho HCI ACL. O valor binário 11 nessa posição consta como anteriormente utilizado na [especificação HCI, seção 5.4.2](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/host-controller-interface/host-controller-interface-functional-specification.html). O outro caminho passa por um gerenciador interno de canais. O índice desse gerenciador não comprova um número de serviço L2CAP disponível ao Android.
3. O campo PB fica entre o sistema e o controlador. O LLID do [estudo anterior](Apple-MFi-e-pacotes.md) fica no pacote de rádio. Não há captura demonstrando como o controlador da Apple traduz um no outro ou qual caminho usa com o R312. Colocar esses bits no início do conteúdo de uma escrita GATT apenas altera o conteúdo.

## O que está disponível no Galaxy

A inspeção local encontrou sendBluetoothHciVendorSpecificCommand no framework e a verificação de BLUETOOTH_PRIVILEGED no serviço Bluetooth da Samsung. O [código do Android](https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/BluetoothAdapter.java#5967) classifica a função como API de sistema. A [permissão](https://developer.android.com/reference/android/Manifest.permission#BLUETOOTH_PRIVILEGED) é reservada. O gerenciador de pacotes do Galaxy confirmou que o Rexton App não a possui. Nenhum comando de fabricante foi enviado.

As capacidades informadas pelo fabricante não identificam MFi LEA. A máscara A2DP 31 indica offload de codecs de Bluetooth clássico. O intervalo 0 a 0 de eventos do fabricante sobre ACL refere-se somente a esse mecanismo de eventos, conforme a [documentação do Android](https://source.android.com/docs/core/connect/bluetooth/hci_requirements). Esses resultados não são uma prova de ausência de recursos internos. A revisão do campo WlsAudioTransmissionScheme do app encontrou opções Differential e Absolute nas cinco variantes vistas. Não há evidência de que isso habilite um transmissor de música.

A [Ceva, página 6](https://www.ceva-ip.com/wp-content/uploads/Ceva-eBook-Wireless-IoT-250930.pdf#page=6) lista Apple MFi LEA em uma solução de controlador com software Bluetooth. A publicação não demonstra o papel de transmissor para este par nem compatibilidade com o chip do telefone. Na pesquisa de código aberto, as referências WICED continuam sendo símbolos de funções.

**Critério para retomar o envio direto.** Demonstrar uma interface transmissora MFi LEA para o controlador deste Galaxy, ou comprovar que o segundo caminho do iOS usa um transporte público compatível com o Android e o R312. Uma referência de uma sessão real de áudio ajudaria a distinguir os caminhos. Alterar apenas o codec ou o volume não resolve essa dúvida. Não foram instalados aplicativos, alterados programas auditivos ou feitas compras.
