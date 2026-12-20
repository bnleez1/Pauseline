# Pauseline User Manual

Welcome to **Pauseline**, an offline, voice-tracking Android teleprompter that moves with your natural speaking cadence, pauses when you pause, and holds your place when you go off-script.

> **In-App Access:** You can read this guide offline anytime inside Pauseline by tapping the **`?` (Help)** icon in the Library top bar, or by tapping **Open User Manual & Privacy Info** inside the Prompter Settings sheet.

---

## 0. Installing Pauseline on Android (Beginner's Guide)

Because Pauseline is a free, open-source app distributed outside the Google Play Store, Android requires a quick one-time setting before you can install the `.apk` file.

### Method A: Install Directly on Your Phone (Easiest — No Computer Needed)

1. **Get the APK file:** Download the latest `Pauseline.apk` from the repository's **Releases** page (or copy the built `app-debug.apk` onto your phone via Google Drive or USB).
2. **Samsung Galaxy users (One UI 6+ only):**
   - Open **Settings → Security and privacy → Auto Blocker**.
   - Temporarily toggle **Auto Blocker** **OFF** (enter your PIN/fingerprint). *Auto Blocker blocks all non-Play-Store installs by default.*
3. **Open the APK:** Open your phone's **Files** / **My Files** app, go to **Downloads**, and tap the `Pauseline.apk` file.
4. **Allow installing from your browser/Files app:** If Android shows a security prompt (*"For your security, your phone currently isn't allowed to install unknown apps from this source"*), tap **Settings**, toggle **Allow from this source** **ON**, then tap **Back**.
5. **Tap Install:** Tap **Install** and wait a few seconds. When finished, tap **Open** (or find the **Pauseline** icon in your app drawer).
6. **Re-enable protections (optional):** Samsung users can turn **Auto Blocker** back **ON** once installation finishes — Pauseline will continue to work normally.

### Method B: Install from a Computer via USB (ADB)

If you built Pauseline from source on a computer (Linux, macOS, or Windows):

1. On your Android phone, open **Settings → About phone → Software information** and tap **Build number** **7 times** to unlock **Developer options**.
2. *(Samsung One UI 6+ only)* Turn **Settings → Security and privacy → Auto Blocker** **OFF** so USB Debugging is not grayed out.
3. Open **Settings → Developer options** and turn **USB debugging** **ON**.
4. Connect your phone to your computer with a USB cable and tap **Allow** on the *"Allow USB debugging?"* popup on your phone.
5. On your computer, run:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 1. Quick Start

1. Open **Pauseline** on your Android device.
2. Tap **Prompt** on the built-in **"Welcome to Pauseline (Test Script)"** (or create/import your own script).
3. On your first launch, Pauseline unpacks its bundled offline English voice model (~2 seconds). No internet connection is required.
4. Tap the green **Microphone** button at the bottom and allow Microphone access when prompted.
5. Start reading aloud — the script smoothly scrolls to keep your active word aligned with the eye-line reading guide.

---

## 2. How VoiceTrack Works

Pauseline listens continuously on-device and aligns your spoken words to your script using a sliding-window fuzzy matcher. Watch the **Status Pill** at the top of the screen:

| Status Pill | Color | Meaning |
| :--- | :--- | :--- |
| **Tap mic to start** | Gray | VoiceTrack is stopped. |
| **Listening — start speaking** | Blue | Microphone is active and waiting for your first words. |
| **Tracking voice** | Green | Your speech matches the script; scrolling follows your pace. |
| **Paused — waiting…** | Yellow | You paused speaking (> 1.2s of silence); scrolling stops immediately. |
| **Off-script — holding** | Orange | You went off-script (3+ non-matching words); scrolling freezes and ignores filler/stopwords so it won't drift ahead. |
| **End of script** | Green | You reached the final word of the script. |

### Returning to Script After Ad-Libbing
When you finish improvising, simply read **2–3 consecutive words** from the script — even if you skipped a sentence or repeated a line — and VoiceTrack automatically locks back on and resumes scrolling.

---

## 3. Stage Cues & Script Formatting

- Wrap non-spoken cues in square brackets, such as `[PAUSE]`, `[SMILE]`, or `[LOOK AT CAMERA]`.
- Stage cues appear highlighted in **amber** on screen, and VoiceTrack automatically skips them so you never get stuck waiting to speak a cue.
- In the Script Editor, tap the **`+ [PAUSE]`** or **`+ [SMILE]`** quick chips to insert cues.
- Numbers `0`–`99` (e.g., `3` or `25`) are automatically matched against their spoken English words (`three`, `twenty five`).

---

## 4. Tap-to-Jump & Manual Controls

- **Tap any word** on the teleprompter screen to jump immediately to that line and re-sync VoiceTrack — even while recording.
- **Scroll manually** with your finger at any time to look ahead or reposition.
- Tap the **Restart** button (bottom right) to return to the top of the script.

---

## 5. Importing Scripts

1. From the **Library** screen, tap **Import** in the top bar.
2. Pick a document using Android's system file picker (supports local storage, Downloads, and Google Drive).
3. Supported formats:
   - Plain Text (`.txt`)
   - Markdown (`.md`)
   - Microsoft Word (`.docx`)
   - PDF (`.pdf`)

Imported scripts are saved locally and can be edited freely inside Pauseline.

---

## 6. Display Settings, Mirroring & Timer Fallback

Tap the **Settings** (gear) icon in the top right of the Prompter screen to customize:

- **Color Themes:** Classic Dark, Warm Amber, High Contrast, Daylight
- **Font Size:** `24 sp` – `84 sp`
- **Line Spacing:** `1.15x` – `1.90x`
- **Side Margins:** `2%` – `28%`
- **Eye-Line Guide Position:** `16%` – `50%` from top (align near your camera lens)
- **Mirror Horizontally** (also available as a quick toggle in the top bar): Flips text left-to-right for physical beam-splitter glass teleprompter rigs.
- **Mirror Vertically:** Flips upside-down for inverted mounts.
- **Dim Spoken Words:** Softly dims text you've already read so your eyes stay locked on upcoming lines.

### Timed Auto-Scroll Fallback
Prefer a classic fixed-speed prompter? Tap **Timer** in the bottom-left mode switcher and adjust the **60–260 WPM** slider.

---

## 7. Privacy & Offline Guarantee

- **100% Offline:** Pauseline does not request Android's `INTERNET` permission. All speech recognition runs locally on your device.
- **No Audio Saved:** Microphone audio is processed transiently in memory and never written to disk.
- **Local Scripts Only:** All scripts and settings stay strictly on your device.

See [PRIVACY.md](../PRIVACY.md) for the complete privacy and transparency statement.
