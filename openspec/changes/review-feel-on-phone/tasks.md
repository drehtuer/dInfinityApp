## 1. Prepare

- [ ] 1.1 Install a debug build on the Pixel 10a (`dinfinity-phone`, `./gradlew :app:installDebug`), developer tools on, media volume fixed; note the `main` commit judged — verified by the app running and the commit written beside the verdicts

## 2. Pace

- [ ] 2.1 *The pace.* The tumble (60–120 rad/s, restitution 0.55) is approved; the travel was still a little fast at 0.5, so `RollPace.WATCHED` is now 0.4 and a 0.96 s 20d20 throw takes 2.4 s to watch. Is the travel right now, or too slow? Does `1d20` a dozen times still feel prompt? Does the speed change when the hand lets go (eased over 36 steps) read as intended? While the phone is still being shaken, do the dice answer at once (no slow motion under the hand)? — verified by the owner's verdict; a "no" names the new value for decision 65 and opens a change
- [ ] 2.2 *A big roll's quicker tail* (decision 88): throw `100d4` and `40d6` — does the end of the roll speed up smoothly rather than jump, and is the wait for the last few dice short enough now? Do `1d20` and `5d6` still feel unhurried? The numbers are `RollPace.TAIL_FROM_DICE` (10), `TAIL_STARTS` (0.25) and `TAIL_ENDS` (0.10) — verified by the owner's verdict

## 3. The screen while editing

- [ ] 3.1 *The keyboard* over the lower half of the tray while the formula is edited — right as it is, or should the tray shift up while editing (`2a`)? — verified by the owner's verdict

## 4. Haptics and sound

- [ ] 4.1 *Haptics:* throw `1d20`, `20d6` and `100d6` — a knock or a rattle; is one die among twenty still felt; are a hundred dice distinct knocks or one buzz (45 ms rate limit)? — verified by the owner's verdict
- [ ] 4.2 *Sound:* throw `5d6` on `felt-green`, `oak`, `dark-glass` and `plain` — does each sound like its surface? Does `2d20` against `20d6` read as size? In power-saving mode, is the one-second replay of the impacts a throw or an effect? — verified by the owner's verdict (and an input to `decide-impact-sound`)

## 5. Legibility

- [ ] 5.1 *Legibility at arm's length:* throw `5d6`, `5d20`, `3d4` (the long d4's narrow faces) and the d18 at the default pinch; can every number be read at arm's length? Record what `DieNumbers.FACE_SHARE` would need (the "0.78 or 0.78 squared" open question: once would make every number 28 % bigger, tray and designer together) — verified by the owner's verdict, passed on to that open question

## 6. Power saving

- [ ] 6.1 Power-saving feels instant and gives the same answer: throw the same formula in both modes a few times — does the result arrive at once, and does the answer look like the rendered tray's? — verified by the owner's verdict, and by `ModesAgreeTest` passing on the phone (`./gradlew :simulation:jolt:connectedDebugAndroidTest`)

## 7. Exploding rolls

- [ ] 7.1 *Exploding rolls:* throw `8d6!` and `20d6!` — does the wait between links read as part of the roll; does the added die look thrown (dropped from 25 mm); does it ever seem to pass through a die lying there (`ClearSpace` is the number)? Does a chain that fills the tray read its stop line as a rule or a bug? — verified by the owner's verdict

## 8. Board drops

- [ ] 8.1 *Does a die the picker adds read as dropped and tumbled?* Tap a d6 eight times quickly: does each land and roll rather than appear, and do the bumps look right? Remove one under a leaning die: does it fall plausibly? Put a saved roll of `8d6` on the table: can the eye follow the stream out of the one spot? Does `40d6` read as a patter rather than a wait? The numbers to turn are `BoardDrops.DROP_SPOT` (the middle of the tray), `SPOT_JITTER_MM` (1.5), `DROP_INTERVAL_SECONDS` (0.1), `LONGEST_STREAM_SECONDS` (4), `DROP_HEIGHT_MM` (60), `LEAST_SLIDE_MM_PER_SECOND`–`MOST_SLIDE_MM_PER_SECOND` (40–150), `MOST_DOWNWARD_MM_PER_SECOND` (150) and `LEAST_SPIN_RADIANS_PER_SECOND`–`MOST_SPIN_RADIANS_PER_SECOND` (9–18) — verified by the owner's verdict
- [ ] 8.2 Run `BoardSettlerTest` on the phone and read its timings (`adb logcat -s dinfinity.board`) — verified by `./gradlew :simulation:jolt:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=de.drehtuer.dinfinity.simulation.jolt.BoardSettlerTest` passing, and the timings written into `openspec/specs/roll-screen/design.adoc` beside the verdict

## 9. A real hand

- [ ] 9.1 *With a hand:* shake the phone held vertical and held upside down, for real. `ExtremeInputTest` covers what a machine can drive — verified by `ExtremeInputTest` passing on the phone and the owner's verdict that the dice go the way the hand went in both holds
- [ ] 9.2 *Does a real swing spread the dice* (decision 87, tuned on synthetic hands)? Shake `20d6` from the wrist in each direction: do the dice still gather at the top of the phone, or spread? — verified by the owner's verdict, written into decision 87

## 10. Record

- [ ] 10.1 Write each verdict beside its task; open a change for every "no" and link it here; update `openspec/specs/roll-physics/design.adoc`, `openspec/specs/impact-feedback/design.adoc`, `openspec/specs/roll-screen/design.adoc` and decisions 65, 87 and 88 in `docs/architecture.adoc` where a verdict settles a question they leave open — verified by review

## Workflow follow-up

- Update `docs/STATUS.adoc` ("Blocked / waiting on": the pace, sound and haptics verdicts; `Last updated`).
- Archive the change (`openspec archive review-feel-on-phone`) in the pull request that records the verdicts.
