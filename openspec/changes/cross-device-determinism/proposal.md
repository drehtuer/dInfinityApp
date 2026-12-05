## Why

The requirement "Cross-device determinism" says the same seed gives the same faces on every device, but it has only been shown for the ten golden cases, on the two ABIs (the arm64 Pixel 10a and the x86_64 emulator). Two devices of one ABI, and the JVM, have never been compared over a run long enough to catch a rare divergence, and any divergence is a release blocker.

## What Changes

- Give the harness an outcome digest: one hash over every roll's faces, steps to rest and re-throws, printed with the scorecard, so two runs of the same seed and count can be compared by one line.
- Compare 10,000 rolls of `20d20` at the same seed on the emulator and on the Pixel 10a, and on a second phone when the owner has one to lend.
- Decide whether the linux-x86_64 build of the bridge, made outside Gradle for the coin replay, becomes part of the build (see design.md). That build already matched all ten golden cases and the phone's coin give-up; built in Gradle it would put real rolls in the JVM tier.
- Write down that any divergence between devices is a release blocker, and where it is checked, in `openspec/specs/roll-physics/design.adoc`, "Timestep and determinism", and `docs/build-setup.adoc`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. "Cross-device determinism" and "Golden cases" already state the behaviour; this change proves it over more rolls and more devices. If the owner adopts the JVM bridge build, a follow-up may extend "Golden cases" to say the JVM tier checks the engine's results too.

## Impact

- Code: `simulation/harness` (the outcome digest, with JVM unit tests); possibly `simulation/jolt`'s native build and a Gradle task for a host bridge, if the owner takes that option.
- No physics change: nothing in a roll moves and the goldens stay valid. The digest code lives in `simulation/harness`, outside the physics fingerprint, so `fairness/record.txt` stays valid too. A host bridge build would touch `simulation/jolt/build.gradle.kts` or its native sources, which the fingerprint covers: that option makes the record stale and costs a `tools/fairness.sh` run on the phone before the next release.
- Device runs: 10,000 rolls on the emulator (`dinfinity-emulator`) and on the Pixel 10a; a second phone is the owner's to provide.
- Docs: `openspec/specs/roll-physics/design.adoc`, `docs/build-setup.adoc` ("The physics harness"; and the bridge build if adopted), `docs/architecture.adoc` (a decision number if the host bridge is adopted).
- Coverage: the digest is pure Kotlin and gets JVM tests for every branch; a host bridge, if adopted, is native and stays outside the coverage figure like the Android bridge.

Source: docs/TODO.adoc, Step 5.2, "Identical outcomes for identical seeds across JVM, emulator and device"
Source: docs/STATUS.adoc, Known risks, "Determinism holds across both ABIs; unproven across devices of one ABI."
