## Context

Two reports from the owner on the Pixel 10a, possibly one cause:

1. **The start of a shake reads as a lag**: the dice are already fast when the shake reaches them. The two numbers at the start are the shake detector's 100 ms start threshold (`shake-input`, "Shake detection thresholds": above 6,000 mm/s² for 100 ms) and the spawn impulse (`shake-input`, "Spawn throw": up to 1,100 mm/s sideways, 60–120 rad/s, from 60 mm). Still seen on *some* throws with the hand's toss (owner, 2026-10-21, `main` at #411); throws otherwise look right.
2. **The first throw of a session looks different**: overlap, and a chain throwing itself, "only in the beginning". The candidate is the frame clock dropping steps while Filament, the face atlas and Jolt load. `FrameClock` takes at most `MAX_STEPS_PER_FRAME` = 4 steps a frame and drops the time beyond (`roll-physics`, "Late frames are not paid in full"); dropping changes when steps are shown, never which steps are taken, so a dropped stretch looks like a jump rather than a different roll.

What already exists to look with:

- The developer overlay prints `dropped <roll> · visit <total>` (`R.string.roll_debug_dropped`, `DebugOverlay`, from `LiveRoll.droppedSteps` and the visit's running total). `docs/STATUS.adoc` still says "nothing shows it yet" and `openspec/specs/roll-physics/design.adoc` says nothing shows dropped steps; both are stale.
- The toss log: `adb shell setprop log.tag.dinfinity.toss DEBUG` turns on `TossLog` (tag `dinfinity.toss`) for the next roll, on any build; it writes the shake's own numbers — never a seed or a face.
- "Preparing the dice" plate and its compile estimates (`roll-screen`, "Preparing the dice plate"), which say when a material is being compiled.

## Goals / Non-Goals

**Goals:**

- Say which lag it is (before the dice appear, or at the toss), and whether it coincides with dropped steps, a material compile, or loading.
- Leave a reproducible procedure and a finding in the design, so the fix can be argued.

**Non-Goals:**

- Fixing it here. The fix is its own change once the cause is known.
- Any change that makes the first throw differ from any other in what it rolls: the physics result is the roll, and dropping steps never changes it.

## Decisions

- **Measure before tuning.** No constant (the 100 ms threshold, the spawn impulse, `MAX_STEPS_PER_FRAME`) is moved until the investigation names the lag.
- **Procedure for the cold start**: force-stop the app, open it with developer tools on, throw `4d6!` three times, and read the overlay's `dropped <roll> · visit <total>` line after each; repeat three cold starts. Then the same with three warm throws for comparison.
- **Procedure for the lag**: with the toss log on, film the phone and the screen together in slow motion on some throws, and line the frame where the dice appear and the frame of the toss up with the log's let-go step and the overlay's dropped count.

## Risks / Trade-offs

- [The lag is intermittent] → collect enough throws (say thirty) to see it several times; note which throws showed it.
- [Observer effect] → the overlay and the log cost a little time themselves; compare a run without them on the same throws by eye.

## Open Questions

Once the cause is known, the owner chooses the fix. The options the old text points at:

- *Dropped steps on the first throws* → load Filament, the atlas and Jolt before the first shake can throw (a longer "Preparing the dice"), or let the frame clock catch up more steps a frame while loading. Cost: a slower first screen, or bigger jumps.
- *The 100 ms start threshold* → spawn on a shorter confirmation. Cost: more false starts from picking the phone up (`shake-input`, scenario "Phone picked up").
- *The spawn impulse* → a softer spawn so the first frames are not already fast. Cost: a physics change — goldens re-recorded and `tools/fairness.sh` re-run on the phone.
- *At the toss* → a matter for `hand-toss-tuning` (the let-go timing, the eased pace).
