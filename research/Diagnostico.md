# Música do Galaxy S26 Ultra nos Rexton M-Core R312 40

22/12/2026 · Consulta local por ADB no Galaxy. A foto confirma a inscrição M-Core R312. Os dois aparelhos informaram a versão 40 por Bluetooth.

**O Galaxy controla os dois aparelhos, mas não tem uma saída de música compatível com eles na configuração verificada.** A [Apple lista o M-Core R312 como Made for iPhone](https://support.apple.com/pt-br/106341). A [Rexton distingue essa conexão da transmissão direta no Android](https://www.rexton.com/pt-br/support/compatibility/). A ficha do modelo e a consulta ao par apontam para a mesma limitação.

## O que funciona

A [ficha técnica do M-Core R312 40, página 2](https://www.biotone.fr/wp-content/uploads/sites/171/2022/03/Fiche-technique-M-CORE-R-312-40.pdf#page=2) inclui o Smart Mic entre os acessórios compatíveis. O [manual de acessórios da Rexton](https://hearing.rexton.com/hearing-solutions/accessories/) descreve a transmissão de música estéreo. O caminho documentado é **Galaxy → Bluetooth → Rexton Smart Mic → dois aparelhos**.

Antes de comprar, vale testar uma unidade emprestada com o par. Com o Smart Mic pareado aos aparelhos e ao Galaxy, escolher o acessório em Saída de mídia e iniciar uma música em volume baixo. Confirmar som nos dois lados, ausência de som no alto-falante e reconexão após pausar. Esse teste físico continua pendente.

Se houver um iPhone disponível e a música for do Spotify, dá para experimentar o [Spotify Connect](https://support.spotify.com/br-pt/article/spotify-connect/). Conectar os aparelhos ao iPhone, abrir a mesma conta nos dois celulares no mesmo Wi-Fi e selecionar o iPhone em Conectar dispositivo no Galaxy. O iPhone reproduz e o Galaxy controla. Isso não encaminha o som de outros aplicativos.

## Evidência local

| Consulta | Resultado |
| --- | --- |
| Galaxy SM-S948B | Android 17. ASHA central, LE Audio unicast e A2DP de origem habilitados |
| Ambos os Rexton | M-Core R312 40, firmware 7.50.94.0, hardware 1.0, software 6.5.0 |
| Rexton App | `com.connexx.rta` 2.8.11.16438, com permissões de busca e conexão Bluetooth concedidas |
| Perfil de mídia | O Android indicou `speaker(2)` para música. Nenhum Rexton apareceu como saída Bluetooth de mídia |
| Serviços Bluetooth de cada lado | 11 serviços. Ausentes ASHA (`FDF0`), controle de fluxo LE Audio (`184E`), capacidades de áudio (`1850`) e acesso auditivo (`1854`) |

Os identificadores seguem a [especificação ASHA do Android](https://source.android.com/docs/core/connect/bluetooth/asha) e a [lista do Bluetooth SIG](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html). A lista de serviços pode vir do cache do Android. A leitura dos campos de modelo e firmware foi feita diretamente em cada aparelho, duas vezes.

## Até onde o aplicativo ajuda

A inspeção parcial dos módulos instalados encontrou referências a `AshaService`, `HearingAidProfileService`, `PhoneClipMusicA2dp` e à seleção de fontes externas. Os registros de código indicam que o app consulta o perfil ASHA do Android. A presença desses nomes no app, que atende várias gerações, não comprova suporte no M-Core. Não encontrei conversor de música para MFi no trecho examinado.

O [Pico ASHA](https://shermp.github.io/Pico-ASHA/) recebe áudio USB e envia por ASHA. O [asha_pipewire_sink](https://github.com/thewierdnut/asha_pipewire_sink) faz transmissão ASHA no Linux. Ambos precisam que o aparelho auditivo receba ASHA. A pesquisa não encontrou implementação pública demonstrada de Android para MFi neste modelo, nem atualização pública que habilite ASHA nele. Uma atualização específica só pode ser confirmada pelo fabricante ou pela assistência.

Eu só partiria para um app próprio de transmissão direta com uma interface de áudio documentada para o M-Core ou uma demonstração funcional com o modelo. Reescrever os controles do Rexton App, por si só, não cria essa saída.

## Como conferir novamente

`consultar.py` compila `LerRexton.java` com o SDK e o JDK já presentes neste computador. A execução exige autorização para o celular em uso e um único SM-S948B online no ADB. O leitor usa o ambiente temporário do shell no Android 17, consulta apenas Rexton pareados e conectados e fecha a própria conexão. Depende de APIs internas de inicialização do Android e pode precisar de ajuste em outra versão. Não instala APK, não lê número de série, não altera a programação dos aparelhos e não reproduz áudio.
