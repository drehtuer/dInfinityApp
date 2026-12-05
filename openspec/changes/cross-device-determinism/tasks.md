## 1. An outcome digest in the harness

- [ ] 1.1 Add an outcome digest to `simulation/harness`: SHA-256 over every roll's faces, steps to rest and re-throws in roll order, printed beside the scorecard — verified by JVM unit tests (same outcomes give the same digest, a changed face, step count or re-throw count changes it, an empty run has a defined digest), every branch covered
- [ ] 1.2 Document the digest line in `docs/build-setup.adoc`, "The physics harness" — verified by reading it against the harness's output

## 2. Compare devices

- [ ] 2.1 Run `tools/harness.sh -n 10000 --seed 1` on the emulator (`dinfinity-emulator`) and on the Pixel 10a (`dinfinity-phone`) — verified by the two outcome digests being identical
- [ ] 2.2 If they differ, find the first differing roll by bisecting with `--seed` and `-n`, record it, and stop: open a fix change and mark determinism a release blocker in `docs/STATUS.adoc` — verified by the recorded roll and the change existing
- [ ] 2.3 With a second phone the owner provides (ideally another arm64 model), run the same command and compare — verified by an identical digest; until a phone exists this task stays open and `docs/STATUS.adoc` says so

## 3. The host bridge

- [ ] 3.1 Record the owner's answer to the open question on building the linux-x86_64 bridge in Gradle — verified by the owner's recorded verdict
- [ ] 3.2 If adopted: build it from the same CMake sources with the deterministic flags, load it from a JVM test that replays the ten golden cases' faces and steps, add a decision to `docs/architecture.adoc`, document the task in `docs/build-setup.adoc`, and say whether the physics fingerprint covers its flags — verified by `./gradlew test` passing the golden replay on the JVM and in CI, and, if a fingerprinted file changed, `tools/fairness.sh` re-run on the Pixel 10a with `fairness/record.txt` committed

## 4. Write the rule down

- [ ] 4.1 In `openspec/specs/roll-physics/design.adoc`, "Timestep and determinism", state what is proven (ten golden cases on both ABIs, 10,000 rolls emulator against phone, a second phone if done) and that any divergence is a release blocker; say the same in `docs/build-setup.adoc` where a release is made — verified by reading both sections

## Workflow follow-up

- Update `docs/STATUS.adoc`: replace the known risk "Determinism holds across both ABIs; unproven across devices of one ABI" with what was shown (or keep the second-phone half if no phone was available).
- Archive the change (`openspec archive cross-device-determinism`) in the pull request that finishes it.
