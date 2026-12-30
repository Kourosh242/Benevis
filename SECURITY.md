# Security

Report a vulnerability privately: use **Security → Report a vulnerability** on the GitHub
repository (enable private vulnerability reporting in the repository settings). Do not open
a public issue for it.

## What the app can reach
- **Accessibility service:** it can read window content of every app. Benevis uses it only to
  find the focused text field, hide on password fields and insert text.
- **Microphone:** only while dictating or running the Diagnostics level test.
- **No `INTERNET` permission.** CI and a unit test check this.
- **Stored data:** settings and the dictation history, in the app's private storage. The
  history is not encrypted and is excluded from cloud backup.

## Secrets
Release signing uses four GitHub Actions secrets. Pull requests are never signed. Never commit
keystores, passwords or their Base64 form.
