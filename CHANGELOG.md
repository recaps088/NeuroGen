# NeuroGen Changelog
## PersonalPsychologist — NeuroGen | @VimalChaudhary07

# NeuroGen Changelog
## PersonalPsychologist — NeuroGen | @VimalChaudhary07

Both agents update this file on every push to develop.

---

## [Unreleased]

### Development - 2026-11-28 (debug APK milestone and AI features)
- Fix splash drawable loading; four successive main CI runs passed compilation, unit tests, lint, privacy checks and debug APK upload through commit 3b86067.
- Add local SHA-256 model integrity receipts, transfer validation, PIN reauthentication for change/removal, saved exercise history and atomic journal indexing.
- Serialize native inference and discard stopped UI output without closing an active native engine.
- Add explicit on-device AI conversation and journal reflections, retaining rule-based alternatives and saving generated text with a label.
- Add journal editing, optional model-free onboarding, and ephemeral weekly mood reflections from scores and emotion labels only.
- CI for the new changes and physical-device validation are still required.


### Development - 2026-11-28 (feature development on main)
- Merge foundation PR #1 into main; enable CI for main pushes and manual dispatch, with debug APK artifacts.
- Replace obsolete Android SDK setup action with runner SDK installation; first corrected CI run reached Gradle compilation.
- Add offline exercise guides, gentle breathing timer, optional private CBT/exercise journal records, and working chat breathing break.
- Save mood before navigation, use UUIDs, observe full history for streaks, and support six-week calendar grids.
- Apply saved tone/support style to AI prompts; opt-in recaps and latest mood context, with bounded conversation history.
- Add optional daily local reminders and notification permission handling.
- Gate private navigation on authentication, lock after one minute in background, block screenshots and stop speech when backgrounded.
- Android build and device verification still required. No production APK is claimed.


### Development - 2026-11-28 (foundation, unverified Android build)
- Preserve encrypted databases and keys on startup failure; disable automatic cloud backups and verify explicit resets.
- Restrict model catalogue to MediaPipe-compatible packages, support manual import and surface activation failure.
- Migrate PINs to salted PBKDF2 with persistent retry limits; extend crisis screening and add crisis resources.
- Request on-device speech recognition and select non-networked TTS; await journal writes and commit final dictation.
- Check actual Health Connect permission and readings; remove fake heart-rate values.
- Add AES-GCM encrypted logical backup and transactional restore with tests.
- Share chat state across navigation, persist conversation recaps, remove fabricated recap and nonfunctional post-session mood controls.
- Local standalone JVM checks: 15 PIN/crisis assertions and 6 backup encryption assertions passed. Android build, tests and physical-device validation remain pending.


### UI - 2026-05-26 (Bug Fixes)
- [Fix] BiometricLockScreen: replaced fake `viewModel.unlock()` auto-call with a real `androidx.biometric.BiometricPrompt` dialog. App no longer unlocks itself without user interaction. "Use PIN instead" / "Use Biometric" buttons switch between modes correctly.
- [Fix] AuthViewModel: reset `pinError = false` at start of each `submitPin()` so repeated wrong PIN attempts correctly re-trigger the shake animation in the UI.
- [Fix] ModelSelectionScreen: compact Download button now always visible on collapsed model cards (no longer hidden inside expanded section only). Shows disk size + RAM requirement inline. Progress bar and Retry chip also shown in collapsed state.
- [Fix] ModelSelectionScreen: GB values now formatted to 1 decimal place (`2.8 GB` instead of `2.734375 GB`) across all spec stats and download button labels.
- [Fix] ModelSelectionScreen: device profile card now shows precise tier label (Flagship / High-End / Mid-Range / Entry-Level) and actual SoC chip name from `hardwareName`, instead of binary Flagship vs Standard.
- [Fix] ModelSelectionScreen: download failure now shows a prominent `errorContainer` Card with reason, instead of tiny red text. Inline Retry chip also added.
- [Fix] ModelSelectionScreen: replaced 4× deprecated `Divider()` calls with `HorizontalDivider()`.
- [Fix] ModelCatalogue: all 8 model `downloadUrl` fields updated to direct HuggingFace `/resolve/main/` links pointing to real `.task` / `.gguf` files (Gemma 3 1B + 4B → `litert-community` MediaPipe `.task`; others → `bartowski`/`TheBloke`/`Qwen` Q4_K_M GGUF). Previous URLs pointed to repo landing pages and caused silent download failures.

### UI - 2026-05-24 (Phase 1 & 2)
- [Theme] Integrated curated HSL color tokens (NeutralGray), exact rounded corner tokens, and offline-first local Nunito/Inter font families.
- [Splash] Implemented `SplashScreen` with dynamic 600ms logo fade-in, 2000ms delay transition, and custom vector launcher assets.
- [Welcome] Created modern `WelcomeScreen` using Nunito 32sp headline, supportive subhead, and gradient background overlays.
- [PrivacyPledge] Built comprehensive `PrivacyPledgeScreen` detailing 4 local-first data/privacy cards with full back-navigation support.
- [SetupProfile] Designed interactive `SetupProfileScreen` prompting user for name and single-select conversational tone chips (Warm, Balanced, Professional).
- [SecuritySetup] Developed `SecuritySetupScreen` containing a custom 4-digit PIN pad with input dot indicators, shake anim error feedback, biometric toggles, and safety warnings. Fixed overlap layout constraints to prevent keypad hiding the biometrics card.
- [BiometricLock] Built fallback `BiometricLockScreen` locking UI when `authUiState.isLocked == true`, greeting user by name, and auto-invoking biometrics.
- [ModelSelection] Developed `ModelSelectionScreen` displaying DeviceProfile, auto-expanding recommended gold badge card, collapsible list, and live download progression bars. Enabled standard automatic loading of device specifications.
- [MainScaffold] Implemented 4-tab bottom navigation (Talk, Insights, Exercises, Me) with HSL container theme.
- [SessionHomeScreen] Enhanced heart rate status cards to dynamically observe wearable states, and enabled quick-tap mood logging.
- [ActiveChatScreen] Built fullscreen chat overlay supporting session duration timer counting up in real-time, live voice waveform animations during offline listening, partial transcripts, soft teal breathing break warnings, non-dismissable crisis phone call cards, and long-press dialogs for Copy & Save Quote actions.
- [SessionSummaryScreen] Created fullscreen summary displaying completion metrics, AI summary cards, saved quotes, and final post-session mood logger.
- [MoodDashboard] Designed streak trackers, weekly bar charts (drawing color-coded ranges in Compose), monthly grids showing intensity-based mood heatmaps, and AI therapeutic insights.
- [MoodEntry] Developed score slider with color-shifting thumbs (red ➔ yellow ➔ green), 8-emotion wheel multi-selectors, and notes details.
- [Navigation] Integrated `NeuroGenNavGraph` coordinating transitions between bottom-nav screens and fullscreen chat overlays.
- [Migration] Migrated temporary local mood mock interfaces to utilize the official backend-published contracts (`IMoodViewModel`, `MoodUiState`).
- [Wiring] Connected profile name/tone onboarding screens to `AuthViewModel.setupProfile` to persist profile name and tone preference in Room database, successfully gretting user by name dynamically on app relaunch.
- [Insights] Designed secondary swipeable tabs ("Mood Trends" & "Daily Journal") in `MoodDashboardScreen`, offering inline searching and viewing of journal entries.
- [Journal] Built fullscreen `JournalEntryScreen` with title editing, custom mood slider score, AI insight cards, and STT voice dictation.
- [TTS] Embedded speaker playback toggles in AI chat bubbles linking to `ChatViewModel.speakMessage`.
- [Transcript] Replaced Session Summary's Toast with a scrollable fullscreen AlertDialog listing the full message transcript.

### Backend
<!-- Backend Agent adds entries here -->

### Backend - 2026-05-24
- [LLM] MediaPipeLlmEngine: streaming token generation via callbackFlow.
- [Crisis] CrisisDetector: 16 keyword patterns run before every LLM call.
- [Crisis] CrisisResponseProvider: hardcoded India + international helplines.
- [LLM] PromptBuilder: 8-exchange sliding window with system prompt injection.
- [Repository] ChatRepository: encrypted DB + LLM bridge.
- [Chat] ChatViewModel: crisis check, user message persistence, prompt build, LLM stream, response save, session timer, breathing break.
- [Speech] SpeechToTextEngine: offline STT with EXTRA_PREFER_OFFLINE=true.
- [Speech] TextToSpeechEngine: on-device TTS with configurable speed.
- [LLM] ModelDownloadManager: streaming download with MB progress and state Flow.
- [ModelSetup] ModelSetupViewModel: download, activation, delete, and downloaded-state wiring.
- [Interface] Published VoiceUiState for UI voice waveform and transcript binding.

### Backend - 2026-05-24
- Phase 1 complete
- [Build] Hilt, Room, SQLCipher, Coroutines, MediaPipe, Health Connect, DataStore, Security Crypto, and Biometric dependencies.
- [Database] Room schema: UserProfile, ChatSession, ChatMessage, MoodEntry, JournalEntry, WearableSnapshot.
- [Security] SQLCipher + Keystore AES-256 encryption.
- [Security] AppLockManager: biometric + PIN authentication.
- [LLM] ModelCatalogue: 8 models across 4 tiers (Lite to Flagship).
- [LLM] ModelRecommendationEngine: device RAM detection + soft warnings.
- [Interface] Published IModelSetupViewModel, IChatViewModel, IAuthViewModel.
- [Interface] Published ModelSetupUiState, ChatUiState, AuthUiState.
- [LLM] system_prompt.txt in assets.

### Backend - 2026-05-24
- [Build] Added Hilt, Room, SQLCipher, Coroutines, MediaPipe GenAI, Health Connect, and Biometric dependencies.
- [Database] Added Room schema v1 for UserProfile, ChatSession, ChatMessage, and MoodEntry.
- [Security] Added Android Keystore-backed SQLCipher passphrase management and BiometricLockManager.
- [LLM] Added full 8-model catalogue and device recommendation engine.
- [Interface] Published IModelSetupViewModel, IChatViewModel, IAuthViewModel, and shared UiState contracts.

---

## Entry Format

### UI - YYYY-MM-DD
- [Screen] What was added/changed/fixed
- Example: [ModelSelectionScreen] Added recommended badge with gold border for top model
- Example: [ActiveChatScreen] Streaming token animation now shows characters live
- Example: [Fix] Breathing circle clipping on 360dp screens

### Backend - YYYY-MM-DD
- [Component] What was added/changed/fixed
- Example: [LLM] Full 8-model catalogue with RAM/storage metadata
- Example: [Interface] Published IModelSetupViewModel — UI Agent unblocked
- Example: [Security] SQLCipher + Keystore AES-256 key derivation complete
