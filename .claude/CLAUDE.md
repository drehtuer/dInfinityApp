# dInfinity — working agreements

Android dice roller with physics-simulated rolls. The specification is in
OpenSpec: `openspec/specs/<capability>/spec.md` holds the requirements and
`design.adoc` beside it the reasoning; `openspec/changes/` is everything not
done yet. Read `docs/architecture.adoc` before touching module structure.

## Git workflow

- Never commit directly to `main`. Every feature, fix or doc change goes on
  its own branch and lands on `main` through a pull request.
- When several PRs are produced in one session, **stack them**: base each new
  branch on the previous PR's branch, not on `main`, so they merge in order
  without conflicts. Say in the PR description which PR it is based on.
- Branch names: `feature/<short-slug>`, `fix/<short-slug>`, `docs/<short-slug>`.
- Commit messages: imperative subject, body explaining *why* when it is not
  obvious.
- **Delete the local branch once its PR is merged.** Pull `main`, then
  `git branch -d <branch>` — it refuses anything not fully merged, so it can
  only remove work that is already on `main`. Do this as part of finishing
  the PR, not as an occasional tidy-up: a list of stale branches makes it
  hard to see what is actually in flight.

## Specification and planning — OpenSpec

- **The plan is `openspec/changes/`.** Every piece of open work is a change:
  `proposal.md` (why, what, which capabilities), delta specs when behaviour
  changes, `design.md` when there is something to decide, and `tasks.md`.
  `openspec list` shows what is open; there is no separate TODO list.
- **New work starts as a change** (the `openspec-propose` skill, or `openspec new change
  <name>`), named for the unit of work that becomes one PR. A judgement only
  the owner can make on the phone is a task in the change it belongs to, and
  records the verdict; a question with no work attached yet goes in a
  `decide-…` change or the matching change's `design.md` "Open Questions".
  Every open question also gets one line in `docs/open-questions.adoc`, the
  owner's index; answering one records the answer in the change's
  `design.md` and deletes the line, in the same commit.
- **Working on a change** (the `openspec-apply-change` skill) ticks its tasks as they land, in the
  same commits as the work. A change that turns out wrong is updated
  (`openspec-update-change`), not worked around.
- **Finishing a change archives it** (`openspec archive <name>`) in the PR that
  completes it: its deltas merge into `openspec/specs/`, and the change moves
  to `openspec/changes/archive/`. Update the capability's `design.adoc` with the
  reasoning in the same PR — the requirements say *what*, it says *why*.
- `openspec validate --all --strict` must pass (`./gradlew openspecValidate`,
  and CI). Requirements state behaviour a player, a set author or a release
  relies on; each has scenarios with WHEN and THEN.

## Tracking the state

- `docs/STATUS.adoc` holds the current state of the project: phase, latest
  release, the last device runs, what is blocked, known risks, decisions
  pending. It points at changes rather than repeating them.
- Update it as part of the work, not afterwards, whenever a change is
  archived, a release is cut, a device run is made or something is blocked.
- **Keep it compact** — roughly one screen. Drop "Done" entries git history
  and the archive already record. It is not a changelog — git history is.
- Refresh the `Last updated` date in `docs/STATUS.adoc` when you change it.

## Documentation

- Documentation is part of the change. A PR that alters behaviour, limits,
  file formats or defaults updates the capability's `spec.md` (through the
  change's delta) and `design.adoc`; one that alters module layout updates
  `docs/architecture.adoc`; `README.adoc` too if the feature list or platform
  section is affected — all in the same PR.
- `docs/architecture.adoc` must always reflect the real module layout, data
  flow and threading, and keeps the numbered key decisions log. If the code
  diverges from it, fix one or the other in the same PR.
- **Every document in `docs/` and every capability is linked from
  `README.adoc`.** Adding, renaming or removing one updates the README in the
  same PR; it is the index and must never be incomplete
  (`./gradlew verifyDocsIndex`).
- The prototype in `design/` is the visual half of the specification. It is
  linked from `README.adoc`, each capability's `design.adoc` links to the
  screens that realise it, and `design/README.adoc` carries the same map in
  reverse — a change to any of the three keeps the other two true. A design
  decision that changes behaviour, limits or defaults is only done when the
  specification says the same thing.
- Documentation is **AsciiDoc** (`.adoc`). Markdown only where a tool reads it
  by name: `SECURITY.md` (GitHub), `.claude/CLAUDE.md` (Claude Code),
  `examples/README.md` (a dice set, whose format admits `.md` only) and
  OpenSpec's files under `openspec/` (`spec.md`, `proposal.md`, `design.md`,
  `tasks.md`). A capability's reasoning is AsciiDoc all the same:
  `design.adoc`. A new document copies the header lines of an existing one; a
  new one in `docs/` also needs `PAGES` in `tools/docs-site/assemble.py`
  (`docs/build-setup.adoc`, "The documentation site"); a capability is
  published by its folder.
- Diagrams are **mermaid**: `[source,mermaid]` listing blocks in AsciiDoc,
  ` ```mermaid ` fences in Markdown — the forms GitHub draws; the site build
  hands them to Kroki. No ASCII art, no images for things mermaid can draw.

## Testing

- Every new function gets a unit test. Pure Kotlin modules (`core/*`,
  `simulation/api`) are tested on the JVM with plain unit tests.
- UI and Android-framework-dependent code is tested with **Robolectric**.
- Physics/rendering bridges, sensors and anything that needs a real GPU or
  real sensors are tested with instrumented tests on the **emulator** or on
  an **actual device** (reference device: Pixel 10a).
- CI can only run JVM unit tests, Robolectric tests, linters and builds.
  Emulator and on-device tests **cannot run on CI**; they run on the
  developer's machine, from inside the devcontainer — on the emulator that
  ships in the image (`dinfinity-emulator`, needs `/dev/kvm`) or against the
  phone over wireless debugging (`dinfinity-phone`, `docs/build-setup.adoc`).
- **Run both tiers yourself.** The emulator first, because it is a minute
  away and catches most of what breaks; the phone when the emulator cannot
  answer the question — a real GPU, real sensors, real timing, an API above
  the emulator image's. Do not ask the user to run a suite that adb can run.
  `dinfinity-phone` reconnects to the address it last used, so the only thing
  the user is ever needed for is switching wireless debugging on and reading
  the new address off the screen after the phone has rebooted. Ask for that
  when it is needed, and say why.
- Never claim a device run passed without having seen its output.
- What is genuinely left for the user is judgement, not execution: whether a
  shake feels like a shake, whether the dice look like dice, whether a texture
  reads at arm's length, whether the haptics land. Ask for those, and say
  exactly what to look for.

### Coverage

- Measure **function and branch** coverage, not lines alone — JaCoCo's
  `METHOD` and `BRANCH` counters, merged across JVM and Robolectric runs and
  published to SonarQube. Line coverage rewards code that is merely executed;
  branch coverage is what says the error path was tried, and function
  coverage is what catches the helper nobody ever calls from a test.
- **Coverage must not sink in a PR.** CI compares both counters against
  `main` and fails on a drop in either. Shipping untested code next to tested
  code is not a trade — write the tests in the same PR.
- A drop is occasionally legitimate (deleting well-covered code, or a
  refactor that moves logic behind the device-only line). Then say so in the
  PR description with the numbers; do not lower the threshold to make the
  check pass.
- Code that can only be exercised on a device (the physics bridge, the
  renderer) is excluded from the coverage figure but **not** from static
  analysis, and its device test results are reported separately — the gap
  should be visible, not hidden by an exclusion that quietly counts as
  covered.

## Releases and builds

- Versions are `vX.Y.Z`, semantic versioning: breaking changes to file
  formats or saved data bump X, new features bump Y, fixes bump Z.
- Pushing a tag of that form triggers the release build of the app and the
  documentation. **Releases are immutable**: never move, delete or re-tag a
  published version; ship a new one instead.
- **Before a release, show the dice fair.** Run `tools/fairness.sh` on the
  phone (100,000 throws a shape) and commit the `fairness/record.txt` it
  writes in the release PR. The release workflow refuses a tag whose physics
  has no passing record of its own (`docs/build-setup.adoc`, "Fairness before a
  release").
- Release builds are optimised (R8/ProGuard, shrinking, no debug symbols in
  the APK). Development and testing use **debug** builds.
- APK names:
  - debug: `dInfinityApp-<version>-debug.apk`
  - release: `dInfinityApp-<version>.apk`

  `<version>` is the semver without the `v`, e.g. `dInfinityApp-1.2.0.apk`.

## Code

- Prefer existing, well-tested libraries over hand-rolled implementations of
  complex parts (physics, rendering, TOML parsing, archive extraction, image
  decoding, probability convolution helpers). Own code is for the glue and
  the domain logic. Adding a dependency is fine; justify it in the PR.
- Never trust downloaded content: everything from a dice set, table or
  saved-roll collection goes through the validator
  (`openspec/specs/dice-set-validation/`). Do not add code paths that bypass it.
- The physics result *is* the roll. Do not introduce any RNG shortcut that
  decides a die's value outside the simulation, in any mode.
- **Nothing touches a die that has come to rest.** No impulse, no tray tilt,
  no snapping to a face. Dice are kept from stacking by prevention and by
  corrections applied while they are still moving; a die that ends up cocked
  is re-thrown visibly. A settled die that twitches is a bug
  (`openspec/specs/roll-physics/design.adoc`).
- Run the linters and static checks (ktlint/detekt, Android Lint) before
  opening a PR and keep them clean. New warnings are not acceptable in a PR.

## Environment

- Development happens in the **devcontainer**; it has the JDK, Android SDK,
  NDK, linters and everything else needed. Do not install tools on the host
  or assume host tools exist. It is built on the shared images from
  drehtuer/BuildContainers, and CI builds in the same image family, so a CI
  failure reproduces in it. From the host (where Claude Code runs), build
  through it: `devcontainer exec --workspace-folder . ./gradlew …`.
- Builds run as the user `builder`, never as root, and `builder` has no sudo
  except `sudo host-access`. A tool the build needs goes into
  `.devcontainer/Dockerfile` (or, if other repositories need it too, into
  BuildContainers), not into a running container.
- The container has `adb`. A phone is attached over **WiFi debugging** and
  paired from inside the container, so `connectedAndroidTest` runs there like
  any other Gradle task; `docs/build-setup.adoc` has the procedure. USB
  passthrough is not used — it is awkward in a container and wireless is
  enough.
- Signing keys are never committed. `keystore/keystore.properties` and the
  keystores it points at are gitignored; without them the build still works,
  producing default-signed debug builds and unsigned release builds.
