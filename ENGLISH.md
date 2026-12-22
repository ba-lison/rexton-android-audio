# Rexton M-Core R312 40 connects to Android but won't stream music

[Português](README.md) · [Reproduction and source index](EXPERIMENTS.md) · [Machine-readable results](results.json) · [Report a finding](CONTRIBUTING.md)

I wanted to give my wife a Christmas present. She could listen to music through her hearing aids with an iPhone. I wanted her to be able to do the same with a Galaxy. I could read the state of both aids, but I never got music to either one. If you're working on this too, I hope the measurements save you some time.

**Open question.** Has anyone demonstrated an Android or programmable external transmitter that streams audio to a Rexton M-Core R312 40 without a Smart Mic or Apple device? If you have a lead, please tell me which part I can help test. Reports that contradict these findings are especially useful.

## What we measured on 22 December 2026

One Galaxy S26 Ultra (SM-S948B, Android 17, S948BXXS6BZK1), two M-Core R312 40 aids (hardware 1.0, firmware 7.50.94.0), Rexton App 2.8.11.16438. These results apply to this configuration. The iPhone behavior was reported by the owner. We had no Apple device for a side-by-side trace.

| Question | Observation | Limit |
| --- | --- | --- |
| Is Bluetooth working? | Both bonded aids responded to MFi status reads. We found 67 GATT characteristics per aid, including 16 in the Made for iPhone service. | A successful control read does not establish an audio stream. |
| Can Android use ASHA? | ASHA enabled on the phone. No FDF0 service or LE_PSM_OUT characteristic observed on either aid after connection. | No advertised Android Audio Streaming for Hearing Aids channel here. A cached UUID list alone would have missed most services. |
| Can LE Audio handle it? | Neither aid exposed the observed combination of Audio Stream Control Service (ASCS) and Published Audio Capabilities Service (PACS). No BASS or HAS observed. | Controller support for CIS central and ISO on the phone alone cannot establish a stream. |
| Does OBLE volume control carry audio? | Two fields associated with ObleVolume each returned two bytes. No active stream was reported. | We have no evidence that writing audio into a control field works. No such writes were attempted. |
| Could we use a neckloop? | Telecoil detection was negative on both aids. | This is a detection result. Physical absence was not verified. |
| What happened to the music? | Four PCM conversion checks passed. Android accepted two seconds of stereo PCM16. The selected music route was the internal speaker. | Zero individual Bluetooth media outputs. Playback stopped before any sound was emitted. |

The separate silent rate sweep accepted 128,000 bytes at 16 kHz, 192,000 at 24 kHz and 384,000 at 48 kHz. The route check returned **3**. These are local input rates and byte counts. They say nothing about a negotiated over-the-air codec.

## Where the investigation stopped

**Apple MFi hearing aids.** We mapped the seven writable MFi fields to control functions using public references. A published [Apple patent, figures 6–10](https://patents.google.com/patent/US9712266B2/en) describes one possible LEAP/LEAS design. In that example LLID 00 is a link-layer marker. Adding a zero byte to a GATT payload cannot select that marker. Our static comparison of two open controllers found LLID 10 and 01 on the ordinary ACL paths examined. A host-side HCI ACL packet boundary flag and an over-the-air LLID are different fields. No capture established which path Apple actually uses with these aids. [Analysis and sources](research/Radio-Apple-no-Galaxy.md).

**Rexton accessories and OBLE.** The control links used LE 1M in both directions. We could associate remote feature data with only one of the two active connections. The [RFM002 research notes](research/Receptor-RFM002.md) discuss proprietary receiver modes. The matching frequencies do not identify the accessory's transport. The unknown characteristic `6d5758a1-d4af-4b32-b95e-1e6992454f4f` in service `56772eaf-2153-4f74-acf3-4368d99fbf5a` has properties 0x0C and no descriptors. Its purpose remains unresolved. MFi and OBLE are separate hypotheses.

**Qualcomm Ganges / FastConnect 7900.** HCI 6.0, product 30, ROM 0x0200, LMP subversion 0x919A. We identified the installed firmware and found no documented MFi source interface accessible to an ordinary app. The vendor command API requires a privileged permission. A final read-only check showed a locked bootloader, green verified boot, enforcing verity and a read-only EROFS vendor mount. The MBN file contained Qualcomm image-signing metadata. These observations neither demonstrate the controller's independent verification policy nor settle what the silicon could do with another implementation. We did not flash anything.

## What would help

1. A reproducible demonstration with this **M-Core** model, its firmware, the source device, route and any accessory identified. A BiCore result is a useful control, but the generation matters.
2. Public documentation or code demonstrating a **source** for MFi hearing-aid audio, or a compatible OBLE transmitter. A receiver, volume remote or ASHA-only transmitter solves a different part.
3. A consented comparison of idle and streaming states on a compatible setup. Please share only a redacted summary. State whether music reached both ears and whether the phone speaker was silent.
4. A correction to a measurement or interpretation, even if you do not have a complete solution. Include the test you would like me to try.

The [model sheet](https://www.biotone.fr/wp-content/uploads/sites/171/2022/03/Fiche-technique-M-CORE-R-312-40.pdf#page=2) lists Smart Mic and Smart Transmitter 2.4. We did not test either. A Bluetooth A2DP sink such as an ESP32 could receive music from the phone. The remaining challenge is the transmitter-to-aids link, including framing, timing, codec and synchronization. No DIY board or bill of materials has been validated.

## Related public work

- [Pico-ASHA](https://github.com/shermp/Pico-ASHA) and [asha_pipewire_sink](https://github.com/thewierdnut/asha_pipewire_sink) cover ASHA streaming. [Android's ASHA specification](https://source.android.com/docs/core/connect/bluetooth/asha) explains why the missing service matters.
- [hearing_aid_control](https://github.com/sk408/hearing_aid_control) documents BLE controls. [WICED references](research/Bluetooth-do-Galaxy.md) identify symbols without a demonstrated Galaxy transmitter.
- [Rexton compatibility](https://www.rexton.com/pt-br/support/compatibility/) and [Apple's MFi list](https://support.apple.com/pt-br/106341) distinguish device generations and streaming ecosystems.

Independent compatibility research by Alison Cruz. Original work under the [MIT License](LICENSE). No affiliation with the device makers is implied.
