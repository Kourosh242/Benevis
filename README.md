<p align="center">
  <img src="design/icon/benevis-icon-1024.png" width="128" alt="آیکون بنویس">
</p>

<h1 align="center">بنویس · Benevis</h1>

<p align="center">
  تایپ صوتی فارسی برای اندروید، کاملاً آفلاین ✏️<br>
  Offline Persian voice typing for Android ✏️
</p>

<p align="center">
  <a href="LICENSE"><img alt="Apache-2.0" src="https://img.shields.io/badge/code-Apache--2.0-blue"></a>
  <img alt="minSdk 29" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <img alt="No INTERNET" src="https://img.shields.io/badge/INTERNET-not%20requested-critical">
</p>

---

## 🇮🇷 فارسی

**بنویس** یک دکمهٔ شناور کنار صفحه‌کلید نشان می‌دهد. روی آن بزنید، فارسی بگویید، و با ✔️ متن را در کادر می‌نویسید یا با ✖️ لغو می‌کنید. همهٔ تشخیص گفتار روی خود گوشی انجام می‌شود. برنامه اینترنت ندارد و صدا را هیچ‌جا ذخیره یا ارسال نمی‌کند.

> **نسخهٔ 0.0.1 (آزمایشی).** ضبط، تشخیص گفتار و درج متن پیاده‌سازی شده‌اند. موتور و تنظیمات VAD روی کامپیوتر با همان مدل امتحان شده‌اند، ولی خود برنامه **هنوز روی گوشی آزمایش نشده است**. وضعیت دقیق در [HANDOFF.md](HANDOFF.md)، مشکلات باز در [KNOWN_ISSUES.md](KNOWN_ISSUES.md) و تغییرات در [CHANGELOG.md](CHANGELOG.md) آمده است.
>
> ⚠️ **تعارض مجوز مدل:** مدل گفتار (Shenava Rizeh v1.6) مجوز GPL-3.0-or-later دارد، نه Apache-2.0. تا تصمیم مالک پروژه، APK های انتشاری منتشر نمی‌شوند. جزئیات در NOTICE بخش ۱.

### ✨ ویژگی‌ها

- 🫧 دکمهٔ شناور کنار کیبورد؛ قابل جابه‌جایی و یادآوری محل آن
- 🎙️ ضبط با نشانگر سطح صدا؛ ✔️ درج، ✖️ لغو
- 📝 درج متن در وسط متن موجود، نه فقط در انتهای آن
- ♾️ بدون محدودیت کلمه یا زمان؛ گفتار طولانی به قطعات کوتاه تقسیم و هم‌زمان با ضبط شناخته می‌شود
- 🔒 بدون اینترنت؛ صدا فقط در حافظه است و روی دیسک نوشته نمی‌شود
- 🗒️ تاریخچهٔ متن‌های دیکته‌شده با کپی، حذف و امکان خاموش کردن؛ فقط روی گوشی
- 🇮🇷 رابط کاربری فارسی (راست‌به‌چپ) و انگلیسی

### 📱 نیازمندی‌ها

- اندروید ۱۰ یا جدیدتر (minSdk 29)
- معماری‌های پشتیبانی‌شده: `armeabi-v7a` و `arm64-v8a` (یک APK برای هر دو)
- اجازهٔ میکروفون
- سرویس دسترسی بنویس (فقط برای نمایش دکمه و درج متن)

### 📥 نصب

**نسخهٔ پیش‌نمایش (Preview):** هر بار که کد به `main` برود، workflow با نام *Preview release* یک **Pre-release** با نام `preview-<کد کوتاه commit>` می‌سازد. جدیدترین نسخه همیشه بالای فهرست *Releases* است.

1. صفحهٔ **Releases** مخزن را باز کنید و جدیدترین `preview-…` را انتخاب کنید.
2. فایل APK مناسب را دانلود کنید (جدول زیر).
3. با فایل `.sha256` درستی فایل را بررسی کنید:
   ```
   sha256sum benevis-DEBUG-universal.apk
   ```
4. APK را روی گوشی نصب کنید. اگر اندروید اجازهٔ نصب از مدیر فایل را خواست، آن را بدهید.
5. بنویس را باز کنید و مراحل راه‌اندازی را دنبال کنید.

| فایل | برای چه گوشی‌ای |
|---|---|
| `benevis-DEBUG-universal.apk` | همه گوشی‌ها. اگر مطمئن نیستید، این را نصب کنید. |
| `benevis-DEBUG-arm64-v8a.apk` | گوشی‌های ۶۴ بیتی (حجم کمتر) |
| `benevis-DEBUG-armeabi-v7a.apk` | گوشی‌های ۳۲ بیتی ARM (حجم کمتر) |

گوشی Galaxy A13 (SM-A135F) با سیستم ۳۲ بیتی را می‌توانید با فایل universal یا armeabi-v7a نصب کنید.

**نکته:** نسخه‌های پیش‌نمایش با امضای دیباگ ساخته می‌شوند و برای آزمایش‌اند، نه انتشار عمومی. CI آن‌ها را روی گوشی اجرا نکرده است.

### ⚠️ هشدارها و راه‌حل‌ها

- **Google Play Protect:** چون بنویس از Google Play نصب نمی‌شود، ممکن است هشدار دهد. اگر به فایل اعتماد دارید، «نصب در هر صورت» را بزنید. می‌توانید مجوزهای برنامه را در `AndroidManifest.xml` همین مخزن ببینید.
- **تنظیمات محدود (اندروید ۱۳ به بعد):** تنظیمات ← برنامه‌ها ← بنویس ← منوی سه‌نقطه ← *اجازهٔ تنظیمات محدود*. بعد سرویس دسترسی را فعال کنید.
- **Auto Blocker سامسونگ:** اگر نصب یا فعال‌سازی مسدود شد، Auto Blocker را از تنظیمات ← امنیت و حریم خصوصی خاموش کنید، بنویس را نصب و فعال کنید، و دوباره روشن کنید.
- **باتری سامسونگ:** تنظیمات ← باتری ← محدودیت‌های مصرف پس‌زمینه ← برنامه‌های همیشه فعال ← بنویس.

### 🛠️ ساخت

ساخت در GitHub Actions انجام می‌شود. هر اجرا سه APK می‌سازد (universal، arm64-v8a، armeabi-v7a). Actions هر بار این کارها را می‌کند:

1. کتابخانهٔ sherpa-onnx v2.0.4 و ONNX Runtime 1.28.2 را برای هر دو معماری می‌سازد (بدون TTS و بدون espeak).
2. مدل‌ها را دانلود و با SHA-256 بررسی می‌کند.
3. تست‌های واحد، lint، بررسی نبودن `INTERNET`، بررسی همترازی ۱۶ کیلوبایتی و APK را تولید می‌کند.

ساخت محلی (JDK 17، Android SDK با Build Tools 36.0.0، platform android-36 و NDK 28.2.13676358):

```
./gradlew testDebugUnitTest lint assembleDebug
```

**امضای نسخهٔ منتشرشده:** اگر این چهار Secret در GitHub تنظیم شوند، CI نسخهٔ امضاشده می‌سازد. بدون آن‌ها APK با امضای دیباگ ساخته می‌شود و نامش این را نشان می‌دهد.

| Secret | محتوا |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | Base64 فایل `.jks` |
| `SIGNING_STORE_PASSWORD` | رمز فایل کلید |
| `SIGNING_KEY_ALIAS` | نام کلید |
| `SIGNING_KEY_PASSWORD` | رمز کلید |

**ساخت keystore در ویندوز ۱۰:**

1. یک JDK 17 نصب کنید (مثلاً Eclipse Temurin) و Command Prompt را در پوشهٔ `bin` آن باز کنید.
2. کلید را بسازید و رمزهای قوی انتخاب کنید:
   ```
   keytool -genkeypair -v -keystore benevis-release.jks -alias benevis -keyalg RSA -keysize 4096 -validity 10000
   ```
3. در PowerShell آن را Base64 کنید:
   ```
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("benevis-release.jks")) | Set-Content -NoNewline benevis-release.b64
   ```
4. در مخزن به *Settings ← Secrets and variables ← Actions* بروید و چهار Secret بالا را اضافه کنید. محتوای کامل `benevis-release.b64` را در `SIGNING_KEYSTORE_BASE64` بچسبانید.
5. فایل `.jks` و رمزها را جای امن نگه دارید؛ بدون کلید اصلی نمی‌توانید به‌روزرسانی امضاشده منتشر کنید. فایل `.b64` را پاک کنید.

کلید، رمز و فایل مدل را هرگز commit نکنید.

---

## 🇬🇧 English

**Benevis** shows a small floating bubble next to the on-screen keyboard. Tap it, say
something in Persian, then press ✔️ to insert the text or ✖️ to cancel. Recognition runs
entirely on the phone. The app has no `INTERNET` permission and never writes or sends audio.

> **Version 0.0.1 (test build).** Recording, recognition and text insertion are implemented.
> The model and VAD settings were tried on a computer, but the app itself has **not been tested
> on a phone**. See [HANDOFF.md](HANDOFF.md), [KNOWN_ISSUES.md](KNOWN_ISSUES.md) and
> [CHANGELOG.md](CHANGELOG.md).
>
> ⚠️ **License conflict:** the speech model (Shenava Rizeh v1.6) is GPL-3.0-or-later, not Apache-2.0. Release APKs are not published until the project owner decides. See NOTICE section 1.

### ✨ Features

- 🫧 Floating bubble beside the keyboard; draggable, remembers its position
- 🎙️ Recording with a live level meter; ✔️ inserts, ✖️ cancels
- 📝 Text is inserted at the cursor, including in the middle of existing text
- ♾️ No word or time limit; long speech is split into segments and recognized while you talk
- 🔒 No network access; audio stays in memory only
- 🗒️ History of dictated text with copy, delete and an off switch; stays on the phone
- 🇮🇷 Persian interface (right-to-left) by default, English strings included

### 📱 Requirements

- Android 10 or newer (minSdk 29)
- Architectures: `armeabi-v7a` and `arm64-v8a` (one APK for both)
- Microphone permission
- The Benevis accessibility service (used only to show the bubble and insert text)

### 📥 Install

**Preview builds:** every push to `main` creates a pre-release `preview-<short commit>` in the
repository's **Releases** page. The newest one is at the top.

1. Open **Releases** and pick the newest `preview-…`.
2. Download the APK you need (table below).
3. Check it against the `.sha256` file: `sha256sum benevis-DEBUG-universal.apk`
4. Install it on the phone. Allow installation from your file manager when asked.
5. Open Benevis and follow the setup screens.

| File | For |
|---|---|
| `benevis-DEBUG-universal.apk` | Every supported phone. Use this if unsure. |
| `benevis-DEBUG-arm64-v8a.apk` | 64-bit phones (smaller) |
| `benevis-DEBUG-armeabi-v7a.apk` | 32-bit ARM phones (smaller) |

Preview builds are debug-signed and meant for testing, not for public release.

### ⚠️ Warnings and fixes

- **Google Play Protect** may warn about the app, because it is not on Google Play. If you trust
  the build, choose *Install anyway*. The manifest is in this repository (`AndroidManifest.xml`).
- **Restricted settings (Android 13+):** Settings → Apps → Benevis → three-dot menu →
  *Allow restricted settings*. Then enable the accessibility service.
- **Samsung Auto Blocker:** if installation or enabling is blocked, turn Auto Blocker off under
  Settings → Security and privacy, install and enable Benevis, then turn it back on.
- **Samsung battery:** Settings → Battery → Background usage limits → Never sleeping apps → add Benevis.

### 🛠️ Build

CI (GitHub Actions) does the build. Each run:

1. builds sherpa-onnx v2.0.4 and ONNX Runtime 1.28.2 for both ABIs (TTS off, no espeak);
2. downloads the models and checks their SHA-256;
3. runs unit tests, lint, the `INTERNET` check, the 16 KB alignment check, and builds the APK.

Local build (JDK 17, Android SDK with Build Tools 36.0.0, platform android-36, NDK 28.2.13676358):

```
./gradlew testDebugUnitTest lint assembleDebug
```

**Release signing:** when the four secrets below exist, CI signs the APK with them. Without
them, CI builds a debug-signed APK and names it so.

| Secret | Contents |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | Base64 of the `.jks` file |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_KEY_ALIAS` | Key alias |
| `SIGNING_KEY_PASSWORD` | Key password |

**Creating a keystore on Windows 10:** the Persian section above has the exact steps. Keep the
`.jks` file and both passwords safe: updates must be signed with the same key. Never commit
keystores, passwords or model files.

---

## 🧩 Technology

| Part | Technology |
|---|---|
| App code | Kotlin (AGP built-in Kotlin support) |
| UI | Android Views with XML layouts (no Compose) |
| Build | Gradle 9.6.0, Android Gradle Plugin 9.4.0, Kotlin DSL |
| Speech engine | [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) v2.0.4 (C/C++ core built in CI with the NDK); Kotlin API used from the app |
| Speech model | Shenava Rizeh v1.6, int8 (Zipformer2 transducer, sherpa-onnx) |
| Inference runtime | ONNX Runtime 1.28.2 |
| Voice activity detection | Silero VAD |
| CI | GitHub Actions (YAML, shell) |

The app code is Kotlin. No Java is written for the app.

## 🗂️ Project layout

```
app/src/main/java/io/github/kourosh242/benevis/   app code (Kotlin)
app/src/main/java/io/github/kourosh242/benevis/speech/   engine interface, Rizeh recognizer, dictation pipeline
app/src/main/java/com/k2fsa/sherpa/onnx/          sherpa-onnx Kotlin API (copied, Apache-2.0)
app/src/main/res/                                 layouts, strings (fa, en), icons
app/src/main/assets/                              NOTICE, THIRD_PARTY_LICENSES, LICENSE copies
native/versions.env                               pinned versions and checksums
scripts/                                          native build, native checks, model fetch
licenses/                                         full third-party notices
design/icon/                                      source artwork for the icon
.github/workflows/android.yml                     CI
```

Main classes:

- `BenevisAccessibilityService`: main component; shows the bubble while the keyboard is open.
- `BubbleController`: the bubble view and its states.
- `TextInserter`: inserts text, by Android version, with a clipboard fallback.
- `AudioRecorder`: 16 kHz mono capture converted to float samples. Never written to disk.
- `MicForegroundService`: the alternative recording path (path B), a foreground service that opens
  the microphone only while dictating or testing.
- `DiagnosticsActivity`: device information, microphone test, test insertion, event log.
- `SherpaRizehEngine`: loads the Rizeh recognizer and Silero VAD from the APK assets.
- `DictationSession`: decodes segments in order on one background thread and joins them.

## 🔒 Privacy

- No `INTERNET` permission. CI fails if it appears in the merged manifest.
- Audio is kept in memory and discarded after it is recognized.
- Dictated text is saved to the in-app history (newest 100, unencrypted in the app's private
  storage, excluded from cloud backup). It can be turned off or deleted on the History screen.
- The event log records states and timings. It never records audio or recognized text.

## 📜 Licenses

- Benevis source code: Apache License 2.0 ([LICENSE](LICENSE)).
- The speech model, third-party libraries and their attributions: [NOTICE](NOTICE) and
  [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES). The app shows them on the About screen.
- Apache-2.0 covers only the Benevis code. The model and native libraries keep their own licenses.
- **The speech model (Shenava Rizeh v1.6) is GPL-3.0-or-later, which conflicts with this Apache-2.0 project.** See NOTICE, section 1. Release APKs wait for the owner's decision.

## 🤝 Contributing and issues

Known problems and open decisions: [KNOWN_ISSUES.md](KNOWN_ISSUES.md).
Architecture, build details and requirement status: [HANDOFF.md](HANDOFF.md).
Test strategy and the on-phone checklist: [TESTING.md](TESTING.md).
Releasing: [RELEASE.md](RELEASE.md). Security reports: [SECURITY.md](SECURITY.md).
