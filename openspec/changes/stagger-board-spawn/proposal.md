## Why

The design has the dice of a throw arrive one at a time, 85 ms apart, with the result sheet waiting for the last of them; the app releases every die of a throw at once and staggers them only in height (`SpawnLayout`'s three height bands). `openspec/specs/roll-screen/design.adoc` says so: "The dice are to arrive one at a time — not built yet."

## What Changes

- A shake that throws dice spawns the first die at once and each of the others 85 ms of simulated time after the one before it, in whole 1/120 s steps, so the dice leave the hand across a beat rather than in one cluster. (This is the *throw's* spawn; the board's drop already streams its dice 0.1 s apart and is unchanged.)
- The spawn schedule is part of the throw: derived only from the throw, the same live, replayed, headless and in power-saving mode, and covered by the golden digest. It is one world, so the capacity rule is unchanged.
- A die whose turn has not come is not in play and not drawn; when its step comes it never starts inside another die.
- On a rendered tray the result sheet rises no sooner than `min(2400, 950 + (n − 1) × 85)` ms after the throw's first die appeared, and as before not before the last die is read. Power-saving mode does not wait.
- **Not ported:** the prototype's collision shove (three passes along the collision normal, a randomised overshoot, a ±35° spin). A settled die moved by code is the invisible hand; a die landing among settled dice moves them only by hitting them.
- `openspec/specs/roll-screen/design.adoc` loses "not built yet" and describes the stagger as built.

What the owner has decided: the 85 ms interval, the sheet's wait `min(2400, 950 + (n − 1) × 85)` ms, the stagger inside the seed, and no shove. Still the owner's call (`design.md`, Open Questions): how a throw of more than 18 dice is staggered, whether the hand can let go before the last die has spawned, whether re-throws and earned throws stagger too, and whether the height bands stay.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shake-input`: "Dice spawn when the shake begins" — the dice no longer all appear at once.
- `roll-physics`: a new requirement that the spawn schedule is part of the throw and never starts a die inside another.
- `roll-screen`: "Result sheet arrives by itself" — the sheet waits for the stagger on a rendered tray.

## Impact

- Code: `simulation/jolt` (`SpawnLayout`, the throw's world set-up and the step loop: a die parked out of play until its step, then put at its spawn once through `PhysicsWorld.respawn`, as `BoardBody.dropStep` already does for the board), `simulation/api` (`ThrowSpec` / the golden digest carrying each die's spawn step), `render/filament` (a die not yet in play is not drawn, as `BoardTrack.inPlay` does for the board), `feature/roll` (the sheet's wait).
- **Physics change.** Every throw's start moves, so the golden cases are re-recorded (`docs/build-setup.adoc`, "Re-recording the golden cases") and `fairness/record.txt` goes stale: `tools/fairness.sh` must be re-run on the Pixel 10a (100,000 throws a shape) before the next release. The harness's re-throw, overlap and settle figures are re-measured with `tools/harness.sh`.
- Docs: `openspec/specs/roll-screen/design.adoc` ("The dice are to arrive one at a time"), `openspec/specs/roll-physics/design.adoc` (prevention list, "Timestep and determinism"), `openspec/specs/shake-input/design.adoc` ("Shake input"), `docs/architecture.adoc` (a new key decision).
- Device runs: the golden determinism suite on the emulator and the Pixel 10a, the harness and the fairness run on the phone, and the owner's verdict on how the stagger looks.

Source: docs/TODO.adoc, Step 4.1 Roll screen, "Stagger the spawn, 85 ms between dice"
Source: openspec/specs/roll-screen/design.adoc, "The dice are to arrive one at a time — not built yet"
