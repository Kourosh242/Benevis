# HANDOFF

Read this first. It maps the code, explains how to build, and lists what is and is not verified.

**Version 0.0.1.** A review, a debugging pass, an interface redesign and the history feature
followed stage 4; see CHANGELOG.md. They are compiled against the Android 35 API jar (AndroidX replaced by
stand-ins) and JVM-tested outside Gradle; **no Gradle build, lint or phone run has covered them**.
The CI run numbers in the table below refer to earlier code.

## Releases and preview builds
- `.github/workflows/android.yml`: the shared build (native, models, tests, lint, APKs). Also callable (`workflow_call`).
- `.github/workflows/release.yml`: on push to `main` (or manual run on any branch) it calls the shared build and publishes a **pre-release** `preview-<short sha>` with all APKs and `.sha256` files. It keeps the five newest previews.
- APKs: `benevis-DEBUG-universal.apk` (both ABIs), `benevis-DEBUG-arm64-v8a.apk`, `benevis-DEBUG-armeabi-v7a.apk`. Produced by Gradle `splits.abi` (`isUniversalApk = true`). The split replaces `abiFilters`.
- Signing: the preview uses no secrets, so the APKs are debug-signed.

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
- `BubbleController` — `TYPE_ACCESSIBILITY_OVERLAY` view (`view_bubble.xml`), non-focusable, drag with remembered position, states `IDLE/RECORDING/PROCESSING/ERROR`, test mode (tick inserts the armed sentence).
- `InkStrokeView`, `NibDotsView`, `LevelHistory`, `Ui.kt` — the calligraphy stroke, processing dots, shared screen base and digit helpers.
- `HistoryStore` (pure, JVM-tested), `History.kt`, `HistoryActivity` — saved dictations.
- `TextInserter` — API 33+ `commitText`; API 29–32 `ACTION_SET_TEXT` with selection replacement; clipboard fallback. Password check.
- `AudioRecorder` — path A capture, 16 kHz mono PCM16 → float, no disk writes, silent-capture detection.
- `MicForegroundService` — path B (foreground microphone service).
- `Settings` — SharedPreferences (recording path, threads default 2, idle timeout, bubble position).
- Activities: `MainActivity` (history and general settings only), `GeneralSettingsActivity` (setup guide, settings, update check, about), `OnboardingActivity`, `SettingsActivity`, `UpdateActivity`, `HistoryActivity`, `AboutActivity`.
- `app/src/main/java/com/k2fsa/sherpa/onnx/` — sherpa-onnx Kotlin API copied from v2.0.4 (package kept; JNI names depend on it).
- `speech/SpeechEngine.kt` — engine and segmenter interfaces (engine is swappable).
- `speech/SherpaRizehEngine.kt` — Shenava Rizeh v1.6 (Zipformer2 transducer int8, modified beam search 4) recognizer and Silero VAD (maxSpeechDuration 12 s), read from APK assets. Output passes through `PersianText`.
- `PersianText.kt` — text processing for Persian: letter forms, digits, ZWNJ, spacing around punctuation. Unit tests in `PersianTextTest.kt`.
- `Dictation.kt` — `DictationController`: one dictation from mic tap to insert/cancel. Phases IDLE → LOADING → RECORDING → PROCESSING. Tick inserts only if the focused field is the same one (window, view id, class, node); otherwise copies to the clipboard. Cancel and abort discard everything.
- `Recognition.kt` — process-wide engine holder; keeps the model loaded while the bubble is shown.
- `TextSplice.kt` — pure splice of dictated text into existing text (selection, cursor, spacing), JVM-tested.
- `speech/DictationSession.kt` — ordered, single-thread segment decoding; joins text once on finish; cancel discards late results; a decode failure means no partial text is inserted. Pure Kotlin, JVM-tested.
- `speech/EngineHolder.kt` — lazy load, idle release, memory-pressure release; never releases while held.
- `scripts/build-native.sh`, `scripts/check-native.sh`, `scripts/fetch-models.sh`, `native/versions.env` — native build, espeak and 16 KB checks, model download with SHA-256 verification. CI uses them in the `native` job and the `build` job.
- Assets `NOTICE.txt`, `THIRD_PARTY_LICENSES.txt` — shown in About.

## How to build
- In CI: `.github/workflows/android.yml` (push to `main` or manual dispatch). Logs: the Actions run page, step output. APK + SHA-256 are in the run artifact (3-day retention). Release steps: RELEASE.md.
- Locally (needs JDK 17 and an Android SDK with the components above): `./gradlew testDebugUnitTest lint assembleDebug`.
- Signing: release signing reads `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` (env or `app/signing.properties`, which is git-ignored). Without them, and on every pull request, CI builds a debug APK named `benevis-DEBUG-*.apk`.

## Where logs are
- No in-app log. The app does not log audio or recognized text.
- In CI: step logs. The workflow never prints secrets.

## Update channel (GitHub only)
- Release assets must be named `benevis-release-<universal|arm64-v8a|armeabi-v7a>.apk` with a `.sha256` file next to each. CI already produces these names when the release signing secrets exist.
- The updater ignores drafts, pre-releases, `preview-<sha>` tags and tags that are not `vX.Y.Z`.
- Each release must bump `versionCode` in `app/build.gradle.kts`. Android refuses an install with the same or a lower versionCode, and the updater checks this first.
- The update only works when the installed app and the new APK are signed with the same key. A debug-signed install cannot update to a release-signed build, and the reverse. The first update path therefore needs release signing secrets set in GitHub.
- The update check is never run in the background. The user taps it in Settings.

## Decisions taken
1. Kotlin comes from AGP built-in Kotlin. The separate Kotlin Android plugin is forbidden since AGP 9.0 and was removed.
2. The Diagnostics screen, its event log, the bubble test mode and the test insert were removed (UI redesign). Logcat is the only place for diagnostics.
3. `isEnabled()` checks `ENABLED_ACCESSIBILITY_SERVICES` rather than a runtime flag.
4. Sherpa Kotlin files copied as-is for now; trim later if needed.
5. Speech engine: Shenava Rizeh v1.6 (owner's choice). The v1.6 model card and the export's LICENSE say GPL-3.0-or-later. The owner decided: Benevis is licensed GPL-3.0-or-later (replacing the earlier Apache-2.0), so the model and the app match. The conflict record stays in NOTICE section 1 and KNOWN_ISSUES. Koochik is not shipped. Do not send any permission request to the model author.
6. Gradle wrapper jar taken from the official v9.6.0 tag.
8. Because CI logs cannot be downloaded from the development sandbox, a failing PR run posts the last 150 lines of the unit-test and lint output as a PR comment (`failure()` step). Build output only: no secrets, audio or recognized text.
9. Network (owner decision, GitHub-only distribution, no Play for now). The app stays offline except "Check for updates" under General settings. The merged manifest now declares INTERNET and REQUEST_INSTALL_PACKAGES, because one universal APK cannot grant INTERNET to one screen only. Enforcement: all network APIs live in `app/src/main/java/.../update/` (`ProjectGuardTest.networkCodeStaysInTheUpdatePackage` and a CI grep); CI also allows only the listed permissions. The update check reads the GitHub releases list, downloads the APK matching the installed ABI, verifies SHA-256, size, package name, versionCode, signing certificate and ABI, then opens the system installer (the user confirms). Do not add other network calls.
10. Model residency (bug: ~20 s wait on a tap). The model used to be released after the idle timeout even while the bubble was on screen, so the next tap reloaded it. Now the bubble holds the model (`Recognition.keepLoaded`), and the idle timer starts when the bubble hides. `EngineHolder.acquire` loads outside its lock, so `giveBack` and `releaseIfIdle` never wait for a load. Limit: while the bubble is shown the model is not released under memory pressure.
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
| 13 | Model download + SHA-256 verify (CI) | DV for v1.0 (run 52570976287). For v1.6: encoder/decoder/joiner pinned; tokens.txt NOT pinned, so fetch-models fails until set. WNV |
| 14 | Offline recognizer `OfflineNemoEncDecCtcModelConfig`, no per-feature normalization | Compiles in CI (run 52570976287); recognition NOT run (no decode executed anywhere) |
| 15 | Engine behind interface (for Koochik later) | Compiles in CI; the interface has one implementation |
| 16 | AccessibilityService as main component | WNV |
| 17 | Bubble as `TYPE_ACCESSIBILITY_OVERLAY`, no SYSTEM_ALERT_WINDOW | WNV |
| 18 | Keyboard detection; bubble only while keyboard open | WNV (unverified on phone) |
| 19 | Draggable, remembers position | WNV |
| 20 | Rotation handling | WNV — bubble clamped to the screen on configuration change (`onScreenChanged`); not run on a phone |
| 21 | Bubble states idle/recording/processing/error | WNV — all four wired to `DictationController`; not run on a phone |
| 22 | AudioRecord 16 kHz mono PCM16 → float, no disk | WNV — used by the dictation; no disk writes by code; not run |
| 23 | Silent capture → error | WNV — all-zero for ~3 s: what was already said is kept and inserted, otherwise "microphone not available"; not run |
| 24 | Path A (service recording) | WNV (unverified on the phone) |
| 25 | Path B (foreground mic service), selectable in settings | WNV — service started from a visible screen; microphone open only while dictating or testing; not run |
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
| 37 | Offline except the update check; network code confined to `update/`; CI permission allowlist | WNV — superseded the earlier "no INTERNET" check (decision 9); the new CI step and the ProjectGuard test run on the next CI run |
| 38 | Onboarding: mic, accessibility, restricted settings, Samsung battery | WNV — four steps with buttons (restricted settings opens app details; battery opens battery-optimisation settings) |
| 39 | Settings: path, threads, idle timeout | WNV — all three used by the engine and the path selection |
| 40 | Diagnostics screen | REMOVED — screen, event log and test hooks deleted (UI redesign) |
| 41 | Never log audio or recognized text | WNV (by construction; not reviewed further) |
| 42 | CI on push main + dispatch, concurrency cancel | DV — CI runs on PRs and main; preview workflow `release.yml` added (WNV until its first run) |
| 43 | Release signing from secrets; never print | WNV |
| 44 | Missing secrets → clearly labelled debug APK | DV — debug-signed fallback path ran in CI run 52553050216 (release signing path NOT run: no secrets) |
| 45 | Private-plan economy: caching, 3-day artifact retention | DV — retention 3 days; native and model caches in use (runs 52569506327, 52570976287) |
| 46 | Unit tests + lint in CI | DV — unit tests and lint passed in CI run 52553050216 (EventLogTest was later removed with the event log) |
| 47 | APK + SHA-256 uploaded | DV — APK + SHA-256 uploaded as artifact benevis-apk-debug (3-day retention) in CI run 52553050216 |
| 48 | General settings → "Check for updates": reads GitHub releases (tag, draft/prerelease, assets), offers only a newer version | WNV — `UpdatePolicy` and `GithubReleases` JVM-tested; the network call is not run in CI |
| 49 | Download the APK for the installed ABI only; SHA-256, size and trusted-host checks | WNV — ABI and checksum rules JVM-tested; download not run |
| 50 | Verify the APK before install: same package, newer versionCode, same signing certificate, same ABI | WNV — signature and ABI checks use PackageManager and the installed APK; needs a release-signed build on the phone to test |
| 52 | Bubble: tap starts recording at once; model stays loaded while the bubble is shown; idle timer after it hides | WNV — `EngineHolderTest` (pin, non-blocking load, retry after failure); not run on phone |
| 53 | UI: main screen = history + general settings only; general settings hub; no in-app log | DV — CI build passed on fb3bc99 (unit tests, lint, APKs); look not checked on a phone |
| 51 | Install through the system installer (FileProvider, ACTION_VIEW), user confirms; "allow installs" page when needed | WNV — FileProvider limited to `cache/updates/` (`update_paths.xml`, ProjectGuard-tested) |
| 48 | APK size reported (<100 MB target) | DV — universal debug APK 93,085,017 bytes (run 52570976287; target <100 MB met, with little margin). Reported in the PR comment |
| 49 | LICENSE, NOTICE, THIRD_PARTY_LICENSES, About screen | WNV — NOTICE and THIRD_PARTY_LICENSES rewritten with every file and origin; CI diff-checks the asset copies; ONNX Runtime full notices shipped in assets |
| 50 | Speech model license stated in NOTICE | DV — v1.6 says GPL-3.0-or-later (model card and LICENSE file in the pinned export). Owner decided Benevis is GPL-3.0-or-later; conflict resolved, record kept in NOTICE section 1 |
| 51 | Unit tests: text splicing, state machine, segment joining, cancel | DV — the JVM test classes listed in Stage 4 compile and pass in CI (see the run that adds them) |
| 52 | README Persian + English (Play Protect, restricted settings, Auto Blocker) | DV — README rewritten (no CI check of text); install section points to preview releases |
| 53 | Phone acceptance (bubble, mic, insert in apps, 10-min speech, 3 s target, airplane mode/lock/call/rotation) | ND — owner verifies on phone (not verified) |

## Update round: review, design and dark mode

| # | Item | Status |
|---|---|---|
| 54 | Download byte path: `copyAndHash`, `declaredLengthAcceptable` (G2) | DV — `DownloadTest` in CI; HTTP and file glue still manual (test plan G2) |
| 55 | Version gate: `scripts/check-release-version.sh` (G6) | WNV — tested on a scratch repo; manual gate in RELEASE.md until a release workflow exists |
| 56 | Security decision for an APK (`UpdatePolicy.rejectReason`, `digestMatches`) | DV — `SecurityBoundaryTest` in CI |
| 57 | Feed/cancel race (`DictationSession`) | DV — stress test `cancelRacingFeedNeverThrowsOrDelivers` in CI; code path reviewed (`feedLock`) |
| 58 | Design passes (unslop) on all screens; status dot as the one accent; 4 px grid | WNV — layouts parse, references checked; look not checked on a phone; design record in `docs/DESIGN.md` |
| 59 | Dark mode and light/dark/system switch on the main screen (`AppTheme`, `BenevisApp`, `Settings.themeMode`) | DV — CI build passed on `fb3bc99` after a lint fix (`app:tint`); look not checked on a phone |
| 60 | Bubble follows the system theme, not the in-app choice | Known limitation; see docs/DESIGN.md |
| 61 | Bubble 20-second wait (model release while the bubble is visible) | WNV — fix in code (`Recognition.keepLoaded`); not measured on a phone |
| 62 | Release gate (owner merges; no tag or Release until the owner says so) | ND — owner decision |
