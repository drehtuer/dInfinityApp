## 1. Keep the implementation notes

- [ ] 1.1 Move the three notes in `design.md` ("Implementation notes recorded only in the TODO": the result pull-up is its own component over an `Animatable` with `SheetSlide`, the test tag inside `Modifier.offset`, the arrival waiting inside the coroutine) into `openspec/specs/roll-screen/design.adoc`, "Two pull-ups, one bottom edge" — verified by review, and by `PullUpResultTest` still asserting positions through a tag inside `Modifier.offset`

## 2. Prepare the phone

- [ ] 2.1 Install a debug build on the Pixel 10a (`dinfinity-phone`, then `./gradlew :app:installDebug`), turn developer tools on in Settings, and note the `main` commit judged — verified by the app running on the phone and the commit written beside the verdicts

## 3. Throwing and the table

- [ ] 3.1 *The second shake.* Shake in strokes with short pauses and watch whether the dice answer the hand until it lets go; then, after the toss, shake again at dice still tumbling. Is the shake before the let-go read as the dice answering the hand, can a roll be kept going too long (twelve-second cap), and does a shake after the toss that does nothing read as calm or as the app not listening? — verified by the owner's verdict
- [ ] 3.2 *Pinch and pan.* Is 4× in far enough; does a two-finger drag read as moving the table; does a pinch zoom where the fingers are; does the wall rising at the far end of the pan read as the table, or as falling off it? — verified by the owner's verdict
- [ ] 3.3 *No tray shadow.* Wall and rim no longer cast. Does the wall–floor join still read as a corner (the darkening there is SSAO), on every built-in table? — verified by the owner's verdict
- [ ] 3.4 *The empty tray* says nothing (the welcome does, on a fresh install). Empty the formula: calm, or broken? — verified by the owner's verdict

## 4. Controls along the edges

- [ ] 4.1 *The result pull-up and the saved-roll pull-up.* Does the result arriving read as the answer; is the grip under the thumb; is there felt left to see a die at the bottom; do two stacked grips read as two things; is `SAVED ROLLS` needed on the lower one? — verified by the owner's verdict
- [ ] 4.2 *The formula tab* at the right edge: does it read as "the formula is in there", and does not seeing the formula cost more than the felt it gives back (`2a`)? — verified by the owner's verdict
- [ ] 4.3 *The formula's ×* (`openspec/specs/dice-notation/design.adoc`, "Emptying the field"): open the drawer on a long formula and tap the × at the end of the field — is it found without looking for it, is it far enough from the text that a tap meant for the end of the formula does not empty it, and does the keyboard stay up for the next one? — verified by the owner's verdict
- [ ] 4.4 *The dice pull-down:* does a shut menu read as "the dice are in there", and does the scrolling row read as "more dice" or as "the d20 is missing" (`1h`)? — verified by the owner's verdict
- [ ] 4.5 *Clearing the table* (decision 83): shake, and see whether the formula tab folding into `Dice` reads as "put away" rather than "gone", and whether opening `Dice` to reach the formula is one press too many. Double-tap the felt: do the controls leave and come back the way you expect, and is the double tap found at all without being told? Tap a die: is the ~300 ms before its ring appears noticeable, or does a pick still feel immediate? — verified by the owner's verdict

## 5. Picking and prompting

- [ ] 5.1 *Picking a die up* (decisions 76 and 84): push the sheet down, tap a die, and look at the accent ring round it on each table — does it pop out on the felt, light and dark, with whichever accent is set (the default and one other), and does it sit round the die you touched at every pinch? Does "Shake to throw the picked die" at the top say what picking is for, and is it in the way of a die you want to see? Then shake: does only that die go, does it land clear of the others, and does the struck-through face beside the new one on the sheet read as "thrown again"? — verified by the owner's verdict
- [ ] 5.2 *The shake prompt* (decision 84): land a die cocked (or a `1d6!` that explodes) — is "Shake to re-throw 1 die" at the top impossible to miss now, does it go the moment you shake, and does TalkBack read it once? — verified by the owner's verdict, with TalkBack on for the last part

## 6. Power saving

- [ ] 6.1 *Power-saving.* Turn power saving on, reopen the roll screen, shake `3d6` and `20d6`: the panel stands in the tray's place and the normal result sheet arrives. Does it feel instant, or broken — and is the design's progress indicator (`1z`) missed? — verified by the owner's verdict
- [ ] 6.2 Note for the change that rewrites `openspec/specs/power-saving/design.adoc`: its bullet "The UI shows the formula, a short progress indicator, then the result and breakdown as plain text/graphics" is stale against `PowerSavingPanel` and the normal sheet — verified by the note appearing in that change's tasks (or `docs/STATUS.adoc` if none exists)

## 7. The step's done-when

- [ ] 7.1 Type, roll and read every example in `openspec/specs/dice-notation/design.adoc` on the roll screen of the Pixel 10a — verified by the owner's verdict (each example read correctly on the sheet)
- [ ] 7.2 A seed gives the same result with the renderer on and off — verified by `ModesAgreeTest` passing on the emulator and the phone (`./gradlew :simulation:jolt:connectedDebugAndroidTest`), `PowerSavingTrayTest` on the JVM, and one live seed replayed in each mode on the phone coming to the same faces

## 8. Record

- [ ] 8.1 Write each verdict into this file beside its task; open a change for every "no" and link it here — verified by review
- [ ] 8.2 Update `openspec/specs/roll-screen/design.adoc` (and decisions 76, 83, 84 in `docs/architecture.adoc`) where a verdict settles a question they leave to the owner — verified by review

## Workflow follow-up

- Update `docs/STATUS.adoc` ("Blocked / waiting on": the 4.1 judgements done; `Last updated`).
- Archive the change (`openspec archive review-roll-screen-on-phone`) in the pull request that records the verdicts.
