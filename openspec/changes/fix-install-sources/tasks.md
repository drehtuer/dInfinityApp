## 1. Decide the open questions

- [ ] 1.1 Owner confirms the file-link reading for dice sets and answers the three open questions in `design.md` (file links for collections, updatable collections, self-hosted Gitea/Forgejo) — verified by the answers recorded in `design.md`; an answer that adds behaviour (updatable collections, self-hosted Gitea) becomes a change of its own

## 2. Reading links

- [ ] 2.1 `InstallSource`: trim the link before every kind, the archive kind included — verified by JVM tests in `dicesets/install` with leading and trailing spaces and a newline on an archive link and on each forge
- [ ] 2.2 `InstallSource`: a forge-host link whose path ends in `.zip`, `.tar.gz` or `.tgz` is a plain archive — verified by JVM tests for GitHub `archive/refs/tags/v1.tar.gz`, `archive/main.zip`, `releases/download/v1/set.zip`, GitLab `-/archive/main/dice-main.tar.gz` and Codeberg `archive/main.tar.gz`
- [ ] 2.3 `InstallSource`: GitHub `blob/<ref>/<path>` and GitLab `-/blob/<ref>/<path>` read the ref and the file's folder — verified by JVM tests, a `blob` link to `diceset.toml` at the root (no subfolder) and in `sets/skulls`
- [ ] 2.4 `InstallSource.gitea`: honour `src/<kind>/<ref>/<folder>` (branch, tag, commit), a last segment with an allowlist extension meaning its folder — verified by JVM tests for each kind, with and without a folder
- [ ] 2.5 `PackageRoot`: match a subfolder by whole path segments — verified by JVM tests with `sets/skulls` against `old-sets/skulls`, `sets/old-skulls` and `sets/skulls` (only the last accepted), and a trailing slash in the link

## 3. The recorded commit is the installed one

- [ ] 3.1 `PackageInstaller` and the forge kinds: resolve the ref first, download the archive of the resolved SHA, record it; on failure download the ref and record none — verified by JVM tests with a fake forge whose ref moves between the two requests (recorded commit equals the downloaded one), and with a failing commit endpoint (installs, no commit)
- [ ] 3.2 The update check still compares the recorded commit with the ref's current one — verified by the existing update-check tests passing unchanged

## 4. Documentation, checks and device run

- [ ] 4.1 Update `openspec/specs/dice-set-install/design.adoc`: the sources table (Codeberg only, not any Gitea/Forgejo; self-hosted GitLab needs `/-/`; file and archive links), the install flow ("tarball for that SHA" now true; `.meta.json` fields: source, SHA-256, commit, `ETag`, `Last-Modified`, version, install time, no validator output), the local-file row (plain `.tar` not supported; the kind decided by the bytes, gzip as `.tar.gz`, anything else as zip) — verified by review in the PR
- [ ] 4.2 Linters and the JVM suites of `dicesets/install` and `app`; function and branch coverage must not fall (every new branch of `InstallSource` and `PackageRoot` has its test) — verified by `./gradlew check` and CI's coverage comparison
- [ ] 4.3 `./gradlew :dicesets:install:connectedDebugAndroidTest` on the emulator, then the Pixel 10a; all pass — verified by the run's output
- [ ] 4.4 On the phone, install a sample set from a GitHub `tree/…` link, a GitHub `blob/…/diceset.toml` link and a GitHub `archive/…` link, and check its `.meta.json` commit equals the commit of the branch at the time — verified by the installs succeeding and `adb shell run-as` reading `.meta.json`

## Workflow follow-up

- Update `docs/STATUS.adoc` if it mentions installs; nothing pending there otherwise.
- Archive the change in the PR that finishes it.
