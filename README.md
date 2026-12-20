<p align="center">
  <img src="docs/screenshots/pauseline-icon.png" alt="Pauseline Android App Icon" width="128" />
</p>

# Pauseline — Offline Voice-Tracking Android Teleprompter

**Pauseline** is a native, 100% offline Android teleprompter built with Kotlin, Jetpack Compose, and on-device Vosk streaming speech recognition. It scrolls smoothly to follow your natural speaking pace, **pauses immediately when you pause**, **holds your place when you go off-script**, and **locks back on automatically** when you return to the script.

> **Privacy First:** Pauseline does **not** request Android's `INTERNET` permission, collects zero telemetry, and processes all speech transiently in memory on-device. See [PRIVACY.md](PRIVACY.md).

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/library.png" alt="Pauseline Script Library" width="260" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/prompter.png" alt="Pauseline VoiceTrack Teleprompter" width="260" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/manual.png" alt="Pauseline In-App User Manual" width="260" />
</p>

---

## Key Features

- **Offline VoiceTrack Speech Following:** Continuous low-latency streaming recognition via Vosk (`vosk-model-small-en-us-0.15`) — no internet, no API keys, no silence-timeout beeps.
- **Pause & Off-Script Detection:** Automatically freezes on pauses (> 1.2s) and holds position during ad-libs without drifting on common stopwords, then re-locks via a 2-word anchor when you return to the script.
- **Stage Cues (`[PAUSE]`, `[SMILE]`):** Displayed in amber on screen and skipped automatically by the voice matcher.
- **Script Library & Document Import:** Create/edit scripts in-app or import `.txt`, `.md`, `.docx`, and `.pdf` files via Android's Storage Access Framework (local files or Google Drive).
- **Studio Display Controls:** Font size, line spacing, side margins, eye-line reading guide, spoken-word dimming, 4 color themes, horizontal/vertical mirror mode (for beam-splitter teleprompter glass), tap-any-word to jump/re-sync, and a 60–260 WPM Timer fallback.
- **Built-In User Manual:** Accessible offline inside the app (`?` icon in Library or inside Prompter Settings) and in [docs/USER_MANUAL.md](docs/USER_MANUAL.md).

---

## User Manual & Installation Guide

- **New to installing Android APKs?** Follow the step-by-step beginner's installation guide in **[docs/USER_MANUAL.md](docs/USER_MANUAL.md#0-installing-pauseline-on-android-beginners-guide)** (includes instructions for direct phone installation, Samsung Auto Blocker, and USB/ADB).
- **Full User Manual:** Read **[docs/USER_MANUAL.md](docs/USER_MANUAL.md)** (also built directly into the app).

---

## Building from Source

### Prerequisites
- **JDK 17**
- **Android SDK** (API 35, Build-Tools 35.0.0)
- **Android 8.0+ (API 26+)** device

### Steps

```bash
# 1. Clone the repository
git clone https://github.com/bnleez1/Pauseline.git
cd Pauseline

# 2. Download the offline English Vosk model (~40 MB, Apache-2.0)
chmod +x scripts/download-model.sh
./scripts/download-model.sh

# 3. Run unit tests & build the debug APK
./gradlew testDebugUnitTest assembleDebug

# 4. Install onto a connected Android device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Legal, Privacy & Transparency

- **License:** Released under the [MIT License](LICENSE). Software is provided "AS IS", without warranty of any kind.
- **Privacy Policy:** [PRIVACY.md](PRIVACY.md) — zero network access, zero analytics, zero audio recording.
- **Third-Party Licenses:** [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) & [NOTICE](NOTICE) — full attribution for Vosk (Apache-2.0), JNA (Apache-2.0), PDFBox-Android (Apache-2.0), AndroidX/Compose (Apache-2.0), and Kotlin (Apache-2.0).
- **Security Policy:** [SECURITY.md](SECURITY.md) — responsible vulnerability disclosure via GitHub Security Advisories.
- **Contributing:** [CONTRIBUTING.md](CONTRIBUTING.md).

### Trademark & Non-Affiliation Disclaimer

*Pauseline is an independent open-source project. It is not affiliated with, endorsed by, sponsored by, or officially connected with Belleau Technologies LLC, PromptSmart, PromptSmart+, or any other commercial teleprompter vendor. All trademarks are the property of their respective owners.*
