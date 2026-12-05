## Context

Jolt is built with `CROSS_PLATFORM_DETERMINISTIC=ON` (decision 37), stepped on one thread at a fixed 1/120 s, and everything computed before the engine uses strict maths. The golden suite checks it: `GoldenCasesTest` on the JVM asserts a digest of everything the engine is handed, `GoldenDeterminismTest` on a device asserts the same digest and what the engine did with it. Its ten cases hold on the Pixel 10a (arm64) and on the emulator (x86_64), and `ModesAgreeTest` holds power-saving and drawn modes to the same faces.

For the coin replay in "Why a die could rock for ever" (`openspec/specs/roll-physics/design.adoc`), the bridge was built for linux-x86_64 outside the build, from the same sources with Jolt's deterministic flags. That build reproduced all ten golden cases exactly, and the first coin it gave up in `FairnessTest`'s seed sequence was the seed the phone printed (5897839758308530927). The JVM tier has no engine today: CI cannot roll a die.

What is unproven: two devices of one ABI over thousands of rolls, and the JVM against either.

## Goals / Non-Goals

**Goals:**

- One comparable line per harness run, so two devices are compared by eye or by `diff`.
- 10,000 rolls compared across emulator and phone, and a second phone when there is one.
- A decision on the host bridge, written down.

**Non-Goals:**

- Making determinism hold where it does not: a divergence found here is a bug to its own change, and a release blocker until fixed.

## Decisions

- **An outcome digest in the harness, not a dump of every roll.** A SHA-256 over each roll's faces, steps to rest and re-throws, in roll order, is one line; when two digests differ, the harness's existing per-roll output and `--seed` find the first roll that differs. Alternative: compare per-roll logs; rejected as the default because 10,000 rolls of twenty dice is a large log to pull over wireless adb, though it stays available to bisect.
- **A divergence is a release blocker.** Already the rule in the old plan; written into the roll-physics design and the release section of `docs/build-setup.adoc` so it is found where a release is made.

## Risks / Trade-offs

- [A second phone may not be available] → the emulator-against-phone comparison at 10,000 is done regardless; the second phone stays an open task the owner closes.
- [Thermal throttling changes timing, not results] → expected; the digest covers results only, so a hot phone must still match.

## Open Questions

**Should the linux-x86_64 bridge be built by Gradle?**

- **Yes, as a host build used by JVM tests.** Real rolls in the JVM tier: CI would check the golden cases' faces and steps on every pull request, not only their inputs, and a determinism break would show before anyone reached for a phone. Costs a third native build (CMake for the host, the JNI library loaded from a JVM test), longer CI, and a native toolchain on the runner; the physics fingerprint would have to say whether the host build's flags are part of it. Needs a decision number.
- **Yes, but only as an opt-in task on the developer's machine.** The replay tool stays available without touching CI. Costs a Gradle task and its documentation in `docs/build-setup.adoc`.
- **No, keep it ad hoc.** The replay was a one-off; the device tiers already check. Costs nothing, and the next replay rebuilds it by hand.
