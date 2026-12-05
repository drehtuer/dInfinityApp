## Why

The owner, 2026-10-22: the metal colours look right, but a Metal die drawn in the designer weighs what plastic does. A set file already has `density` (steel's is 7.8 g/cm³), the solver already uses it for mass, and the set details show it as grams per die; what is missing is the die: the Material step's six materials set roughness, metalness and translucency and nothing else.

## What Changes

- Weight becomes one of a die's own material fields in the face designer: each material brings its density — Plastic about 1.2, Resin 1.2, Glass 2.5, Stone 2.7, Metal 7.8 g/cm³ (Pearl's is still to be named, `design.md`).
- A person can still change the weight after choosing a material, inside the format's 0.5–8 g/cm³. How (a Weight control on the Material step, or the details screen's stepper reaching dice with a finish of their own) is the owner's call, `design.md`.
- A die copied from a set comes over with its set's density, so a die copied from `steel` stays steel-heavy.
- The draft file saves the die's density; `DiceSetToml` writes it as the die's own `density` key in "My dice" and named personal sets. Absent in an old draft, the die weighs what its set says, as today.
- **Physics change for the designer's dice**: a Metal die is six and a half times as heavy as before. The roll is still the physics' result; nothing decides a value outside the simulation.
- Then check whether the weight is *felt* as well as simulated: a heavy die bounces lower, and the knock and its sound should say heavy (`docs/TODO.adoc` 5.6, haptics and sound). Whether a heavy die should *sound* heavier is an open question (`design.md`), because impact strength is a change of speed and `density` reaches the physics, not the sound.
- Decided by the owner: weight per die, the five densities, a weight a person can still change, fairness re-run for a metal die. Still the owner's: Pearl's density, the way to change the weight, whether a weight off the material's value shows Custom, and the sound question.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `face-designer`: materials bring a density; the weight stays changeable; a copied die keeps its density; density in the draft and in the package.
- `dice-set-format`: an app-written package carries a designer die's own `density`.

## Impact

- Code: `designer` (`MaterialPreset`, `DieFinish`, `DraftFile`, `DiceSetToml`, the Material step), `feature/sets` (the Physical block's weight range now spans dice of different densities), `simulation/jolt` and `tools/fairness.sh` (a density argument for the fairness run).
- Physics and fairness: the solver's code does not change, so the physics fingerprint and `fairness/record.txt` stay valid; but a die of density 7.8 has never been shown fair, so `tools/fairness.sh` is run for a metal die (100,000 throws a shape at density 7.8) and its record kept beside the release record. If anything in the physics' files changes for it, the release record must be re-made too.
- Impact feedback: possibly `feature/roll`'s sound and haptics, only if the owner decides a heavy die should sound or feel heavier.
- Docs: `openspec/specs/face-designer/design.adoc` ("Material, colour and edges"), `openspec/specs/dice-set-format/design.adoc` ("Weight, translucency and size, as a person sets them"), `docs/architecture.adoc` (a new decision for weight per die), `docs/build-setup.adoc` ("Fairness before a release", the density argument).
- Device runs: `designer` and `simulation:jolt` device suites, `tools/fairness.sh` at density 7.8 on the Pixel 10a, the owner's feel of a metal die.

Source: docs/TODO.adoc, Step 4.6 Face designer, "Weight per die, so metal feels like metal"
Source: docs/TODO.adoc, Open questions, Rendering and physics, "Should a heavy die sound heavier?"
