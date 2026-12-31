# Update check: test plan and coverage gaps

Scope: the in-app "Check for updates" flow in `app/src/main/java/io/github/kourosh242/benevis/update/`.
This is the only code that uses the network.

## Test layers

| Layer | Where | Runs in |
|---|---|---|
| Pure rules (JVM) | `UpdatePolicyTest`, `SecurityBoundaryTest`, `GithubReleasesTest` | CI, `testDebugUnitTest` |
| Project guards | `ProjectGuardTest` (network code only in `update/`, permission list) and the CI grep | CI |
| Android glue | `UpdateInstaller.verify` reads `PackageInfo`; `installIntent` builds a FileProvider URI | Manual on phone |
| End-to-end | GitHub release → check → download → verify → system installer | Manual on phone, release-signed build |

## Covered by JVM tests

Security boundaries:
- Installed-app replacement (`UpdatePolicy.rejectReason`): wrong package, same versionCode, rollback to a lower versionCode, different certificate, extra certificate in the signer set, no certificate on either side, wrong ABI variant, APK with no native library, check order.
- SHA-256 (`UpdatePolicy.digestMatches`, `parseChecksum`): match, uppercase, one-character tamper, truncated or missing expected digest, checksum file naming another APK, malformed digest.
- Response size (`SafeHttp.readLimited`): exactly at limit, one byte over, empty body, byte count (not character count) for UTF-8 Persian text.
- URLs: redirect hosts and lookalikes (`github.com.evil`, `github.com@evil`, port tricks, `http`, `ftp`), release URL must be this repository, API URL must be `api.github.com` over https.
- Release selection: drafts, pre-releases, preview tags, plain `vX.Y.Z` only, highest version wins, exact ABI variant, release missing the checksum asset, untrusted download host, implausible asset size.
- Versions: parse, `v` prefix, numeric (not string) comparison, strictly newer only.

Error handling: malformed release JSON, missing `assets`, entries without tag or asset fields (`GithubReleasesTest`).

## Coverage gaps (not tested automatically)

| # | Gap | Why not tested | Risk | Suggested fix |
|---|---|---|---|---|
| G1 | `SafeHttp.get` redirect loop, `Location` handling, non-200 status | Needs a local HTTP server | Medium: a redirect bug could send the request to an unexpected host. Each hop is still checked by `isAllowedRedirect`, so the rule is covered. | Add OkHttp `mockwebserver` (Apache-2.0; needs a NOTICE and THIRD_PARTY entry) or a small JDK `HttpServer` in tests. |
| G2 | `UpdateChecker.download`: the HTTP and file parts (`.part` file, rename) | Uses `HttpURLConnection` and files | Medium (was High). The byte path is now `copyAndHash` and `declaredLengthAcceptable`, tested in `DownloadTest`. The file and HTTP glue is still untested. | Manual phone check; instrumented test later. |
| G3 | `UpdateInstaller.verify` glue: `PackageInfo` → `ApkFacts`, `getPackageArchiveInfo` | Needs Android framework | Medium: a wrong field read would bypass the rule | Robolectric or an instrumented test on a phone. Until then, manual check (below). |
| G4 | `FileProvider` path and install intent | Android framework | Medium: wrong path breaks install, not security | Manual check. `update_paths.xml` covers `cache/updates/` only. |
| G5 | Unknown-sources permission flow | Needs a device | Low | Manual check. |
| G6 | Versions: `isNewer` compares versionName, `verify` compares versionCode | Cross-field rule; the updater cannot see the new versionCode before download | Medium. If a release does not bump `versionCode`, the app downloads the APK and then refuses it (VERSION message). | `scripts/check-release-version.sh` checks tag = versionName and versionCode higher than the last release. It is a manual gate in RELEASE.md until a release workflow exists. The VERSION message now says what to fix. |
| G7 | Timeouts and very slow responses | Needs a server | Low | Covered by G1 test server. |
| G8 | Concurrency: two checks at once; download while the app is in use | Threads | Low | Disable the button while busy (already done in UI); test with a UI test later. |

## Manual phone checks (release-signed build, owner)

1. Install the older release. Open General settings → Check for updates. It reports the newer version.
2. Download and install. The system asks to confirm; the app does not install silently.
3. Remove the network: the check shows a network error and does not crash.
4. Corrupt the APK in cache (or use a wrong checksum file on a test release): the install is refused with a checksum message.
5. Install a debug build over a release build: refused (different certificate).
6. Offline use after the update: no other feature makes a network call (check with airplane mode).

## Exit criteria

- All JVM tests pass in CI on `main` (`build` job).
- Lint passes.
- G2 and G6 are closed before the first update is shipped to the owner.
