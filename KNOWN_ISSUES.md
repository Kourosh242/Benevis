# Known issues (version 0.0.1)

## Not verified
- **The app has not been run on a phone.** Bubble, keyboard detection, microphone paths A and B,
  text insertion (both Android version paths) and password-field hiding are unverified.
- The 0.0.1 sources have not been built into an APK since the last fixes. They were compiled
  against the Android 35 API jar with stand-ins for AndroidX, and the JVM tests passed.
  Lint has not run on them.
- Recognition was tried on a computer with the pinned model and the archive's two test files
  (not through the app). Accuracy, load time and speed on a phone are unknown.

## License
- **The speech model (Shenava Rizeh v1.6) is GPL-3.0-or-later.** The model card and the export's LICENSE file say so. This conflicts with Benevis (Apache-2.0) and with the owner's earlier statement. Undecided. See NOTICE, section 1. Release APKs must not be published until it is decided (options: keep GPL-3.0 for the whole APK, ask the author for another license, or use a different model).
- Shenava Rizeh v1.6 `tokens.txt` has no pinned SHA-256 yet (`RIZEH_TOKENS_SHA256` in native/versions.env is empty). `scripts/fetch-models.sh` fails until it is set. The file is not LFS, so its hash must be taken from a downloaded copy.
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
- The language strings in resources are unused: the app follows the system language.

## Build
- The universal APK is about 93 MB (target under 100 MB).
- NDK and Build Tools are installed on every CI run (no cache).
- Preview releases are debug-signed. Installing over an older preview needs the same key.
- The event log holds timestamps and state changes. Review it before sharing.
