# Known issues and doubts

Every item is open unless marked otherwise. Nothing has been run on a phone.

## Build and toolchain
- **Stage 1 has not produced a verified green CI run yet.** The Gradle build has never been executed in this sandbox: Google Maven (`dl.google.com`, `maven.google.com`) is not reachable from it, so the build can only be verified in GitHub Actions.
- **Kotlin API files are copied from sherpa-onnx v2.0.4** (`android/SherpaOnnxAar/.../com/k2fsa/sherpa/onnx/`): `OfflineRecognizer.kt`, `OfflineStream.kt`, `Vad.kt`, `FeatureConfig.kt`, `KaldiModelConfig.kt`, `QnnConfig.kt`, `HomophoneReplacerConfig.kt`. They may need trimming (for example, the large `getOfflineModelConfig` with QNN and other providers) if they fail to compile or lint.
- **Kotlin version choice**: 2.2.21 is used. It is not pinned to an official compatibility table for AGP 9.4.0 in this repo yet; check if the build complains.
- **ONNX Runtime SHA-256 is not pinned yet.** The file `onnxruntime-android-1.28.2.zip` (33,765,715 bytes, from csukuangfj/onnxruntime-libs) could not be downloaded from the sandbox (release-assets host blocked). Pin it in stage 2 from a CI download. Both ABIs use this same zip.
- **Gradle wrapper jar** was taken from the gradle/gradle v9.6.0 tag. `gradle-wrapper.jar` must match the official distribution; `gradle/actions/setup-gradle` validates it in CI.
- **NDK / Build Tools** are installed by `sdkmanager` on every CI run (no cache yet).

## Speech and engine (not implemented in stage 1)
- The sherpa-onnx native build, the model packaging and the recognizer pipeline are not present yet (stage 2). No native libraries are built.
- **Model license conflict (Shenava Rizeh)**: the sherpa-onnx archive README says CC BY-NC 4.0; the Hugging Face card says Apache-2.0. Benevis treats it as CC BY-NC 4.0 (non-commercial). This affects whether the APK may be redistributed as free/open-source software with this model. **Decision needed from the project owner before any public release.**

## Accessibility and bubble
- The bubble and keyboard detection are only partly implemented. Keyboard detection uses `TYPE_INPUT_METHOD` windows; it is unverified on the phone.
- The bubble's mic button currently shows a "model failed to load" message: recording is not implemented yet (stage 3).
- "Keyboard closes during recording" behavior is not implemented (stage 3).
- `isEnabled()` reads `ENABLED_ACCESSIBILITY_SERVICES`; on some Samsung builds the restricted-settings block may make this false even when the service is listed. Unverified.
- Text insertion: API 33+ uses `getInputMethod().getCurrentInputConnection().commitText` (not implemented as a separate path for the API 33 check; code path exists but is unverified). API 29–32 uses `ACTION_SET_TEXT`; the cursor logic is unverified in real apps (Telegram, WhatsApp, Chrome, notes).
- Password fields: detection uses `isPassword` and input-type flags. Unverified on Samsung keyboards.

## Audio
- Path A (`AudioRecord` from the accessibility service) is **unverified** on the test phone. Path B (foreground microphone service) is written but unverified. Path B's foreground-service start depends on the activity being visible.
- Silent-capture detection uses "all-zero buffers for ~3 s". A real silent room is not all-zero (there is noise), so the detector may miss a blocked mic that returns noise; unverified.

## Privacy and logging
- The event log never records audio or recognized text, but it does record timestamps, sizes and state changes. Review before sharing a copied log.
- The NOTICE file names the copyright holder as "Kourosh242" (taken from the GitHub account). Confirm the legal name before publishing.

## Not in MVP (deliberately)
- Shenava Koochik, live partial text, history, personal dictionary, number formatting, F-Droid.
