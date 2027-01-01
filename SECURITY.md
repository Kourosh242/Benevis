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
| Storage | Settings and history in app-private storage. History is not encrypted and is not backed up to the cloud. |

## Debug signature

Benevis ships debug-signed builds only: the debug build type keeps the `.debug` applicationId suffix, and there is no release key and no key secret in CI. The published files are the three `benevis-DEBUG-*.apk` files on a normal GitHub release. The in-app update check never downloads or installs an APK — it only opens that release page — so install only the files from the official release page in `Kourosh242/Benevis` and check the matching `.sha256` file before installing. Never commit keystores, passwords or their Base64 form.
