# Testing

```bash
./gradlew testDebugUnitTest lint
```

| Layer | Covers |
|---|---|
| JVM unit tests (`app/src/test`) | state machine, segment pipeline, engine lifetime, text splicing, Persian text, password types, update and security rules |
| `ProjectGuardTest` | service config, network only in `update/`, string parity, license copies, pinned actions |
| Manual, on a phone | service, bubble, microphone, insertion, update check |

Not automated: `DictationController`, `BubbleController`, `TextInserter` insertion, `AudioRecorder`, `MicForegroundService`, activities, native engine, and the Android glue of the updater.

## چک‌لیست گوشی

- [ ] نصب، روشن کردن سرویس دسترسی، ظاهر و پنهان شدن حباب با کیبورد
- [ ] دیکته، درج وسط متن، دو دیکتهٔ پشت‌سرهم
- [ ] لغو هنگام ضبط و پردازش: چیزی درج نشود
- [ ] دیکتهٔ ۳ دقیقه‌ای با مکث: متنی گم نشود
- [ ] عوض کردن کادر پیش از پایان: کپی در کلیپ‌بورد
- [ ] تاریخچه: ثبت، کپی، حذف، خاموش کردن
- [ ] پنهان بودن حباب در فیلد رمز
- [ ] خاموش شدن نشانگر میکروفون بعد از دیکته (هر دو مسیر)
- [ ] تماس ورودی وسط دیکته: متن قبلی حفظ شود
- [ ] چرخش صفحه، تم روشن و تیره، ری‌استارت گوشی

## Update check (release-signed build)

1. With a newer release published: it is offered and its page opens in the browser.
2. Without network: a network error, no crash.

## Accessibility consent

1. Fresh install: step 2 shows the disclosure before any settings page.
2. "I do not agree": no settings page, no bubble, also if the service is enabled from system settings.
3. "I agree", then enable the service: the bubble appears with the keyboard.
