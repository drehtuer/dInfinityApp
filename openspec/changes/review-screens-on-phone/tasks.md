## 1. Prepare the phone

- [ ] 1.1 Attach the Pixel 10a (`dinfinity-phone`; ask the owner for the wireless-debugging address only if it has rebooted) and install a debug build (`./gradlew :app:installDebug`) — verified by the app launching on the phone
- [ ] 1.2 Give the phone 30 or more saved rolls in one group (import a prepared collection, or save them by hand) for group 3 — verified by the Saved rolls list scrolling past one screen

## 2. The outcome graph

- [ ] 2.1 Owner's verdict, light theme then dark: open the graph on `100d6` (501 totals, gathered into at most 110 bars) and on `1000d20`, and say whether 110 bars at 3 dp read as a distribution or a smear, and whether the ±1σ band is visible against the other bars in both themes — verified by owner's verdict, recorded in this task
- [ ] 2.2 If the verdict asks: change the bucket count, the bar width or the band's tint in `feature/graph`; a changed bucket count updates `outcome-graph`'s `Bars are gathered past 110` through a delta in this change — verified by JVM tests of the bucketing and Robolectric tests of the chart, coverage not lower than `main`
- [ ] 2.3 Write into `openspec/specs/outcome-graph/design.adoc` that of the prototype's treatments `1k`–`1m` only the bars are v1; the ledger (`1m`) and the stepped area (`1l`) are not — verified by review

## 3. Dragging a saved roll

- [ ] 3.1 Owner's verdict with 30+ rolls: is a long press a pick-up or a nudge, and is the grip where a thumb expects it? — verified by owner's verdict
- [ ] 3.2 Owner's verdict: hold a dragged row at the top edge and at the bottom edge. Is the 64 dp band (`SavedEdgeScroll.ZONE_DP`) easy to find without hitting it by accident? Is 640 dp/s at the edge (`SavedEdgeScroll.TOP_SPEED_DP_PER_SECOND`) controllable — can you stop on the row you want? Does a row picked up inside the band stay still until moved outwards? — verified by owner's verdict
- [ ] 3.3 Tune `ZONE_DP` / `TOP_SPEED_DP_PER_SECOND` if asked; a new number updates `saved-rolls`' `Edge scrolling while dragging` through a delta in this change and `openspec/specs/saved-rolls/design.adoc` — verified by `SavedEdgeScroll`'s JVM tests updated to the new numbers and a second owner's verdict

## 4. Settings in split screen

- [ ] 4.1 Owner's verdict: put dInfinity in split screen with another app, narrow its pane until rows stack (less than 120 dp left for the sentence), and say whether a row whose control sits under its sentence still reads as one setting — name, sentence and control together, not the control belonging to the row below — verified by owner's verdict
- [ ] 4.2 If not: adjust spacing or dividers between stacked rows (`feature/settings`), keeping `app-settings`' `Setting row layout`, and update `docs/architecture.adoc` ("Settings") — verified by Robolectric tests at a narrow width and a second owner's verdict
- [ ] 4.3 Run ktlint, detekt and Android Lint after any code change — verified by `./gradlew ktlintCheck detekt lint` clean

## Workflow follow-up

- Update `docs/STATUS.adoc` with the three verdicts and any number that moved.
- Archive the change in the pull request that finishes it.
