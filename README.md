# Benevis (بنویس)

Offline Persian voice typing for Android.

A small floating bubble appears next to the on-screen keyboard. Tap it, speak
Persian, then press the tick to insert the text or the cross to cancel. All
recognition runs on the device. The app does not request the `INTERNET`
permission and does not send audio or text anywhere.

> **Status: early development.** The app shell, accessibility bubble, Diagnostics
> screen and CI are in place. The speech engine is not integrated yet, so the
> app cannot transcribe speech. See [HANDOFF.md](HANDOFF.md) for the current state.

---

## Features (planned for the first release)

- Floating bubble next to the keyboard, draggable, remembers its position.
- Recording with a live level indicator; tick inserts, cross cancels.
- Text goes into the focused field, including in the middle of existing text.
- No word or time limit; long speech is split into segments and recognized while recording.
- Works without network access.
- Persian interface by default, with English strings.

## Requirements

- Android 10 or newer (minSdk 29).
- Microphone permission.
- The Benevis accessibility service (used only to show the bubble and insert text).
- On Android 13 and newer, sideloaded apps may need **Allow restricted settings** before the accessibility service can be enabled.

## Installation

### From a CI build

1. Open the latest successful run of the *Android build* workflow and download the
   APK artifact.
2. Verify the file against the `.sha256` file included in the artifact:
   ```
   sha256sum benevis-*.apk
   ```
3. Copy the APK to the phone and install it. Allow installation from your file manager
   when Android asks.
4. Open Benevis and follow the setup screens.

### Install warnings

- **Google Play Protect** may warn that an app is from an unknown developer. Benevis
  is not on Google Play. If you trust the build, choose *Install anyway*. The app has
  no `INTERNET` permission, and you can check the manifest in this repository.
- **Restricted settings (Android 13+):** Settings → Apps → Benevis → three-dot menu →
  *Allow restricted settings*. Then enable the accessibility service.
- **Samsung Auto Blocker** can block installation or enabling. Turn it off in
  Settings → Security and privacy → Auto Blocker, install and enable Benevis, then turn it back on.
- **Samsung battery:** Settings → Battery → Background usage limits → Never sleeping
  apps → add Benevis, so the system does not stop the service.

## نصب (فارسی)

۱. آخرین اجرای موفق workflow با نام *Android build* را باز کنید و فایل APK را از بخش Artifacts دانلود کنید.
۲. با فایل `.sha256` درستی APK را بررسی کنید.
۳. APK را روی گوشی کپی و نصب کنید. اگر اندروید اجازهٔ نصب از مدیر فایل را خواست، آن را بدهید.
۴. بنویس را باز کنید و مراحل راه‌اندازی را دنبال کنید.

**هشدار Play Protect:** چون بنویس از Google Play نصب نمی‌شود، Play Protect ممکن است هشدار دهد. اگر به فایل اعتماد دارید، «نصب در هر صورت» را انتخاب کنید. برنامه هیچ اجازهٔ اینترنت ندارد.

**تنظیمات محدود (اندروید ۱۳ به بعد):** تنظیمات ← برنامه‌ها ← بنویس ← منوی سه‌نقطه ← *اجازهٔ تنظیمات محدود*، سپس سرویس دسترسی را فعال کنید.

**Auto Blocker سامسونگ:** اگر نصب یا فعال‌سازی مسدود شد، Auto Blocker را از تنظیمات ← امنیت و حریم خصوصی خاموش کنید، بنویس را نصب و فعال کنید، و دوباره روشن کنید.

**باتری سامسونگ:** تنظیمات ← باتری ← محدودیت‌های مصرف پس‌زمینه ← برنامه‌های همیشه فعال ← بنویس را اضافه کنید.

---

## Building

The project builds in GitHub Actions. You can also build locally with JDK 17 and the Android SDK
(Build Tools 36.0.0, platform android-36, NDK 28.2.13676358):

```
./gradlew testDebugUnitTest lint assembleDebug
```

The CI workflow (`.github/workflows/android.yml`) runs unit tests, lint, a check that the
merged manifest has no `INTERNET` permission, a check that the license copies match their
sources, and builds the APK with its SHA-256.

### Release signing

Release builds are signed when these GitHub Actions secrets exist:

| Secret | Contents |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | Base64 of the `.jks` keystore file |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_KEY_ALIAS` | Key alias |
| `SIGNING_KEY_PASSWORD` | Key password |

Without them, CI builds a debug-signed APK and names it so.

**Creating a keystore on Windows 10:**

1. Install a JDK 17 (for example Eclipse Temurin) and open Command Prompt in its `bin` folder.
2. Create the keystore and choose strong passwords:
   ```
   keytool -genkeypair -v -keystore benevis-release.jks -alias benevis -keyalg RSA -keysize 4096 -validity 10000
   ```
3. Encode it in PowerShell:
   ```
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("benevis-release.jks")) | Set-Content -NoNewline benevis-release.b64
   ```
4. In the repository, go to *Settings → Secrets and variables → Actions* and add the four secrets above.
   Paste the full contents of `benevis-release.b64` into `SIGNING_KEYSTORE_BASE64`.
5. Store the `.jks` file and the passwords in a safe place. You cannot publish updates
   signed with a different key. Delete the `.b64` file afterwards.

Never commit keystores, passwords or model files.

## Technology

| Part | Technology |
|---|---|
| App code | Kotlin (compiled by AGP's built-in Kotlin support) |
| UI | Android Views with XML layouts (no Compose) |
| Build | Gradle 9.6.0 wrapper, Android Gradle Plugin 9.4.0, Gradle Kotlin DSL (`*.gradle.kts`) |
| Speech engine | [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) v2.0.4, C/C++ core built from source in CI with the Android NDK. The app uses its Kotlin API. |
| Inference runtime | ONNX Runtime 1.28.2 |
| Voice activity detection | Silero VAD (ONNX) |
| CI | GitHub Actions (YAML and shell) |

No Java is written for the app itself.

## Project layout

```
app/src/main/java/io/github/kourosh242/benevis/   app code (Kotlin)
app/src/main/java/com/k2fsa/sherpa/onnx/           sherpa-onnx Kotlin API (copied, Apache-2.0)
app/src/main/res/                                  layouts, strings (fa, en), icons
app/src/main/assets/                               NOTICE, THIRD_PARTY_LICENSES, LICENSE copies
licenses/                                          full third-party notices
design/                                            source artwork for the icon
.github/workflows/android.yml                      CI
```

Key classes:

- `BenevisAccessibilityService`: main component, shows the bubble when the keyboard is open.
- `BubbleController`: the bubble view and its states.
- `TextInserter`: inserts text by Android version, with a clipboard fallback.
- `AudioRecorder`: 16 kHz mono capture, converted to float samples. Audio is never written to disk.
- `MicForegroundService`: fallback recording path that runs as a foreground service.
- `DiagnosticsActivity`: device information, microphone test, test insertion and an event log.

## Privacy

- No `INTERNET` permission. CI fails if it appears in the merged manifest.
- Audio is held in memory only and discarded after recognition.
- The event log records states and timings. It never records audio or recognized text.

## Licenses

- Benevis source code: Apache License 2.0 (see [LICENSE](LICENSE)).
- Speech model, third-party libraries and their attributions: see [NOTICE](NOTICE) and
  [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES). These are also shown in the About screen.
- Apache-2.0 covers only the Benevis source code. The speech model and the native
  libraries keep their own licenses.

## Contributing and issues

Known problems and open decisions are listed in [KNOWN_ISSUES.md](KNOWN_ISSUES.md).
Architecture notes, build details and the requirement status are in [HANDOFF.md](HANDOFF.md).
