# HANDOFF for the debugging agent

Read this first. It maps the code, explains how to build, and lists what is and is not verified.

**Current stage: 1 of 4** (skeleton, CI, signing, Diagnostics). Stage 2 (native build, model, recognizer, VAD), stage 3 (bubble recording, insertion, onboarding polish) and stage 4 (tests, docs) are **not done**.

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
| ONNX Runtime | 1.28.2 (`onnxruntime-android-1.28.2.zip`, 33,765,715 bytes) | sherpa build script defaults; release listing. **SHA-256 not pinned yet** |

## Architecture map (app/src/main/java/io/github/kourosh242/benevis)
- `BenevisAccessibilityService` — main component. Keyboard detection via `windows` (`TYPE_INPUT_METHOD`), password hiding, owns the bubble, exposes `isEnabled`, `armTestInsert`, `requestBubbleTest`.
- `BubbleController` — `TYPE_ACCESSIBILITY_OVERLAY` view (`view_bubble.xml`), non-focusable, drag with remembered position, states `IDLE/RECORDING/PROCESSING/ERROR` (only idle/error wired so far), test mode (tick inserts the armed sentence).
- `TextInserter` — API 33+ `commitText`; API 29–32 `ACTION_SET_TEXT` with selection replacement; clipboard fallback. Password check.
- `AudioRecorder` — path A capture, 16 kHz mono PCM16 → float, no disk writes, silent-capture detection.
- `MicForegroundService` + `MicLevelTester` — path B and the Diagnostics level probe.
- `EventLog` — bounded in-memory log (never audio or recognized text).
- `Settings` — SharedPreferences (recording path, threads default 2, idle timeout, bubble position).
- Activities: `MainActivity`, `OnboardingActivity`, `SettingsActivity`, `DiagnosticsActivity`, `AboutActivity`.
- `app/src/main/java/com/k2fsa/sherpa/onnx/` — sherpa-onnx Kotlin API copied from v2.0.4 (package kept; JNI names depend on it). **Not called yet.**
- Assets `NOTICE.txt`, `THIRD_PARTY_LICENSES.txt` — shown in About.

## How to build
- In CI: `.github/workflows/android.yml` (push to `main` or manual dispatch). Logs: the Actions run page, step output. APK + SHA-256 are in the run artifact (3-day retention).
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
5. Shenava Rizeh treated as CC BY-NC 4.0 (see NOTICE). **Owner decision pending.**
6. Gradle wrapper jar taken from the official v9.6.0 tag.
8. Because CI logs cannot be downloaded from the development sandbox, a failing PR run posts the last 150 lines of the unit-test and lint output as a PR comment (`failure()` step). Build output only: no secrets, audio or recognized text.
7. CI also runs on `pull_request` into `main` (in addition to push to `main` and manual dispatch). Without it a feature branch gets no build before merge. Costs Linux minutes; remove if the minute budget is tight.

## Requirement table

Legend: **DV** = done and verified (by a CI run I can name) · **WNV** = written but not verified · **ND** = not done.
DV rows cite the CI run that proved them. Behaviour on a phone is never DV here.

| # | Requirement | Status |
|---|---|---|
| 1 | Private repo; no secrets/keystores/models/native binaries committed | WNV (`.gitignore` covers them) |
| 2 | Universal APK with armeabi-v7a + arm64-v8a | WNV (ABI filters set; no native libs yet → ND for native part) |
| 3 | minSdk 29 / targetSdk 36 / compileSdk 36 | DV — debug APK built with minSdk 29 / target 36 / compile 36 (CI run 52553050216) |
| 4 | AGP 9.4.0, Gradle 9.6.0, JDK 17, Build Tools 36.0.0, NDK 28.2.13676358 | DV — toolchain resolved and used by CI run 52553050216 |
| 5 | Kotlin, Android Views, no Compose | DV — Kotlin via AGP built-in, Views only; compiles in CI run 52553050216 |
| 6 | Persian default + English strings | WNV |
| 7 | sherpa-onnx v2.0.4 built from source in CI (armv7 + arm64) | ND (stage 2) |
| 8 | `SHERPA_ONNX_ENABLE_TTS=OFF` + espeak symbol check | ND (stage 2) |
| 9 | ONNX Runtime 1.28.2 with pinned SHA-256 | ND (stage 2; SHA not pinned) |
| 10 | Copy only needed Kotlin API files, package kept | DV — copied files compile in CI run 52553050216 (behaviour not run) |
| 11 | 16 KB LOAD alignment check (readelf) on arm64 | ND (stage 2) |
| 12 | Native build cache keyed by tag/NDK/ABI/flags | ND (stage 2) |
| 13 | Model download + SHA-256 verify (CI) | ND (stage 2) |
| 14 | Offline recognizer `OfflineNemoEncDecCtcModelConfig`, no per-feature normalization | ND (stage 2) |
| 15 | Engine behind interface (for Koochik later) | ND (stage 2) |
| 16 | AccessibilityService as main component | WNV |
| 17 | Bubble as `TYPE_ACCESSIBILITY_OVERLAY`, no SYSTEM_ALERT_WINDOW | WNV |
| 18 | Keyboard detection; bubble only while keyboard open | WNV (unverified on phone) |
| 19 | Draggable, remembers position | WNV |
| 20 | Rotation handling | ND |
| 21 | Bubble states idle/recording/processing/error | WNV for idle/error; recording/processing ND (stage 3) |
| 22 | AudioRecord 16 kHz mono PCM16 → float, no disk | WNV (path A not run) |
| 23 | Silent capture → error | WNV (detector only; no UI error path yet) |
| 24 | Path A (service recording) | WNV (unverified) |
| 25 | Path B (foreground mic service), selectable in settings | WNV (service exists; settings selection not yet used by recording) |
| 26 | Silero VAD, ~12 s max segments, padding, never drop speech | ND (stage 2/3) |
| 27 | Background recognition while recording; ordered join; flush on tick | ND (stage 3) |
| 28 | No overall limit; bounded memory | ND (stage 3) |
| 29 | Cancel discards everything | ND (stage 3) |
| 30 | Lazy model load; release on idle/memory pressure; thread count (default 2) | ND (stage 2/3); thread setting stored only |
| 31 | Insert via commitText on API 33+ | WNV (unverified) |
| 32 | API 29–32 ACTION_SET_TEXT preserving text, replacing selection, restoring cursor | WNV (unverified) |
| 33 | Clipboard fallback with Persian message | WNV |
| 34 | Target-field tracking; focus-moved → clipboard + notify | ND (stage 3) |
| 35 | Hide/disable bubble on password fields | WNV (unverified) |
| 36 | Permissions: RECORD_AUDIO; FGS/FGS_MICROPHONE/POST_NOTIFICATIONS | WNV |
| 37 | No INTERNET; CI check on merged manifest | DV — merged-manifest INTERNET check passed in CI run 52553050216 |
| 38 | Onboarding: mic, accessibility, restricted settings, Samsung battery | WNV |
| 39 | Settings: path, threads, idle timeout | WNV (idle timeout / threads not yet used by engine) |
| 40 | Diagnostics works without model: bubble test, mic level A/B, fixed sentence insert, device/ABI/RAM, load/decode times, event log with copy | WNV (load/decode times show "not loaded" — no engine yet) |
| 41 | Never log audio or recognized text | WNV (by construction; not reviewed further) |
| 42 | CI on push main + dispatch, concurrency cancel | WNV |
| 43 | Release signing from secrets; never print | WNV |
| 44 | Missing secrets → clearly labelled debug APK | DV — debug-signed fallback path ran in CI run 52553050216 (release signing path NOT run: no secrets) |
| 45 | Private-plan economy: caching, 3-day artifact retention | Partly — retention 3 days set; native cache not yet (stage 2) |
| 46 | Unit tests + lint in CI | DV — unit tests (EventLogTest) and lint passed in CI run 52553050216 |
| 47 | APK + SHA-256 uploaded | DV — APK + SHA-256 uploaded as artifact benevis-apk-debug (3-day retention) in CI run 52553050216 |
| 48 | APK size reported (<100 MB target) | Partly — artifact 5,144,726 bytes (zipped) in CI run 52553050216; raw APK size not reported yet |
| 49 | LICENSE, NOTICE, THIRD_PARTY_LICENSES, About screen | WNV — NOTICE and THIRD_PARTY_LICENSES rewritten with every file and origin; CI diff-checks the asset copies; ONNX Runtime full notices shipped in assets |
| 50 | Shenava license conflict stated in NOTICE | WNV — stated with the three conflicting sources; **owner decision ND** |
| 51 | Unit tests: text splicing, state machine, segment joining, cancel | ND (stage 4) |
| 52 | README Persian + English (Play Protect, restricted settings, Auto Blocker) | WNV |
| 53 | Phone acceptance (bubble, mic, insert in apps, 10-min speech, 3 s target, airplane mode/lock/call/rotation) | ND — owner verifies on phone (not verified) |
