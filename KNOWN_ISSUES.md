<div dir="rtl">

# محدودیت‌های شناخته‌شده (۱.۰.۰)

- روی همهٔ گوشی‌ها و برنامه‌ها آزموده نشده است؛ دقت و سرعت به گوشی و محیط بستگی دارد.
- اگر پردازش کندتر از گفتار باشد، مصرف حافظه در دیکته‌های طولانی بالا می‌رود.
- اگر برنامهٔ مقصد هنگام دیکته کادر متن را از نو بسازد، متن در کلیپ‌بورد کپی می‌شود.
- میکروفونِ بی‌صداشده‌ای که نویز برمی‌گرداند تشخیص داده نمی‌شود.
- تغییر تعداد رشته‌های پردازش از بارگذاری بعدی مدل اعمال می‌شود.

</div>

# Known issues (1.0.0)

## Behaviour and limits

- Not tested on every phone or app; accuracy and speed depend on the device and surroundings.
- The decode queue is unbounded: if decoding is slower than speech, memory grows.
- If the target app recreates its text field while you dictate, the text goes to the clipboard.
- A muted microphone that returns noise is not detected (silence detection needs all-zero samples).
- A system interrupt of the accessibility service does not stop a dictation.
- Thread-count changes apply at the next model load.
- The update check uses GitHub's anonymous API (60 requests per hour per IP) and reads the newest 30 releases.

## Licensing and supply chain

- The speech model is GPL-3.0-or-later, so Benevis is too (NOTICE, section 1).
- The license of the model's Ganjoor poetry audio is not stated and has not been checked.
- The SHA-256 of the model's `tokens.txt` was pinned on first download and not checked against a second source.
- The list of native dependencies (THIRD_PARTY_LICENSES B3) is not confirmed because the libraries are stripped; the websocketpp license was not checked.
