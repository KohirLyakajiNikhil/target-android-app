# Competitor research and product decisions

Reviewed on 10 December 2026 using public Google Play listings and Android audio documentation. This is a feature comparison, not a claim that every listed capability is unique to Pooja Mic.

## Applications reviewed

- [Microphone — Wonder Grace](https://play.google.com/store/apps/details?id=com.grace.microphone): amplification, stereo balance, equalizer, line selection, sampling-rate controls, and widgets.
- [Live Mic Karaoke No Lag Ampify](https://play.google.com/store/apps/details?id=com.zerowing.LiveMic): native audio, effects, gain, background operation, and wired-output recommendation. Its public reviews also illustrate that Bluetooth delay remains visible despite “no lag” marketing.
- [Megaphone: Live Mic to Speaker](https://play.google.com/store/apps/details?id=com.tuhin.megaphone): input/output support, voice effects, a general soundboard, recording, widgets, and disconnect alerts.
- [Mic to BT Speaker — PAYTANG](https://play.google.com/store/apps/details?id=com.naxtech.mictobt): gain, noise suppression, echo cancellation, backing audio, output selection, and offline processing.
- [Mic To Bluetooth Speaker — HyroNova](https://play.google.com/store/apps/details?id=com.droidnova.livelisten): input/output selection and local processing. Public reviews specifically request reliable role restoration after reconnect and mention objectionable echo/delay.
- [Bluetooth Loudspeaker Pro](https://play.google.com/store/apps/details?id=com.wimlog.bluetoothloudspeakerpro): Bluetooth/AUX/USB output, simultaneous music, and recording. Its listing recommends external output and documents feedback concerns.

## What Pooja Mic adds or emphasizes

| User need found in research | Pooja Mic response |
| --- | --- |
| Home pooja is not the same as a generic megaphone | Pravachan, Aarti, Bhajan, and Mantra presets with a devotional interface |
| Generic soundboards lack ritual instruments | Six bundled temple bell, shankh, manjira, aarti bell, Om drone, and tanpura sounds |
| Voice and ambience are needed together | Independent sound volume and simultaneous mic/sound playback to the same selected output |
| Bluetooth delay claims are often misleading | Honest latency guidance plus distinct A2DP quality and HFP/SCO lower-delay routes |
| Disconnects can unexpectedly activate the phone speaker | External-output disconnect detection, safe pause, and optional same-device auto-resume |
| Echo is a common review complaint | Hardware echo cancellation when available, soft peak limiting, placement guidance, and phone-speaker confirmation |
| Users want hands-free ritual participation | Toggle or push-to-talk operation, foreground controls, auto-stop timer, and optional screen stay-awake |
| Privacy matters during prayer | No internet permission, account, ads, analytics, storage permission, or audio recording |

Other apps already provide some individual features above. The differentiated package is the pooja-first workflow, original devotional loops, explicit routing choices, and disconnect/feedback safeguards.

## Intentionally not included in version 1

- Recording/library management, because the first version promises not to retain voice data.
- Bluetooth pairing or scanning inside the app. Android’s trusted pairing UI avoids location/scan permissions.
- Claims of zero Bluetooth latency or guaranteed echo elimination. Both depend on the phone, speaker, codec, room, and Android audio implementation.
- A large EQ/effects rack. Extra buffering and effects would work against the primary low-delay goal.

## Platform references

- [Android self-managed Bluetooth audio guide](https://developer.android.com/develop/connectivity/bluetooth/ble-audio/audio-manager): `setCommunicationDevice` replaces legacy SCO routing from Android 13.
- [Oboe Bluetooth audio note](https://github.com/google/oboe/wiki/TechNote_BluetoothAudio): A2DP provides higher-quality media audio; SCO provides lower-quality, lower-delay voice audio.
- [Android VoIP routing updates](https://developer.android.com/develop/connectivity/telecom/voip-app/api-updates): current communication-device APIs and deprecated SCO APIs.
