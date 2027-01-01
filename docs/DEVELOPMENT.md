# Development

## Toolchain

JDK 17 · Gradle 9.6.0 (wrapper) · AGP 9.4.0 with built-in Kotlin · Build Tools 36.0.0 · NDK 28.2.13676358 · compile/target SDK 36 · minSdk 29. Views, no Compose.

## Build

Native libraries and models are not committed. CI (`.github/workflows/ci.yml`) is the reference build: `native` → `build` → `publish` (on a push to `main`, a normal GitHub release with debug APKs).

To build locally (Linux, Android SDK and NDK installed):

```bash
export ANDROID_NDK="$ANDROID_HOME/ndk/28.2.13676358"
scripts/build-native.sh arm64-v8a
scripts/build-native.sh armeabi-v7a
for abi in arm64-v8a armeabi-v7a; do
  mkdir -p app/src/main/jniLibs/$abi
  cp native-out/$abi/*.so app/src/main/jniLibs/$abi/
done
scripts/fetch-models.sh
./gradlew testDebugUnitTest lint assembleDebug
```

Versions and checksums are pinned in `native/versions.env`.

## Debug-only builds

There is no release build type and no release key configuration. The debug build type keeps `applicationIdSuffix = ".debug"` (with `versionName` 1.0.0 and `versionCode` 1 for the first release), and CI runs `./gradlew testDebugUnitTest lint` and then builds `benevis-DEBUG-*.apk` with `assembleDebug`.

## Code map (`app/src/main/java/io/github/kourosh242/benevis`)

| File | Role |
|---|---|
| `BenevisAccessibilityService` | Keyboard detection, password hiding, owns the bubble |
| `BubbleController` | Floating overlay and its states |
| `Dictation` | One dictation from tap to insert or cancel |
| `AudioRecorder`, `MicForegroundService` | Recording path A and path B |
| `speech/AudioRelay` | Holds audio until the model is ready |
| `speech/DictationSession` | VAD segments decoded in order |
| `speech/EngineHolder`, `Recognition` | Model loading and release |
| `speech/SherpaRizehEngine` | Shenava Rizeh v1.6 and Silero VAD |
| `TextInserter`, `TextSplice`, `PersianText` | Insertion and Persian cleanup |
| `HistoryStore`, `History` | Saved dictations |
| `update/` | The only network code |
| `com/k2fsa/sherpa/onnx/` | sherpa-onnx Kotlin API (keep the package; JNI depends on it) |

## Rules

- No network code outside `update/`.
- Never log audio or recognized text.
- Release assets are named `benevis-DEBUG-<universal|arm64-v8a|armeabi-v7a>.apk`, each with a `.sha256`, attached to a normal (not pre-release) GitHub release tagged `v<versionName>` and published only on a push to `main`.
- `NOTICE`, `LICENSE`, `THIRD_PARTY_LICENSES` and their copies in `app/src/main/assets` must stay identical.
- Design: calm and plain; the status dot is the single accent; 4 dp grid.
