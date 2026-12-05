## 1. Dependency-metadata token (optional, the owner's)

- [ ] 1.1 Owner decides whether to add the token; if so, create a fine-grained personal access token with *contents: write* on this repository and store it as `DEPENDENCY_METADATA_TOKEN` both as an Actions secret and as a Dependabot secret — verified by the owner's confirmation that both secrets exist (Settings → Secrets and variables → Actions, and → Dependabot)
- [ ] 1.2 Add the token user's commit e-mail to `gitIgnoredAuthors` in `renovate.json5`, beside `41898282+github-actions[bot]@users.noreply.github.com` — verified by `prek run --all-files` (JSON5 syntax) and by Renovate continuing to rebase its next branch after a metadata commit
- [ ] 1.3 On the next Renovate pull request that bumps a Gradle artifact, read the `dependency-metadata.yml` run: the metadata commit lands and the checks start without an *Approve workflows to run* banner (no `::notice::` about the banner in the log). Without the token, record instead that the banner appeared and pressing it started the checks — the step `docs/build-setup.adoc` says has not been watched happening here yet (#105 and #329 were Actions bumps with nothing to commit) — verified by the pull request's checks list and the run log
- [ ] 1.4 Update `docs/build-setup.adoc`'s dependency-metadata section: whether the token is set, and replace the "has not yet been watched happening here" paragraph with what 1.3 saw — verified by `./gradlew asciidocLint verifyDocsLinks`

## 2. Device-test verdict once AGP handles a colon in the serial

- [ ] 2.1 On each AGP bump (9.4.1 in the catalogue today; the bug was diagnosed on 9.4.0), on a branch, remove `ignoreFailures = true` from `connectedDebugAndroidTest` in `build-logic/.../DeviceTestVerification.kt` and run `dinfinity-phone` then `./gradlew connectedDebugAndroidTest` against the Pixel 10a over wireless debugging — verified by the run passing with no `There were failing tests` while every test is green
- [ ] 2.2 With `ignoreFailures` off, check AGP's own verdict on the two cases `verifyDeviceTestResults` also covers: a run with `ANDROID_SERIAL` naming a device that is not attached (must fail, not pass empty), and `HarnessTest` declining without `harness.rolls` / `harness.soak` (must count as skipped, not failed) — verified by the two Gradle outcomes on the phone
- [ ] 2.3 Delete `VerifyDeviceTestResultsTask`, `DeviceTestCounts` and `VerifyDeviceTestResultsTaskTest` if AGP got both cases right; otherwise keep a reduced task for what AGP still gets wrong — verified by `./gradlew -p build-logic test ktlintCheckConventions` and `./gradlew check` green (build-logic tests are outside the app's coverage figure, so app function and branch coverage are unchanged)
- [ ] 2.4 Update `docs/build-setup.adoc`, "The verdict on an instrumented run" and the `ANDROID_SERIAL` paragraph, to what is left — verified by `./gradlew asciidocLint verifyDocsLinks`

## 3. detekt's deprecation note

- [ ] 3.1 On each detekt bump (1.23.8 today), run `./gradlew help --warning-mode all -Dorg.gradle.deprecation.trace=true` and look for `ReportingExtension.file(String)` called from `DetektPlugin.apply` — verified by the command's output; it must be gone before the build moves to Gradle 10
- [ ] 3.2 Once it is gone, delete the note from `docs/build-setup.adoc`, "Known build warnings", and say the help output is clean — verified by `./gradlew help --warning-mode all` printing no deprecation and `./gradlew asciidocLint`

## 4. Robolectric at API 37

- [ ] 4.1 On each Robolectric bump (4.17 today), check its release notes for API 37 support and for the `InputManager` shadow no longer calling `InputManager.getInstance()` — verified by the release notes cited in the pull request
- [ ] 4.2 Raise `dinfinity.robolectricSdk` from 36 to 37 in `gradle.properties` and update its comment — verified by `./gradlew test coverageReport verifyCoverage` passing in the devcontainer and on CI, with function and branch coverage not below `main`
- [ ] 4.3 Update `docs/build-setup.adoc` (the Robolectric paragraph) and decision 17 in `docs/architecture.adoc` (Robolectric now runs at the API the app targets; `minSdk` stays 36) — verified by `./gradlew asciidocLint verifyDocsLinks`

## 5. Jolt release watch

- [ ] 5.1 For every Jolt release after 5.6.0, read the release notes for changes to friction, contact resolution or faster convex-hull stepping on the CPU; a release that only adds GPU compute changes nothing for dice. Record the release checked and the verdict in `openspec/specs/roll-physics/design.adoc`, "Which Jolt, and when to look again" — verified by that section naming the newest release read
- [ ] 5.2 When a release meets a criterion, repeat the comparison on the Pixel 10a: the friction/restitution grid with `tools/harness.sh -n 2000 --friction <n> --restitution <n>` on `20d20`, with `20d4` and `100d6` beside it, including friction below 0.4, on both versions, GPU compute off; a move needs fewer re-throws at the new release's best setting without giving up turns after landing or step time, and `FairnessTest` passing — verified by the harness output in the pull request; a move itself is a separate change (`docs/build-setup.adoc`, "Moving to a new Jolt") with new golden cases and `tools/fairness.sh` re-run on the phone (100,000 throws a shape)

## 6. Owner decisions

- [ ] 6.1 `/dev/kvm` default: record the owner's answer to design.md's first Open Question; if B or C, add the second configuration and update `docs/build-setup.adoc`, "It needs `/dev/kvm`" — verified by opening each configuration in the devcontainer CLI (`devcontainer up`) on a host with KVM, and `dinfinity-emulator` booting in the one that passes the device
- [ ] 6.2 Probability library: record the owner's answer to the second Open Question as a numbered decision in `docs/architecture.adoc`; if a library is taken, replace `Fft` behind `Convolution` and keep `ConvolutionTest` ("the transform agrees with the direct method well past the threshold") and `GoldenDistributionTest` unchanged — verified by `./gradlew :core:probability:test` green, function and branch coverage not below `main`, and the dependency's justification in the pull request
- [ ] 6.3 Coverage floor: record the owner's answer to the third Open Question; change `dinfinity.coverage.minFunction` / `minBranch` (or the check) accordingly, and make `.claude/CLAUDE.md` ("Coverage") and `docs/build-setup.adoc` ("Coverage") say the same thing — verified by `./gradlew verifyCoverage` passing on `main`'s figures and by reading the two texts side by side

## Workflow follow-up

- Update `docs/STATUS.adoc`: drop "the coverage floor" from Decisions pending once 6.3 is answered, and refresh *Last updated*.
- Archive this change in the pull request that finishes its last group; groups 2–5 can each land in the pull request that bumps the dependency.
