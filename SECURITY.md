<div dir="rtl">

# امنیت

مشکل امنیتی را **خصوصی** گزارش دهید: در مخزن، **Security ← Report a vulnerability**. برای آن Issue عمومی باز نکنید.

</div>

# Security

Report vulnerabilities **privately** via **Security → Report a vulnerability** on the repository. Please do not open a public issue.

## What the app can reach

| Access | Used for |
|---|---|
| Accessibility service | Can read window content of every app. Used only to find the focused text field, hide on password fields and insert text. |
| Microphone | Only while dictating. |
| Internet | Only the manual update check. CI and a unit test keep network code inside the `update/` package. |
| `REQUEST_INSTALL_PACKAGES` | Hands a verified update APK to the system installer, which asks you to confirm. |
| Storage | Settings and history in app-private storage. History is not encrypted and is not backed up to the cloud. |

## Signing

Release signing uses four GitHub Actions secrets. Pull requests are never signed. Never commit keystores, passwords or their Base64 form.
