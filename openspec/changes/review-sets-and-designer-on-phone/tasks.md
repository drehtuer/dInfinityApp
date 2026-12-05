## 1. Prepare the phone

- [ ] 1.1 Install the current debug build on the Pixel 10a (`dinfinity-phone`, then `./gradlew installDebug`) with the five sample sets installed; `./gradlew :dicesets:install:connectedDebugAndroidTest :designer:connectedDebugAndroidTest` pass on the phone first, so the verdicts are about looks rather than faults — verified by the run's output

## 2. Dice sets (Step 4.4)

- [ ] 2.1 Install the five `sample-sets/` from a file (the zips: `marble.zip`, `steel.zip`, `green-resin.zip`, `red-glass.zip`, `halloween.zip`) and from a link (their GitHub folders, `…/tree/main/sample-sets/<name>`). Does marble read as stone with its numbers cut in, steel as metal, green resin as half see-through and red glass as clear? Does each refusal or note say something useful? — verified by the owner's verdict, recorded in the PR
- [ ] 2.2 The Halloween set: roll `{halloween:d20}` and `6{halloween:pumpkin}` on a dark table (black felt, dark glass) and on green felt. Does it read as glow-in-the-dark resin rather than a lit green plastic, with the black numbers standing out? Do the three pumpkin faces read as jack-o'-lanterns at arm's length? Is `glow = 70` right, or too bright to see the frosting? — verified by the owner's verdict; a new `glow` value goes into `sample-sets/halloween` as a new version in a change of its own

## 3. Face designer (Step 4.6)

- [ ] 3.1 The d10's and the d18's own kites (decision 86): open a d18 in the designer. Does the long, narrow canvas still leave room to draw, and does a whole-face fill and a stamped number land on the thrown die edge to edge, nothing spilling onto the neighbouring faces? A drawing made on a kite die before the change shows larger in the editor than it was drawn (format-1 drafts scaled 1.31× on a d10, 1.33× on a d18) — is that read as the die's size or as a fault? — verified by the owner's verdict
- [ ] 3.2 The three steps (decision 99): is it clear where you are, and do Back, Next and *Roll it* feel right? A die drawn on some faces: drawn faces show no number, the others do (decision 96). A dark body colour: edges and corners in it, undrawn faces printed white (decision 97). The pen's lines on the Solid tab, foreshortened as the face turns. In the dark theme, does *Guide* show and hide the faint number? — verified by the owner's verdict
- [ ] 3.3 The *Opacity* slider (decision 102): is "75 % opaque: 25 % of the light goes through" the right way to say it, are five per cents fine enough, and does a die between Pearl and Resin look like one on the tray? — verified by the owner's verdict
- [ ] 3.4 The *Material* menu and the *Edges* slider (decisions 94, 98): make a d20 each of Plastic, Pearl, Resin, Glass, Metal and Stone and *Roll it*. Does each look like its name on the felt and on the oak — Pearl milky rather than faded, Resin clear enough to see the felt bent through it, Glass clear, Metal metal rather than grey plastic, Stone matte? Does the swatch beside the menu hint at the right one? Then a d6 and a d4 at 6 %: do the edges look round and do they still read as dice? — verified by the owner's verdict
- [ ] 3.5 Named personal sets (decision 79): a drawing saved into a named set is a copy and also stays in "My dice" — is that what somebody expects, or should a set-only drawing leave "My dice" alone? Does the line under the name field ("Its id will be brass-bone: that is what notation calls the set") read as help rather than jargon, and is a refused name's sentence clear about what to change? — verified by the owner's verdict, added to decision 79 in `docs/architecture.adoc`
- [ ] 3.6 The drawing tools: does the bucket close a loop somebody meant to close (ends within 0.08 of the canvas)? Does the Solid tab's turning d20 read as a die being turned over; is one lamp enough; does the selected-face outline find a face at the back? Does a drawing read as *theirs* at tray distance, a d10's at all? Do seven 44 dp tool glyphs need captions? Does the test-throw banner read as "you are testing this"? Is `Clear face`, in words under the strip, where a thumb looks for it (decision 82)? — verified by the owner's verdict

## 4. Act on the verdicts

- [ ] 4.1 For every verdict that asks for a change, open an OpenSpec change named in the verdict (prototype first where it is about looks); for every one that does not, note it in the PR — verified by the list of verdicts and resulting change names in the PR description

## Workflow follow-up

- Update `docs/STATUS.adoc` (the judgements done; "Blocked / waiting on" no longer lists them).
- Archive the change in the PR that records the verdicts.
