## Context

A shake is the only way to throw (decision 66), so the screen has no Roll button left to say "you can throw now". Today three things carry that message, each only part of the time:

- The ready plate across the bottom says "Shake the phone to roll." with the formula's range and average (`roll-screen`, "Ready plate says a shake rolls and what it is worth"). It is only there in the Ready state, and an empty formula shows no plate at all.
- The accent shake prompt under the top controls (decision 84) is raised only while a shake is *owed* dice: unread dice, an earned chain throw, picked dice. It is not raised for a fresh throw.
- After a roll has settled, the result sheet arrives; a shake then throws the formula again (`roll-screen`, "What a shake does in each state"), but nothing on screen says so.

The owner (2026-10-11): nothing on the tray says clearly that it is ready for the next throw — after a roll has settled, while the board's dice are still dropping, or once a formula has been typed. Decide what says "shake now" and draw it in the prototype first.

Related questions the design hand-over already asks of the design (`docs/design-handover.adoc`, "The shake is the throw, and the prototype half-says so"): what the ready plate should look like and whether the hint and the range share one plate or sit in two; whether the shake prompt wants a design of its own and whether the top of the tray is its place. A choice here answers part of those, and the two should be settled together.

## Goals / Non-Goals

**Goals:**

- One clear, consistent answer to "can I shake now?" in each of the three moments.
- Drawn in the prototype before it is built; the screens in `design/` and `roll-screen` say the same thing afterwards.

**Non-Goals:**

- Any way to throw other than a shake (decision 66 stands: no button, tap, key or accessibility action rolls).
- Moving or nudging dice to signal readiness: nothing touches a die that has come to rest.

## Decisions

None yet; the choice is the owner's (below). Whatever is chosen gets a number in `docs/architecture.adoc`'s key decisions log, or amends decision 84 if it extends the shake prompt.

## Risks / Trade-offs

- [A cue over the felt hides dice] → the prompt band already costs the top of the felt while a shake is owed (decision 84); a permanent one would cost it always. Prefer a cue that leaves when dice are on the felt to be read.
- [A cue on the board drop says "ready" while board dice are still falling] → a shake during a drop already replaces the board (`roll-screen`, "A throw replaces the board"), so "ready" is true; the cue must not wait for the drop to finish.
- [Screen-reader noise] → any new live region must announce once, not on every board change.

## Open Questions

1. **What says "shake now"?** The owner named four candidates; they can be combined.
   - *The ready plate*, made more prominent (an icon of a shaken phone, the accent, larger type) and shown after a settle too, not only in Ready. Cost: the plate competes with the result sheet's grip after a settle; layout work in `TrayPlates` and the prototype's ready and settled states.
   - *The shake prompt of decision 84*, raised for a fresh throw as well ("Shake to roll 3d6"). Cost: one prompt for everything is consistent, but a band over the top of the felt whenever a formula is ready is always over the dice; the prompt stops meaning "a shake is owed".
   - *A haptic* when the tray becomes ready (formula typed and valid, a roll settled). Cost: a buzz with no impact behind it is a new kind of haptic (`impact-feedback` today plays only real impacts); it is felt only if the phone is in the hand, and it needs its own switch or must follow "Feel the dice land".
   - *The dice themselves* — the board's dice, waiting on the felt, drawn so they read as "in the hand" (a lift, a shadow, a gentle highlight). Cost: renderer work; must not move a die that has come to rest — a drawn effect only, no body moved; does not help an empty tray or a formula with no board.
2. **In which moments?** After a settle, during a board drop, after typing a formula — all three, or only some. Cost: each moment is a state in `TrayPlates` / `ShakePrompt.of` and a screen in the prototype.
3. **How long does it stay?** Until the shake, or fading after a few seconds. Cost: a fading cue is the toast decision 84 replaced because the owner found it easy to miss.
