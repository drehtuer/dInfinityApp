## Why

Three screens are built and tested but rest on numbers only a person holding the Pixel 10a can judge: how dense the outcome graph's bars may get, how the saved-roll list scrolls while a row is dragged, and whether a Settings row still reads as one setting when its control drops under its sentence in split screen. The verdicts, and any retuning they ask for, are what is left of those screens for v1.

## What Changes

- The owner judges the outcome graph on the phone: do 110 bars at 3 dp read as a distribution or a smear, and is the ±1σ band visible in both themes? Retune the bucket count, bar width or band tint only if the verdict asks.
- Record in `openspec/specs/outcome-graph/design.adoc` that of the three treatments in the prototype (options `1k`–`1m`) only the bars ship in v1: the ledger (`1m`) and the stepped area (`1l`) are not v1.
- The owner judges the saved-roll drag with 30 or more rolls: picked up or nudged, the grip where a thumb expects it, the 64 dp edge band (`SavedEdgeScroll.ZONE_DP`) easy to find without hitting it by accident, 640 dp/s at the edge (`SavedEdgeScroll.TOP_SPEED_DP_PER_SECOND`) controllable, and a row picked up at the edge staying still until moved outwards. Tune the two constants on the verdict.
- The owner judges Settings in split screen: does a row whose control stacks under the sentence (below 120 dp of text column) still read as one setting?

Decided: the ledger and stepped area are not v1. Still the owner's call: the three verdicts, and any number they move.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. If a verdict moves a number a requirement states (`Bars are gathered past 110` in `outcome-graph`, `Edge scrolling while dragging` in `saved-rolls`, `Setting row layout` in `app-settings`), that delta is added to this change before the code moves.

## Impact

- Possibly `feature/graph` (bucket count, bar width, band colour), `feature/saved` (`SavedEdgeScroll.ZONE_DP` = 64 dp, `TOP_SPEED_DP_PER_SECOND` = 640 dp/s), `feature/settings` (the 120 dp stacking threshold).
- `openspec/specs/outcome-graph/design.adoc`, `openspec/specs/saved-rolls/design.adoc`, `docs/architecture.adoc` ("Settings").
- Needs a debug build on the Pixel 10a and the owner's eye; no physics change, no fairness re-run.

Source: docs/TODO.adoc, 4.2 Outcome graph, "Judge on the phone: do 110 bars at 3 dp read as a distribution or a smear"
Source: docs/TODO.adoc, 4.3 Saved rolls, "Judge the drag on the phone: picked up or nudged"
Source: docs/TODO.adoc, 4.10 Settings and menu, "Judge in split screen"
