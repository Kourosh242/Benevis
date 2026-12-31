# Release checklist

With the four signing secrets set, a push to `main` with a new `versionName` publishes `vX.Y.Z` automatically. **Finish these checks before pushing.**

## Before

- [ ] Phone checklist in TESTING.md passed
- [ ] `versionName` updated, `versionCode` higher than the last release
- [ ] CHANGELOG has a `## X.Y.Z` section (the heading must be exactly this; it becomes the release notes)
- [ ] Signing secrets set, keystore backed up offline
- [ ] `scripts/check-release-version.sh vX.Y.Z` passes (on a clone with all tags)

## After

- [ ] The release has three APKs and three `.sha256` files
- [ ] Install one APK on a phone and test dictation
- [ ] Watch for: bubble not appearing, service crashes, lost or misplaced text

## Pulling a release

Pull it if the service crashes, text goes into the wrong field, the bubble shows on a password field, or the microphone stays on. Delete it or mark it as a pre-release, then fix forward with a higher `versionCode`.
