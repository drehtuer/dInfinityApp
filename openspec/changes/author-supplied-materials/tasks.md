## 1. Decide

- [ ] 1.1 Record the owner's answers to Open Questions 1–4 (A shut, B declarative, C restricted fragment; the compile-time limit; the instruction cap; who may use it) — verified by the owner's verdict, written into design.md and a key decision in `docs/architecture.adoc` amending decision 46
- [ ] 1.2 If A: reword decision 46's open door and close this change with the documents only — verified by `tools/build-docs.sh`

## 2. If allowed: format and validator

- [ ] 2.1 Write the deltas (`dice-set-format`: the key; `dice-set-validation`: every limit; `tray-rendering` and `roll-screen`: compiling and the plate) and remove `skip_specs` from `.openspec.yaml` — verified by `openspec validate author-supplied-materials --strict`
- [ ] 2.2 Parse and check the material in the validator before anything reaches `filamat`: refused on any input outside the whitelist and over the instruction cap, with JVM tests of each refusal and of a valid material, so function and branch coverage cover every rule — verified by `./gradlew :dicesets:format:testDebugUnitTest`
- [ ] 2.3 Add hostile cases to the validator's tests: an unbounded loop, a read of another package's texture, a huge source, a material that hides the printed ink — verified by each being refused in the JVM suite

## 3. If allowed: compiling on the phone

- [ ] 3.1 Compile a package material on a background thread with the agreed time limit, falling back to the app's own material and flagging the package when it runs over; cache it per package and version in `MaterialCache`; give it a plate title and a `ShaderTimings` line — verified by JVM tests of the fallback and the cache key, and a device test on the Pixel 10a that a material over the limit leaves the die drawn and the app responsive
- [ ] 3.2 Measure its frame cost with `tools/harness.sh --rendered` (60 fps, p99 under 16.6 ms at 20 dice; 30 fps at the capacity limit) — verified by the harness output
- [ ] 3.3 Owner's verdict on a sample set using it, installed from a file on the Pixel 10a — verified by the owner's recorded verdict

## 4. Documents

- [ ] 4.1 Update `SECURITY.md`, `openspec/specs/dice-set-validation/design.adoc`, `openspec/specs/dice-set-format/design.adoc`, `openspec/specs/tray-rendering/design.adoc` and `docs/architecture.adoc` (goal 2, decision 46) — verified by `tools/build-docs.sh`

## Workflow follow-up

- Update `docs/STATUS.adoc` (decision taken).
- Archive the change in the pull request that finishes it.
