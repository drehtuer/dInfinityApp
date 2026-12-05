## Why

CodeQL does not analyse the app's Kotlin: its extractor refuses Kotlin 2.4.20 (`KotlinVersionTooRecentError: Kotlin version 2.4.20 is too recent. CodeQL currently supports versions below 2.4.20`) and fails the build rather than degrading, so the `java-kotlin` matrix entry in `.github/workflows/codeql.yml` is commented out. The app's own code is covered meanwhile by detekt, Android Lint and SonarQube's Kotlin rules; this change puts CodeQL back over it once a bundle accepts the compiler this project builds with.

## What Changes

- Probe, on a branch, whether the current CodeQL bundle accepts the Kotlin version in `gradle/libs.versions.toml` (2.4.20 today): uncomment the `java-kotlin` / `build-mode: manual` entry, give the job the build container `ci.yml` uses, and read the *Analyse java-kotlin* job. Bundle 2.27.0 (2026-09-16) still refused. A `v_2_4_20` shim in the `github/codeql` source tree does not mean a bundle ships it, so the job log is the only check that counts.
- Once the job passes: keep the entry, triage the first findings, replace the "java-kotlin is NOT analysed yet" comment in `codeql.yml`, and correct `docs/build-setup.adoc`.
- No app behaviour changes, so no requirement changes (`skip_specs`).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None.

## Impact

- `.github/workflows/codeql.yml`: the `java-kotlin` matrix entry comes back. It needs `container:` with `ghcr.io/drehtuer/android` (digest as in `ci.yml`) and `GRADLE_USER_HOME=/home/builder/.gradle`, because `.github/actions/setup-android-build` expects the SDK from that image; the `actions` entry needs no container, so the container is set per matrix entry. The kept steps (*Set up the Android build*, *Build for analysis*: `./gradlew assembleDebug --no-daemon --no-build-cache --no-configuration-cache --stacktrace`) run as they stand.
- `docs/build-setup.adoc`, "Continuous integration": the `codeql.yml` row and the paragraph listing the jobs that stay on the runner.
- CI time: one more full uncached `assembleDebug` per pull request, inside the job's 60-minute timeout.
- Which bundle runs is decided by the pinned `github/codeql-action` version (v4.39.3 today), so a Renovate bump of that action is the natural moment to probe again.
- No physics, rendering or app code changes; no fairness re-run and no device run needed. Coverage is untouched (no Kotlin changes).
- Owner's call: nothing — the decision to restore the analysis is already taken; only the timing waits on the CodeQL bundle.

Source: docs/TODO.adoc, Step 2 — CI, "Re-enable CodeQL's `java-kotlin` analysis once the bundle supports Kotlin 2.4.20"
