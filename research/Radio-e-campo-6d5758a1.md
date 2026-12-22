# O que o Galaxy consegue reproduzir do rádio dos transmissores

22/12/2026 · Galaxy SM-S948B, Android 17 · dois Rexton M-Core R312 40, firmware 7.50.94.0 · Rexton App 2.8.11.16438

**Resultado.** O Galaxy suporta Bluetooth LE 2M. As frequências usadas nos ensaios dos transmissores também existem no rádio BLE. Ainda falta identificar uma interface de áudio nos Rexton que o Galaxy consiga usar. A medição do enlace de controle não mostra o que um transmissor externo enviaria.

## Campo investigado nos dois lados

O [diagnóstico executado no telefone](LerRadio.java) usa descoberta de serviços e [readPhy](https://developer.android.com/reference/android/bluetooth/BluetoothGatt#readPhy()). A classe foi compilada com JDK 17 e D8 e executada temporariamente por ADB. Para repetir, usar a etapa de compilação e app_process de [consultar.py](consultar.py) com a classe LerRadio. O código 0 indica duas consultas completas, 2 indica falta de dados. Duas execuções completas produziram o mesmo resultado.

| Medição | Rexton 1 | Rexton 2 |
| --- | --- | --- |
| Campo 6d5758a1-d4af-4b32-b95e-1e6992454f4f | Presente | Presente |
| Serviço 56772eaf-2153-4f74-acf3-4368d99fbf5a | Mesmo serviço | Mesmo serviço |
| Propriedades do campo | 0x0C | 0x0C |
| Descritores | 0 | 0 |
| Galaxy → aparelho, conexão de controle | LE 1M | LE 1M |
| Aparelho → Galaxy, conexão de controle | LE 1M | LE 1M |

0x0C indica escrita com ou sem confirmação. A característica não oferece leitura, notificação ou indicação. A descoberta de serviços pode usar o cache do Android. O controlador respondeu às consultas de PHY. Não alterei a preferência de rádio, o volume ou o pareamento.

O mesmo serviço contém controles e dados de identificação. O campo 786ff607 também possui propriedades 0x0C. A permissão de escrita, por si só, não distingue uma entrada de áudio de um comando de configuração. Um [inventário público de outro aparelho](https://stackoverflow.com/questions/65854681/why-its-so-hard-to-get-gatt-specifications-for-hearing-devices) mostra 6d5758a1 com o mesmo conjunto de propriedades. O [mapa público do serviço](https://github.com/sk408/hearing_aid_control/blob/main/docs/ble_reference.md) não atribui uma função confirmada a esse campo.

### Conferência do aplicativo

A busca local em memória abrangeu 422 módulos .NET, 3 arquivos DEX e 372 bibliotecas .so, incluindo compilações nativas dos módulos. Procurei o UUID em texto com e sem hífens, UTF-16LE, bytes em ordem direta, ordem de GUID do .NET e variantes invertidas. A busca de controle encontrou o UUID do serviço e o de ObleVolume em WSA.Foundation.Bluetooth.dll. Não houve correspondência para o campo desconhecido. A busca pública pelo UUID no GitHub também não forneceu implementação. A identificação pode ser dinâmica ou estar em outro software.

**Decisão.** Mantive o campo sem escrita. Um pacote arbitrário poderia mudar uma configuração. Mesmo uma resposta de sucesso do GATT demonstraria apenas que a escrita foi aceita. O teste que resolveria a dúvida seria obter a definição do campo ou observar o uso legítimo desse UUID em uma sessão conhecida, com a função identificada.

## O que os ensaios de rádio demonstram

Os registros [SGI-TV03](https://fccid.io/SGI-TV03) e [SGI-AC04](https://fccid.io/SGIAC04) remetem às certificações originais 2ACAHTVA3 e 2ACAHAC01. As linhas a seguir são dos equipamentos originais e revisões indicadas. Não há confirmação de que cada modo esteja habilitado em todas as variantes comerciais ou seja usado para áudio OBLE com este par.

| Equipamento e fonte | Modo ensaiado | Taxa bruta | Canais |
| --- | --- | --- | --- |
| [TVA3, relatório de 2016](https://device.report/m/fc17b398412d48373748d74779bb284b154134e94a3f76b2df55e5729a9bf895) | BLE GFSK e, separadamente, FHSS 2GFSK | 1 e 2 Mb/s | 40 e 36 |
| [TVA3.1, ensaio FR642701](https://device.report/m/05974410ef594f5ea4ca1b2e99150881537f87d1e386b209bf630f7d973f1699) | FHSS 2GFSK | 2 Mb/s | 36 |
| [AudioClip AC01, ensaio BLE](https://device.report/m/91545e7b474d388a6a499ffa6d5793c6bd291b8967282eb7ed7c5e4453145fcc) | BLE GFSK | 1 Mb/s | 40 |
| [AudioClip AC01, ensaio FHSS](https://device.report/m/49f31212aa090301bd1227027abab76d688baf6ff8147f99efcf917b46896667) | FHSS 2FSK | 2 Mb/s | 36 |
| [AudioClip AC01, ensaio DSSS](https://device.report/m/34fb1a71d586f49a89d951561d78c52ca8890429d3ef6c0295b2d69eac45c359) | DSSS 4FSK, conforme classificação do laboratório | 4 Mb/s | 36 |

Os três quadros de 36 canais conferidos têm frequências centrais de 2404 a 2424 MHz e de 2428 a 2476 MHz, em passos de 2 MHz. Correspondem aos índices 0 a 35 da [tabela 1.3 do Bluetooth SIG](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/low-energy-controller/link-layer-specification.html). O canal BLE 36, em 2478 MHz, fica de fora. A lista de frequências não fornece a ordem dos saltos. A seção 3.8.4 do ensaio FHSS do AC01 mede pulsos de 0,48696 ms em 2440 MHz na condição de laboratório. Usar esse intervalo como duração do quadro de música seria uma suposição.

## Limite do software e teste decisivo

O Galaxy declarou suporte a [LE 2M](https://developer.android.com/reference/android/bluetooth/BluetoothAdapter#isLe2MPhySupported()). O Android oferece [setPreferredPhy](https://developer.android.com/reference/android/bluetooth/BluetoothGatt#setPreferredPhy(int,int,int)) para sugerir um modo BLE ao controlador. O controlador decide se aplica a preferência. O [rádio BLE padrão](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-60/out/en/low-energy-controller/physical-layer-specification.html) usa GFSK. Essa API não permite programar quadros arbitrários, a sequência proprietária de saltos ou o modo 4FSK de 4 Mb/s.

Se o áudio usar GATT ou L2CAP convencional, precisamos da identificação do canal, negociação, codec e formato dos quadros. Se usar um enlace próprio, será preciso demonstrar que o controlador do Galaxy oferece esse modo a um aplicativo. A taxa nominal de 2 Mb/s não responde a nenhuma dessas questões.

A próxima prova útil seria uma especificação do transmissor ou uma sessão de referência com um transmissor compatível emprestado, comparando repouso e música. O Galaxy pode observar o estado dos Rexton nessa experiência. Para identificar o modo de rádio entre o transmissor e os aparelhos seria necessário um registro do próprio transmissor ou uma medição de rádio independente. Só o registro Bluetooth do Galaxy não contém esse tráfego.

Não houve transmissão de música, gravação nos aparelhos, instalação de APK ou aquisição de componentes. O restante das medições está em [OBLE.md](OBLE.md).
