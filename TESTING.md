# Testing

```bash
./gradlew testDebugUnitTest lint
```

| Layer | Covers |
|---|---|
| JVM unit tests (`app/src/test`) | state machine, segment pipeline, engine lifetime, text splicing, Persian text, password types, update and security rules |
| `ProjectGuardTest` | service config, network only in `update/`, string parity, license copies, pinned actions |
| Manual, on a phone | service, bubble, microphone, insertion, update install |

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

## Update flow (release-signed build)

1. Install an older release, then check for updates: the newer version is offered.
2. Download and install: the system asks for confirmation.
3. Without network: a network error, no crash.
4. With a wrong checksum file on a test release: the install is refused.
5. After updating, dictation works in airplane mode.
