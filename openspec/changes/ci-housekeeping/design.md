## Context

Every item here is either a workaround waiting on an upstream fix or a doubt waiting on the owner. The workarounds are documented in `docs/build-setup.adoc`; the doubts were open questions in `docs/TODO.adoc` and a pending decision in `docs/STATUS.adoc`. No item changes what a player sees, so there are no delta specs.

## Goals / Non-Goals

**Goals:**

- Each workaround is removed in the pull request that bumps the dependency fixing it, with the documentation that explains it.
- Each owner question gets an answer recorded where it will be looked for (a numbered decision in `docs/architecture.adoc` when it is worth finding later).

**Non-Goals:**

- Moving to a new Jolt. The watch only says when the comparison is worth repeating; a move would be its own change, with new golden cases and a fairness re-run.
- Fixing the emulator's frame readback (`emulator-frame-readback`) or anything else in Step 2 that has its own change.

## Decisions

### `VerifyDeviceTestResultsTask` does more than undo the AGP bug

The task was added because AGP 9.4.0 declares every wireless run failed (the serial's colon is percent-escaped in the JUnit unique id and the lookup misses). But it also does two things AGP's own verdict does not:

- it fails a run that produced no results at all (the `ANDROID_SERIAL` check in `docs/build-setup.adoc` relies on that), and
- it reads the test cases through `DeviceTestCounts` rather than the XML's root counters, which file an `Assume.assumeTrue` opt-out (`HarnessTest` without `harness.rolls` or `harness.soak`) as a failure.

So "drop it" means: once AGP's verdict is right for a colon serial, remove `ignoreFailures` and check AGP's verdict on the other two cases. Remove the task only if AGP also refuses an empty run and passes `HarnessTest`'s opt-out; otherwise keep a smaller task for what AGP still gets wrong and say so in `docs/build-setup.adoc`.

### Watch items are rechecked on the bump, not on a calendar

Renovate opens the AGP, detekt, Robolectric and `github/codeql-action` bumps, so the check belongs to that pull request. Jolt is pinned in `simulation/jolt/src/main/cpp/CMakeLists.txt` (`JOLT_VERSION`, `JOLT_SHA256`), which no Renovate manager reads, so its watch is a manual reading of the release notes.

## Risks / Trade-offs

- [Robolectric at API 37 changes a shadow's behaviour, not just the API level] → run the whole JVM and Robolectric tier on the bump and read any new failure as a real difference before touching a test.
- [Dropping `ignoreFailures` too early turns every wireless phone run red again] → judge it on the phone (a colon serial); the emulator's `emulator-5554` cannot show the bug.
- [A personal access token is a long-lived credential] → fine-grained, one repository, *contents: write* only; the workflow's write job never checks out or runs branch code (`docs/build-setup.adoc`, the dependency-metadata section).

## Open Questions

### Should the devcontainer keep asking for `/dev/kvm` unconditionally?

`runArgs` passes `--device=/dev/kvm`, and Docker refuses to start a container with a device the host lacks, so a host without KVM cannot open the devcontainer at all until somebody deletes that line (`docs/build-setup.adoc`, "It needs `/dev/kvm`").

- **A. Keep it** (today). The owner's machine has KVM, the working agreement is to run the emulator tier before the phone, and the failure on a host without it is loud and documented. Cost: nothing now; a new contributor without KVM edits a tracked file.
- **B. Drop it from the default and add a second configuration with it** (for example `.devcontainer/emulator/devcontainer.json`). Cost: the default container cannot run the emulator, which is the tier the working agreement asks for first; two JSON files to keep in step, since a devcontainer configuration cannot include another.
- **C. Keep it in the default and add a second configuration without it** for hosts with no KVM. Cost: the same duplication as B, but the common path is unchanged.

### Should `core/probability` take a library for its convolution and FFT?

`Fft` (an iterative radix-2 transform over split arrays, 108 lines) and `Convolution` (89 lines; a direct double loop up to 20,000 multiply-adds and the transform above that, `Convolution.FFT_THRESHOLD`) are hand-written. The working agreement prefers well-tested libraries for "probability convolution helpers". What protects them today: `GoldenDistributionTest` and `BruteForce` compare the chart with an enumeration scored by the real evaluator, and the two convolution paths are checked against each other well past the threshold (`openspec/specs/outcome-graph/design.adoc`).

- **A. Keep them**, and record why in a numbered decision: two small files, no dependency, exact agreement with brute force is tested. Cost: the code stays ours to maintain.
- **B. Take a JVM FFT library** for the transform and keep only the glue (padding to a power of two, renormalising, the threshold). Candidates to evaluate rather than assume: Apache Commons Math 4's transform module and JTransforms; check each for maintenance, licence compatibility with GPL-2.0-or-later, size after R8, and the SHA-256 entries it adds to `gradle/verification-metadata.xml`. Cost: a dependency for about a hundred lines; the brute-force and cross-check tests stay either way.
- **C. Ask for a second opinion first** — a review of `Fft.kt` and `Convolution.kt` by someone who has not read them — and decide between A and B on its findings.

### What should the coverage floor be?

`verifyCoverage` holds function coverage to `dinfinity.coverage.minFunction=85.0` and branch coverage to `dinfinity.coverage.minBranch=80.0`; the project stands at about 95.5 % function and 89.3 % branch. Most of the branch rise from 75.8 % came from JaCoCo 0.8.16 filtering the Compose compiler's generated branches, not from tests. `.claude/CLAUDE.md` says CI compares both counters against `main` and fails on a drop; `docs/build-setup.adoc`, "Coverage", says a floor was chosen *rather than* a comparison against `main`. Whichever is chosen, the other text changes.

- **A. Keep 85 / 80.** Cost: about ten points of headroom on each, so a pull request can lose several points without failing anything; CLAUDE.md's "must not sink" is then only enforced by reading the figures in each description.
- **B. Raise the floors to just under today's figures** (for example 95 / 88) and raise them again when coverage rises. Cost: a floor bump in pull requests that add tests; a JaCoCo update that changes the measure can fail a build with no code change.
- **C. Compare against `main`, as CLAUDE.md says.** Cost: CI-only (a developer's `check` cannot know `main`'s figure without recomputing it), slower, and it needs a stored baseline; the reasons `docs/build-setup.adoc` gives for preferring a floor.
