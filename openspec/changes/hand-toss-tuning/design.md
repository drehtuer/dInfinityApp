## Context

Decision 105: the shake is as it was, and the hand tosses the dice when it stops. Once per throw, a moment after the last hard stroke, every die is tossed from where it lies, one after another within 0.1 s, up and onward along its own motion or the hand's last stroke; after that the hand drives nothing. Adopted by the owner on 2026-10-20 — without it the dice "almost immediately settle after stopping the shaking". The owner's first verdict on the phone: "The tumbling looks much better. Dice twirl around and tilt over."

The constants, all first guesses:

| Constant | Value | Meaning |
| --- | --- | --- |
| `Release.GAIN` | 1.5 | dice leave at this times the hand's speed |
| `Release.LEAST_MM_PER_SECOND` / `MOST_MM_PER_SECOND` | 600 / 1,600 | the toss speed's bounds, before the crowding taper |
| `ShakeDriver.LET_GO_STEPS` | 8 | steps after the last hard moment (a fifteenth of a second) |
| `ShakeDriver.PAUSE_MARGIN` | 1.5 | a slow shake waits this times its longest pause |
| `ShakeDriver.MOST_LET_GO_STEPS` | 36 | the slow-shake wait's cap (0.3 s) |
| `Toss.LEAST_LIFT_MM` / `MOST_LIFT_MM` | 15 / 60 | the height the toss would lift a die |
| `Toss.AIM_SPREAD_RADIANS` | 0.3 | heading spread about the stroke (about 17°) |
| `Toss.SPEED_SPREAD` | 0.15 | speed spread about the toss speed |

Measured on the Pixel 10a with `tools/harness.sh --release 1200` (`HandStroke`: four strokes along a line the seed draws, then quiet), 500 rolls a row:

| Throw | re-thrown | median / p99 settle | deepest overlap | turns after first touch |
| --- | --- | --- | --- | --- |
| 4d6, grid throw, no shake | 0.20 % | 0.80 / 1.03 s | 4.8 mm | 2.96 |
| 4d6, shaken and tossed | 0.40 % | 1.53 / 2.13 s | 5.8 mm | 10.5 |
| 20d20, grid throw, no shake | 1.17 % | 0.96 / 1.99 s | 5.9 mm | 2.67 |
| 20d20, shaken and tossed | 3.93 % | 1.81 / 2.86 s | 6.4 mm | 9.1 |

The settle times include the synthetic shake (about half a second) and the turns include the tumbling under it, so neither is yet the figure that matters — the turns *after the hand lets go*. Twenty dice tossed one way pile against the far wall and are thrown again three times as often, so a crowded toss needs less speed.

**The y-axis hop.** Shaking along the phone's length (y) still jumps now and then; x and z are fixed (owner, on the Pixel 10a). On y the let-go now comes at the right moment and once per throw, and dice against a wall are tossed away from it (`Toss.offTheWalls`), yet a hop still shows on some shakes and not others. Next: record a run with the full shake record logged per roll and line the hop up with the frames.

**Stale text.** `openspec/specs/shake-input/design.adoc`, "Shake input", still has the bullet "A second shake at dice still in the air keeps them moving" with its sub-paragraphs ("The pace comes off the moment the hand is back", "What it deliberately does not do is replace the roll"). In the code every live throw is tossed, and after the let-go `ShakeDriver` drives nothing for the rest of the throw (`shake-input`, "Nothing drives a throw after the let-go"); a shake in the air spawns nothing. The sample-numbering mechanism it describes (a shake that begins mid-roll numbers on from the running roll's clock) is still true and still needed before the let-go. `ShakeDriver`'s class KDoc ("drives them no more until it shakes hard again") and the comment in its step ("A hand that has let go drives nothing until it shakes hard again") contradict its own `letGo` KDoc ("once per throw, and for good").

## Goals / Non-Goals

**Goals:**

- Constants set from real throws, filmed, rather than first guesses.
- No hop on y; a crowded toss that re-throws no more often than a grid throw does.
- A harness score that measures the tumble after the hand lets go.
- Design text and decisions that describe the shake as it is.
- Golden cases that exercise the toss.

**Non-Goals:**

- Revisiting decision 105 itself (the toss stays).
- Touching a die at rest: the toss acts only on dice still in the hand, before anything has been read.

## Decisions

- **Measure first, then tune.** Each constant is moved only with a recording or a harness figure behind it; the owner's recordings are the reference.
- **Score turns from the let-go step.** The harness already knows the let-go step from the record (`ShakeDriver.lettingGo`); count turns per die from that step, keep "turns after first touch" beside it for continuity.
- **Gentler when crowded.** Taper the toss speed with the number of dice more steeply than the spawn throw's taper (full at one die, a quarter at 100 today), chosen so 20d20 tossed re-throws at or under the grid figure; the curve is chosen from the harness, not guessed here.
- **One section, not two.** "The hand lets go" becomes part of "Shake input", the stale second-shake bullet is rewritten as "a shake after the toss drives nothing", and decisions 65 (pace is off only while the hand drives, which now ends at the let-go) and 87 (the swing correction feeds the toss's last stroke) say the same.
- **Goldens toss.** Add tossing cases (or make the existing shaken cases toss, `ThrowSpec.toss`), and keep at least one untossed case so "a throw recorded without a toss replays as it always did" stays tested.

## Risks / Trade-offs

- [Physics change] → goldens re-recorded deliberately; `tools/fairness.sh` re-run on the phone; release blocked until the record passes.
- [Tuning to one person's hand] → film several throws of every shape; judge with the owner's own shake and the harness's synthetic one.
- [The hop is not the toss] → it may be the swing correction (decision 87) or dropped steps; the logged record will tell (see also `shake-start-lag`).
