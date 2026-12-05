## Context

Decision 46: Filament ships no default material, so every surface is compiled from `.mat` source on the device by `filamat-android` (not `matc` at build time), for the engine's own backend only, cached in `codeCacheDir` (`MaterialCache`) and recompiled after an update. That "leaves the door open to a dice set bringing its own material rather than only its own parameters … but that door stays shut in v1, because a shader is code" and the app never runs anything from a package (`docs/architecture.adoc` goal 2, "Dice sets are data, never code"; `openspec/specs/dice-set-install/design.adoc`, "The app never runs anything from the repository"). Today everything a package may vary is a number going into the app's own materials (`color`, `roughness`, `metallic`, `translucency`, `glow`, `edge_rounding`, a table's pictures and colours).

Compile costs on the Pixel 10a: opaque 2.4 s and resin 2 s measured; table 2 s, tone pass 0.2 s and glow mask 0.3 s assumed (`ShaderTimings.DEFAULTS`). A compile blocks the roll thread's drawing, which is why "Preparing the dice" exists (decision 95).

## Goals / Non-Goals

**Goals:**

- A decision, written as a key decision in `docs/architecture.adoc`, on whether and how a package may bring a material.
- If allowed: limits the validator can check before anything reaches the GPU, and a phone that stays usable whatever a package contains.

**Non-Goals:**

- Author-supplied meshes (a separate After-v1 item, `openspec/specs/dice-set-format/design.adoc`, "Shapes after v1").
- Any effect on the physics or the result.

## Decisions

Pending the owner (Open Questions).

## Risks / Trade-offs

- **GPU drivers are not a sandbox.** A shader that loops long or hits a driver bug can hang or reset the GPU (the whole phone's display), or crash the app; mobile drivers' compilers have had memory-safety bugs. Any text a stranger writes reaches that compiler.
- **What a shader may read.** In Filament a material samples what it is bound: a package material must only ever be bound its own package's textures, never the room cube, the refraction copy of the screen or another package's atlas.
- **Cost.** Each package material is another compile of about two seconds on first use and per update, another cache entry, another `ShaderTimings` line, and a frame-time cost nobody has measured.
- **Fairness is untouched**, but the promise "a face you cannot read is not a die" (`dice-set-format`) is: a material could hide the printed numbers. The validator cannot see a picture; a rule that ink stays on top of any material would be needed.

## Open Questions

1. **Allow it at all?** (owner)
   - *A. Keep the door shut.* No code, no new risk; decision 46's "door open" sentence becomes "door shut". Authors keep the parameters and the atlas.
   - *B. A declarative material.* A fixed set of building blocks the app owns (e.g. noise, marbling, flakes or sparkle, a gradient, a second colour), each with numeric parameters the validator clamps, assembled by the app into its own `.mat` source. Data, not code: goal 2 holds. Costs a library of blocks, one compile per combination actually used, and a format addition (non-breaking).
   - *C. A restricted shader fragment.* The author writes only the body of the surface function over a whitelist of inputs (UV, normal, the package's own textures, the die's parameters), no loops or only bounded ones, no derivatives or texture reads beyond the whitelist. Needs a parser the validator runs before `filamat` sees it, plus the two limits below. Breaks goal 2 as written; it would be reworded.
2. **The compile-time limit** (B or C): the compile runs on a background thread; above a limit (e.g. 10 s on the Pixel 10a, five times the resin material) the material is abandoned, the die drawn with the app's own material, and the package flagged. What limit, and is it per material or per package?
3. **The instruction cap** (C, and B if blocks can stack): measured how — source tokens before compiling, or the compiled program's instruction count from `filamat`'s output — and at what number, relative to the opaque material's own?
4. **Who may use it:** any installed package, or only sets written on the phone (the designer) where the author is the player?
