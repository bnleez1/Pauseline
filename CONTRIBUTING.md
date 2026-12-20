# Contributing to VoicePrompt

Contributions, bug reports, and feature ideas are welcome!

## Development Setup

1. Install **JDK 17** and the **Android SDK** (API 35 / Build-Tools 35.0.0).
2. Download the offline English Vosk model into `app/src/main/assets/model-en-us/`:
   ```bash
   ./scripts/download-model.sh
   ```
3. Run the unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Pull Request Guidelines

- Keep changes focused and well-tested (add JVM unit tests for changes to `ScriptTokenizer`, `FuzzyMatcher`, `ScriptTracker`, or document importers).
- Never commit `local.properties`, signing keystores, personal data, or the binary Vosk model directory.
- Maintain the app's strict offline, zero-telemetry privacy guarantee (do not add `INTERNET` permission or analytics SDKs).
- By submitting a pull request, you agree that your contributions will be licensed under the repository's MIT License.
