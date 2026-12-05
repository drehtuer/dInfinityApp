## Context

Each item below is either a question the old plan left open or a place where a capability's `design.adoc` and the code disagree, with the spec (written from the code) siding with the code. None is a bug in the sense of `fix-test-pass-findings`: what the app does is consistent with its requirements; what is unsettled is whether that is what the owner wants.

## Goals / Non-Goals

**Goals:** an answer per question, written where it will be found (the capability's `design.adoc`, a numbered decision where it is worth finding later), and the code or the text brought in line.

**Non-Goals:** the graph's rounding and the fallback messages (decided, in `fix-test-pass-findings`); the saved-roll marks (`saved-roll-icons`).

## Decisions

- **Nearest is closed.** `app-settings`' `Division rounding` offers Down, Nearest and Up; the result sheet's override offers all three per throw (`dice-notation`, `Per-throw rounding override`). Nothing to build.
- **Limits are documented.** `dice-notation`'s spec already states them (`Sides of a die`, `Numeric literal limit`, `Trailing label`, `Result fits in 64 bits`); the limits table in `openspec/specs/dice-notation/design.adoc` gains `MAX_LITERAL` 1,000,000,000, `MAX_SIDES` 1,000,000, the 60-character label and the half-of-64-bit result bound, with the constants' names.

## Risks / Trade-offs

- Storing the anomaly log puts a seed on disk where a future screen could replay it — exactly what decision 13 forbids and decision 56 argued against.
- Dropping `input_blob` or adding stored state needs a Room migration with its migration test; `docs/architecture.adoc`'s schema history grows a version.

## Open Questions

1. **Picker memory per saved-roll group.** Today the picker offers the set it was on for the visit. (a) Confirm per-group memory is wanted and build it — a stored set id per group, a migration, tests; (b) keep the per-visit behaviour and write that into `dice-notation/design.adoc` — text only.
2. **A way to the graph from the too-many-dice refusal.** (a) Offer See the odds on the refusal plate again — one control in `TooMany`, against the device session's wish to keep the odds at the foot of the result; (b) leave the menu as the way — nothing to build, write the reason down; (c) a line on the refusal plate saying the odds are in the menu.
3. **Should the anomaly log survive a restart?** (a) No — keep decision 56, nothing to build; (b) yes, without seeds — survives, but cannot reproduce; (c) yes, with seeds, behind Developer tools — revisits decisions 13 and 56, needs storage and a migration.
4. **Active group → default statistics session.** (a) Build it — choosing a group in Saved rolls also picks the statistics screen's session filter (a mapping from group to session that does not exist today); (b) strike the sentence from `saved-rolls/design.adoc`.
5. **Roll-up of non-standard dice.** (a) Pool by die id or kind only, so `dF` and `skull-d6` stay out of the d6 row, as `statistics/design.adoc` says — changes `statistics`' `Roll-up across sets`; (b) keep pooling by face count and rewrite the design paragraph.
6. **Per saved roll figures.** (a) Add "last result" and a per-group roll-up (uses the recorded `group_id`) — new requirements in `statistics`; (b) drop both bullets from `statistics/design.adoc`.
7. **Show the graph's `[label]` and the truncated mass?** (a) Show the label under the title and the truncated mass as a note when it is not negligible — new requirements in `outcome-graph`; (b) keep both hidden and say why in `outcome-graph/design.adoc` (the truncated mass is under 1e-15 for a d6 at depth 20).
8. **`d%` in the breakdown.** (a) Print `d100` always, as `dice-notation/design.adoc` says — a delta on `Percentile dice` or `Breakdown names the set`; (b) print as written and fix the design text.
9. **Label-only formula and `MissingSides`.** (a) Make `[Fire]` report `Empty` with `type a formula, for example 3d6 + 2`; (b) keep "'[' cannot start a value here" and narrow `Empty`'s KDoc. Separately, delete `MissingSides` or make `3d + 2` reach it.
10. **History cap.** (a) Keep 50,000 fixed and drop "by default"; (b) make it a setting — a row in Settings, a requirement in `app-settings` and `statistics`.
11. **Colour tags in exports.** (a) Keep them out, as `What an export carries` says; (b) carry the tag (preset id or `#RRGGBB`) — a collection-format change, validated like any field, which a `format: 1` reader must ignore.
12. **`input_blob`.** (a) Drop it at the next migration that happens anyway; (b) keep it for a future shake recording, documented as reserved.
