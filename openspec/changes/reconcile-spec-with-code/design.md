## Context

Each item is a sentence that was true once, or never was, and that the move to OpenSpec copied forward. The rule for them: where the requirement in `openspec/specs/` and the code agree, the prose follows them. Only system back is a question about behaviour, and it stays open.

## Goals / Non-Goals

**Goals:**

- `docs/architecture.adoc`, `debug-tooling/design.adoc`, `power-saving/design.adoc` and `ShakeDriver`'s KDoc say what the code does.
- The behaviour each fix relies on is pinned by a test, so the text cannot drift again unnoticed.

**Non-Goals:**

- The rest of `findings.md`: graph rounding, the contrast table's accent values, `screen_settings_description`, the stale `Destination.kt` and `TableView.kt` comments, the `shake-input` "Shake input" section and every other entry have their own changes.
- Removing the `corrections` counter from `RollDiagnostics`, `SimulationOutcome`, `Passes`, the anomaly text and the harness. That is the correction ladder's clean-up (`correction-ladder-cleanup`).

## Decisions

### The text follows the code where the requirement already does

`app-settings` ("Choosing a menu row", "Menu contents", "Division rounding", "Roll-screen settings apply at the next visit"), `power-saving` ("The panel says what the mode is", "Result shown as in the rendered mode") and `debug-tooling` ("Anomaly log is shared as plain text from its own screen", which already says the screen offers to clear the log) describe the code as it is. So the fixes are to prose, and no delta spec is needed.

### The overlay loses `corr`, rather than the text gaining it

`corr N` counts dice "nudged while still moving (rung 2)". No such nudge exists any more: `RollLoop.diagnostics()` and its outcome both set `corrections = 0`, with a comment saying it is nought "and not by luck". A figure that cannot be anything but nought takes room on a panel that exists to show what can go wrong, and suggests a mechanism the app no longer has. "Overlay roll counters" lists the steps, dice at rest, waiting dice and contacts, so dropping it brings the code to the requirement. The forced-settle and post-rest-correction line ("Overlay flags anomalies as bugs") is a different thing and stays.

### Back is described as a stack, not as edges to Roll

A state diagram cannot draw "back to whatever is beneath" as one edge per screen without lying, which is how the `system back` → Roll edges came to be. The diagram keeps the forward edges and drops the back edges except Roll → leaving the app. The prose says back pops to the screen beneath, which after a menu choice is the screen the menu was opened from.

## Risks / Trade-offs

- [The owner prefers back-to-Roll after the text has been fixed to the stack] → the text fix is small and the Open Question decides it first; tasks 1.x wait on the answer.
- [`correction-ladder-cleanup` and this change both touch `DebugOverlay`] → whichever lands second rebases; the overlay task is a single line and its test.

## Open Questions

### Should system back from a screen opened from the menu go straight to Roll?

Today (code and `app-settings`): choosing a menu row takes the menu off the stack, so back retraces the screens visited. Roll → menu → History → menu → Tables → back shows History, back again shows Roll. Visiting the same two screens alternately makes the stack as deep as the visits; `launchSingleTop` only stops a screen stacking on itself.

- **A. Keep the stack** (as specified). Back means "where I was", like most Android apps; the two-press exit only ever happens on Roll. Cost: none in code; the architecture text is fixed to say so. A long session can mean many presses of back to reach Roll, though the menu's Roll row is always two presses away.
- **B. Back from any menu-opened screen goes to Roll** (the old architecture text): every menu choice would `popUpTo(Roll)` without `inclusive`, leaving Roll beneath one screen. Cost: a MODIFIED `app-settings` requirement "Choosing a menu row" (its scenario changes from "the screen the menu was opened from" to "the roll screen"), a code change in `DInfinityApp.kt`'s menu entries, and tests. Back from History opened from Tables would no longer return to Tables.
- **C. Bound the stack instead:** keep "where I was" for one level (the screen the menu was opened from) but never more than Roll plus two screens. Cost: the most code and the hardest rule to explain; recommended only if A is found deep in practice.
