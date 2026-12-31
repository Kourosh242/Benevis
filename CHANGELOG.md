# Changelog

## 0.0.1

First test version. Not yet run on a phone.

### Fixed after the full review
- A lost microphone during the first sentence discarded it; a late microphone callback could abort decoding.
- Path B: a quick restart could get no audio; the service now restarts from the main screen; a
  permanently denied permission opens the app settings.
- A backward text selection was not replaced; "field changed" was shown when no field had been found.
- Bubble: constant screen changes could postpone visibility checks; taps were read as drags; it
  ignored the in-app theme; rotation left it mid-screen; a cancelled drag was not saved.
- Screens: content under the display cutout; Persian text laid out left to right on phones set to a
  third language.
- Updates: test builds are refused before downloading; leaving the screen stops the download;
  rotation keeps the state; the installer waits until the app is in front; a full disk is no
  longer reported as a network error.
- `fetch-models.sh` downloads a stale or damaged cached file again.

### Added
- In-app update check under General settings. It is the only network use: it reads the GitHub
  release list, downloads the APK for the installed ABI, checks SHA-256, size, package name,
  version, signing certificate and ABI, and then opens the system installer.
- Light, dark and system theme, chosen at the top of the main screen.
- General settings screen: setup guide, settings, update check and about.

### Changed
- Main screen shows history and a link to General settings only.
- Diagnostics screen, its event log and the bubble test mode were removed.

### Fixed
- The accessibility service received no events (`packageNames=""`), so the bubble never appeared.
- The bubble was inflated without the app theme (crash when the service connected).
- Ordinary fields (URL bar, web and long-message fields) were treated as password fields.
- Microphone: stayed open after dictation ended; always open in path B; a failed or
  revoked recorder spun or crashed; path B was lost after a restart and was blocked without the
  notification permission.
- The bubble waited about 20 seconds after the model was released while it was still shown.
  The model now stays loaded while the bubble is visible (not yet checked on a phone).
- A lost microphone (for example a phone call) threw away what had already been said.
- Text insertion: wrong or missing focused field after touching the bubble; two fields with the
  same id were treated as one; no space between dictations on Android 13+.
- Bubble: could leave the screen, stale buttons and messages, messages lost when it closed.
- Engine: could be released during a decode, could freeze the main thread, was released when
  an app screen merely closed; thread setting applied late.
- VAD is now fed one window at a time.
- Screens: dead permission button, silent bubble test, idle timeout stopped at 110 s,
  wrong accessibility settings screen, microphone test crash without permission.
- Build: preview and CI runs cancelled each other; CRLF line endings broke the shell scripts.

### History
- Dictated text is kept in the app: the three newest on the main screen, all of them on the
  History screen, with copy, delete and an off switch.

### Interface
- New look built from the icon's teal and pencil wood, with a dark theme and the Vazirmatn font.
- The bubble writes your voice as a right-to-left calligraphy stroke, shows the time, can be
  dragged while recording, rests against the screen edge and follows light/dark changes.
- Setup steps that do not apply to the phone are hidden.
- Screens no longer draw under the system bars; license texts read left to right.

### Tests
- Added project guard tests, VAD windowing tests and an engine holder test. See TESTING.md.

### Repository
- GitHub Actions pinned to commits, least-privilege tokens, pull requests never signed, signing
  secrets limited to the signing step, Gradle download checksummed.
- Added SECURITY.md and RELEASE.md; removed the unused instrumented-test setup and strings.
