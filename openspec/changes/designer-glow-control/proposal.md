## Why

A set file can make a die glow (`glow`, `glow_color`, decision 111) and the face designer cannot: a die copied from a glowing set, the Halloween one say, comes over as Custom with its colour and translucency and without its glow, and is saved that way. The owner wants the designer to make what a set file can make.

## What Changes

- The Material step gains a **Glow** control that sets the die's glow (0–100 %) and its glow colour. Its shape is drawn in the prototype in `design/` first (Material step of `dInfinityPhone.dc.html`), then built.
- A die chosen as base from a glowing set keeps its glow and glow colour instead of losing them.
- `DieFinish` carries `glow` and `glow_color`; the draft file saves and restores them (absent means no glow, so every existing draft reads as before); `DiceSetToml` writes them as the die's own keys into "My dice" and named personal sets.
- The requirement "No glow in the designer" is removed.
- Decided by the owner: the control exists (decision 111, `docs/TODO.adoc` 4.6). Still the owner's (and the design's) call: the control's shape, its steps, and whether the glow colour follows the body colour until chosen (`design.md`).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `face-designer`: a Glow control on the Material step; glow kept from a copied die; glow saved in the draft and written into the package.
- `dice-set-format`: an app-written package carries a designer die's glow as that die's own keys.

## Impact

- Code: `designer` (`DieFinish`, `DraftFile`, `DiceSetToml`, the Material step's presenter and screen); `render/filament` unchanged (it already draws `glow`).
- Prototype: `design/dInfinityPhone.dc.html` Material step, `design/README.adoc`, `docs/design-handover.adoc` ("Screens whose shape still differs").
- Docs: `openspec/specs/face-designer/design.adoc` ("Material, colour and edges", the paragraph "There is no glowing material"), `docs/architecture.adoc` decision 111's last sentence.
- Physics: none. Glow is a look only and the physics does not read it, so `fairness/record.txt` stays valid and no golden case moves.
- Device runs: `designer` and `render:filament` device suites on the emulator, then the Pixel 10a; the owner's eye on a glowing designer die on the tray.

Source: docs/TODO.adoc, Step 4.6 Face designer, "A Glow control on the Material step"
