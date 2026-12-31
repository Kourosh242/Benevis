# Testing

## Strategy

| Layer | Covers | Where |
|---|---|---|
| Unit (JVM) | dictation state machine, segment pipeline, engine lifetime, text insertion, password types, VAD windowing, update rules | `app/src/test` |
| Project guards (JVM) | service config, bubble theme, network only in `update/`, string parity, license copies | `ProjectGuardTest` |
| Manual, on a phone | everything that needs Android: service, bubble, microphone, insertion | checklist below |

Run: `./gradlew testDebugUnitTest lint`

Not covered by automated tests: `DictationController`, `BubbleController`, `TextInserter` (insertion),
`AudioRecorder`, `MicForegroundService`, the activities and the native engine. They depend on
Android; testing them needs instrumented tests on a device or emulator.

## چک‌لیست تست روی گوشی

هر مورد ناموفق را همراه با زمان و توضیح کوتاه ثبت کنید.

### ۱. راه‌اندازی (اگر این‌ها رد شوند، ادامه ندهید)
- [ ] نصب و باز شدن برنامه
- [ ] روشن کردن سرویس دسترسی بدون کرش
- [ ] ظاهر شدن حباب با باز شدن کیبورد و پنهان شدن با بستن آن

### ۲. دیکته
- [ ] گفتن یک جمله، زدن ✔️ و درج متن فارسی
- [ ] درج وسط متن موجود، و دو دیکتهٔ پشت‌سرهم با فاصلهٔ درست
- [ ] ✖️ هنگام ضبط و هنگام پردازش: هیچ متنی درج نشود
- [ ] دیکتهٔ ۳ دقیقه‌ای با مکث: متنی گم نشود
- [ ] عوض کردن کادر پیش از پایان: متن به کلیپ‌بورد برود

- [ ] متن دیکته در «تاریخچه» بیاید (از برنامه‌های مختلف)؛ کپی و حذف کار کند
- [ ] با خاموش بودن «ذخیره»، چیزی اضافه نشود

### ۳. امنیت و میکروفون
- [ ] حباب در فیلد رمز پنهان شود
- [ ] حباب در نوار آدرس مرورگر و کادر پیام دیده شود
- [ ] بعد از پایان دیکته، نشانگر میکروفون خاموش شود
- [ ] مسیر ب: نشانگر میکروفون فقط هنگام ضبط روشن باشد
- [ ] تماس ورودی وسط دیکته: گفته‌های قبلی درج یا کپی شود

### ۴. ظاهر و پایداری
- [ ] کشیدن حباب (حتی هنگام ضبط) و چسبیدن به لبه، چرخاندن صفحه
- [ ] خط مرکبی با صدا حرکت کند و زمان‌سنج بشمارد
- [ ] تم روشن و تیره، از جمله عوض کردن تم وقتی حباب دیده می‌شود
- [ ] تم انتخاب‌شده در برنامه روی حباب هم اعمال شود
- [ ] صفحه‌ها زیر نوار وضعیت یا نوار عنوان نروند
- [ ] بعد از ری‌استارت گوشی، مسیر انتخاب‌شده کار کند
- [ ] بعد از ۱۰ دیکتهٔ پشت‌سرهم، بدون کرش
