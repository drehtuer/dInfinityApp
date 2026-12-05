## Context

In the prototype each die falls from above where it lands, 85 ms after the one before it, and the result sheet waits for the last of them: `min(2400, 950 + (n − 1) × 85)` ms. When a landing die meets the dice already down, the prototype shoves them with an animation — three passes along the collision normal, a randomised overshoot, a ±35° spin — because it has no solver.

The app releases every die of a throw at once and staggers them in *height* instead: `SpawnLayout` spreads the dice over a grid of cells and cycles the cells through three height bands, so dice that drift together arrive at different moments rather than in a heap. Dice spawn the instant the shake is confirmed and are driven by the hand until it lets go (decision 105).

The board (dice dropped by the picker before a throw) already does what this change needs, in its own world: a new die is a body from the start, parked a metre under the tray (`PARKED_BELOW_MM`) until its step (`BoardBody.dropStep`), then put over the spot once (`PhysicsWorld.respawn`), lifted over whatever is in the way (`BoardDrops.letGo`, `CrowdedFloor.stackedHeight`); a die waiting its turn is not drawn (`BoardTrack.inPlay`, `Stage.put`).

## Goals / Non-Goals

**Goals:**

- Dice of a throw spawned across a beat, 85 ms apart, so they leave the hand one after another.
- The schedule inside the seed: a replay replays it, power-saving and headless runs make the same roll, the golden digest covers it.
- The result sheet waits for the stagger on a watched tray.

**Non-Goals:**

- The prototype's collision shove. Written in Kotlin it would be precisely the invisible hand this project refuses (`.claude/CLAUDE.md`). A settled die moved by another die is physics; a settled die moved by code is a bug.
- Any change to the board's own drop stream (`BoardDrops`, 0.1 s apart).
- Any change to the capacity rule: it is still one world.

## Decisions

- **The interval is counted in steps, rounded to the nearest whole step: 10 steps (83.3 ms) at 120 Hz.** Every time threshold of a roll is counted in whole steps (`roll-physics`, "Fixed timestep"), and a schedule in wall time could not replay. Alternative: 11 steps (91.7 ms), the next step up; rejected as further from the owner's number.
- **Reuse the board's mechanism.** Every die is a body from the first step (the bridge adds bodies only before it), parked out of play until its spawn step, then respawned once at its `SpawnLayout` cell with its spawn throw. Alternative: add bodies mid-run; rejected, the bridge does not support it and the board already proves the parking approach.
- **A late die is lifted over whatever is under its cell**, as the board's `letGo` does, so the stagger can never start a die inside another (the overlap #321 fixed for re-throws).
- **The sheet's wait is presentation, in real time, on a rendered tray only.** It is measured from the frame the first die appears; the sheet still rises only once the last die is read. Power-saving mode has no tray to watch and must stay "well under 100 ms" (`power-saving`, "Unpaced and fast"), so it does not wait. At the watched pace of 0.4 the settle usually takes longer than the bound, so the bound mostly bites on small, quick throws.
- **The decision gets a number** in `docs/architecture.adoc`'s key decisions log ("the throw's dice are spawned 85 ms apart, inside the seed; the prototype's shove is not ported").

## Risks / Trade-offs

- [Physics change] → goldens re-recorded, `tools/fairness.sh` re-run on the phone (100,000 throws a shape), the harness re-measured; the release workflow refuses a tag without a passing record of this physics.
- [More dice re-thrown] → a die spawned into a moving heap may cock or stack more often; measure re-throws with `tools/harness.sh` against the latest run (20d20 and the 1–100 d6 sweep) before and after.
- [A long throw feels slow] → 100 dice at 85 ms take 8.4 s to spawn; see Open Question 1.
- [Interaction with the toss] → see Open Question 2.

## Open Questions

1. **Big throws.** At 85 ms, `n` dice take `(n − 1) × 85` ms to spawn: 1.6 s at 20 dice, 8.4 s at 100 — past the sheet's own 2,400 ms cap from the 19th die on (`950 + 17 × 85 = 2395`), and most of the 12 s shake record. Options:
   - *Keep 85 ms for every throw.* Cost: a 100-die throw dribbles for 8.4 s; the sheet's cap no longer matches the last landing.
   - *Compress the interval so the stagger fits the sheet's cap* — spawn spread at most 2,400 − 950 = 1,450 ms, like the board's `LONGEST_STREAM_SECONDS` / `intervalFor`, never two dice in one step. Cost: a 100-die throw spawns about one die a step; the stagger is barely visible there.
   - *Stagger only the first k dice, the rest in one beat.* Cost: a visible break in the rhythm.
2. **The hand lets go before the last die has spawned.** The hand can let go 0.3 s into a shake (`shake-input`, "The hand lets go once"); at 85 ms that is only the fourth die. Options:
   - *The let-go waits for the last spawn.* Cost: a short shake of many dice is held in the hand longer than the hand held it.
   - *A die spawned after the let-go is tossed as it spawns*, with the toss already computed from the record. Cost: `Toss.Handful`'s "within 0.1 s of the let-go" no longer holds for late dice; that requirement is modified.
   - *A die spawned after the let-go just falls with its spawn throw.* Cost: late dice are not the hand's throw.
3. **Re-throws, earned dice and picked dice.** Should the stagger apply to every throw a shake makes, or only to a fresh throw of the formula? Re-throws of one or two dice and an added die dropped into clear floor (`SpawnLayout.ADDED_DROP_HEIGHT_MM`, 25 mm) are already small. Cost of staggering them: a few steps' delay, no visible gain.
4. **The height bands.** With the stagger in time, do `SpawnLayout`'s three height bands stay? Keeping them is the safer default for stacking (`roll-physics`, "Stacking is avoided by prevention only" names them); dropping them simplifies the spawn and would modify that requirement. Decide from the harness's re-throw figures.
