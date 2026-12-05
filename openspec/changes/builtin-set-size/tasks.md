## 1. Decide

- [ ] 1.1 Owner decides the built-in set's `size_mm` (16, about 28, or between) and what moves with it (sample sets, format default, the Size percentage's reference), from the options in `design.md` — verified by a numbered decision in `docs/architecture.adoc` and the answer recorded in `design.md`
- [ ] 1.2 If the size stays 16: correct the design's 4.2 g figure in `design/` and `openspec/specs/dice-set-format/design.adoc`, drop the item from `docs/STATUS.adoc`'s decisions pending, and close the change with no code — verified by review in the PR

## 2. Apply the decision (only if the size moves)

- [ ] 2.1 Write delta specs for what the decision changes (`dice-set-format` default and "Weight shown in grams" scenario, `roll-physics` "Mass and default material", personal-set limits) and validate with `openspec validate builtin-set-size --strict` — verified by the validation passing
- [ ] 2.2 Change `dicesets/builtin`'s `diceset.toml`, and the sample sets and `examples/diceset.toml` if decided (sample sets each a new version; `sample-sets/build-archives.py` rebuilds the zips) — verified by the JVM suites of `dicesets/*` (`BuiltinDiceSet`, `SampleSets`, the example-set test) and `./gradlew check`
- [ ] 2.3 Update `openspec/specs/dice-set-format/design.adoc` ("Size", "Weight, translucency and size, as a person sets them") and the tables capacity figures in `openspec/specs/tables/design.adoc` — verified by review in the PR

## 3. Pay the physics cost (only if the size moves)

- [ ] 3.1 Re-record the golden cases on the phone and on x86_64 as `docs/build-setup.adoc` ("Re-recording the golden cases") describes; `GoldenCasesTest` and `GoldenDeterminismTest` pass on both — verified by the runs' output
- [ ] 3.2 Run `tools/harness.sh` (10,000 rolls of `20d20`) and `tools/harness.sh --rendered` on the Pixel 10a and record settle, re-throw, overlap and frame figures against the 16 mm ones in `docs/STATUS.adoc` — verified by the runs' output
- [ ] 3.3 Check the capacity rule at the new size: the most dice that fit each table, the shrink-to-fit scale and the refusal below 0.40 — verified by JVM tests of the capacity rule at the new size
- [ ] 3.4 Re-run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit the new `fairness/record.txt` — verified by `./gradlew verifyFairnessRecord` accepting it
- [ ] 3.5 Owner's verdict on the phone: `3d6`, `1d20` a dozen times and `20d20` at the new size on green felt — do they still travel, tumble and sound right, and do the dice look the size of real ones? — verified by the owner's answer, recorded in the PR

## Workflow follow-up

- Update `docs/STATUS.adoc` (remove the pending decision; new device-run figures).
- Archive the change in the PR that finishes it.
