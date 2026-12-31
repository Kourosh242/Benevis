# Design direction and pass log

## Direction (written before the passes)

- **Product.** Offline Persian voice typing on Android. A bubble next to the keyboard inserts what the user says.
- **Character.** Calm, exact, plain.
- **World.** Paper and ink. Neutrals are a cool grey-teal ramp (`bg`, `surface`, `ink`), tinted gently toward ink.
- **Moments.** None on the main screen. It is a utility, not a showcase.
- **Signature.** A status dot next to the service state. Teal when the accessibility service is on, muted when off. It is the only bright element on the screen.

## Pass 1 (main screen and general settings)

| Rule | Before | After |
|---|---|---|
| One bright element | Teal nib next to the title, and the teal status | Nib in ink; the status dot is the only accent |
| Spacing, 4 px grid | Row padding 20/16 start/end, caption margin 2 dp | Row padding 20 on all sides; caption margin 4 dp |
| Icons: one size, one stroke, muted | 24 dp, stroke 1.75, ink | 20 dp, stroke 1.5, muted (general rows and chevron) |
| Dividers line up with labels | Start 56 dp | Start 52 dp (padding + icon + gap) |
| Meta text readable | 12 sp history time | 13 sp, muted |
| Restrained copy | Unchanged (already short, no exclamation marks or trailing periods on labels) | — |

Not changed: colours (already neutral with one accent), type (two weights), card radius (16 dp, hairline stroke, no shadow), button styles.

## Pass 2 (dark mode and the theme switch)

- The night palette already existed in `values-night/colors.xml` (ink on a deep teal-grey, accent lifted to `#7FC3CE`). Nothing was re-coloured.
- Switch at the top of the main screen: moon = dark, sun = light, phone = follow system. The selected one gets the soft accent fill (`accent_soft`). Icons take the state colour list `segment_icon` (ink when selected, muted otherwise). Corner radii nest: segment 12 dp, item 10 dp, padding 2 dp.
- The choice is stored in `Settings.themeMode` and applied in `BenevisApp.onCreate` (before any screen is drawn) and when the switch is tapped (`AppTheme.apply`, which recreates the activity).
- The bubble is drawn by the accessibility service. It reads the in-app choice itself (`AppTheme.nightFlags`) and is rebuilt when the choice or the system theme changes, never during a dictation.

## Checks

- All layout XML parses.
- `R.drawable.bg_dot_on`, `bg_dot_off` and `R.id.serviceDot` are referenced and exist.
- Compilation and the on-device look are not verified here. CI compiles; the owner checks the look on the phone.

## Open

- Settings, About, Onboarding and History screens have not had a pass yet.
- Dark mode colours are the existing night palette; they have not been checked on a phone.
