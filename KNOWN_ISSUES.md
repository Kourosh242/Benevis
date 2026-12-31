# Known issues (version 0.0.1)

## Not verified
- **The app has not been run on a phone.** Bubble, keyboard detection, microphone paths A and B,
  text insertion (both Android version paths) and password-field hiding are unverified.
- The 0.0.1 sources have not been built into an APK since the last fixes. They were compiled
  against the Android 35 API jar with stand-ins for AndroidX, and the JVM tests passed.
  Lint has not run on them.
- Recognition was tried on a computer with the pinned model and the archive's two test files
  (not through the app). Accuracy, load time and speed on a phone are unknown.

- The update check (General settings > Check for updates) has not been run against GitHub or on a phone. Its download, checksum, signature and install steps need a release-signed build on a phone to test.

## License
- **The speech model (Shenava Rizeh v1.6) is GPL-3.0-or-later.** The model card and the export's LICENSE file say so. Resolved by the owner's decision: Benevis is GPL-3.0-or-later too (not Apache-2.0). The conflict is kept on record in NOTICE, section 1. Remaining: the model's Ganjoor audio source has no stated license (see NOTICE, section 1).
- Shenava Rizeh v1.6 `tokens.txt` SHA-256 (`RIZEH_TOKENS_SHA256` in native/versions.env) was taken from a CI download of the pinned revision `e0041d6`, because the sandbox cannot reach huggingface.co. It is trust on first use, not checked against a second source. Check it against a second download before a release.
- Persian KenLM (optional LM): not implemented. The sherpa-onnx Kotlin API in this project has no LM config, and the v1.6 KenLM fusion exists only in the tinyasr engine (GPL-3.0). See HANDOFF.
- Text processing (PersianText): covered by unit tests only; not checked on a phone.
- The linked list of native dependencies (THIRD_PARTY_LICENSES B3) is not confirmed: the
  libraries are stripped. The websocketpp license was not checked.

## Behaviour and limits
- The decode queue is not bounded. If decoding is slower than speech, memory grows.
- On the computer test, splitting by VAD gave a different transcript from decoding a noisy
  file in one piece. Measure on real speech before tuning the VAD.
- Silence detection needs about 3 s of all-zero samples. A muted microphone that returns noise
  is not detected.
- If an app recreates a text field while you dictate, the text goes to the clipboard.
- A system "interrupt" of the accessibility service does not stop a dictation.
- Thread-count changes apply at the next model load.

## Screens
- The redesigned screens and bubble have not been seen on a device or emulator.
- The app follows the system language: English on an English phone, Persian otherwise.

## Build
- NDK and Build Tools are installed on every CI run (no cache).
- Preview releases are debug-signed. Installing over an older preview needs the same key.
- The universal APK was 114,246,003 bytes in the PR #2 build report (the 93 MB figure is out of date).
- Update check limits: GitHub anonymous API allows 60 requests per hour per IP. The check reads the newest 30 releases only. If none has an APK for this build's ABI, it reports "no release".

## Reviewed: feed and cancel (DictationSession)

- Feed, finish and cancel take the same `feedLock`, so a segment cannot be submitted after cancel. A decode that ends late sees `cancelled` and drops its result.
- A JVM stress test (`cancelRacingFeedNeverThrowsOrDelivers`) runs feeding and cancel on two threads. It runs in CI. It is not a proof, and it has not been run on a phone.

