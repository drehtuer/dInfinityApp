## Why

Decision 46 compiles Filament's materials on the device with `filamat-android`, which leaves the door open to a dice set bringing its own material rather than only its own parameters. The door stays shut in v1, because a shader is code and the architecture's second goal is "Dice sets are data, never code". Opening it after v1 needs a decision first: what a stranger's shader may do, a compile-time limit and an instruction cap.

## What Changes

- Decide whether author-supplied materials are allowed at all, and in what form; design.md sets out the options (keep the door shut, a declarative material made of fixed building blocks, or a restricted shader fragment) with what each may do and what each costs.
- If allowed: fix the limits the validator enforces — what the material may read and write, a compile-time limit on the phone, an instruction cap — and how it is compiled, cached and announced ("Preparing the dice" for a package's own material).
- If allowed, the set format gains a key for it: a new feature, not breaking (existing files are unaffected), and a minor version. The validator (`dice-set-validation`) carries every new check; no path around it.
- Owner's call: everything above. Nothing is built before the decision.

## Capabilities

### New Capabilities

None until the owner decides; an allowed form may become its own capability (e.g. `author-materials`).

### Modified Capabilities

None until the owner decides; then `dice-set-format` (the key), `dice-set-validation` (the limits), `tray-rendering` ("Materials compile once per version", "Preparing the dice plate") and `roll-screen` (the plate's titles).

## Impact

- Code (if allowed): `dicesets/format` and the validator, `render/filament` (`DiceMaterial`, `MaterialCache` keyed per package material, `ShaderTimings`, a compile guard with a time limit), `feature/roll` (the plate), `designer` (nothing unless the designer offers it).
- Security: the largest change to the threat model since packages began — a package would hand the GPU driver text to compile. `SECURITY.md` and `openspec/specs/dice-set-validation/design.adoc` are updated with the decision.
- Physics and fairness: none — a material is a look; the physics never reads it.
- Docs: decision 46 and goal 2 in `docs/architecture.adoc`, `openspec/specs/dice-set-format/design.adoc`, `openspec/specs/tray-rendering/design.adoc` ("Everything a package may vary is a number going into it").

Source: docs/TODO.adoc, After v1, "Author-supplied materials — needs a decision on what a stranger's shader may do, a compile-time limit and an instruction cap (decision 46)"
