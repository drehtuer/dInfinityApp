## Context

The specification already says the table is level: `shake-input` "The tray stays level" (gravity always straight down; the gyroscope must not tilt it; the phone's direction still recorded with every sample) and `roll-physics` "The tray stays horizontal" (gravity −z except for the per-step drive a shake applies). `openspec/specs/roll-physics/design.adoc` says "The table is horizontal, whatever the phone is doing."

It used to follow the phone. `GravityTracker` started each shake at "straight down relative to the screen" and integrated gyroscope rates with nothing to re-anchor them, so a vigorous shake could leave down pointing sideways for the rest of the roll. A tray whose down points at a wall is a chute: a hundred d6 heaped into one corner on the Pixel 10a, and twenty dice shaken along the tray's length ended in a heap at every seed tried with the tilt and at none without it (`openspec/specs/shake-input/design.adoc`, "The gyroscope no longer turns the world"). The direction is still recorded "because it costs nothing and it is what a replay would need if this is revisited", and the design says the question "is deferred rather than answered" — pointing at `docs/TODO.adoc` Step 5.6, though the item lives in Step 5.3.

## Goals / Non-Goals

**Goals:**

- A decision, numbered in `docs/architecture.adoc`, so the open question disappears from the design.

**Non-Goals:**

- Re-introducing the integrated-gyroscope tilt that drifted.
- Anything that moves a die at rest. `.claude/CLAUDE.md`: nothing touches a die that has come to rest — "no impulse, no tray tilt, no snapping to a face".

## Decisions

None yet; the choice is the owner's.

## Risks / Trade-offs

- [A tilt moves resting dice] → gravity that follows the phone after the dice have stopped is a tray tilt under a die at rest, which the working agreements forbid. Any tilt option must freeze gravity once the hand lets go (or once any die rests), or apply only while the hand drives the dice.
- [A tilt is a chute] → the heap in a corner is what made the tilt go; a clamp bounds it but does not remove it.
- [Replay] → a tilt makes per-step gravity an input; it is already recorded per sample, and the golden digest already carries per-step gravity.

## Open Questions

1. **What does a tilted phone mean?**
   - *Gravity always straight down* (what the app does today). Cost: none — close the question in the designs and the decision log. A player tilting the phone to pour the dice to one side gets nothing.
   - *Anchored to `TYPE_GRAVITY`* — the platform's fused gravity estimate, which re-anchors itself and so does not drift as the integrated gyroscope did. Cost: a physics change (goldens, fairness); a phone held at an angle while the dice settle tips them into a corner; must be frozen at the let-go to keep resting dice untouched; more sideways load on stacking and cocking.
   - *A clamped tilt* — follow the phone's tilt up to a small angle (to be chosen) and no further. Cost: as for `TYPE_GRAVITY`, but bounded; still a physics change and still must not act on dice at rest; one more constant to tune by eye.
2. **If a tilt is chosen, when does it apply?** Only while the hand drives the dice (before the let-go), or until the first die rests. Cost of applying it longer: it would touch dice at rest.
