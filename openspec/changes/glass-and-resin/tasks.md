## 1. Lighter shadows for translucent dice

- [ ] 1.1 Confirm in Filament 1.76.1 whether `transparentShadow` combines with the resin material's screen-space refraction; if not, build the shadow-only proxy of design.md decision 1 — verified by a device test drawing an opaque, a resin and a glass d20 on green felt and comparing the felt in each shadow
- [ ] 1.2 Write the shadow share (`1 − transmission`, or the owner's floor from Open Question 3) as a pure function beside `DiceMaterial.Resin`, with a JVM test for opaque, Pearl, Resin and Glass, so function and branch coverage rise with the code — verified by `./gradlew :render:filament:testDebugUnitTest`
- [ ] 1.3 Add `FilamentStageTest.aTranslucentDieCastsALighterShadow` (glass lighter than resin lighter than opaque) and keep the opaque dice's shadow unchanged — verified by `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a, every test passing
- [ ] 1.4 Update `openspec/specs/tray-rendering/design.adoc` ("A die you can see into": the whole-shadow limit goes) — verified by `tools/build-docs.sh` building clean

## 2. Glass shows its own far side

- [ ] 2.1 Draw each glass die's back faces into the opaque pass before the refraction copy, tinted once, and only on frames with a translucent die in view — verified by a device test: a clear glass d6 on its face shows its far edges through its top face
- [ ] 2.2 Keep `aGlassyDieTakesTheColourOfTheFloorUnderIt` passing (≥ 30 % of body pixels take each floor's hue) — verified by the `render/filament` device suite on the Pixel 10a
- [ ] 2.3 Add a `ShaderTimings.DEFAULTS` entry and a plate title for any new variant, with JVM tests in `ShaderTimingsTest` — verified by `./gradlew :render:filament:testDebugUnitTest`

## 3. Resin scatters and is lit from within

- [ ] 3.1 Sample resin's transmitted image from a blurrier level and add the inside light in the body colour, leaving the coat and the opaque print as they are — verified by device tests: a pale resin d20 over oak shows no board edge; a resin d20's side away from the key is brighter than an opaque d20's of one colour
- [ ] 3.2 Keep `FilamentStageTest`'s glow tests and "Printing on translucent dice stays opaque" passing on the Halloween set's glowing frosted resin — verified by the `render/filament` device suite on the Pixel 10a
- [ ] 3.3 Record the technique and its numbers in `openspec/specs/tray-rendering/design.adoc` and a new key decision in `docs/architecture.adoc` — verified by `tools/build-docs.sh`

## 4. Between glass and resin (after the owner answers Open Question 1)

- [ ] 4.1 Record the owner's answer: continuum over `translucency` and `roughness`, or a `material` key — verified by the owner's verdict, written into design.md
- [ ] 4.2 If a key: add a delta for `dice-set-format` (key, default, refusal) and `face-designer` (what Glass and Resin write), validator and writer with JVM tests; if a continuum: JVM tests over the mapping at 0, 25, 60 and 100 % — verified by `./gradlew testDebugUnitTest`
- [ ] 4.3 Reword `dice-set-format`'s "Translucency" requirement ("lets the table and dice behind it show through"), which is true of glass only once resin scatters — verified by `openspec validate --strict`

## 5. Judged on the phone and paid for

- [ ] 5.1 Run `tools/gallery.sh --out build/before` before group 1 and `tools/gallery.sh` after group 3 — verified by both sets of PNGs pulled from the Pixel 10a
- [ ] 5.2 Owner's verdict on the phone: in the gallery's see-through throw and a roll of the resin and glass sample sets, does glass read as glass (far side and felt softened through it), does resin read as resin (nothing behind it, lit from within), are the shadows lighter in proportion and not stippled, and are Open Questions 2 and 3 answered — verified by the owner's recorded verdict
- [ ] 5.3 Re-measure frames with `tools/harness.sh --rendered` on 20d20 of the glass sample set and at the capacity limit: 60 fps and p99 under 16.6 ms at twenty dice, 30 fps at the limit; and the same on opaque dice, unchanged — verified by the harness output, written into "Performance, and how it is measured"
- [ ] 5.4 Run `./gradlew :render:filament:connectedDebugAndroidTest` on the Pixel 10a, including `StudioLightDeviceTest`, `TableTextureDeviceTest` and `DieGlintDeviceTest` — verified by 0 failed in its output

## Workflow follow-up

- Update `docs/STATUS.adoc` ("Next": glass and resin done; the last device run).
- Archive the change in the pull request that finishes it.
