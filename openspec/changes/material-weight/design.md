## Context

`density` is a set-file material key (0.5–8 g/cm³, default 1.2), the solver takes mass as uniform density over the hull, and `core/model`'s `DieVolume` gives every catalogue shape's exact volume on the JVM, which is what the details screen's Physical block uses for grams per die (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person sets them"). A personal set's weight stepper moves the *set's* `density` (`[defaults]`, `PhysicalStore`), measured against a d6 of the set's size, in 0.1 g steps. The designer's six materials (Plastic, Pearl, Resin, Glass, Metal, Stone) set roughness, metallic and translucency only, so a Metal die drawn in the designer weighs what a plastic one does: 0.9 g for a 16 mm d6, where the `steel` sample set's is 5.9 g.

## Goals / Non-Goals

**Goals:**

- A designer die's weight follows its material, as its look does.
- The weight is still a person's to change.
- A heavy die is shown fair before a release carries it.

**Non-Goals:**

- Changing the solver, restitution or friction per material (those stay the set's).
- Deciding the built-in set's size (change `builtin-set-size`).

## Decisions

- **Density, not grams, is what the die carries.** A set file keeps `density`; grams depend on the shape and size, so the die's own field is its density and the screen keeps saying grams.
- **The densities** are the owner's (2026-10-22): plastic about 1.2 (acrylic), resin 1.2, glass 2.5, stone 2.7, metal 7.8 (steel, as the `steel` sample set). All inside the format's 0.5–8, so the validator clamps nothing.
- **A die with its own density keeps it over `[defaults]`**, as a die with its own finish keeps its translucency today, so the Physical block's weight becomes a range across dice of different densities ("A set whose dice differ is quoted as a range").
- **Fairness at density 7.8.** The fairness record is made at the default material. A uniform-density convex die is fair whatever its density in principle, but a heavier body changes how contacts resolve in the solver, and the owner asked for the run: `tools/fairness.sh` gains a density argument and is run at 7.8.

## Risks / Trade-offs

- [A metal die at 7.8 changes settle times and re-throw shares; the harness bars were measured on plastic] → run `tools/harness.sh` for `20d20` with metal dice and record the figures beside the plastic ones; no bar moves in this change.
- [Mixing a 5.9 g and a 0.9 g die in one throw shows the solver's mass-ratio weakness (overlap, jitter)] → the harness run includes a mixed throw; a settled die that twitches is a bug and blocks the change.
- [Old drafts] → no density reads as "no weight of its own", so nothing changes until a material is chosen again.

## Open Questions

- **Pearl's density.** Not in the owner's list. Pearl is milky resin (25 % translucency), so 1.2 like Resin is the obvious answer; the cost is one constant either way.
- **How a person changes the weight.** (a) A *Weight* control on the Material step, in grams for the die being drawn, drawn in `design/` first: per die, matches "one of a die's own material fields", costs a prototype edit and a slider. (b) The details screen's weight stepper also moves dice that have a finish of their own, scaling each one's density: no new control, but one tap moves a metal and a plastic die together and loses "metal is 7.8". (c) Both.
- **Does a die whose weight is off its material's value show Custom?** Yes keeps the menu honest (Custom means "none of these"), no keeps a slightly lighter Metal called Metal. Today's rule: a die matching none shows Custom.
- **Should a heavy die sound heavier?** `density` reaches the physics, not the sound. An impact's strength is a change of speed, and its pitch tracks size only (`impact-feedback`, "Pitch tracks die size and impact strength"), so a heavy die that bounces lower may even sound *softer*. The old note said it "needs a hull volume the catalogue does not compute"; `DieVolume` now gives the volume on the JVM, so mass is available and the remaining cost is (a) scaling volume and lowering pitch with mass in the sound and haptic tick (an `impact-feedback` change, the impact record gains the die's mass), or (b) leaving sound as it is and letting the lower bounce say "heavy". Decide after the owner has felt a metal die (task 4.2).
