# Benevis (بنویس)

Offline Persian voice typing for Android. A floating bubble sits next to your
keyboard: tap it, speak Persian, then press **tick** (insert) or **cross** (cancel).
Recognition runs fully on the phone. The app has no INTERNET permission.

> Status: **early build (stage 1)**. The speech engine is not wired yet. See `HANDOFF.md`.

---

## نصب (فارسی)

1. فایل APK را از بخش Artifacts اجرای CI دانلود و از حالت فشرده خارج کنید.
2. کنار فایل `.sha256` را بررسی کنید تا مطمئن شوید فایل سالم است.
3. در تنظیمات گوشی «نصب از منابع ناشناس» را برای مدیر فایل خود مجاز کنید و APK را نصب کنید.
4. **Play Protect**: ممکن است هشدار «برنامهٔ ناشناس» بدهد. گزینهٔ «نصب بدون اسکن» یا «Install anyway» را انتخاب کنید (این برنامه هیچ داده‌ای به اینترنت نمی‌فرستد؛ می‌توانید کد آن را در این مخزن بررسی کنید).
5. **محدودیت‌های تنظیمات (اندروید ۱۳ به بعد)**: پس از نصب، سرویس دسترسی را فعال کنید. اگر گزینه خاکستری بود:
   تنظیمات ← برنامه‌ها ← بنویس ← منوی سه‌نقطه ← **اجازهٔ تنظیمات محدود** (Allow restricted settings).
6. **Samsung Auto Blocker**: اگر فعال است، ممکن است نصب یا فعال‌سازی را مسدود کند. آن را در تنظیمات ← امنیت ← Auto Blocker خاموش کنید، برنامه را نصب و فعال کنید، و سپس دوباره روشن کنید.
7. **Samsung battery**: تنظیمات ← باتری ← محدودیت‌های مصرف پس‌زمینه ← برنامه‌های همیشه فعال ← بنویس را اضافه کنید.
8. صفحهٔ «راه‌اندازی» را در برنامه باز کنید و مراحل را دنبال کنید.

## Install (English)

1. Download the APK from the CI run's artifacts and unzip it. Check the `.sha256` file.
2. Allow installing from your file manager, then install the APK.
3. **Play Protect** may warn about an unknown app. Choose "Install anyway". Benevis has no INTERNET permission and sends nothing off the device.
4. **Restricted settings (Android 13+)**: Settings → Apps → Benevis → three-dot menu → *Allow restricted settings*. Then enable the accessibility service.
5. **Samsung Auto Blocker**: if it blocks installation or enabling, turn it off in Settings → Security and privacy → Auto Blocker, install/enable Benevis, then turn it back on.
6. **Samsung battery**: Settings → Battery → Background usage limits → Never sleeping apps → add Benevis.
7. Open Benevis and follow the setup screens.

---

## Building in GitHub Actions

The workflow `.github/workflows/android.yml` runs on push to `main` and on manual dispatch.
It runs unit tests and lint, builds the APK, checks that the merged manifest has no
INTERNET permission, and uploads the APK with its SHA-256 (retention 3 days).

Without signing secrets the APK is **debug-signed** and its file name says so.

### Release signing secrets (Windows 10 steps)

Never commit the keystore or passwords. Keep the `.jks` file private.

1. Install a JDK 17 (Temurin). Open **Command Prompt** in the folder with `keytool.exe`
   (usually `C:\Program Files\Eclipse Adoptium\jdk-17...\bin`), or add it to PATH.
2. Create the keystore (choose strong passwords and write them down):
   ```
   keytool -genkeypair -v -keystore benevis-release.jks -alias benevis -keyalg RSA -keysize 4096 -validity 10000
   ```
3. Encode it to Base64 in PowerShell (the output is one long line):
   ```
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("benevis-release.jks")) | Set-Content -NoNewline benevis-release.b64
   ```
4. In GitHub: repository → **Settings → Secrets and variables → Actions → New repository secret**. Add:
   - `SIGNING_KEYSTORE_BASE64`: the full contents of `benevis-release.b64`
   - `SIGNING_STORE_PASSWORD`: the keystore password
   - `SIGNING_KEY_ALIAS`: `benevis`
   - `SIGNING_KEY_PASSWORD`: the key password
5. Keep a backup of `benevis-release.jks` and the passwords somewhere safe. If you lose them, you cannot update the app with the same signature. Delete the `.b64` file afterwards.

## Build locally

Android Studio is not required. JDK 17 and the Android SDK (Build Tools 36.0.0, NDK 28.2.13676358,
platform android-36) are needed:
```
./gradlew testDebugUnitTest lint assembleDebug
```

## License

Benevis source code: Apache-2.0 (see `LICENSE`). Apache-2.0 does not cover the speech model or the bundled third-party components. See `NOTICE` (attributions, the speech-model license conflict) and `THIRD_PARTY_LICENSES` (every component, its license and where it is used). Both are also shown in the About screen.
