# Cynobot Android (`cyno-android`)

[![Build Android APK](https://github.com/CYNOCOR/cyno-android/actions/workflows/build-apk.yml/badge.svg)](https://github.com/CYNOCOR/cyno-android/actions/workflows/build-apk.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![Gemini Live](https://img.shields.io/badge/Voice-Gemini%20Live%20HD-orange)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84)

Standalone native Android app for **Cynobot** (built by **Cynocor** for the **Informatics Institute of Technology — IIT**). Runs the complete **Chest Display**, real-time **Gemini Live HD voice & text Q&A**, **IIT Knowledge Cards + offline QR codes**, **6 interactive Chest Games**, and **Cyno Control** directly on an Android phone or tablet — **no PC server required**.

---

## Features

### 1. Chest Display & Real-Time Voice Q&A
- **Direct Gemini Live WebSocket (`BidiGenerateContent`)**: Streams 16 kHz mono PCM microphone audio (with hardware `AcousticEchoCanceler` and `NoiseSuppressor`) and plays back 24 kHz Gemini Live HD native audio directly on-device.
- **Ask by Voice or Text**: Tap **Tap to Talk** for hands-free live voice conversation, or type a question in the bottom bar.
- **Live Captions & IIT Info Cards**: Displays live user & Cynobot captions and automatically pops up matching IIT Knowledge Base cards with bundled campus photos, maps, and **offline-generated QR codes**.
- **Animated Neon Chest UI**: Matches Cynobot's Red & Blue neon glass aesthetic with a 60 fps audio-reactive neural-particle visualizer and quick-tap shortcut chips (`Campus Map`, `About IIT`, `Apply`, `Contact`, `Games`).

### 2. Full Chest Touch Games Suite
- **Word Chain**: Deterministic zero-hallucination Word Chain backed by the bundled **204k-word English dictionary** (`words_en.txt.gz`) and curated A–Z bot word bank.
- **Brain Riddles**: Easy & medium riddles from `game_content.json` with explanations and daily high scores.
- **Memory Match**: Neon 4×4 card-flip matching game.
- **Picture Puzzle**: 3×3 sliding tile puzzle using bundled space & tech images.
- **Find Your Degree**: Interactive IIT degree recommender quiz (Foundation, Undergraduate, Postgraduate).
- **Cyno Run**: 60 fps endless neon arcade runner with double-jump.

### 3. Built-In Cyno Control Panel
Tap **Control** in the top-right corner of the Chest screen (optional **Staff PIN lock**):
- **Overview**: Live voice status, Start/Stop voice, Red/Blue theme switcher, and API key pool health & daily session/turn telemetry.
- **Settings**: Primary Gemini API key + **unlimited Backup API keys** with automatic `429` quota cooldown & failover, **all 30 Google Gemini HD Voices**, model selector, welcome greeting, custom team instructions, and strict verified-facts mode.
- **Crowd & Audio**: Live **Mic Level vs. Crowd Noise Gate** calibration bar, proximity RMS gate slider, Half-Duplex (block interruptions while speaking), Crowd-tuned Gemini VAD, standby idle timeout, and Staff PIN configuration.
- **Knowledge**: Search, add, edit, delete, or restore default IIT facts and QR links locally on the device.
- **Games**: Enable/disable individual games and view/reset daily high scores.
- **Logs**: Live scrollable event & connection log for on-site troubleshooting.

---

## Download Prebuilt APK (Auto-Built on Every Push)

Every push to `main` automatically builds a fresh APK via **GitHub Actions** (`.github/workflows/build-apk.yml`):
1. Open the [**Releases**](https://github.com/CYNOCOR/cyno-android/releases) tab (or the latest run in **Actions → Build Android APK**).
2. Download **`Cynobot-Android-debug.apk`** onto your Android phone or tablet.
3. Install the APK, open **Cynobot**, tap **Control → Settings**, paste your Gemini API key from [aistudio.google.com/apikey](https://aistudio.google.com/apikey), and tap **Save Keys & Voice**.

---

## Build from Source

### Requirements
- **JDK 17**
- **Android SDK** (API 36 / Build Tools 35+)

### Commands
```bash
./gradlew assembleDebug
```
The compiled APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

To install directly onto a connected Android device via USB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Project Structure

```text
cyno-android/
├── .github/workflows/build-apk.yml   # Auto-builds & publishes APK on every push
├── app/src/main/
│   ├── assets/data/                  # Bundled IIT knowledge, games, 204k dictionary & campus media
│   └── java/com/cynocor/cynobot/
│       ├── MainActivity.kt           # Entry point, mic permission flow & screen-awake chest host
│       ├── data/
│       │   ├── Models.kt             # Data models + all 30 Gemini HD voices
│       │   ├── CynoRepository.kt     # Local persistence, IIT fact matcher & system prompt builder
│       │   ├── KeyPool.kt            # Multi-key Gemini API auto-failover & daily usage tracker
│       │   └── WordChainEngine.kt    # Deterministic 204k-word Word Chain engine
│       ├── voice/
│       │   ├── AudioEngine.kt        # 16 kHz AEC/NS capture + RMS crowd gate + 24 kHz playback
│       │   └── GeminiLiveClient.kt   # Direct Gemini Live WebSocket client (audio + captions)
│       └── ui/
│           ├── CynoViewModel.kt      # Central state, voice lifecycle & idle timeout watchdog
│           ├── theme/Theme.kt        # Cynobot Red & Blue neon glass palettes
│           ├── chest/                # ChestScreen, QrCodeView (offline ZXing), AssetImage
│           ├── games/                # GamesHub + WordChain, Riddles, Memory, Puzzle, Degree, CynoRun
│           └── control/              # ControlScreen (Overview, Settings, Crowd, Knowledge, Games, Logs)
```
