## Why

Step 6 of the plan is the v1 release: what has to be true, checked on a real phone and written down, before `v1.0.0` is tagged. Some of it is a walk with TalkBack that no test replaces, some is store material, and one part — localisation — waits on a second language and on a design decision about how refusals are phrased.

## What Changes

- **Walk every screen with TalkBack on the Pixel 10a**: reading order, announcement length, and the tray with the screen curtain on (`docs/architecture.adoc`, "Accessibility"). Fix what the walk finds.
- **Localisation, once a second language exists.** Decide first: does a refusal (`ValidationMessage`, `core/collection`'s reader, `NotationReference`, and the app's download and file-reading helpers) keep its English words, or become a typed reason the screen phrases; and is percent typography (`"0 %"`, `"< 0.1 %"`, `"%.1f %%"`, `"—"`) text? Refusal sentences are assembled in plain-Kotlin modules that may not depend on Android, so a typed reason is a design change as much as a code one, and it is what translation waits on; the space before `%` is a convention that differs by language. Today `accessibility`' `English only ships` holds and those messages are exempted by name.
- **The colour picker's sliders are 44 dp tall**, the one recorded exception to 48 dp targets (`accessibility`, `Touch targets are at least 48 dp`), because Material fixes a slider's height; waiting on Material, or replaced by a slider of our own (`design-system-alignment`, "The slider has no design").
- **Play Store**: metadata, screenshots taken from the real app, and a privacy statement (what is recorded and that it stays on the phone — `statistics`, `Statistics stay on the phone`).
- **Tag `v1.0.0`**: with a passing `fairness/record.txt` for the physics as tagged (`tools/fairness.sh` on the phone, 100,000 throws a shape), through the release workflow, which refuses a tag whose physics has no passing record; APK `dInfinityApp-1.0.0.apk`, R8-optimised and signed. Releases are immutable.

Decided: the TalkBack walk, the store material and the tag are required for v1. Still the owner's call: the localisation decisions (only once a second language exists), whether the 44 dp sliders ship in v1, and the privacy statement's wording.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. A fix the TalkBack walk makes that changes what a screen reader hears adds an `accessibility` delta to this change; the localisation decision, when taken, changes `accessibility`' `Every word a person reads is a string resource` and `English only ships`.

## Impact

- Any screen the TalkBack walk faults; `ui/common` (`ColourPicker`) if the sliders change; for localisation, `dicesets/validation` (`ValidationMessage`), `core/collection`, `feature/settings` (`NotationReference`), the app's download and file helpers, and every percent formatter.
- `README.adoc` (feature list, platform), a privacy statement document linked from `README.adoc`'s table, `docs/build-setup.adoc` (release), `docs/STATUS.adoc`.
- Fairness: a release needs a passing record for the physics as tagged; any physics change since the last record (2026-11-06 at `e271b3a7`) costs a `tools/fairness.sh` run on the Pixel 10a (about 21 minutes).
- Device runs: the TalkBack walk and the screenshots on the Pixel 10a; `./gradlew connectedDebugAndroidTest` on the emulator and the phone before the tag.

Source: docs/TODO.adoc, Step 6 — v1 release, "Walk every screen with TalkBack on a real phone"
Source: docs/TODO.adoc, Step 6 — v1 release, "Localisation, once a second language exists"
Source: docs/TODO.adoc, Step 6 — v1 release, "Play Store metadata, screenshots from the real app, privacy statement"
Source: docs/TODO.adoc, Step 6 — v1 release, "Tag v1.0.0"
Source: docs/design-handover.adoc, Still open, "Two the app is waiting on" (percent typography; a refusal's words or a reason)
Source: findings (accessibility + app-settings), "colour-picker sliders 44dp waiting on Material"
Source: findings (accessibility + app-settings), "localisation (typed reasons for NotationReference, ValidationMessage, download/file helpers; percent typography)"
