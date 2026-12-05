## Why

A set of product questions about rolls, the graph and the statistics has been open with no work done, and the spec writers found places where the design reasoning promises something the app does not do (or does differently) and nobody has chosen which is right. Each needs the owner to decide or a line of documentation; none can be built until it is decided.

## What Changes

- **Picker memory per saved-roll group.** The old plan says "the picker remembers the last set per saved-roll group — confirm, then document in `openspec/specs/dice-notation/design.adoc`". In the code the picker's set (`RollMachine`'s `Picker.from`) is kept for the visit and across catalogue changes; no per-group store was found. Confirm the intended behaviour, then document (or build) it.
- **Division rounding: is Nearest worth having?** Stale — Settings already offers Down, Nearest and Up (`app-settings`, `Division rounding`) and the result sheet re-rounds per throw. The change closes it with no code.
- **Does the too-many-dice refusal offer a way to the outcome graph?** See the odds moved to the result sheet and is offered only in `Settled`; it used to be offered in `Ready` and `TooMany` too, and the refusal "was the case with the best argument, because a throw the table cannot hold is exactly when 'what would it have been' is the only answer there is". What is left for that case is the menu (`docs/architecture.adoc`, the roll screen's state list).
- **Should the anomaly log survive a restart?** A stored seed is a replay waiting to happen (decisions 13 and 56); today the log is in memory, 50 entries, lost with the process (`debug-tooling`).
- **The active group and the default statistics session.** `openspec/specs/saved-rolls/design.adoc` says "the active group also sets the default statistics session"; the app does not. Build it or strike the sentence.
- **Roll-up of non-standard dice.** `openspec/specs/statistics/design.adoc` says sets with non-standard dice appear only in the per-die view; the roll-up pools by face count, so a `dF` or a `skull-d6` lands in the d6 row. Decide which is right.
- **Per saved roll statistics.** The design lists "last result" and a roll-up per saved-roll group ("Thorin's attack rolls this campaign" as one screen); the app shows neither, and `group_id` is recorded but unused.
- **The graph's `[label]`** is parsed but not shown (`outcome-graph`, `Title and label`, says so); **`truncatedMass`** is computed but not shown (`Exploding chains truncated at depth 20`). Decide whether either is ever shown.
- **`d%` in the breakdown.** `openspec/specs/dice-notation/design.adoc` says the breakdown always prints `d100`; it prints `d%` as written.
- **Limits stated in the spec but missing from `dice-notation/design.adoc`'s limits table:** `NotationLimits.MAX_LITERAL` 1,000,000,000, `MAX_SIDES` 1,000,000, a 60-character label, and a result bound of half the 64-bit range (`MAX_RESULT_MAGNITUDE = Long.MAX_VALUE / 2`). Document them.
- **Parser codes.** `NotationErrorCode.Empty` claims "empty, or nothing but a label", but `[Fire]` gives "'[' cannot start a value here"; `MissingSides` is practically unreachable (`3d + 2` reports left-over text). Decide the message for a label-only formula and whether `MissingSides` goes.
- **History cap.** `roll_history` is capped at 50,000 rows, fixed (`StatisticsRepository.MAX_HISTORY_ROWS`); `statistics/design.adoc` says "by default". Make it a setting or drop "by default".
- **Exports and colour.** Collection exports carry no colour tag at all, custom colours included (`saved-rolls`, `What an export carries`). Confirm, or let a tag travel.
- **`input_blob`.** The column was meant for the shake behind a roll and nothing writes it; it is kept to avoid a migration. Decide whether to drop it at the next migration.

Decided: Nearest exists (closed); the limits get documented. Everything else is the owner's call (design.md, Open Questions).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None yet. Each answer that changes behaviour a requirement states adds its delta to this change before code: `saved-rolls` or `statistics` (active group → session, roll-up, per-roll figures, history cap, export colour), `outcome-graph` (label, truncated mass), `dice-notation` (breakdown of `d%`, label-only message), `debug-tooling` (anomaly log persistence), `roll-screen` (a way to the graph from the refusal).

## Impact

- Possibly `feature/roll`, `feature/graph`, `feature/stats`, `feature/saved`, `data` (a Room migration if `input_blob` goes or the anomaly log is stored), `core/notation`, `feature/settings` (a history-cap setting).
- `openspec/specs/{dice-notation,saved-rolls,statistics,outcome-graph,debug-tooling}/design.adoc`, `docs/architecture.adoc` (decisions 13, 56 and new numbers).
- No physics change, no fairness re-run. JVM and Robolectric tests for whatever is built; no device run unless a roll-screen control is added.

Source: docs/TODO.adoc, Open questions / Product, "The picker remembers the last set per saved-roll group — confirm, then document"
Source: docs/TODO.adoc, Open questions / Product, "Division rounds Down with a per-throw override — is Nearest worth having?"
Source: docs/TODO.adoc, Open questions / Product, "Should the anomaly log survive a restart?"
Source: docs/STATUS.adoc, Decisions pending, "Whether the too-many-dice refusal offers a way to the outcome graph"
Source: docs/STATUS.adoc, Decisions pending, "the anomaly log surviving a restart"
Source: findings (accessibility + app-settings), 8, "TODO question Division Nearest worth having? stale"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "graph [label] parsed but not displayed; truncatedMass computed not shown"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "breakdown prints d% as written (design says d100)"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "active group doesn't set default stats session"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "roll-up pools non-standard dice by face count"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "per saved roll stats no last result, no group aggregate"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "undocumented limits MAX_LITERAL 1e9, MAX_SIDES 1e6, label 60 chars, result half 64-bit"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "parser: Empty code claims label-only but [Fire] gives …; MissingSides practically unreachable"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "roll_history cap 50,000 fixed, not by default"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "exports carry no colour at all (incl custom)"
Source: findings (dice-notation/saved-rolls/outcome-graph/statistics), "input_blob column unused (kept to avoid migration)"
