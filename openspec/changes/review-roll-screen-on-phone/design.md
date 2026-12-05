## Context

The roll screen (design options `1a`–`1j`, `2a`, `3a`–`3c`, `4a`, `4b`, `6d`, `6f`, `9a`, `9c`, `1z` in `design/`) is built and tested on the JVM and under Robolectric. Whether it *reads* right on a phone held at arm's length is not something a test can say, so TODO Step 4.1 kept a list of questions for the owner. Specs that bear on them: `openspec/specs/roll-screen/`, `openspec/specs/dice-notation/design.adoc`, `openspec/specs/tables/design.adoc`, `openspec/specs/roll-physics/design.adoc` ("What is drawn over the table"), and decisions 76, 83 and 84 in `docs/architecture.adoc`.

## Implementation notes recorded only in the TODO

These were in `docs/TODO.adoc` Step 4.1 and nowhere else. They move into `openspec/specs/roll-screen/design.adoc` ("Two pull-ups, one bottom edge") as task 1.1; until then this is their home.

- **The result pull-up is its own component** — `Modifier.draggable` over an `Animatable`, with its decisions in `SheetSlide` — not `ui/common`'s modal `Sheet`.
- **A pull-up's test tag goes inside `Modifier.offset`**, or the semantics node reports the unslid position and every position assertion quietly passes.
- **The arrival waits for the measurement inside the coroutine**, not in the effect's key, which cancelled the slide and parked the sheet off-screen.

## Where the old wording no longer matches the code

- **"A second shake at dice in the air is more of the same roll."** Since decision 105 the hand lets go once per throw, and after that a shake drives nothing and tosses nothing (`shake-input`, "Nothing drives a throw after the let-go"); a shake that begins while dice are in the air also spawns nothing (`shake-input`, "A shake in the air starts no throw"). So once the dice are tossed, a second shake is *ignored*, not "more of the same roll". What can still be judged: a shake that keeps going (strokes with pauses) is one throw until the hand lets go — does that read as the dice answering the hand, and can a roll be kept going too long (the record and the hand are capped at twelve seconds)? And after the toss: does a shake that does nothing read as calm, or as the app not listening? The `shake-input` design text that still says a second shake keeps the dice moving is stale; rewriting it is task 5.1 of `hand-toss-tuning`.
- **"Power-saving leaves the formula, the dice menu and a total; the design shows a progress indicator and a result sheet (`1z`)."** The app now shows a grey panel in the tray's place ("Power-saving mode" / "Same physics, no rendering. …") and the same result sheet as a rendered roll (`power-saving`, "The panel says what the mode is", "Result shown as in the rendered mode"). The open judgement is whether that arrives instantly enough to read as instant rather than broken, and whether the design's progress indicator is missed. `openspec/specs/power-saving/design.adoc` still says "a short progress indicator, then the result and breakdown as plain text/graphics", which is stale.

## Goals / Non-Goals

**Goals:**

- Every 4.1 judgement asked on the Pixel 10a, with what to look at, and the verdict recorded.
- The three implementation notes kept in the capability's design.

**Non-Goals:**

- Changing behaviour in this change. A "no" from the owner opens a change of its own with its own delta.
- The tray's rendering looks (glass, resin, felt) — those are `tray-rendering` / `tables` changes.

## Decisions

- **One task per judgement, verdict recorded in the task.** A verdict that asks for a change names the new change it opened.
- **Run on a debug build with developer tools on**, so the overlay's figures are there if a judgement turns into a measurement.

## Risks / Trade-offs

- [A verdict depends on the table and accent] → the pick-ring and prompt judgements are run on every built-in table and with the default accent and one other.
- [Judgements drift as other changes land] → run after `shake-ready-cue` and `stagger-board-spawn` if they are built first, and say which `main` commit was judged.
