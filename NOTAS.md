# Notas finais da investigação · 22/12/2026

## O que a consulta adicional mostrou

No Galaxy testado, as propriedades de inicialização indicaram `ro.boot.flash.locked=1`, `ro.boot.vbmeta.device_state=locked`, `ro.boot.verifiedbootstate=green`, `ro.boot.veritymode=enforcing` e `ro.debuggable=0`. A propriedade `ro.oem_unlock_supported` voltou vazia, resultado inconclusivo. O sistema montou `/vendor` em EROFS, somente leitura. O arquivo `gngbtfw20.mbn` tinha cabeçalho ELF e referências à assinatura de imagens MBNv7 da Qualcomm.

A [documentação do Android](https://source.android.com/docs/security/features/verifiedboot/device-state) explica o estado bloqueado. A [API de comandos do fornecedor](https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/BluetoothAdapter.java#5967) exige permissão privilegiada. Não identificamos uma interface acessível ao aplicativo que implemente o envio de áudio MFi. A leitura de metadados não verifica a assinatura nem revela quais modos o chip poderia oferecer com outro firmware. Nenhum firmware foi alterado.

## O que precisaria mudar para retomar

- **Android direto.** Uma implementação pública que transmita áudio para essa geração, ou uma nova descoberta de serviço e de rota após atualização. Uma resposta de controle, isoladamente, não basta.
- **Rádio externo.** Uma demonstração de transmissão a partir de um rádio programável. A [recepção A2DP pelo ESP32](https://docs.espressif.com/projects/esp-idf/en/stable/esp32/api-reference/bluetooth/esp_a2dp.html) resolve a entrada. Faltam a especificação e a prova do enlace até os aparelhos. A taxa de dados anunciada pelo [nRF52840](https://www.nordicsemi.com/Products/nRF52840) por si só não demonstra compatibilidade. Nenhuma placa foi validada.
- **Comparação.** Um teste autorizado com o mesmo modelo recebendo música por um transmissor compatível pode separar os estados de controle e de streaming. Registrar apenas modelo, versões, fonte, rota e resultado nos dois lados. Manter os dados pessoais e as capturas brutas fora do repositório.

O objetivo final é ouvir música estéreo de aplicativos do Android nos dois aparelhos. Mesmo uma futura prova com uma amostra curta ainda deixaria em aberto a integração com o áudio dos demais aplicativos.
