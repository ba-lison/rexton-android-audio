# Teste de áudio no Galaxy com os dois Rexton

22/12/2026 · Galaxy S26 Ultra, Android 17. Par de Rexton M-Core R312 40 com firmware 7.50.94.0.

**Resultado observado: sem saída para os Rexton.** O protótipo conseguiu consultar o serviço MFi e preparar áudio estéreo no Galaxy. Nenhum áudio foi enviado aos aparelhos. O código não implementa o transporte MFi.

## O que foi executado

[O programa Java](PonteRexton.java) roda temporariamente no Galaxy. [O executor local](testar_ponte.py) compila o programa, chama o ADB e verifica o resultado. O computador só prepara e inicia o teste. Nenhum aplicativo foi instalado.

- O programa encontrou o par já conectado. Uma leitura da característica de estado `24e1dff3` no serviço MFi retornou um byte de cada lado. O valor foi descartado. O programa não escreve nas características Bluetooth.
- Cada lado informou 16 características no serviço MFi, 7 com escrita confirmada e nenhuma com escrita sem resposta. Esses números não identificam uma entrada para música. A [documentação comunitária de outros modelos](https://github.com/thewierdnut/asha_pipewire_sink/wiki/Signia-Styletto-7AX) identifica funções de controle nesse serviço. Enviar áudio para um campo desconhecido pode alterar a regulagem.
- O par não ofereceu o serviço ASHA nem o campo [LE_PSM_OUT](https://source.android.com/docs/core/connect/bluetooth/asha) que anuncia o canal de áudio ASHA. Também não ofereceu a combinação de serviços ASCS e PACS do LE Audio.
- O decodificador do Galaxy processou dois segundos de uma gravação de Bach incluída no sistema. O arquivo Vorbis continha dois canais de música e um de vibração. O programa separou os dois canais de música e conferiu que havia sinal em ambos. Os testes de mono, estéreo, remoção da vibração e detecção de quadro incompleto passaram.
- A faixa [AudioTrack](https://developer.android.com/reference/android/media/AudioTrack) aceitou 96.000 quadros PCM de 16 bits a 48 kHz, totalizando 384.000 bytes. O volume foi zerado só nessa faixa. A consulta de saídas encontrou zero destinos individuais Bluetooth de mídia. O destino padrão era o alto-falante. O programa encerrou antes de chamar a reprodução.

## Como interpretar o teste

O executor requer o Galaxy autorizado no ADB, os dois Rexton pareados e conectados e o arquivo de áudio de sistema indicado no código. Usa o JDK 17 e o SDK Android locais. A inicialização depende de APIs internas e do shell desta versão do Android. O agente pode repetir a medição com `python -B testar_ponte.py` no diretório do projeto.

| Código | Significado |
| --- | --- |
| 0 | Rota do Android para o par confirmada com volume zero. Ainda seria preciso verificar a audição nos dois lados. |
| 3 | A conversão passou, mas não houve rota confirmada. Resultado desta medição, com a mensagem `SEM_SAIDA_REXTON`. |
| 1 | Teste incompleto ou falha de execução. |

A preferência por um dispositivo de áudio [não garante que o Android o usará](https://developer.android.com/reference/android/media/AudioRouting). Se uma saída compatível aparecer, o teste também confere a rota efetiva e o avanço da reprodução em silêncio. Esse trecho ainda não pôde ser testado no par.

## O que falta para transmitir diretamente

A conversão feita foi de Vorbis para PCM. Para transformar PCM em áudio aceito pelos Rexton, falta identificar a negociação do formato e o transporte de áudio compatíveis com o firmware e acessíveis no Galaxy. A [patente US9712266B2, figuras 6 a 9](https://patents.google.com/patent/US9712266B2/en) descreve como uma implementação pode separar a negociação do áudio no rádio. Ela não especifica o que este modelo implementa. A API de [canal L2CAP do Android](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#createL2capChannel(int)) requer um identificador de canal fornecido pelo receptor. Não se pode deduzir esse identificador a partir do UUID MFi.

A próxima prova útil seria identificar uma interface de transmissão implementada nas duas pontas com formato e temporização verificáveis. A ausência de rota pelo Android não prova que qualquer implementação de rádio seja impossível. [Investigação anterior](Ponte-MFi.md).
