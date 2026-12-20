# Privacy Policy & Transparency Statement

**Last Updated:** December 2026

VoicePrompt is designed from the ground up as a **100% offline, privacy-first** Android application.

## 1. Zero Data Collection

VoicePrompt does **not** collect, store externally, sell, or share any personal data, usage analytics, crash telemetry, advertising identifiers, or account information. The app contains:

- **No network permission (`INTERNET` is not requested in `AndroidManifest.xml`)**
- **No analytics SDKs**
- **No ad networks or trackers**
- **No cloud backend or user accounts**

## 2. Microphone & Voice Data (`RECORD_AUDIO`)

- **Why it is requested:** VoicePrompt uses your device's microphone exclusively while VoiceTrack is actively running so it can follow your spoken words in real time.
- **How it is processed:** Audio is streamed locally in memory (`AudioRecord` -> on-device Vosk acoustic model) and immediately discarded after recognition.
- **Never recorded or transmitted:** VoicePrompt does **not** save audio files to storage and cannot transmit audio over the internet.

## 3. Scripts & Document Import

- **Local Storage Only:** Scripts you create, edit, or import are stored exclusively in a local SQLite (Room) database inside the app's private storage on your Android device.
- **Document Picker:** When you tap **Import**, VoicePrompt uses Android's built-in Storage Access Framework (`ACTION_OPEN_DOCUMENT`). The app only receives read access to the specific file(s) you explicitly select (such as `.txt`, `.md`, `.docx`, or `.pdf` files from device storage or your configured cloud document provider) and does not request broad storage permissions.

## 4. Open-Source Verification

Because VoicePrompt is open source, anyone can inspect `AndroidManifest.xml` and the full Kotlin source code in this repository to independently verify these privacy guarantees.
