## Context

Decision 111 gave set files `glow` (per cent) and `glow_color` (default the die's `color`), drawn as Filament's emissive colour in the screen's units at up to 0.6 of white (`Glow.FULL`) plus a halo from a glow mask of its own (`GlowPass`). Glow and translucency are independent fields; a glow-in-the-dark die writes both. The face designer's Material step has four controls (Material menu, Colour row, Opacity slider, Edges slider; decisions 94, 97, 98, 102) and `DieFinish` holds six fields: roughness, metallic, translucency, edge rounding, body and number colour. A die copied from a glowing set comes over as Custom without its glow (`openspec/specs/face-designer/design.adoc`, "Material, colour and edges").

## Goals / Non-Goals

**Goals:**

- The designer can make every look a set file can make, glow included.
- A copied glowing die stays glowing.
- Old drafts and old packages read exactly as before.

**Non-Goals:**

- A glow that lights the felt (decision 111 left it out; separate change `glow-lights-felt`).
- Any physics change: glow is a look only.

## Decisions

- **Glow is its own control, not a seventh material.** A material sets roughness, metallic and translucency and keeps colour and rounding; glow is independent of all of them (decision 111), so a Material entry "Glow" would have to pick a translucency the player did not ask for. Alternative weighed: a "Glow-in-the-dark" preset (frosted resin plus glow, as the Halloween set). Rejected as the only way in, because it would hide the independence; it could be added later as a preset on top of the control.
- **Optional fields in the draft, not a new draft format.** Absent glow reads as no glow, so format-2 drafts written before the change open unchanged; the validator's ranges clamp what is read, as for the other finish values.
- **Written only when it glows.** A die with no glow carries neither key, so every existing "My dice" package rebuilds byte-for-byte the same (the reproducible export in `face-designer` holds).
- **Drawn first.** The prototype is the visual half of the specification: the control goes into the Material step of `design/dInfinityPhone.dc.html` before the app builds it, in the Opacity and Edges sliders' idiom.

## Risks / Trade-offs

- [The first throw of a glowing designer die compiles the glow shaders] → the "Preparing the dice" plate already covers it (`roll_preparing_glow`, about 0.3 s estimated, decision 95); the device run checks it shows.
- [A glowing die on a pale table reads as mint plastic, as the Halloween set first did] → the halo pass already answers that; the owner judges it on the phone.

## Open Questions

- **The control's shape** (the design's call): a slider 0–100 % in steps of 5 % like Opacity (one control, consistent; "0 %" means off), or a switch with a slider under it (clearer that most dice do not glow; one more row on a crowded step). Either costs one prototype edit and one Compose control.
- **Does the glow colour follow the body colour until it is chosen?** The format's default is `glow_color = color`. Following (a) keeps a re-coloured die's glow matching without asking, and needs a "chosen" flag in `DieFinish` and the draft; fixing it at the moment of copying (b) is simpler but leaves a stale green glow on a die repainted red.
- **Does the Solid view and the material swatch show the glow?** The Solid view draws faces on the body colour with one lamp; showing glow there (a) means an emissive term in the designer's own drawing; not showing it (b) leaves the tray as the only place to see it, through *Roll it*.
