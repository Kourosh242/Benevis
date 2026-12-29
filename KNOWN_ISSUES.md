# Known issues and doubts

Every item is open unless marked otherwise. Nothing has been run on a phone.

## Build and toolchain
- **Gradle is not runnable from the development sandbox** (Google Maven and services.gradle.org are blocked there). Build verification happens only in GitHub Actions. CI run 52553050216 is green for compile, unit tests, lint, manifest check and APK upload.
- **CI logs cannot be downloaded from the sandbox** (blob storage blocked). Failures are reported by a PR comment containing the log tail instead.
- **Two earlier CI runs failed** (AGP 9 rejected the separate Kotlin plugin; `commitText` return type). Both fixed in commits 535b3a3 and 982a4ce.
- **Kotlin API files compile** in CI but are not exercised yet. They are copied from sherpa-onnx v2.0.4** (`android/SherpaOnnxAar/.../com/k2fsa/sherpa/onnx/`): `OfflineRecognizer.kt`, `OfflineStream.kt`, `Vad.kt`, `FeatureConfig.kt`, `KaldiModelConfig.kt`, `QnnConfig.kt`, `HomophoneReplacerConfig.kt`. They may need trimming (for example, the large `getOfflineModelConfig` with QNN and other providers) if they fail to compile or lint.
- **Dependency versions** (core-ktx 1.16.0, appcompat 1.7.1, material 1.13.0, junit 4.13.2, test libs) were chosen without checking Google Maven metadata (not reachable). CI resolved them, so they exist.
- **ONNX Runtime SHA-256 is not pinned yet.** The file `onnxruntime-android-1.28.2.zip` (33,765,715 bytes, from csukuangfj/onnxruntime-libs) could not be downloaded from the sandbox (release-assets host blocked). Pin it in stage 2 from a CI download. Both ABIs use this same zip.
- **Gradle wrapper jar** was taken from the gradle/gradle v9.6.0 tag. `gradle-wrapper.jar` must match the official distribution; `gradle/actions/setup-gradle` validates it in CI.
- **NDK / Build Tools** are installed by `sdkmanager` on every CI run (no cache yet).

## Speech and engine (stage 2)
- **CI-verified:** sherpa-onnx builds for both ABIs from the pinned commit; ONNX Runtime zip passes its SHA-256; no espeak symbols; 16 KB alignment on arm64; both models pass SHA-256 and are in the APK (run 52570976287).
- **NOT verified:** the recognizer has never decoded any audio. Neither has the VAD. Nothing has run on a phone. Model load time and decode time are unknown. Recognition accuracy is not measured. The Rizeh card reports gold WER 12.11% and FLEURS-fa WER 14.45% (model author's numbers, not ours).
- **Dependency list (THIRD_PARTY_LICENSES B3)** is not confirmed: the shipped libraries are stripped, and the symbol scan found none of the Kaldi, OpenFst, websocket or asio names.
- The sherpa native build takes about 10 minutes per ABI on a runner. The cache skips it when the tag, NDK, ABI, flags and the build script are unchanged.
- Segment padding is 0.3 s of silence on each side (our code, not a sherpa option). Its effect on accuracy is unmeasured.
- The decode queue is not bounded. If decoding is slower than real time, queued segments stay in memory. Unmeasured on the phone.
- The 16 KB check uses `readelf` from binutils on the runner. It applies to arm64-v8a only, as the requirement says.
- The universal APK is 93,085,017 bytes, under the 100 MB target with little margin. Any new library or model will likely break the target.
- **Model license conflict (Shenava Rizeh)**: the owner states Apache-2.0. A third-party report (ava-negar issue #8) says cc-by-nc-4.0. The sherpa archive and Hugging Face sources were not conclusive. The owner decided not to contact the author. **The conflict is open.** Redistribution or commercial use needs a checked author statement first.

## Stage 4 review findings (open)
- `onScreenChanged` clamps using the bubble's measured size; before the first layout the size is 0, so the clamp may be loose once. Harmless but unverified.
- `EngineHolder` methods are `synchronized`. Native release from memory-pressure callbacks runs under the lock on the main thread. Short, but not measured.
- Preview releases are debug-signed. Installing a new preview over an old one needs the same signature; keep the same debug key (CI always uses the default debug key) or uninstall first.
- The universal APK is about 93 MB. Per-ABI APKs roughly halve that; both are checked in CI.

## Stage 3 (dictation, bubble, screens) — NOT run on a phone
- Everything below is unverified on the phone. CI shows only that the code compiles, lints and passes unit tests.
- Path B must be started from Settings (a visible screen). The bubble refuses to record in path B if the service is not running.
- Focus check compares window id, view-id name and class name. Two fields with the same id and class in the same window are treated as one field.
- Segment queue is not bounded. If decoding is slower than speech, memory grows. Measure on the phone.
- Silence detection: 3 s of all-zero samples means "microphone not available". A muted mic that returns noise is not caught.
- Thread-count changes apply the next time the model loads (after an idle release).
- A system "interrupt" of the accessibility service does not stop a dictation.
- The bubble stays while recording or processing even if the keyboard closes. It hides on a password field and aborts the dictation.
- Settings screen does not yet show the path-B notification text next to the switch.

## Accessibility and bubble
- The bubble and keyboard detection are only partly implemented. Keyboard detection uses `TYPE_INPUT_METHOD` windows; it is unverified on the phone.
- `isEnabled()` reads `ENABLED_ACCESSIBILITY_SERVICES`; on some Samsung builds the restricted-settings block may make this false even when the service is listed. Unverified.
- Text insertion: API 33+ uses `getInputMethod().getCurrentInputConnection().commitText(text, 1, null)` (compiles; behaviour unverified). API 29–32 uses `ACTION_SET_TEXT`; the cursor logic is unverified in real apps (Telegram, WhatsApp, Chrome, notes).
- Password fields: detection uses `isPassword` and input-type flags. Unverified on Samsung keyboards.

## Audio
- Path A (`AudioRecord` from the accessibility service) is **unverified** on the test phone. Path B (foreground microphone service) is written but unverified. Path B's foreground-service start depends on the activity being visible.
- Silent-capture detection uses "all-zero buffers for ~3 s". A real silent room is not all-zero (there is noise), so the detector may miss a blocked mic that returns noise; unverified.

## Privacy and logging
- The event log never records audio or recognized text, but it does record timestamps, sizes and state changes. Review before sharing a copied log.

## Not in MVP (deliberately)
- Shenava Koochik, live partial text, history, personal dictionary, number formatting, F-Droid.

## Licensing (open items)
- **Speech model license is unresolved.** Shenava Rizeh: the owner states Apache-2.0. A third-party report (www1saeed/ava-negar, issue #8) says cc-by-nc-4.0. The author was not contacted (owner instruction). Benevis uses the model under the owner's statement. Resolve before any redistribution or commercial use.
- **Apache-2.0 covers only the code.** The model and each bundled native library keep their own licenses (see THIRD_PARTY_LICENSES). Apache-2.0 alone is not enough for the APK.
- **Native dependencies are not yet confirmed as linked.** sherpa-onnx's CMake fetches about 12 libraries (Kaldi-derived, OpenFst, utf8proc, kissfft, simple-sentencepiece, hclust-cpp, json, asio, websocketpp). Stage 2 must check which end up in libsherpa-onnx-jni.so and update the list. websocketpp's license was not checked. The NDK libc++ license is expected, not verified.
- **ONNX Runtime's full notices** (licenses/onnxruntime/ThirdPartyNotices.txt, shipped in assets) list components such as Intel MKL and MPL-2.0 code that may not be in the Android library. Confirm the subset in stage 2.
- **Copyright holder** in NOTICE is "kourosh", as the owner specified.
- Android system icons (android.R.drawable) are referenced, not bundled.
