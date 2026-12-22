# Experiment index · Guia de reprodução

[Resumo em português](README.md) · [English report](ENGLISH.md) · [Results JSON](results.json)

## Offline checks

From the repository root, run `python -B -m unittest discover -s tests -v` with Python 3.10+. This checks fixtures, report consistency, links and generation of the silent test variant. No Android device, external packages or network required. These checks do not repeat the radio experiment.

A partir da raiz, o comando acima confere os resultados com dados sintéticos e verifica o código que gera o teste silencioso. Passar nos testes locais não prova transmissão.

## Device tests

**Windows only for the original device scripts.** Use a computer authorized by the phone owner. The scripts require a single online ADB target matching `model:SM_S948B`. They use `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`. Java probes additionally expect SDK platform 36, build tools 36.0.0 and a JDK 17 in `%USERPROFILE%\.gradle\jdks\eclipse_adoptium-17-amd64-windows.*\bin`. Review the paths first. An incompatible SDK, different locale, inaccessible shell API, missing sample or absent second aid can make a test inconclusive.

Os programas procuram o nome Bluetooth Rexton, alguns por igualdade e outros por prefixo. Eles não fazem o pareamento. Confirme que o par correto está conectado e que não há outro aparelho homônimo. Se a seleção for ambígua, não execute. O teste usa o contexto do shell Android, que tem permissões diferentes de um aplicativo comum.

Run only the checks you understand, one at a time. Start in `research`. These scripts inspect state, connect to GATT or read local system files. The Java launchers compile temporary DEX code and run it via ADB and app_process without installing an APK. The route tests allocate an AudioTrack and set its local volume to zero. They may start a muted track only if the destination checks allow it. They do not change fitting parameters. Never post raw shell output.

| Command or source | Purpose and recorded outcome |
| --- | --- |
| [python consultar.py](research/consultar.py) → [LerRexton.java](research/LerRexton.java) | Two device identities and firmware revisions, GATT discovery. [Diagnostic](research/Diagnostico.md) |
| [python verificar_controlador.py](research/verificar_controlador.py) | Parses the phone's Bluetooth controller report. Standard ISO capabilities present. [Capabilities](research/Bluetooth-do-Galaxy.md) |
| [python testar_ponte.py](research/testar_ponte.py) → [PonteRexton.java](research/PonteRexton.java) | Decodes a bundled Samsung ringtone locally. Four conversion checks passed. No matching media route. [Sample test](research/Teste-de-audio.md) |
| [python verificar_qualcomm.py](research/verificar_qualcomm.py) | Generates a temporary Java variant using silent buffers at three rates. [Rate sweep](research/Qualcomm-Ganges.md) |
| [python conferir_firmware.py](research/conferir_firmware.py) | Reads installed files into memory and checks version consistency. Success means identification only. [Firmware](research/Firmware-Ganges.md) |
| [python comparar_leas.py](research/comparar_leas.py) | Optional network-only source comparison, no phone. Fetches fixed revisions of public controller source code. [Packet analysis](research/Apple-MFi-e-pacotes.md) |

**Exit status for the two route scripts only** — 0 means the muted route was confirmed, 3 means no route was confirmed, 1 means the test failed. A confirmed route would still need separate evidence of audio delivery. If the original ringtone is missing, use the independent silent rate sweep. Never infer a negative result from an execution error.

**Códigos dos dois testes de rota** — 0 indica rota confirmada em silêncio, 3 indica rota não confirmada e 1 indica falha do teste. Se a amostra do sistema faltar, o ensaio com três taxas usa silêncio gerado em memória. Os demais scripts têm critérios próprios.

## Additional Java probes

These five sources are independent diagnostics. The original sessions used temporary launchers. [consultar.py](research/consultar.py) illustrates the compilation and execution pattern. Each class needs its own source filename, D8 class glob and app_process main class. Do not reuse the model-specific output assertions from consultar.py for other probes. Review the per-probe notes before adapting a launcher.

| Probe | Record |
| --- | --- |
| [LerBobina.java](research/LerBobina.java) | [Telecoil status and alternatives](research/Alternativas.md) |
| [LerOble.java](research/LerOble.java) | [OBLE controls and service inventory](research/OBLE.md) |
| [LerRadio.java](research/LerRadio.java) | [Control PHY and unknown characteristic](research/Radio-e-campo-6d5758a1.md) |
| [RecursosLe.java](research/RecursosLe.java) | [Only one connection had attributable remote feature data](research/Receptor-RFM002.md) |
| [CompararMfi.java](research/CompararMfi.java) | [MFi field comparison and iOS radio hypotheses](research/Radio-Apple-no-Galaxy.md) |

The [bridge assessment](research/Ponte-MFi.md) connects the results. All 12 original reports are in Portuguese. The structured export is a manual summary of one session, not a live device dump. The last read-only boot and mount checks are summarized in [English](ENGLISH.md) and in [Portuguese](NOTAS.md). No capture from an Apple device, physical transmitter test or custom firmware test took place.
