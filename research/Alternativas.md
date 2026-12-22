# Música do Galaxy nos dois M-Core R312 40

22/12/2026 · Galaxy SM-S948B · Rexton App 2.8.11.16438 · firmware dos aparelhos 7.50.94.0

**Situação.** Os dois responderam no mesmo teste. O Galaxy conseguiu preparar música estéreo. Nenhum dos dois apareceu como saída de mídia. A dúvida técnica é como transmitir os quadros de áudio pelo rádio até os aparelhos. Ainda não há motivo para comprar peças.

## O que foi verificado no par

| Leitura em cada aparelho | Aparelho 1 | Aparelho 2 |
| --- | --- | --- |
| Serviço MFi e leitura de estado | OK | OK |
| ASHA e LE_PSM_OUT | Ausentes | Ausentes |
| Conjunto ASCS e PACS para LE Audio | Ausente | Ausente |
| Detecção de bobina T | Não detectada | Não detectada |
| Campos de controle ObleVolume A e B | Ambos presentes | Ambos presentes |

Os números indicam a ordem de consulta. Nenhum endereço Bluetooth foi salvo. A descoberta de serviços pode refletir o cache do Android. As leituras de estado receberam resposta dos dois aparelhos.

- [Teste de áudio](testar_ponte.py). Quatro testes de conversão passaram. Foram preparados 96.000 quadros estéreo a 48 kHz, 384.000 bytes. A rota continuou no alto-falante do Galaxy. O teste encerrou com código 3 antes de tocar qualquer som. O Android não listou nenhuma saída Bluetooth de mídia.
- [Consulta de bobina e controles](LerBobina.java). A classe foi compilada com JDK 17 e D8 e executada temporariamente via ADB no Galaxy, sem instalar APK. Para repetir, usar o procedimento de compilação e execução de [consultar.py](consultar.py) com a classe LerBobina em todas as etapas. O critério próprio desta consulta é obter duas respostas determinadas, uma por aparelho. O verificador de modelo de consultar.py só se aplica ao diagnóstico original.
- O código lê apenas ActiveProgramInfo v2 do serviço c8f777d0-21b2-45b8-87f8-bd49a13eff49. A interpretação segue o método ToTeleCoilState encontrado no aplicativo para o campo c8f7fac0-21b2-45b8-87f8-bd49a13eff49. Exige 20 bytes e consulta a máscara 0x20 do segundo byte. Comprimento inesperado ou erro de leitura deixam o resultado indeterminado. Os três casos de teste locais passaram.
- A Rexton descreve a bobina como [opcional na versão R312T, página 11](https://hearing.rexton.com/wp-content/uploads/2022/09/210518RXCostcoProductPortfolioCatalogue85x11in7715low.pdf#page=11). O estado lido não garante ausência física. Só vale retomar a indução se houver evidência de bobina e um modo T funcional. Um colar de indução depende dos dois.

## Pista de software que merece investigação

O aplicativo usa a presença de ObleVolume em SupportsObleProtocol. A consulta conferiu os identificadores 50632720-4c0f-4bc4-960a-2404bdfdfbca e 8b820c6d-0f0c-40bb-b422-3770fa72a864 nos respectivos serviços. Não leu o volume nem escreveu nos aparelhos. O projeto aberto [hearing_aid_control](https://github.com/sk408/hearing_aid_control/blob/main/docs/ble_reference.md) também identifica o primeiro como controle de streaming.

A [ficha técnica do TV Sound, página 2](https://cdn.signia-pro.com/-/media/signia/us/files/government-services/resources/fall-2025-b2b/tv-sound-en-d00335442_d00335442_v1_ia_07_10__data-sheet-connexx.pdf?rev=94c0f8365b804f008f01df63bc07817d%2F#page=2) documenta estéreo em OBLE e em LE Audio. Os 10 kHz indicados para OBLE são largura de banda de áudio. Esse dado não identifica o codec, a taxa de amostragem ou a sequência de pacotes. A ficha trata de outro acessório. Falta provar qual variante o Smart Mic ou o Smart Transmitter 2.4 usa com este par.

O app diferencia música pelo acessório, MFi, Android e outras fontes. Ele atende várias gerações. Selecionar uma fonte ou ajustar seu volume pressupõe que exista um transmissor. Não encontrei código público que envie a música a esses Rexton por OBLE nem uma atualização documentada que habilite ASHA neste modelo. Os testes anteriores de MFi, WICED, ASHA e do controlador estão em [Bluetooth do Galaxy](Bluetooth-do-Galaxy.md) e [Ponte MFi](Ponte-MFi.md).

**Próximo avanço por software.** Procurar uma implementação transmissora ou documentação que especifique formato do áudio, início da sessão, canal e temporização dos pacotes. Com isso, verificar se o Android consegue agendar essa transmissão pelas interfaces disponíveis. Se aparecer uma unidade emprestada compatível, comparar os estados em repouso e com música nos dois lados. O registro Bluetooth do Galaxy sozinho não mostra o tráfego de rádio entre dois outros dispositivos. Não usar os campos de volume como se fossem entrada PCM.

## Último recurso — protótipo de mesa

A [ficha do R312 40, página 2](https://www.biotone.fr/wp-content/uploads/sites/171/2022/03/Fiche-technique-M-CORE-R-312-40.pdf#page=2) lista o **Smart Transmitter 2.4**. A [Rexton descreve as entradas RCA e óptica](https://www.rexton.com/en-us/local/en-us/user-guides/-/media/97f267b4a3284bc88d4fbfcdebea017d.ashx#page=14). O [manual do transmissor, páginas 18–22 e 51](https://japebo.co.uk/wp-content/uploads/2023/05/RX18323-Smart-Transmitter-2_4-EN-ES-v4.pdf#page=18) aceita saída de fone e orienta manter o transmissor e a antena a pelo menos 20 cm do corpo. Preservar a unidade intacta e a fonte original. Descartada a ideia de usar essa unidade presa à roupa.

**Ensaio com material emprestado ou reaproveitado.** O objetivo é confirmar primeiro o trecho de rádio. Uma fonte de som com saída P2 já disponível serve para essa verificação.

1. Ligar a saída estéreo P2 a duas entradas RCA de áudio do transmissor, branco para esquerda e vermelho para direita. Para sair do Galaxy por cabo, usar um adaptador USB-C com conversor de áudio ativo compatível, caso disponível.
2. Com autorização para o pareamento do acessório, seguir o manual da unidade. Ao religar os dois Rexton, colocá-los próximos ao transmissor. Dois indicadores azuis por cerca de 30 segundos confirmam o pareamento. Não redefinir o transmissor emprestado. Ele pode guardar vínculos de outros usuários.
3. Selecionar a fonte TV no app se disponível. Começar com volume baixo. Dois indicadores verdes confirmam sinal RCA. Confirmar separadamente o som nos aparelhos. Testar esquerda, direita, pausa e retomada, reconexão e silêncio do alto-falante do celular. Este ensaio físico está pendente.
4. Só após esse teste, substituir o cabo do Galaxy por um receptor Bluetooth A2DP estéreo com saída de linha. O percurso fica **Galaxy → A2DP → receptor → RCA → Smart Transmitter 2.4 → dois Rexton**. Para construir a parte receptora, o [exemplo da Espressif para ESP32 com Bluetooth clássico](https://docs.espressif.com/projects/esp-idf/en/stable/esp32/api-reference/bluetooth/esp_a2dp.html) recebe A2DP e fornece áudio digital I²S para um DAC estéreo de linha. A ligação RCA usa a saída analógica do DAC. O transmissor continua responsável pelo trecho final. Essa montagem cobre música. Chamadas e microfone ficam fora do ensaio.

**Construção integral.** Sem unidade reaproveitada, falta demonstrar um transmissor compatível. Antes de escolher um rádio programável, é preciso conhecer modulação, canais, tempos, formato do fluxo e sincronismo. Validar o envio de um canal em bancada e depois o estéreo. Só faz sentido dimensionar alimentação e caixa depois dessa prova. Nenhuma peça genérica de 2,4 GHz foi validada para esse trecho. O custo da montagem completa segue desconhecido.

Nenhuma compra, alteração de pareamento, programação clínica, instalação de aplicativo ou mudança de firmware foi feita nesta rodada.
