# Release checklist (0.0.1)

## Before
- [ ] CI is green on `main`: unit tests, lint, `INTERNET` check, APK contents
- [ ] On-phone checklist in TESTING.md passed, section 1 first
- [ ] Model license: Shenava Rizeh v1.6 is GPL-3.0-or-later; the app is GPL-3.0-or-later (NOTICE section 1)
- [ ] CHANGELOG, `versionName` and `versionCode` are right
- [ ] `scripts/check-release-version.sh vX.Y.Z` passes (tag = versionName, versionCode higher than the last release). Run it on a clone with all tags fetched.
- [ ] For a signed build: the four signing secrets are set and the keystore is backed up offline

## Ship
- [ ] Run *CI and preview* by hand on `main` (signed when the secrets exist)
- [ ] Download the artifact within 3 days and compare the `.sha256` files
- [ ] Install on one phone and repeat section 1 of TESTING.md
- [ ] Create the GitHub release with the APKs, checksums and the CHANGELOG entry

## After
- [ ] Watch for reports of: bubble not appearing, crash on enabling the service, lost text

## Pull the release if
- the service or the bubble crashes, text goes into the wrong field, the bubble shows on a
  password field, or the microphone stays on after dictation.

Delete the release or mark it as a pre-release. Android does not install a lower
`versionCode` over a newer one, so fix forward with a higher `versionCode`.

Moving between a debug-signed preview and a signed build needs an uninstall, which also
deletes the history and settings.
