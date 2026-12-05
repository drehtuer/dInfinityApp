## 1. Check the code

- [ ] 1.1 Confirm `DiceMaterial`'s `COAT` sets `material.clearCoat` and `material.clearCoatRoughness` on every surface, nought included, and that `DiceMaterial.floorOf` takes a flat look's sheen out through `SurfaceLight` — verified by reading `DiceMaterial.kt` and `DiceMaterialTest` (a flat floor's base colour differs from its written colour by the sheen), quoted in the PR
- [ ] 1.2 Confirm the shadow is PCF (`FilamentStage`: `view.setShadowType(View.ShadowType.PCF)`), felt and oak are drawn from pictures by `DiceMaterial.TABLE_SOURCE`, and `ShaderTimings.DEFAULTS` holds opaque 2,400, resin 2,000, table 2,000, tone 200 and glow 300 ms with `roll_preparing_glow` shown for `Variant.GLOW` — verified by reading the code and `ShaderTimingsTest`, quoted in the PR

## 2. Today's numbers on the phone

- [ ] 2.1 Run `StudioLightDeviceTest` and `TableTextureDeviceTest` on the Pixel 10a and read the logged "felt #1f5e3a drew as ..." lines (with and without the post pass) — verified by `./gradlew :render:filament:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.drehtuer.dinfinity.render.filament.StudioLightDeviceTest` and `adb logcat` output, both passing

## 3. Correct the texts

- [ ] 3.1 Rewrite the last paragraph of "What the floors draw as" in `openspec/specs/tables/design.adoc`: flat looks are drawn with no coat and their sheen taken out (decision 106), with the flat felt's colour as measured in 2.1; drop the reference to `docs/TODO.adoc` — verified by `tools/build-docs.sh`
- [ ] 3.2 Replace "The felt has no weave yet" in `openspec/specs/tray-rendering/design.adoc` with a pointer to "The table's surface" (felt from a CC0 picture with its normal and roughness maps, decision 92) — verified by `tools/build-docs.sh`
- [ ] 3.3 Correct "Performance, and how it is measured": decision 89 brought 4× MSAA (dropping FXAA), a 2,048-pixel PCF shadow map over the tray alone and a 256-pixel reflection cube — not a variance shadow map — verified by `tools/build-docs.sh`
- [ ] 3.4 Add _the glowing dice_ to the titles and the glow mask's 0.3 s (assumed) to the defaults in "Preparing the dice", `openspec/specs/roll-screen/design.adoc` — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` if it quotes any corrected figure.
- Archive the change in the pull request that finishes it.
