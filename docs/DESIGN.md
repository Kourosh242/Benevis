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

## Checks

- All layout XML parses.
- `R.drawable.bg_dot_on`, `bg_dot_off` and `R.id.serviceDot` are referenced and exist.
- Compilation and the on-device look are not verified here. CI compiles; the owner checks the look on the phone.

## Open

- Settings, About, Onboarding and History screens have not had a pass yet.
- Dark theme is not designed (the app uses the light palette).
