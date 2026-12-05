## Context

- **The design**: the design pass of 2026-09-17 removed the sound switch (`docs/design-handover.adoc`: "the removal of the sound switch"). The prototype's Settings has Appearance, Table view, Power-saving mode, Haptics, Division and Accent colour, and nothing else; haptics is the only feedback toggle (`docs/architecture.adoc`, "There is no longer a sound switch in the design").
- **The app today** (`openspec show app-settings --type spec`): Settings shows "Haptics and sound (two switches)" as one section with one sentence above both; "Hear the dice land" is on by default and makes the table's impact sound from the next roll-screen visit; with both switches off a roll records no impacts. `impact-feedback` generates five presets (`felt`, `wood`, `glass`, `stone`, `plastic`) in plain Kotlin into an `AudioTrack` — no decoder — pitched by die size and impact strength; dice hitting dice use `plastic`. Power-saving plays the impacts back over about a second after the throw. A table names its preset with the validated `sound` key (`tables`, "Sound and light are named presets").
- `docs/architecture.adoc` keeps the row "until it is taken" and calls removal "a product decision rather than a drawing".

So the question is not whether to add a switch — the app has one — but which side gives way: the app or the design.

## Goals / Non-Goals

**Goals:**

- One answer, numbered in the decision log, after which the design, the app and the specs agree.

**Non-Goals:**

- Re-tuning the sound presets (that is `review-feel-on-phone`'s judgement and any change it opens).
- "Should a heavy die sound heavier?" (TODO, Open questions — Rendering and physics), which only matters if the sound stays.

## Decisions

None yet; the choice is the owner's.

## Risks / Trade-offs

- [Removing the sound breaks table packages] → keep `sound` accepted and ignored rather than refused, or accept a major version bump.
- [Sound with no switch] → a player who wants quiet has only the phone's media volume; the haptics switch would stand alone.

## Open Questions

1. **Does the sound go?**
   - *Add the row back to the design* — the design follows the app: "Hear the dice land" beside "Feel the dice land" in the prototype's Settings. Cost: a prototype edit and a line in the hand-over; no code, no spec change.
   - *Keep the sound, drop the switch* — the app follows the design's Settings but keeps the sound: always on, subject to the phone's media volume. Cost: `app-settings` loses "Sound switch" and the two-switch section; `impact-feedback`'s "Nothing recorded when both outputs are off" becomes "when haptics are off and the media volume is zero" or is dropped; the stored setting is ignored; a player loses a control they have today.
   - *Remove the sound* — the app follows the design fully. Cost: deleting the sound half of `feedback/`, its tests, the switch, power-saving's sound replay; deciding whether the table format's `sound` key is ignored (no break) or refused (**BREAKING**, major version); the five tables' character is lost.
2. **If the sound stays, do dice-on-dice impacts stay `plastic` whatever the set's material?** Only relevant to the first two options; already the behaviour today.
