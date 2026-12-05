## 1. Measure the residue

- [ ] 1.1 Write a plain-Kotlin check in `simulation/harness` (outside the physics fingerprint) that, given the poses of an added throw's frames and the `among` dice, counts frames where an added die's hull overlaps a settled die's — verified by JVM unit tests covering no overlap, a crossing, a touch at the boundary and an empty `among`
- [ ] 1.2 Run it on the Pixel 10a over 1,000 throws of an exploding formula with a full tray (for example `20d6!`) in a device test in `simulation/jolt`'s androidTest (outside the physics fingerprint) — verified by the test's logged count of crossings per added throw

## 2. Decide

- [ ] 2.1 The owner watches a dozen `20d6!` throws on the phone and looks at each added die's path: does any seem to pass through a die lying there? — verified by the owner's recorded verdict
- [ ] 2.2 Record the owner's answer to the open question, with the measured rate — verified by the owner's recorded verdict
- [ ] 2.3 If kept: add a paragraph to `openspec/specs/roll-physics/design.adoc`, "The dice an explosion or a reroll adds", with the measured rate and the decision, and amend decision 54's text in `docs/architecture.adoc` to say the question was asked and closed — verified by reading both
- [ ] 2.4 If adopted: open the follow-up change with the `roll-physics` (and, if needed, `die-rethrow`) deltas and the native work, and link it here — verified by the follow-up change validating with `openspec validate --strict`
- [ ] 2.5 Coverage: compare function and branch coverage against `main` in the pull request — verified by CI's coverage check passing

## Workflow follow-up

- Update `docs/STATUS.adoc` if the decision changes anything a reader of the status needs (a new follow-up in flight).
- Archive the change (`openspec archive exploded-die-collision`) in the pull request that finishes it.
