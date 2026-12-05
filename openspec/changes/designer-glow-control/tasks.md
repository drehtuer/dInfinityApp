## 1. The control in the prototype

- [ ] 1.1 Settle the open questions in `design.md` with the owner (control shape, glow colour following the body colour, glow on the Solid view and swatch) — verified by the owner's answer recorded in `design.md` and in decision 111's entry in `docs/architecture.adoc`
- [ ] 1.2 Draw the Glow control on the Material step of `design/dInfinityPhone.dc.html` (with the Opacity slider the prototype still lacks beside it, if the design takes that on too), and update `design/README.adoc`'s map and `docs/design-handover.adoc` ("Screens whose shape still differs") — verified by the owner opening the prototype's Material step

## 2. Glow in the finish, the draft and the package

- [ ] 2.1 Add glow and glow colour to `DieFinish` (`of`, `on`, clamped to the format's 0–100 and colour rules), kept by `madeOf`, `coloured`, `rounded` and `opaque` — verified by JVM tests in `designer` covering a glowing and a non-glowing die on every method (function and branch coverage)
- [ ] 2.2 Read and write glow in `DraftFile`: absent reads as no glow, out-of-range values clamp — verified by JVM tests with a pre-change format-2 draft fixture, a glowing draft and an edited out-of-range draft
- [ ] 2.3 Write `glow` and `glow_color` per die in `DiceSetToml` only when the glow is above 0, and keep them over `[defaults]` when the details screen's steppers move — verified by JVM tests that run the written package through `DiceSetValidator` and compare a non-glowing "My dice" byte-for-byte with today's output
- [ ] 2.4 Base-die choice keeps a copied die's glow (Halloween `d20` as fixture) — verified by a JVM test of the presenter
- [ ] 2.5 Update `openspec/specs/face-designer/design.adoc` ("Material, colour and edges": replace "There is no glowing material"; "The draft file") and the last sentence of decision 111 in `docs/architecture.adoc` — verified by review in the PR

## 3. The control in the app

- [ ] 3.1 Build the Glow control on the Material step as drawn, with a TalkBack announcement in the Opacity slider's manner — verified by Robolectric tests of the screen (control present, value moves the finish, announcement text)
- [ ] 3.2 Run the linters (ktlint, detekt, Android Lint) and the JVM and Robolectric suites; coverage of `designer` must not fall — verified by `./gradlew check` and the coverage comparison against `main` in CI
- [ ] 3.3 Device run: `./gradlew :designer:connectedDebugAndroidTest :render:filament:connectedDebugAndroidTest` on the emulator, then on the Pixel 10a; every test passes, the glow tests among them — verified by the run's output
- [ ] 3.4 Owner's verdict on the phone: copy the Halloween `d20` into the designer, *Roll it* on black felt and on green felt; it glows as the set's own d20 does, the "Preparing the glowing dice" plate shows on the first throw, and a d6 raised from 0 % to 100 % glow reads as glowing rather than lit plastic — verified by the owner's answer, recorded in the PR

## Workflow follow-up

- Update `docs/STATUS.adoc` (the designer makes glowing dice; drop the line once old news).
- Archive the change in the PR that finishes it.
