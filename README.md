<p align="center">
  <img src="design/icon/benevis-icon-1024.png" width="128" alt="آیکون بنویس">
</p>

<h1 align="center">بنویس · Benevis</h1>

<p align="center">
  <b>بگویید، نوشته می‌شود.</b> تایپ صوتی فارسی و آفلاین برای اندروید<br>
  <b>Speak, and it is written.</b> Offline Persian voice typing for Android
</p>

<p align="center">
  <a href="https://github.com/Kourosh242/Benevis/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/Kourosh242/Benevis"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="LICENSE"><img alt="GPL-3.0-or-later" src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue"></a>
</p>

<p align="center">
  <a href="https://github.com/Kourosh242/Benevis/releases/latest"><b>⬇️ دانلود آخرین نسخه · Download</b></a><br>
  <a href="#فارسی">فارسی</a> · <a href="#english">English</a>
</p>

---

<a id="فارسی"></a>

<div dir="rtl">

## بنویس چیست؟

بنویس کنار صفحه‌کلید شما یک **دکمهٔ شناور** می‌گذارد. در هر برنامه‌ای که می‌نویسید (پیام‌رسان، مرورگر، یادداشت) روی آن بزنید، فارسی صحبت کنید و ✔️ را بزنید تا متن در همان کادر نوشته شود.

تشخیص گفتار **روی خود گوشی** انجام می‌شود. صدای شما ذخیره یا ارسال نمی‌شود و برای دیکته به اینترنت نیاز ندارید.

## امکانات

- 🎙️ **ضبط فوری:** میکروفون با همان لمس باز می‌شود، حتی اگر مدل هنوز در حال آماده‌سازی باشد.
- 📝 **درج در جای نشانگر:** متن وسط نوشتهٔ قبلی هم اضافه می‌شود.
- 🫧 **دکمهٔ قابل جابه‌جایی:** جایش به یاد می‌ماند.
- 🗒️ **تاریخچه:** ۱۰۰ متن آخر، فقط روی گوشی؛ قابل کپی، حذف یا خاموش کردن.
- 🔒 **حریم خصوصی:** در فیلدهای رمز نمایش داده نمی‌شود.
- 🌓 **تم روشن، تیره یا همگام با سیستم.** رابط برنامه فارسی است و روی گوشی انگلیسی، انگلیسی می‌شود.

## نیازمندی‌ها

- اندروید ۱۰ یا جدیدتر
- پردازندهٔ ARM (۳۲ یا ۶۴ بیتی)
- حدود ۱۱۵ مگابایت برای دانلود نسخهٔ universal (مدل گفتار داخل برنامه است)

## نصب

۱. از صفحهٔ [**Releases**](https://github.com/Kourosh242/Benevis/releases/latest) یکی از این فایل‌ها را بگیرید:

| فایل | مناسب برای |
|---|---|
| `benevis-DEBUG-universal.apk` | همهٔ گوشی‌ها (اگر مطمئن نیستید) |
| `benevis-DEBUG-arm64-v8a.apk` | گوشی‌های ۶۴ بیتی، حجم کمتر |
| `benevis-DEBUG-armeabi-v7a.apk` | گوشی‌های ۳۲ بیتی، حجم کمتر |

همهٔ فایل‌ها نسخهٔ DEBUG با پسوند `.debug` هستند و برای هر فایل یک فایل `.sha256` هم منتشر می‌شود. برنامه خودش چیزی دانلود یا نصب نمی‌کند؛ فایل را خودتان دانلود و نصب کنید.

۲. فایل APK را باز و نصب را تأیید کنید.

۳. بنویس را باز کنید و از **تنظیمات کلی ← راهنمای راه‌اندازی** اجازهٔ میکروفون و سرویس دسترسی را فعال کنید.

## طرز استفاده

۱. روی یک کادر متنی بزنید تا صفحه‌کلید باز شود.

۲. دکمهٔ بنویس را بزنید و صحبت کنید.

۳. ✔️ برای نوشتن متن، ✖️ برای لغو.

اگر هنگام دیکته کادر را عوض کنید، متن به جای درج، در کلیپ‌بورد کپی می‌شود.

## مشکل‌های رایج

| مشکل | راه حل |
|---|---|
| Play Protect نصب را مسدود می‌کند («برای محافظت از دستگاهتان») | در بعضی کشورها Google هر برنامهٔ دارای سرویس دسترسی را که از مرورگر، پیام‌رسان یا مدیر فایل نصب شود مسدود می‌کند. [راهنمای رسمی Google](https://developers.google.com/android/play-protect/warning-dev-guidance) |
| سرویس دسترسی خاکستری است (اندروید ۱۳+) | تنظیمات ← برنامه‌ها ← بنویس ← ⋮ ← «اجازهٔ تنظیمات محدود» |
| سامسونگ نصب را مسدود می‌کند | Auto Blocker را موقتاً خاموش و بعد از نصب دوباره روشن کنید. |
| برنامه در پس‌زمینه بسته می‌شود (سامسونگ) | تنظیمات ← باتری ← محدودیت‌های پس‌زمینه ← برنامه‌های همیشه فعال ← بنویس |
| دکمه ظاهر نمی‌شود | مطمئن شوید سرویس دسترسی روشن است و صفحه‌کلید باز است. |
| صدا ضبط نمی‌شود | در تنظیمات، «مسیر ب» را امتحان کنید. |

## حریم خصوصی و دسترسی‌ها

- **سرویس دسترسی** می‌تواند محتوای صفحهٔ برنامه‌ها را ببیند. بنویس فقط برای پیدا کردن کادر متن، تشخیص فیلد رمز و درج متن از آن استفاده می‌کند.
- **میکروفون** فقط هنگام دیکته باز است.
- **اینترنت** فقط وقتی استفاده می‌شود که خودتان «بررسی برای به‌روزرسانی» را بزنید. در این حالت GitHub نشانی IP شما را می‌بیند.
- **تاریخچه** رمزنگاری نمی‌شود، اما در فضای خصوصی برنامه می‌ماند و پشتیبان‌گیری ابری نمی‌شود.

## به‌روزرسانی

**تنظیمات کلی ← بررسی برای به‌روزرسانی.** اگر نسخهٔ تازه‌ای باشد، صفحهٔ انتشار آن در مرورگر باز می‌شود. برنامه خودش چیزی دانلود یا نصب نمی‌کند.

نسخهٔ تازه را خودتان از صفحهٔ انتشار دانلود و نصب کنید؛ برنامه چیزی دانلود یا نصب نمی‌کند. همهٔ انتشارها DEBUG و با پسوند `.debug` هستند، پس معمولاً روی نسخهٔ قبلی نصب می‌شوند. اگر اندروید نصب را رد کرد، اول متن‌های لازم در تاریخچه را کپی کنید، نسخهٔ قبلی را حذف کنید و بعد فایل تازه را نصب کنید.

## گزارش مشکل

در [Issues](https://github.com/Kourosh242/Benevis/issues) مدل گوشی، نسخهٔ اندروید و مراحل رخ دادن مشکل را بنویسید. مشکل امنیتی را [خصوصی گزارش دهید](SECURITY.md). محدودیت‌های فعلی در [KNOWN_ISSUES](KNOWN_ISSUES.md) آمده‌اند.

## مجوز

بنویس با **GPL-3.0-or-later** منتشر می‌شود. مدل گفتار [Shenava Rizeh v1.6](https://huggingface.co/Reza2kn/Shenava-Rizeh-v1.6) کار رضا سیار است و موتور اجرا [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) است. جزئیات در [NOTICE](NOTICE) و [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES).

</div>

---

<a id="english"></a>

## What is Benevis?

Benevis puts a **floating button** next to your keyboard. In any app where you type (messenger, browser, notes), tap it, speak Persian, and tap ✔️ to write the text into that field.

Speech recognition runs **on your phone**. Your voice is never stored or sent, and dictation needs no internet.

## Features

- 🎙️ **Instant recording:** the microphone opens on the tap, even while the model is still loading.
- 📝 **Inserts at the cursor,** including in the middle of existing text.
- 🫧 **Movable button** that remembers its place.
- 🗒️ **History:** the last 100 texts, only on your phone; copy, delete, or turn it off.
- 🔒 **Hidden on password fields.**
- 🌓 **Light, dark or system theme.** The interface is English on English phones and Persian otherwise.

## Requirements

- Android 10 or newer
- ARM processor (32-bit or 64-bit)
- About 115 MB to download the universal build (the speech model is inside the app)

## Install

1. Get one of these files from [**Releases**](https://github.com/Kourosh242/Benevis/releases/latest):

| File | For |
|---|---|
| `benevis-DEBUG-universal.apk` | Any phone (if unsure) |
| `benevis-DEBUG-arm64-v8a.apk` | 64-bit phones, smaller |
| `benevis-DEBUG-armeabi-v7a.apk` | 32-bit phones, smaller |

All files are DEBUG builds with the `.debug` suffix, and each one has a matching `.sha256` file. The app downloads and installs nothing by itself; download the file and install it yourself.

2. Open the APK and confirm the installation.
3. Open Benevis, go to **General settings → Setup guide**, allow the microphone and turn on the accessibility service.

## How to use

1. Tap a text field so the keyboard opens.
2. Tap the Benevis button and speak.
3. ✔️ writes the text, ✖️ cancels.

If you switch fields while dictating, the text is copied to the clipboard instead.

## Troubleshooting

| Problem | Solution |
|---|---|
| Play Protect blocks the install ("App blocked to protect your device") | In some countries Google blocks any app with an accessibility service that is installed from a browser, messaging app or file manager. See [Google's guidance](https://developers.google.com/android/play-protect/warning-dev-guidance). |
| Accessibility service is greyed out (Android 13+) | Settings → Apps → Benevis → ⋮ → *Allow restricted settings* |
| Samsung blocks the installation | Turn Auto Blocker off, install, then turn it back on. |
| Stopped in the background (Samsung) | Settings → Battery → Background usage limits → Never sleeping apps → Benevis |
| The button does not appear | Check that the accessibility service is on and the keyboard is open. |
| No sound is recorded | Try "Path B" in Settings. |

## Privacy and permissions

- The **accessibility service** can see the screen content of apps. Benevis uses it only to find the text field, detect password fields and insert text.
- The **microphone** is open only while you dictate.
- The **internet** is used only when you tap "Check for updates". GitHub then sees your IP address.
- **History** is not encrypted, but it stays in the app's private storage and is excluded from cloud backup.

## Updating

**General settings → Check for updates.** If there is a newer version, its release page opens in your browser. The app downloads and installs nothing by itself.

Download the latest version from its release page and install it yourself; the app downloads and installs nothing. Every release is a DEBUG build with the `.debug` suffix, so it normally installs over the previous one. If Android refuses the install, copy anything you need from History, uninstall the older build, then install the new file.

## Feedback

Open an [Issue](https://github.com/Kourosh242/Benevis/issues) with your phone model, Android version and steps to reproduce. Report security problems [privately](SECURITY.md). Current limits are listed in [KNOWN_ISSUES](KNOWN_ISSUES.md).

## For developers

- [Development: architecture, build and releases](docs/DEVELOPMENT.md)
- [Testing](TESTING.md) · [Release checklist](RELEASE.md) · [Changelog](CHANGELOG.md)

## License

Benevis is released under **GPL-3.0-or-later**. The speech model [Shenava Rizeh v1.6](https://huggingface.co/Reza2kn/Shenava-Rizeh-v1.6) is by Reza Sayar, and it runs on [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx). See [NOTICE](NOTICE) and [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES).
