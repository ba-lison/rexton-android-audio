# Música do Galaxy nos Rexton sem acessórios

22/12/2026 · Galaxy S26 Ultra SM-S948B, Android 17 · Rexton M-Core R312 40, firmware 7.50.94.0.

O objetivo é ouvir música nos dois aparelhos sem depender de outro equipamento. A primeira meta é receber uma amostra de áudio do Galaxy nos Rexton. Depois será preciso encaminhar o áudio dos aplicativos de música. O protótipo atual faz um teste silencioso com uma amostra do sistema.

## Resultado do teste

- O [verificador do controlador](verificar_controlador.py) leu os dados fornecidos pelo Android. O controlador identificado como Qualcomm (código 29) informou HCI e LMP 6.0, suporte ao papel central em transmissões isócronas conectadas e pacotes ISO de 200 bytes. Indicou suporte aos comandos padrão de configurar CIG, criar CIS e estabelecer e remover o caminho ISO. O teste apenas leu os recursos declarados. As referências são as tabelas do Bluetooth SIG sobre [recursos do rádio](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/low-energy-controller/link-layer-specification.html) e [comandos do controlador](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/host-controller-interface/host-controller-interface-functional-specification.html).
- No [teste da ponte](testar_ponte.py), os dois lados responderam a uma leitura MFi. Depois da conexão, nenhum ofereceu o serviço ASHA, seu campo LE_PSM_OUT ou a dupla ASCS e PACS do LE Audio padrão. O teste passou nas quatro verificações de conversão e preparou dois segundos de áudio estéreo. Resultado 3, zero saídas Bluetooth de mídia, sem reprodução.
- O prefixo `LEAS-` visto nos registros vem dos métodos `bluetoothDump` e `logWithBluetoothDump` da classe `com.android.bluetooth.le_audio.LeAudioService`, conferidos no Bluetooth.apk instalado. Esse prefixo não comprova que o Galaxy implemente o transporte da Apple.

## O que o teste permite concluir

O [desenho descrito pela Apple](https://patents.google.com/patent/US9712266B2/en) separa a negociação do formato, chamada LEAP, do transporte de áudio, chamado LEAS, ligado diretamente à camada de enlace do rádio. É uma referência de implementação. Não foi possível confirmar o protocolo exato desse firmware Rexton ou identificar uma interface para enviar áudio dessa maneira no Galaxy.

O suporte ao LE Audio padrão não demonstra suporte às extensões proprietárias. A tabela de recursos padronizados não responde se o silício poderia implementá-las com outro firmware. Duas bibliotecas de áudio do fornecedor recusaram leitura pelo ADB. O teste respeitou essa restrição. Não houve alteração no firmware, no pareamento ou nos ajustes auditivos.

## Código público que mais se aproximou

- [WICED Smart, lista de símbolos do BCM20737](https://github.com/j123m456/WICED-Smart-SDK/blob/79d9f0fcdbea76140cb8f69e25067bd09ddf0e40/Wiced-Smart/tier2/brcm/mandatory/bld/20737/patch.symdefs#L1073). Contém nomes de funções LEAP de seleção de codec e início de transmissão. O arquivo não contém os corpos das funções nem demonstra que o chip possa atuar como transmissor para estes aparelhos.
- [asha-mac, medições com os aparelhos conectados](https://github.com/tvqt/asha-mac/blob/main/docs/FINDINGS.md). Mostra por que é preciso procurar o serviço ASHA depois de conectar. Isso foi feito nos dois Rexton. O serviço continuou ausente.
- [Pico-ASHA](https://github.com/shermp/Pico-ASHA/blob/main/src/asha_uuid.hpp) reconhece o identificador MFi durante a descoberta e usa ASHA para transmitir. [hearing_aid_control](https://github.com/sk408/hearing_aid_control) mapeia controles do Rexton.

Na pesquisa por identificadores Bluetooth, nomes das funções LEAP e projetos de áudio MFi, não apareceu uma implementação pública demonstrada que transmita música do Galaxy para este modelo. O passo que falta é um transporte de áudio compatível com os dois lados. A conversão para PCM, sozinha, não resolve esse trecho.
