# Debug APK device smoke test

Baseline verified in CI: commit 3b86067, run 46133249503. All steps below are pending on a physical device and must not be marked passed without evidence.

Use a disposable test profile and non-sensitive sample records. Do not enter real mental health data into an unvalidated build.

| Test | Expected result |
| --- | --- |
| Install APK and cold launch | Welcome opens; no crash or data reset |
| Complete onboarding without model | Mood, journal, exercises, settings open |
| Add PIN, close and reopen | Lock screen requires correct PIN |
| Incorrect PIN attempts | Retry delay applies after five failures |
| Change/remove PIN | Current PIN required; invalid PIN cannot change protection |
| Background 60 seconds | Private screens gated on return |
| Create mood and journal | Records persist after restart |
| Edit journal | Original timestamp retained, revised content searchable, previous AI reflection replaced |
| Guided exercise and explicit save | Saved record appears in exercise history and journal |
| Export encrypted backup | File opens only with passphrase; no plaintext export |
| Restore valid and corrupted backups | Valid records restored; corrupt/wrong password does not replace data |
| Import official model | Supported package activates on compatible device |
| Reopen offline and chat | Model generates without network; no external AI requests |
| Stop response and retry | UI stops streaming; engine remains protected until native completion |
| AI reflections | Explicit request only, clear label, fallback without model |
| Microphone and TTS | On-device provider or clear text fallback |
| Health Connect | Denial/revocation does not show fabricated readings |
| Crisis support | Resource dialog accessible without model |
| Reminders | Permission required and notification contains no private content |

Record device model, Android version, APK commit, result and logcat excerpts with private content removed. A green CI run alone does not certify these tests or AI safety.

## Factory reset acceptance tests (use disposable test data)

- Seed a profile, PIN, chat including trashed sessions, saved quote, mood, journal, exercise record, reminder and imported model. Export a backup to Documents if needed.
- Attempt reset with the wrong app PIN, cancelled device credential, wrong confirmation, and no device screen lock. Verify nothing is removed.
- Trigger recovery with a test-only inaccessible database and confirm the same authentication requirements apply.
- Enter DELETE, the correct app PIN and device credential. Verify app closes, relaunch shows fresh onboarding, old records/model/settings are absent and old app keys are no longer usable. Check exported backup and Health Connect source records remain.
- Repeat with no app PIN configured; device credential remains required. Rotate the device or background during authorization; an interrupted authorization must not delete data.

## In-app model catalogue acceptance tests

- On an ARM64 phone, verify displayed RAM, available storage, hardware and CPU cores, then compare the recommended option with actual resource readings.
- Tap Download for any eligible public model. Confirm no browser or account prompt opens, progress and cancellation work, a valid checksum is required and the package activates. Repeat with every public model on a suitable device.
- Test network loss, insufficient storage, changed checksum and low RAM; no incomplete package should be usable. Retry starts a fresh transfer.
- Verify short-context models still answer with longer conversation histories trimmed, and extended-context models handle more context.
- Switch downloaded models, restart and chat in airplane mode. Existing Gemma installations should remain usable if compatible. A failed or interrupted activation must not be shown as ready.
- Test with no model fitting current resources; no forced recommendation and model-free onboarding remain available. Record actual peak memory, inference speed and device details before making compatibility claims.
