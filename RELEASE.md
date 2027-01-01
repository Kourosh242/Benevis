# Release checklist

Benevis ships debug builds only. A push to `main` publishes a **normal** GitHub release (never a pre-release and never a draft) tagged `v<versionName>`, with the three `benevis-DEBUG-*.apk` files and their three `.sha256` files. There is no separately-keyed APK and CI needs no key secrets. The in-app update check reads only normal releases: it ignores pre-releases and `preview-*` tags. **Finish these checks before pushing.**

## Before

- [ ] Phone checklist in TESTING.md passed
- [ ] `versionName` updated, `versionCode` higher than the last release (for the first release, `versionName` 1.0.0 and `versionCode` 1)
- [ ] CHANGELOG has a `## X.Y.Z` section (the heading must be exactly this; it becomes the release notes)
- [ ] `scripts/check-release-version.sh vX.Y.Z` passes (on a clone with all tags) — this is the versionCode check CI runs before publishing

## After

- [ ] The release is a normal release (not a pre-release, not a draft) tagged `vX.Y.Z`
- [ ] The release has three `benevis-DEBUG-*.apk` files and three `.sha256` files
- [ ] Install one APK on a phone and test dictation
- [ ] Watch for: bubble not appearing, service crashes, lost or misplaced text

## Pulling a release

Pull it if the service crashes, text goes into the wrong field, the bubble shows on a password field, or the microphone stays on. Do not delete a published release, its tag or any secret without the maintainer's explicit decision. Fix forward with a higher `versionName` and a higher `versionCode`, then push again.
