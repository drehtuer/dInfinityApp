## Why

The open question "Flat surfaces wear a mirror lacquer nobody asked for" looks settled by decision 106 — the dice material now sets its coat on every surface, nought included, and flat looks have their sheen taken out through `SurfaceLight` as the textured ones do — but several design texts still describe the old state, and one omits a plate title. This change checks the code, confirms on the phone where a number is quoted, and corrects the text; it changes no behaviour.

## What Changes

- Verify in the code that the open question is closed: `DiceMaterial`'s `COAT` writes `material.clearCoat` and `clearCoatRoughness` on every surface (decision 106), and `DiceMaterial.floorOf` passes a flat look's colour through `SurfaceLight.facingUp(roughness).baseFor(...)`.
- Read on the Pixel 10a what the flat felt now draws as (`StudioLightDeviceTest` logs "felt #1f5e3a drew as ..."): the old text quotes (34, 89, 58) under the mirror coat and predicted a red of about 45 with the coat written and no sheen correction.
- Correct `openspec/specs/tables/design.adoc`, "What the floors draw as": its last paragraph ("A flat look ... whose lacquer Filament leaves on at full strength ... noted in `docs/TODO.adoc`") is stale since decision 106.
- Correct `openspec/specs/tray-rendering/design.adoc`: the bullet "The felt has no weave yet" (felt is drawn from a CC0 picture with normal and roughness maps by `DiceMaterial.TABLE_SOURCE`, decision 92), and "Performance, and how it is measured", which says decision 89 added "a variance shadow map with its mip chain for the soft shadow" — the shadow is PCF (`FilamentStage`, `View.ShadowType.PCF`; PCSS was tried and dropped).
- Correct `openspec/specs/roll-screen/design.adoc`, "Preparing the dice": its list of titles omits _the glowing dice_ (`roll_preparing_glow`, "Preparing the glowing dice") and its defaults omit the glow mask's 0.3 s (`ShaderTimings.DEFAULTS`, `Variant.GLOW`). The requirement in `tray-rendering` ("Compile progress estimate") lists only opaque, translucent and table defaults; that is corrected with measured figures by `review-rendering-on-phone`.
- Drop the open question from the plan.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. The specs (`tray-rendering` "Dice are lacquered": tray surfaces have no clear coat; `roll-screen` and `tray-rendering` "Preparing the dice plate": the glowing dice named) already match the code; only design texts are stale.

## Impact

- Docs only: `openspec/specs/tables/design.adoc`, `openspec/specs/tray-rendering/design.adoc`, `openspec/specs/roll-screen/design.adoc`.
- Code: none, unless the check finds the code is not as the findings say — then this change stops and becomes a fix.
- Device run: `StudioLightDeviceTest` and `TableTextureDeviceTest` on the Pixel 10a, to quote today's numbers.
- Physics and fairness: none.

Source: docs/TODO.adoc, Open questions, Rendering and physics, "Flat surfaces wear a mirror lacquer nobody asked for"
Source: findings (tray-rendering + tables), "tables 'What the floors draw as' last para says flat looks under full mirror coat - stale since decision 106", "felt weave bullet contradicts TABLE_SOURCE", "Performance para says variance shadow map, code PCF (FilamentStage.kt:182)", "Preparing the dice misses 'Preparing the glowing dice' (roll_preparing_glow) + 0.3 s estimate"
Source: findings (shake-input + roll-screen ...), "Preparing the dice misses glow material"
