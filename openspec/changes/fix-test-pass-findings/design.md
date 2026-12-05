## Context

Two test passes (2026-10-05 and 2026-11-06) found the bugs in the proposal and deliberately left them unfixed, so that no test would lock a wrong answer in. "Run" means a probe showed it; "read" means it was only read in the code. Coverage today: branch ~89.3 % against a floor of 80, function ~95.5 % against 85 (`gradle.properties`, `dinfinity.coverage.minBranch` / `minFunction`, enforced by `verifyCoverage`). Most of the rise from 75.8 % is JaCoCo 0.8.16 filtering the Compose compiler's generated branches (`docs/build-setup.adoc`, "Coverage"); the last two points are about two hundred tests of real behaviour. What is still missed is mostly screens' decisions and layout (`DesignerScreen`, `RollScreen`, `DInfinityApp`, `SavedScreen`, `StatsScreen`), guards that cannot be reached, and filesystem failures.

The `SafeExtractor`, `InstallSource`, `PackageRoot` and `CorrectionLadder` items of the same passes belong to other changes.

## Goals / Non-Goals

**Goals:** every listed bug fixed behind a test that fails first; coverage not lower than `main`, and higher where the fix reaches a missed branch.

**Non-Goals:** showing `truncatedMass` or the graph's `[label]` (a product question, `decide-roll-and-stats-details`); any change to how the physics steps.

## Decisions

- **Order: test first.** Each fix starts with the test that reproduces the pass's probe, so the wrong answer is recorded failing before it is corrected.
- **Earned throw.** `RollMachine.type` clears `earned` with the rest of the roll it abandons, as `roll-screen`'s `Typing is accepted in every state` now says; the next shake throws the new formula from `Ready`.
- **Graph rounding.** `RollWiring.graph()` and the saved-roll editor are handed the Settings rounding, read when the screen opens (as the tray and saved-roll statistics already are); the graph's `Rounding.Default` parameter default is removed so no caller can forget it.
- **`GraphMachine` state.** `graphed` and `formula` become one nullable value holding the computed result (pmf, formula, label, `truncatedMass`), which removes the impossible `formula ?: return` branch and makes `redraw` carry the real `truncatedMass`.
- **Messages.** The three texts say the roll is kept as written and cannot be rolled until the set is installed — the truth per `dice-notation`'s `Dice from a named set` and `saved-rolls`' `Named sets do not fall back`.
- **Unreachable guards.** Prefer making the state unrepresentable (a non-empty type for `GroupRoller`'s groups) or deleting dead code (`PlanSpot.onThePlan` with no caller, `RollProgress.complete` if still unread after its fix) over testing the impossible. A guard kept for defence gets a comment saying why it cannot be reached; it stays uncovered and visible, never excluded.
- **Coverage figures** (branch and function, from `./gradlew coverageReport`) go in every PR description for this change.

## Risks / Trade-offs

- `RollLoop:363,467,516` sit in `simulation/jolt`, one of the physics' files: any edit there makes `fairness/record.txt` stale. Changing only comments still changes the fingerprint if the file is hashed whole, so the guards there are best left in place and documented in this change's notes, or touched only alongside other physics work.
- Rounding the graph by Settings changes what players saw for formulas with division; the setting's default (Down) keeps everyone who never changed it unaffected.

## Open Questions

1. **Raise the coverage floor?** (`docs/STATUS.adoc`, "Decisions pending".) Options: keep 85 % function / 80 % branch (room for screens that are hard to test); raise to just under today's figures (~95 / ~89), which turns every drop into a failure; or raise in steps with each PR that adds tests. Raising costs nothing in code but makes a legitimate drop (deleting well-covered code) need an argued line in `gradle.properties`.
2. **"Compare against `main`" or a floor?** `.claude/CLAUDE.md` says CI compares both counters against `main` and fails on a drop; `docs/build-setup.adoc` says `verifyCoverage` enforces a floor instead, and explains why. One of the two should be changed to match the other; that is the owner's call.
3. **Each unreachable guard: delete, make unrepresentable, or keep documented?** `GroupRoller`'s empty groups, `RollLoop:363,467,516`, `RollMachine:366,694,798`, `TablesPresenter:261,286`, `PlanSpot.onThePlan`.
