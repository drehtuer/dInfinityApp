## Why

The design and the app disagree about sound. The design pass of 2026-09-17 removed the sound switch: the prototype's Settings offers haptics as its only feedback toggle. The app still generates an impact sound per table material and die size, and its Settings has a "Haptics and sound" section with two switches, "Feel the dice land" and "Hear the dice land", both on by default (`app-settings`, "Sound switch"). Removing the sound is a product decision rather than a drawing, so the row stays until the owner decides.

## What Changes

- Put the question to the owner (`design.md`): remove the impact sound (and its switch) from the app; add the sound row back to the design; or keep the sound and drop the switch.
- Record the decision as a numbered entry in `docs/architecture.adoc` and close the question in "Settings, and the screens with no presenter".
- Then, depending on the answer, either a prototype edit (row added back) or a follow-up delta to `app-settings` and `impact-feedback` (and, if sound goes entirely, `tables`' `sound` preset key).

Nothing is decided yet; the choice is the owner's. The owner's verdict on whether the tables sound like their surfaces (`review-feel-on-phone`, task 4.2) informs it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None now. Depending on the decision: `app-settings` ("Settings screen contents", "Sound switch", "Feedback switches share one section", "Roll-screen settings apply at the next visit"), `impact-feedback` ("Haptics and sound settings", "Nothing recorded when both outputs are off", the sound requirements), `power-saving` ("Impacts played back after the throw"), and `tables` ("Sound and light are named presets").

## Impact

- *Add the row back to the design*: `design/dInfinityPhone.dc.html` (Settings), `design/README.adoc`, `docs/design-handover.adoc`; no code.
- *Keep the sound, drop the switch*: `feature/settings` (one row and its string go), `SettingsRepository` (the stored key ignored or migrated), `feedback` wiring; Robolectric tests; docs as above.
- *Remove the sound*: the sound half of `feedback/` (`ImpactWaveform`, `PcmSpeaker`), the switch, and the table format's `sound` key — accepted and ignored, or refused. Refusing it would break existing table packages: **BREAKING** for the file format, a major version bump.
- Physics: none in any option; impacts are a reading, never an input. No fairness re-run.
- Device runs: on the Pixel 10a, the Settings screen and a roll with sound on and off for whichever option is chosen.

Source: docs/TODO.adoc, Open questions — Product, "Does the sound go?"
Source: docs/STATUS.adoc, Decisions pending, "Does the impact sound go?"
Source: docs/design-handover.adoc, "The pass also decided … the removal of the sound switch"
