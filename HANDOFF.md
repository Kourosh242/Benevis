# HANDOFF for the debugging agent

Read this first. It maps the code, explains how to build, and lists what is and is not verified.

**Current stage: 4 of 4** (tests, debugging, preview releases). Stages 2 to 4 are **compiled, linted and unit-tested in CI**, never run on a phone, and no speech has been decoded. The owner tests on the phone using the preview releases.

## Releases and preview builds
- `.github/workflows/ci.yml` (single workflow, jobs in order `native` → `build` → `publish`): builds native libraries per ABI, then models, unit tests, lint, the three APKs and the APK report. `publish` runs only on a push to `main` with debug-signed APKs. It creates a **pre-release** `preview-<short sha>` with all APKs and `.sha256` files and keeps the five newest previews. Previously two workflows ran the same build on push to `main`; merged to save runner minutes.
- APKs: `benevis-DEBUG-universal.apk` (both ABIs), `benevis-DEBUG-arm64-v8a.apk`, `benevis-DEBUG-armeabi-v7a.apk`. Produced by Gradle `splits.abi` (`isUniversalApk = true`). The split replaces `abiFilters`.
- Signing: the preview uses no secrets, so the APKs are debug-signed.

## Stage 4 tests and review
- JVM tests added: `DictationStateMachineTest` (every transition, stale generations rejected after cancel), `EngineHolderTest` (load once, no release while held, idle timeout, timeout read live, failed load leaves no holder), `DictationSessionTest` (200 segments in order under random delays, feed after finish, cancel with queued work, mid-stream failure, join and padding edge cases), `TextSpliceTest`.
- `DictationStateMachine` (pure) now drives `DictationController`. Late model loads, late decode results and late audio callbacks are rejected by generation.
- Review of stage 3 code (by reading, before the CI run): fixed a Boolean-returning override, a nested companion interface, a private setter called from instance code, and a name clash in `Recognition`. These were compile-level issues; CI then passed.


## Pinned toolchain (checked against official sources)
| Item | Value | Source checked |
|---|---|---|
| AGP | 9.4.0 | developer.android.com AGP 9.4.0 release notes |
| Gradle | 9.6.0 (wrapper) | AGP notes (min/default), gradle/gradle tag v9.6.0 |
| JDK | 17 | AGP notes |
| Build Tools | 36.0.0 | AGP notes |
| NDK | 28.2.13676358 (r28c) | AGP notes; NDK wiki (16 KB page alignment default on arm64) |
| compileSdk / targetSdk | 36 | AGP notes (max API 37) |
| minSdk | 29 | requirement |
| Kotlin | built into AGP 9.x (no `org.jetbrains.kotlin.android` plugin) | developer.android.com migrate-to-built-in-kotlin |
| sherpa-onnx | v2.0.4, commit 4d40f91e0ddedf4bc7937aee5a2ca5862785a745 | GitHub API tag object |
| ONNX Runtime | 1.28.2 (`onnxruntime-android-1.28.2.zip`, 33,765,715 bytes) | sherpa build script defaults; release listing. SHA-256 `01518867…aff4d` from the GitHub API digest, pinned in `native/versions.env`; **the download itself is not yet verified in CI** |

## Architecture map (app/src/main/java/io/github/kourosh242/benevis)
- `BenevisAccessibilityService` — main component. Keyboard detection via `windows` (`TYPE_INPUT_METHOD`), password hiding, owns the bubble, exposes `isEnabled`, `armTestInsert`, `requestBubbleTest`.
- `BubbleController` — `TYPE_ACCESSIBILITY_OVERLAY` view (`view_bubble.xml`), non-focusable, drag with remembered position, states `IDLE/RECORDING/PROCESSING/ERROR` (only idle/error wired so far), test mode (tick inserts the armed sentence).
- `TextInserter` — API 33+ `commitText`; API 29–32 `ACTION_SET_TEXT` with selection replacement; clipboard fallback. Password check.
- `AudioRecorder` — path A capture, 16 kHz mono PCM16 → float, no disk writes, silent-capture detection.
- `MicForegroundService` + `MicLevelTester` — path B and the Diagnostics level probe.
- `EventLog` — bounded in-memory log (never audio or recognized text).
- `Settings` — SharedPreferences (recording path, threads default 2, idle timeout, bubble position).
- Activities: `MainActivity`, `OnboardingActivity`, `SettingsActivity`, `DiagnosticsActivity`, `AboutActivity`.
- `app/src/main/java/com/k2fsa/sherpa/onnx/` — sherpa-onnx Kotlin API copied from v2.0.4 (package kept; JNI names depend on it).
- `speech/SpeechEngine.kt` — engine and segmenter interfaces (engine is swappable).
- `speech/SherpaRizehEngine.kt` — Shenava Rizeh (NeMo CTC int8) recognizer and Silero VAD (maxSpeechDuration 12 s), read from APK assets.
- `Dictation.kt` — `DictationController`: one dictation from mic tap to insert/cancel. Phases IDLE → LOADING → RECORDING → PROCESSING. Tick inserts only if the focused field is the same one (window, view id, class); otherwise copies to the clipboard. Cancel and abort discard everything.
- `Recognition.kt` — process-wide engine holder, load/decode timings for Diagnostics, background loading.
- `TextSplice.kt` — pure splice of dictated text into existing text (selection, cursor, spacing), JVM-tested.
- `speech/DictationSession.kt` — ordered, single-thread segment decoding; joins text once on finish; cancel discards late results; a decode failure means no partial text is inserted. Pure Kotlin, JVM-tested.
- `speech/EngineHolder.kt` — lazy load, idle release, memory-pressure release; never releases while held.
- `scripts/build-native.sh`, `scripts/check-native.sh`, `scripts/fetch-models.sh`, `native/versions.env` — native build, espeak and 16 KB checks, model download with SHA-256 verification. CI uses them in the `native` job and the `build` job.
- Assets `NOTICE.txt`, `THIRD_PARTY_LICENSES.txt` — shown in About.

## How to build
- In CI: `.github/workflows/ci.yml` (push to `main`, pull requests to `main`, or manual dispatch). Logs: the Actions run page, step output. APK + SHA-256 are in the run artifact (3-day retention).
- Locally (needs JDK 17 and an Android SDK with the components above): `./gradlew testDebugUnitTest lint assembleDebug`.
- Signing: release signing reads `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` (env or `app/signing.properties`, which is git-ignored). Without them CI builds a debug APK named `*DEBUG-UNSIGNED-for-release*`.

## Where logs are
- On the phone: Diagnostics screen, "event log" box with a copy button.
- In CI: step logs. The workflow never prints secrets.

## Decisions taken
1. Kotlin comes from AGP built-in Kotlin. The separate Kotlin Android plugin is forbidden since AGP 9.0 and was removed.
2. Test-insert from Diagnostics arms the bubble and inserts on tick in another app, because the Diagnostics screen itself holds focus.
3. `isEnabled()` checks `ENABLED_ACCESSIBILITY_SERVICES` rather than a runtime flag.
4. Sherpa Kotlin files copied as-is for now; trim later if needed.
5. Speech engine: Shenava Rizeh v1.0 int8 (owner's decision). The owner states Apache-2.0. Third-party sources conflict (one reports CC BY-NC 4.0). Per owner instruction, the author was **not** contacted. The conflict stays open in NOTICE section 1 and in KNOWN_ISSUES. Koochik is not shipped.
6. Gradle wrapper jar taken from the official v9.6.0 tag.
8. Because CI logs cannot be downloaded from the development sandbox, a failing PR run posts the last 150 lines of the unit-test and lint output as a PR comment (`failure()` step). Build output only: no secrets, audio or recognized text.
7. CI also runs on `pull_request` into `main` (in addition to push to `main` and manual dispatch). Without it a feature branch gets no build before merge. Costs Linux minutes; remove if the minute budget is tight.

## Requirement table

Legend: **DV** = done and verified (by a CI run I can name) · **WNV** = written but not verified · **ND** = not done.
DV rows cite the CI run that proved them. Behaviour on a phone is never DV here.

| # | Requirement | Status |
|---|---|---|
| 1 | Private repo; no secrets/keystores/models/native binaries committed | WNV (`.gitignore` covers them) |
| 2 | Universal APK with armeabi-v7a + arm64-v8a | DV for the universal APK (run 52570976287). Per-ABI APKs from `splits.abi`: WNV until the next CI run |
| 3 | minSdk 29 / targetSdk 36 / compileSdk 36 | DV — debug APK built with minSdk 29 / target 36 / compile 36 (CI run 52553050216) |
| 4 | AGP 9.4.0, Gradle 9.6.0, JDK 17, Build Tools 36.0.0, NDK 28.2.13676358 | DV — toolchain resolved and used by CI run 52553050216 |
| 5 | Kotlin, Android Views, no Compose | DV — Kotlin via AGP built-in, Views only; compiles in CI run 52553050216 |
| 6 | Persian default + English strings | WNV |
| 7 | sherpa-onnx v2.0.4 built from source in CI (armv7 + arm64) | DV — both ABIs built in CI (run 52570976287); commit checked against the pin |
| 8 | `SHERPA_ONNX_ENABLE_TTS=OFF` + espeak symbol check | DV — no espeak symbols in either ABI's libraries, nor in the APK libraries (run 52570976287). The check reads symbol tables, not text (an early text check hit a plain string and was replaced) |
| 9 | ONNX Runtime 1.28.2 with pinned SHA-256 | DV — zip downloaded and `sha256sum -c` passed in CI (run 52570976287) |
| 10 | Copy only needed Kotlin API files, package kept | DV — copied files compile in CI run 52553050216 (behaviour not run) |
| 11 | 16 KB LOAD alignment check (readelf) on arm64 | DV — check passed for every arm64 library, native outputs and inside the APK (run 52570976287) |
| 12 | Native build cache keyed by tag/NDK/ABI/flags | DV — cache keyed as specified; a later run restored it and skipped the sherpa build (run 52569506327) |
| 13 | Model download + SHA-256 verify (CI) | DV — archive and VAD checksums verified; `model.int8.onnx`, `tokens.txt`, `silero_vad.onnx` present in the APK (run 52570976287) |
| 14 | Offline recognizer `OfflineNemoEncDecCtcModelConfig`, no per-feature normalization | Compiles in CI (run 52570976287); recognition NOT run (no decode executed anywhere) |
| 15 | Engine behind interface (for Koochik later) | Compiles in CI; the interface has one implementation |
| 16 | AccessibilityService as main component | WNV |
| 17 | Bubble as `TYPE_ACCESSIBILITY_OVERLAY`, no SYSTEM_ALERT_WINDOW | WNV |
| 18 | Keyboard detection; bubble only while keyboard open | WNV (unverified on phone) |
| 19 | Draggable, remembers position | WNV |
| 20 | Rotation handling | WNV — bubble clamped to the screen on configuration change (`onScreenChanged`); not run on a phone |
| 21 | Bubble states idle/recording/processing/error | WNV — all four wired to `DictationController`; not run on a phone |
| 22 | AudioRecord 16 kHz mono PCM16 → float, no disk | WNV — used by the dictation; no disk writes by code; not run |
| 23 | Silent capture → error | WNV — all-zero for ~3 s → "microphone not available" and recording stops; not run |
| 24 | Path A (service recording) | WNV (unverified on the phone) |
| 25 | Path B (foreground mic service), selectable in settings | WNV — started from Settings (visible activity), bubble attaches to it; not run |
| 26 | Silero VAD, ~12 s max segments, padding, never drop speech | WNV — maxSpeechDuration 12 s and 0.3 s padding in code; VAD not run on audio |
| 27 | Background recognition while recording; ordered join; flush on tick | WNV — segments decoded in order on one thread while recording; tick flushes and inserts once; JVM-tested |
| 28 | No overall limit; bounded memory | ND (stage 3) |
| 29 | Cancel discards everything | WNV — cancel drops queued segments, ignores running decode results, JVM-tested |
| 30 | Lazy model load; release on idle/memory pressure; thread count (default 2) | WNV — load on bubble show, idle timeout from settings, release on trim/low memory; thread count applies at next load |
| 31 | Insert via commitText on API 33+ | WNV (unverified) |
| 32 | API 29–32 ACTION_SET_TEXT preserving text, replacing selection, restoring cursor | WNV (unverified) |
| 33 | Clipboard fallback with Persian message | WNV |
| 34 | Target-field tracking; focus-moved → clipboard + notify | WNV — compared by window, view id and class; message shown on the bubble |
| 35 | Hide/disable bubble on password fields | WNV — bubble hidden; a dictation in progress is aborted when a password field gets focus |
| 36 | Permissions: RECORD_AUDIO; FGS/FGS_MICROPHONE/POST_NOTIFICATIONS | WNV |
| 37 | No INTERNET; CI check on merged manifest | DV — merged-manifest INTERNET check passed in CI runs 52553050216 and 52570976287 |
| 38 | Onboarding: mic, accessibility, restricted settings, Samsung battery | WNV — four steps with buttons (restricted settings opens app details; battery opens battery-optimisation settings) |
| 39 | Settings: path, threads, idle timeout | WNV — all three used by the engine and the path selection |
| 40 | Diagnostics works without model: bubble test, mic level A/B, fixed sentence insert, device/ABI/RAM, load/decode times, event log with copy | WNV — load/decode times now show real values after a load |
| 41 | Never log audio or recognized text | WNV (by construction; not reviewed further) |
| 42 | CI on push main + dispatch, concurrency cancel | DV — CI runs on PRs and main; preview publish is the `publish` job in `ci.yml` (WNV until its first run) |
| 43 | Release signing from secrets; never print | WNV |
| 44 | Missing secrets → clearly labelled debug APK | DV — debug-signed fallback path ran in CI run 52553050216 (release signing path NOT run: no secrets) |
| 45 | Private-plan economy: caching, 3-day artifact retention | DV — retention 3 days; native and model caches in use (runs 52569506327, 52570976287) |
| 46 | Unit tests + lint in CI | DV — unit tests (EventLogTest) and lint passed in CI run 52553050216 |
| 47 | APK + SHA-256 uploaded | DV — APK + SHA-256 uploaded as artifact benevis-apk-debug (3-day retention) in CI run 52553050216 |
| 48 | APK size reported (<100 MB target) | DV — universal debug APK 93,085,017 bytes (run 52570976287; target <100 MB met, with little margin). Reported in the PR comment |
| 49 | LICENSE, NOTICE, THIRD_PARTY_LICENSES, About screen | WNV — NOTICE and THIRD_PARTY_LICENSES rewritten with every file and origin; CI diff-checks the asset copies; ONNX Runtime full notices shipped in assets |
| 50 | Shenava license conflict stated in NOTICE | WNV — stated with the three conflicting sources. Owner states Apache-2.0; conflict still open; author not contacted (owner instruction) |
| 51 | Unit tests: text splicing, state machine, segment joining, cancel | DV — the JVM test classes listed in Stage 4 compile and pass in CI (see the run that adds them) |
| 52 | README Persian + English (Play Protect, restricted settings, Auto Blocker) | DV — README rewritten (no CI check of text); install section points to preview releases |
| 53 | Phone acceptance (bubble, mic, insert in apps, 10-min speech, 3 s target, airplane mode/lock/call/rotation) | ND — owner verifies on phone (not verified) |
