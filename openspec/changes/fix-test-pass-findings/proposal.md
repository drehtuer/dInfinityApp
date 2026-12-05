## Why

The test passes of 2026-10-05 and 2026-11-06 found bugs and left each one in place, so that no test locks a wrong answer in; the spec writers found two more where the app and its words disagree. They are small, user-visible in places (an earned throw that survives retyping and leaves the machine stuck in `Rolling`, a graph that ignores the rounding setting, messages that promise a fallback that does not exist), and each wants a test that fails first. The coverage figure and how to keep raising it belong with them.

## What Changes

- **Typing over an earned throw keeps it** (run; the stuck shake is read): `RollMachine.type` does not clear `earned`. Land `1d6!` on a six, type `2d20`, and the next shake throws the old d6 instead, with the machine left in `Rolling`. Typing drops the owed throw.
- **The outcome graph always rounds Down**: `RollWiring.graph()` builds `GraphMachine(catalog)` with the default `Rounding`, and the saved-roll editor's odds (`EditorPresenter`) use the default rounding too, while the tray's expectation and saved-roll statistics pass the setting, and `openspec/specs/outcome-graph/design.adoc` and `app-settings`' `Division rounding` say the graph follows Settings. Both follow Settings.
- **No fallback that does not exist**: a missing named set is an error with no fallback (`dice-notation`, `Dice from a named set`), yet `saved_broken` ("Its dice are not installed — it will fall back"), the `import_warnings` plurals ("falls back to the built-in dice until that set is installed") and `CollectionReader`'s `UnknownDiceSet` warning ("falls back to the built-in dice when rolled") promise one. Reword all three.
- `GraphMachine.redraw()` rebuilds the distribution with `truncatedMass = 0`, so an exploding formula loses its tail after a tap or a mode switch (nothing shows the value yet). Carry the computed result instead.
- `GraphMachine.redraw`'s `formula ?: return` cannot be false: `graphed` and `formula` are set together, and become one nullable pair.
- `SavedStatsPresenter`: deleting a roll with its chart open leaves `selected` on the deleted roll (run).
- `PackageFolder.swap`: failing with no previous package throws `NoSuchFileException` instead of returning false, and leaves `.mine.writing` behind (run).
- `StatsPresenter.filterBy` and `rollUp` clear `selected` but not `watching`, so the next throw reopens the die (read; the chips are hidden while a die is open).
- `DesignerPresenter`: shutting the sheet during New set reopens it when the create succeeds (read).
- `Breakdown`: JSON `null` for `notation` reads as the text "null", and a non-list `adjustments` throws away readable groups (read).
- `RollProgress.complete` ignores `range.more`, so an exploding six reads as complete; nothing in production reads it (read).
- Guards no input reaches, left uncovered rather than tested: among them `GroupRoller`'s empty groups, `RollLoop:363,467,516`, `RollMachine:366,694,798` and `TablesPresenter:261,286`; `PlanSpot.onThePlan` has no production caller. Remove, make unrepresentable, or keep with a reason.
- Coverage: keep raising it where it is missed, by extracting decisions from draw lambdas and testing shared components on their own; figures in every PR description.

Decided: every bug above is a bug — the expected behaviour is the one stated. Still the owner's call: whether to raise the coverage floor (`docs/STATUS.adoc`, "Decisions pending"), and what to do with each unreachable guard.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `outcome-graph`: `Division rounding in the graph` says the graph uses the Settings rounding.
- `saved-rolls`: `Editor shows what a formula is worth` uses the Settings rounding; `Saved rolls are re-validated when shown` and `Unknown dice sets are flagged, not refused` promise no fallback.
- `roll-screen`: `Typing is accepted in every state` drops an owed earned throw.

## Impact

- `feature/roll` (`RollMachine.type`, `RollProgress`, `TrayPlan.PlanSpot`), `feature/graph` (`GraphMachine`), `app` (`RollWiring.graph()`, `SavedWiring`), `feature/saved` (`EditorPresenter`, `strings.xml`), `core/collection` (`CollectionReader`), `feature/stats` (`SavedStatsPresenter`, `StatsPresenter`), `designer` (`PackageFolder`), `feature/designer` (`DesignerPresenter`), `data` (`Breakdown`), `core/notation` (`GroupRoller`), `simulation/jolt` (`RollLoop` — guards only), `feature/tables` (`TablesPresenter`).
- No physics change: `RollLoop` is touched only to remove or document unreachable guards, without changing a step; if any edit lands in the physics' files, `fairness/record.txt` goes stale and `tools/fairness.sh` must be re-run on the phone before a release.
- Docs: `openspec/specs/outcome-graph/design.adoc`, `openspec/specs/saved-rolls/design.adoc`, `docs/build-setup.adoc` ("Coverage").
- Device: the earned-throw fix is checked on the emulator (`./gradlew :feature:roll:connectedDebugAndroidTest` where a device test exists) and with a real shake on the Pixel 10a.

Source: docs/TODO.adoc, Coverage, "Branch coverage is ~89.3 % against a floor of 80"
Source: docs/TODO.adoc, Coverage (test pass 2026-10-05), "GraphMachine.redraw() rebuilds the distribution with truncatedMass = 0"
Source: docs/TODO.adoc, Coverage (test pass 2026-10-05), "GraphMachine.redraw's formula ?: return cannot be false"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "Typing over an earned throw keeps it"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "SavedStatsPresenter: deleting a roll with its chart open"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "PackageFolder.swap: failing with no previous package"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "StatsPresenter.filterBy and rollUp clear selected"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "DesignerPresenter: shutting the sheet during New set"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "Breakdown: JSON null for notation"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "RollProgress.complete ignores range.more"
Source: docs/TODO.adoc, Coverage (test pass 2026-11-06), "Guards no input reaches"
Source: docs/STATUS.adoc, Known risks, "Coverage: branch ~89.3 % against a floor of 80, function ~95.5 %"
Source: docs/STATUS.adoc, Decisions pending, "the coverage floor"
Source: findings (dice-notation/saved-rolls/outcome-graph), "graph rounding: design says graph uses Settings rounding, code GraphMachine(catalog) always Down"
Source: findings (dice-notation/saved-rolls/outcome-graph), "missing named set: resolver errors, no fallback, but strings saved_broken, import_warnings, CollectionReader UnknownDiceSet warning promise fallback"
