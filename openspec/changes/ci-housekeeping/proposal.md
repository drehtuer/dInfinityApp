## Why

A handful of build and CI items wait on other projects (AGP, detekt, Robolectric, Jolt) or on a choice the owner has not made yet (the `/dev/kvm` default, a probability library, the coverage floor). None blocks anything, but each is a workaround or a doubt that should end when its condition is met rather than be forgotten. This change collects them so the old plan can go.

## What Changes

- **Optional `DEPENDENCY_METADATA_TOKEN`.** The owner may add a fine-grained personal access token (*contents: write* on this repository) as a secret of that name, *twice*: as an Actions secret, which a Renovate-triggered run of `.github/workflows/dependency-metadata.yml` reads, and as a Dependabot secret (Settings → Secrets and variables → Dependabot), which is the only store a Dependabot-triggered run can read (Renovate does the version updates; Dependabot still opens the security updates). The metadata commit then starts the checks without the *Approve workflows to run* banner, and the token user's commit e-mail goes into `gitIgnoredAuthors` in `renovate.json5` beside `41898282+github-actions[bot]@users.noreply.github.com`. Until then the workflow falls back to `github.token` and prints a notice.
- **Drop `VerifyDeviceTestResultsTask` and `ignoreFailures` on `connectedDebugAndroidTest`** once AGP stops failing runs on a device whose adb serial contains a colon. AGP 9.4.0 keys its per-device verdict by the device id pulled out of the JUnit unique id, which JUnit percent-escapes (`192.168.89.49:39337` recorded as `192.168.89.49%3A39337`), so every wireless run is declared failed however green. The catalogue is at AGP 9.4.1 now; whether that fixed it has not been checked.
- **Drop the note on detekt's `ReportingExtension.file(String)` deprecation** from `docs/build-setup.adoc`, "Known build warnings", once detekt stops calling it (`DetektPlugin.apply`, `DetektPlugin.kt:28`, detekt 1.23.8 today). Gradle 10 removes the method, so that is detekt's deadline.
- **Raise `dinfinity.robolectricSdk` from 36 to 37** when Robolectric supports API 37 (decision 17): its `InputManager` shadow still calls `InputManager.getInstance()`, which API 37 removed. (The container's emulator is at API 37 already: the shared build image carries an automated-test image there, decision 39.)
- **Watch Jolt releases** (decision 112): read each new release's notes for changes to friction, contact resolution or CPU stepping, and only then repeat the comparison that kept 5.3.0 over 5.6.0.
- **Owner decisions, in `design.md` Open Questions:** whether the devcontainer should keep asking for `/dev/kvm` unconditionally; whether `core/probability` should take a library for its convolution and FFT; what the coverage floor should be.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None.

## Impact

- Build logic: `build-logic/.../VerifyDeviceTestResultsTask.kt`, `DeviceTestVerification.kt` and `VerifyDeviceTestResultsTaskTest.kt` (removed or reduced); `gradle.properties` (`dinfinity.robolectricSdk`, possibly `dinfinity.coverage.minFunction` / `minBranch`); `.devcontainer/devcontainer.json` if the `/dev/kvm` default changes; `renovate.json5` if the token is added.
- Docs: `docs/build-setup.adoc` ("The verdict on an instrumented run", the `ANDROID_SERIAL` paragraph that relies on `verifyDeviceTestResults` refusing an empty result, "Known build warnings", the Robolectric paragraph, "It needs `/dev/kvm`", "Coverage", the dependency-metadata section); `docs/architecture.adoc` decision 17 and, if a choice is made, new decisions for the Open Questions; `openspec/specs/roll-physics/design.adoc`, "Which Jolt, and when to look again"; `openspec/specs/outcome-graph/design.adoc` if a library replaces `Fft`/`Convolution`.
- Robolectric at API 37 reruns every Robolectric suite and may change shadows' behaviour; JVM-only suites are untouched.
- A Jolt move, if the watch ever triggers one, is a physics change: new golden cases, and `tools/fairness.sh` re-run on the phone (100,000 throws a shape) before the next release. The watch itself costs nothing.
- Device runs: `./gradlew connectedDebugAndroidTest` against the phone over wireless debugging (a serial with a colon) to judge AGP; the emulator alone cannot show the bug, its serial (`emulator-5554`) has no colon.
- What is decided: every removal above happens once its upstream condition holds. What is the owner's call: the token (optional), the `/dev/kvm` default, a probability library, the coverage floor.

Source: docs/TODO.adoc, Step 2 — CI, "*Optional:* a `DEPENDENCY_METADATA_TOKEN` secret (Actions *and* Dependabot)"
Source: docs/TODO.adoc, Step 2 — CI, "Drop `VerifyDeviceTestResultsTask` and `ignoreFailures` on `connectedDebugAndroidTest`"
Source: docs/TODO.adoc, Step 2 — CI, "Drop the note on detekt's `ReportingExtension.file(String)` deprecation"
Source: docs/TODO.adoc, Open questions / Toolchain, "Raise `dinfinity.robolectricSdk` from 36 to 37"
Source: docs/TODO.adoc, Open questions / Toolchain, "The devcontainer asks for `/dev/kvm` unconditionally"
Source: docs/TODO.adoc, Open questions / Toolchain, "Check each new Jolt release's notes"
Source: docs/TODO.adoc, Open questions / Sets and collections, "`core/probability` hand-rolls its convolution and FFT"
Source: docs/STATUS.adoc, Decisions pending, "the coverage floor"
