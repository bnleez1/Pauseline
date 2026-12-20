# VoicePrompt User Manual

Welcome to **VoicePrompt**, an offline, voice-tracking Android teleprompter that moves with your natural speaking cadence, pauses when you pause, and holds your place when you go off-script.

> **In-App Access:** You can read this guide offline anytime inside VoicePrompt by tapping the **`?` (Help)** icon in the Library top bar, or by tapping **Open User Manual & Privacy Info** inside the Prompter Settings sheet.

---

## 1. Quick Start

1. Open **VoicePrompt** on your Android device.
2. Tap **Prompt** on the built-in **"Welcome to VoicePrompt (Test Script)"** (or create/import your own script).
3. On your first launch, VoicePrompt unpacks its bundled offline English voice model (~2 seconds). No internet connection is required.
4. Tap the green **Microphone** button at the bottom and allow Microphone access when prompted.
5. Start reading aloud — the script smoothly scrolls to keep your active word aligned with the eye-line reading guide.

---

## 2. How VoiceTrack Works

VoicePrompt listens continuously on-device and aligns your spoken words to your script using a sliding-window fuzzy matcher. Watch the **Status Pill** at the top of the screen:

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

Imported scripts are saved locally and can be edited freely inside VoicePrompt.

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

- **100% Offline:** VoicePrompt does not request Android's `INTERNET` permission. All speech recognition runs locally on your device.
- **No Audio Saved:** Microphone audio is processed transiently in memory and never written to disk.
- **Local Scripts Only:** All scripts and settings stay strictly on your device.

See [PRIVACY.md](../PRIVACY.md) for the complete privacy and transparency statement.
