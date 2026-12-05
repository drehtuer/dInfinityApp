## 1. Settle the open questions

- [ ] 1.1 Put `design.md`'s Open Questions to the owner — big throws past 18 dice, a let-go before the last spawn, whether re-throws / earned / picked dice stagger, whether the height bands stay — and record the answers in `design.md` "Decisions" — verified by the owner's verdict
- [ ] 1.2 Revise this change's deltas to match the answers (e.g. a compressed interval in `shake-input`'s "Dice spawn when the shake begins", a modified "Dice leave the hand one after another" if late dice are tossed as they spawn) — verified by `OPENSPEC_TELEMETRY=0 openspec validate stagger-board-spawn --strict`
- [ ] 1.3 Record the decision in `docs/architecture.adoc`'s key decisions log (85 ms in whole steps, inside the seed, no shove) — verified by review

## 2. The spawn schedule in the simulation

- [ ] 2.1 Give each die of a throw a spawn step (`SpawnLayout` or a schedule beside it, 10 steps apart), derived only from the throw, and carry it in the throw's digest — verified by JVM unit tests in `simulation/api` / `simulation/jolt` for the schedule (first die on step 0, die k on step 10·k, the answers of 1.1 for big throws) and every new branch, keeping function and branch coverage up
- [ ] 2.2 Park every die out of play until its step and respawn it once at its cell with its spawn throw (`PhysicsWorld.respawn`, as `BoardBody.dropStep` does), lifted over whatever is under the cell — verified by `LiveRollTest`/`RollLoopTest` cases: a die before its step touches nothing; a late die never starts overlapping; no die in play is moved by the spawn
- [ ] 2.3 Same roll in every mode: live, replay, headless and power-saving spawn on the same steps and reach the same faces — verified by a JVM test through the host bridge and `./gradlew :simulation:jolt:connectedDebugAndroidTest` on the emulator
- [ ] 2.4 Update `openspec/specs/roll-physics/design.adoc` (prevention list: staggered in time as well as, or instead of, height; "Timestep and determinism": the schedule is in the digest) — verified by review

## 3. Drawing and the result sheet

- [ ] 3.1 A die not yet in play is left out of the frame and appears at its cell on its step (`render/filament`, as `BoardTrack.inPlay` / `Stage.put` do for the board) — verified by a `TrayRendererTest` case
- [ ] 3.2 The result sheet waits `min(2400, 950 + (n − 1) × 85)` ms from the frame the first die appeared, on a rendered tray only; power-saving does not wait — verified by Robolectric tests in `feature/roll` (1 die: 950 ms; 19 dice and more: 2,400 ms; power-saving: no wait; a settle later than the bound is not delayed further)
- [ ] 3.3 Rewrite `openspec/specs/roll-screen/design.adoc`, "The dice are to arrive one at a time — not built yet", as built (keep the paragraph on why the prototype's shove is not ported), and `openspec/specs/shake-input/design.adoc`, "Shake input" ("The dice are spawned when the shake begins") — verified by review
- [ ] 3.4 Check the prototype in `design/` still matches (85 ms, the sheet's wait) and note in `design/README.adoc` that the shove is the prototype's stand-in for a solver, not a specification — verified by review

## 4. Physics re-measured

- [ ] 4.1 Re-record the golden cases on one device and run the suite on the other (`docs/build-setup.adoc`, "Re-recording the golden cases": `adb logcat -c`, `./gradlew :simulation:jolt:connectedDebugAndroidTest`, `adb logcat -d -s dinfinity.golden:I -v raw | grep -P '^\d+\t'`); the diff's `spawn` column changes and is reviewed — verified by `GoldenCasesTest` (JVM) and `GoldenDeterminismTest` passing on the emulator and the Pixel 10a
- [ ] 4.2 Re-run the harness on the Pixel 10a: `tools/harness.sh` (1,000 rolls of 20d20) and the 1–100 d6 sweep; no roll gives up, no die read while standing on another, re-throws and overlap no worse than the latest table in `docs/STATUS.adoc` — verified by the harness output, figures written into `openspec/specs/roll-physics/design.adoc`
- [ ] 4.3 Re-run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit `fairness/record.txt` — verified by a passing record for this physics
- [ ] 4.4 Linters clean — verified by `./gradlew lint detekt ktlintCheck`
- [ ] 4.5 Judge on the Pixel 10a: throw `1d20`, `5d6` and `20d20` — do the dice read as leaving the hand one after another rather than as a delay, does any settled die move other than by being hit, and does the result sheet arrive with the last landing rather than before or long after? — verified by the owner's verdict

## Workflow follow-up

- Update `docs/STATUS.adoc` (the stagger done; fairness record refreshed; `Last updated`).
- Archive the change (`openspec archive stagger-board-spawn`) in the pull request that finishes it.
