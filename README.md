# NeuroGen — local-first Android mental wellness companion

NeuroGen is a Kotlin/Jetpack Compose application for journaling, mood tracking and supportive conversations using an on-device language model. It is not a clinician, diagnostic tool or emergency service.

## Development status

Foundation changes from [pull request #1](https://github.com/recaps088/NeuroGen/pull/1) and subsequent feature work are integrated into `main`. A [successful debug build](https://github.com/recaps088/NeuroGen/actions/runs/46133249503) passed compilation, unit tests, lint and privacy checks at commit `3b86067`. Later commits require their own CI results. The app is **not production-ready** until device validation and release checks pass.

## Build

Install Android Studio with the SDK and JDK required by the checked-in Gradle configuration. An ARM64 physical Android device is recommended for inference testing.

```bash
git clone https://github.com/recaps088/NeuroGen.git
cd NeuroGen
git checkout main
./gradlew assembleDebug testDebugUnitTest lintDebug
```

On Windows use `gradlew.bat`. A successful debug build normally writes an APK to `app/build/outputs/apk/debug/`. See [GitHub Actions](https://github.com/recaps088/NeuroGen/actions) for the build result and the `neurogen-debug-apk` artifact from successful runs.

## Local model setup

The app downloads public model packages directly through onboarding or Profile → AI Model Management. No Hugging Face account, browser redirect or manual file selection is required for the four public options. Use Wi-Fi, choose an eligible model, and keep the setup screen open until download and verification finish. You can also skip AI setup to use non-AI wellness features.

| Model | Approximate download | Context | Estimated total RAM class |
| --- | --- | --- | --- |
| Qwen 2.5 0.5B Q8 | 547 MB | 1280 tokens | 4 GB |
| Qwen 2.5 1.5B Q8 Compact | 1.6 GB | 1280 tokens | 6 GB |
| Qwen 2.5 1.5B Q8 Extended | 1.6 GB | 4096 tokens | 8 GB |
| Phi-4 Mini 3.8B Q8 | 3.91 GB | 4096 tokens | 12 GB or more (experimental) |

The app checks actual total RAM, available RAM, 64-bit ARM hardware and free storage (including a reserve). Requirements are conservative estimates, not guaranteed device benchmarks. A refresh can change the recommendation. Oversized models are not enabled for download. Models are not bundled; internet is needed for initial acquisition only. Previously installed Gemma is retained, but new gated Gemma downloads are not offered.

Public model downloads use the [Qwen 0.5B](https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/tree/main), [Qwen 1.5B](https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/tree/main) and [Phi-4 Mini](https://huggingface.co/litert-community/Phi-4-mini-instruct/tree/main) LiteRT Community packages (Apache-2.0 and MIT respectively). Model-specific published SHA-256 values are checked before installation and before inference. Local legacy Gemma receipts only detect local changes. A checksum mismatch blocks installation. All options require real-device inference testing; no clinical effectiveness or device speed is claimed.

## Data and permissions

- Room with SQLCipher stores app data locally; startup failures no longer automatically delete inaccessible data. A destructive reset is explicit.
- PINs use salted PBKDF2 with retry throttling and legacy migration; biometrics use Android authentication.
- Android automatic backup is disabled. Security settings offer passphrase-encrypted backup and restore. Save the passphrase separately. Restore needs explicit confirmation and must be tested with nonessential data before relying on it.
- Speech input requests Android on-device recognition (API 31+); unsupported devices can use text. Speech output selects a voice advertised as non-networked. Provider availability varies.
- Health Connect reads authorized records; missing measurements are not invented. Permission can be revoked.
- Crisis support includes a resource dialog and limited phrase detection. Detection is not comprehensive and does not replace professional assessment.

## Wellness and AI features

- Offline self-paced exercise guides, a one-minute gentle breathing timer, grounding and CBT-inspired written reflection. Users may explicitly save an exercise record to the encrypted journal.
- Exercise recommendations use the latest recorded mood when available. Mood entries await a successful write before navigating away; six-week calendar grids and streaks use recorded dates.
- Tone and support style affect the prompt. Optional settings allow up to three recent completed conversation recaps and the latest mood check-in in future local prompts. Both additional context settings default to off; journal content and wearable measurements are not added by these settings.
- Optional daily reminders use Android WorkManager and generic notification text. The scheduled time is approximate and may shift with device scheduling or time-zone changes.
- With a PIN configured, reopening after one minute in the background requires unlock. Private app screens are not composed while locked, screenshots are blocked, and speech recording/playback stop when the app leaves the foreground.

## AI reflections and journal editing

After saving a conversation or journal entry, explicitly request an on-device AI reflection. A weekly mood reflection uses only daily averages and emotion labels, not notes, and is not saved. Rule-based insights remain available without a model. Generated reflections may be inaccurate and are not clinical assessments. Native generation is serialized; stopping UI output does not forcibly interrupt an in-progress native response. Wait for it to finish before starting another response or removing the model.

Journal entries can be edited, including the optional mood score. Editing replaces previous AI-generated insights with a rule-based insight. Exercise history shows explicitly saved exercise records stored in the journal. Changing or removing PIN protection requires the current PIN.

## Release gates

- Pass the main-branch GitHub Actions Gradle build, lint and unit tests; verify the resulting APK.
- Test first launch, PIN migration, lock and reauthentication, database failure handling, model import and inference on a physical device.
- Verify speech offline, Health Connect authorization/revocation, chat persistence, journal writes and authenticated backup/restore across app reinstall.
- Verify the official publisher model checksum and physical-device inference compatibility; verify stopped-generation behavior, lock and biometric changes, and AI reflection quality.
- Complete security and safety testing before production distribution; configure signing outside source control.

A debug APK is available from the successful workflow above. No production APK or claim of clinical effectiveness is made.

## Authenticated factory reset

Open Profile → Security & Storage → Danger zone → Erase all data (factory reset). Type DELETE, enter the current NeuroGen PIN if configured, and complete Android's device credential prompt. A secure device screen lock is mandatory. Existing PIN retry limits apply. Cancelled or failed authentication blocks the reset. The recovery screen uses the same authenticated path, even if SQLCipher cannot open its database. Android's package-data clearing operation removes app-owned local data and closes the process; reopen to start onboarding. Downloaded models and app settings are removed too. Exported backups outside app storage and original Health Connect records are not removed. This is not a guarantee of forensic overwrite on flash storage. Device testing is required before relying on the feature.
