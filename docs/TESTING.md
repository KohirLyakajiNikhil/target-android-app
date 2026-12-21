# Pooja Mic verification guide

## Automated checks

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The unit tests cover PCM gain/limiting, silence, the clarity high-pass filter, and PCM WAV parsing. Android lint checks API, permission, resource, and lifecycle issues.

## Physical-device checklist

Bluetooth routing and latency are hardware-dependent and cannot be certified from an emulator or a desktop build. Test at least one A2DP-only speaker, one hands-free headset/speaker, and wired output if available.

### First run and permissions

- [ ] Install on Android 8, 12, and 14 or newer where available.
- [ ] Deny microphone permission: the app explains why it is needed and does not start audio.
- [ ] Allow microphone permission: the selected output starts and the level meter responds to speech.
- [ ] Deny notification permission: microphone operation still works; Android may hide the notification from the drawer.
- [ ] Lower-delay mode without nearby-device permission shows an actionable error rather than crashing.

### A2DP / Clear quality

- [ ] Pair an A2DP speaker in Android settings and select it under Output Speaker.
- [ ] Confirm the phone's built-in mic, not the speaker's mic, is used.
- [ ] Speak at different gain levels; check clarity, limiting, and the live meter.
- [ ] Play each one-shot and loop; confirm audio comes from the same speaker and mixes with voice.
- [ ] Change mic/sound volumes while live; the stream should not restart.

### Lower delay / communication route

- [ ] Select a hands-free-capable device and Lower delay mode.
- [ ] Confirm the route opens without selecting the hands-free microphone instead of the phone mic.
- [ ] Compare speech delay with Clear quality; do not assume a fixed millisecond value.
- [ ] On an A2DP-only speaker, confirm the compatibility explanation appears and Clear quality still works.
- [ ] Repeat with wired/USB output for the lowest-delay configuration.

### Feedback and disconnect safety

- [ ] With the phone speaker selected, starting requires the feedback warning confirmation.
- [ ] Disconnect the selected external speaker while live. Audio must not jump to the phone speaker.
- [ ] With auto-resume off, the microphone remains stopped after reconnect.
- [ ] With auto-resume on, the same external speaker resumes; a different speaker does not unexpectedly activate it.
- [ ] Rotate the phone, open another app, and lock the screen. The foreground stream and notification stop action remain functional.

### Controls and sounds

- [ ] Verify all four presets update the intended gain/processing settings.
- [ ] In push-to-talk mode, audio starts on press and stops on release/cancel.
- [ ] Auto-stop ends the session at the selected duration.
- [ ] Aarti Bells, Om Drone, and Tanpura loop without an obvious boundary click or gap.
- [ ] Stop All ends every sound without stopping an unrelated media app.
- [ ] Force-stop the app: microphone and all sound playback stop.

## Measuring real latency

Use a second phone to record a sharp tap near the Pooja Mic phone and the sound arriving from the speaker. Measure the separation in an audio editor, repeating at least ten times after the stream has warmed up. Report the median and range together with the phone model, Android version, speaker model, route mode, and Bluetooth codec. This measures the actual chain instead of quoting a marketing number.
