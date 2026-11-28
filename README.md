# NeuroGen — local-first Android mental wellness companion

NeuroGen is a Kotlin/Jetpack Compose application for journaling, mood tracking and supportive conversations using an on-device language model. It is not a clinician, diagnostic tool or emergency service.

## Development status

The `development/foundation` branch contains security, model setup, speech, health permissions, backup and chat lifecycle improvements. It is **not release-ready**. Standalone JVM security checks pass; Android compilation, instrumentation tests and physical-device validation remain release gates. See [pull request #1](https://github.com/recaps088/NeuroGen/pull/1).

## Build

Install Android Studio with the SDK and JDK required by the checked-in Gradle configuration. An ARM64 physical Android device is recommended for inference testing.

```bash
git clone https://github.com/recaps088/NeuroGen.git
cd NeuroGen
git checkout development/foundation
./gradlew assembleDebug testDebugUnitTest lintDebug
```

On Windows use `gradlew.bat`. A successful debug build normally writes an APK to `app/build/outputs/apk/debug/`. This branch has not yet produced a verified APK.

## Local model setup

The catalogue targets MediaPipe-compatible Gemma 3 1B packages. Arbitrary GGUF models are not offered.

1. Visit [Gemma3-1B-IT on Hugging Face](https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main).
2. Sign in and accept the applicable Gemma license. Download `Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task` using the browser.
3. In NeuroGen's model screen, import the downloaded file and activate it. Activation errors are shown instead of marking a failed model as ready.

The model is not bundled. Initial acquisition needs internet access; inference is intended to run locally after activation. Device compatibility must be tested.

## Data and permissions

- Room with SQLCipher stores app data locally; startup failures no longer automatically delete inaccessible data. A destructive reset is explicit.
- PINs use salted PBKDF2 with retry throttling and legacy migration; biometrics use Android authentication.
- Android automatic backup is disabled. Security settings offer passphrase-encrypted backup and restore. Save the passphrase separately. Restore needs explicit confirmation and must be tested with nonessential data before relying on it.
- Speech input requests Android on-device recognition (API 31+); unsupported devices can use text. Speech output selects a voice advertised as non-networked. Provider availability varies.
- Health Connect reads authorized records; missing measurements are not invented. Permission can be revoked.
- Crisis support includes a resource dialog and limited phrase detection. Detection is not comprehensive and does not replace professional assessment.

## Release gates

- Enable GitHub Actions for this fork and pass Gradle build, lint and unit tests.
- Test first launch, PIN migration, lock and reauthentication, database failure handling, model import and inference on a physical device.
- Verify speech offline, Health Connect authorization/revocation, chat persistence, journal writes and authenticated backup/restore across app reinstall.
- Finish model checksum verification, native generation cancellation, remaining privacy hardening, exercises, reminders and personalization.
- Complete security and safety testing before production distribution; configure signing outside source control.

No production APK or claim of clinical effectiveness is made.
