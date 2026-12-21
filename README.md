# Pooja Mic

A pooja-first Android microphone for home aarti, bhajan, mantra, and pravachan. It captures the **phone's microphone** and plays it through a selected Bluetooth, wired, USB, or phone speaker, with devotional sounds that can be mixed into the same output.

## Features

- One-tap live microphone with a real PCM-driven level meter
- Explicit output-device picker; pairing stays in Android's Bluetooth settings
- **Clear quality** mode for A2DP media audio
- **Lower delay** mode for compatible HFP/SCO/LE communication devices and wired routes
- Microphone gain, speaker volume, soft peak limiting, optional clarity filter, hardware noise suppression, and hardware echo cancellation
- Pravachan, Aarti, Bhajan, and Mantra voice presets
- Six original offline sounds: Temple Bell, Shankh, Manjira, Aarti Bells, Om Drone, and Tanpura
- Simultaneous live voice and looping devotional audio with independent volume
- Toggle or push-to-talk operation
- Foreground service with persistent stop action and lock-screen/background operation
- Safe external-speaker disconnect handling and optional auto-resume
- Auto-stop timer and optional keep-screen-awake
- Light, dark, and system themes with a saffron/gold Material 3 interface
- No internet permission, ads, analytics, account, storage permission, or voice recording

## Important latency note

**No Android app can make ordinary Bluetooth zero-latency.** The Bluetooth codec and speaker add buffering outside the app's control.

- **Clear quality / A2DP:** best fidelity and broad speaker support; often roughly **100–300 ms** end-to-end, sometimes more.
- **Lower delay / HFP/SCO:** usually lower delay, but mono call-quality audio and only available on speakers/headsets that expose a compatible hands-free route. Some Bluetooth speakers support A2DP only.
- **Wired or USB:** recommended when negligible delay matters, especially for singing or hearing your own voice while chanting.

Pooja Mic minimizes its own buffering and uses Android's low-latency performance mode, but it does not misrepresent hardware delay as “zero lag.”

## Getting started

1. Pair and connect the speaker in **Android Settings → Bluetooth**.
2. Open Pooja Mic, tap **Change**, and select the speaker.
3. Keep Clear quality for normal announcements/aarti, or try Lower delay if the speaker supports hands-free audio.
4. Tap the central mic and allow microphone access.
5. Start at a low speaker volume. Hold the phone about 10–20 cm from your mouth and keep it away from the speaker's direct sound.
6. Add bells, shankh, or a drone from the home screen or Pooja Sounds tab.

If Bluetooth disconnects while live, the app stops the stream instead of falling back to the phone speaker. With **Resume after reconnect** enabled, it waits for the same speaker and resumes safely.

## Build

Requirements:

- JDK 17 or 21
- Android SDK Platform 34
- Android SDK Build Tools 34

Windows:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

macOS/Linux:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected Android 8.0+ device:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

## Architecture

- Kotlin, Jetpack Compose, Material 3, StateFlow, and a foreground `Service`
- `AudioRecord` → small PCM16 buffer → high-pass/gain/soft limiter → `AudioTrack`
- Android `AudioDeviceInfo` preferred routing (not an invalid cast to `BluetoothDevice`)
- Android 12+ communication-device routing, with legacy SCO support on older versions
- Static PCM `AudioTrack` instances for gapless bundled loops and simultaneous effects
- SharedPreferences only for settings; no database and no saved audio

Key source files:

```text
app/src/main/java/com/poojamic/app/service/MicService.kt
app/src/main/java/com/poojamic/app/audio/
app/src/main/java/com/poojamic/app/ui/
```

The original sound generator is in `tools/generate_sounds.py`. It uses only Python's standard library:

```powershell
python tools\generate_sounds.py
```

## Competitor research

See [docs/COMPETITOR_RESEARCH.md](docs/COMPETITOR_RESEARCH.md) for reviewed apps, missing-user-need analysis, feature decisions, and Android audio references.

## License

MIT. The bundled sounds are generated specifically for this project; no third-party recordings are included.
