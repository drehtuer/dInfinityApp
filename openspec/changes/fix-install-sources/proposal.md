## Why

The test pass of 2026-11-06 and the spec writers found links the installer reads wrongly: a Codeberg subfolder is dropped, `blob/…`, `archive/…` and release links become folders named after themselves, an archive link with a space around it is refused, a subfolder matches a folder that merely ends the same way, and a forge install downloads the ref's tarball before asking which commit it is, so the recorded commit can name something other than what was installed.

## What Changes

- Codeberg (`InstallSource.gitea`) honours `src/<kind>/<ref>/<folder>` as GitHub and GitLab honour their folders; today it installs the first `diceset.toml` in the repository.
- A forge link to a file (`blob/<ref>/<path>` on GitHub, `-/blob/<ref>/<path>` on GitLab, a file path under `src/…` on Codeberg) installs from that file's folder at that ref instead of a folder named `blob/…`. Proposed reading; the owner confirms it with the open question on file links (`design.md`).
- A forge link whose path ends in `.zip`, `.tar.gz` or `.tgz` (`archive/…`, a release download) is downloaded as that archive instead of being read as a folder.
- Whitespace around a pasted archive link is ignored, as it already is for forge links.
- `PackageRoot` matches a subfolder by whole path segments: `skulls` no longer matches `old-skulls`.
- A forge install resolves the commit first and downloads the archive of that commit, so a branch that moves mid-install cannot leave a recorded commit that does not match the files (the design already says "tarball for that SHA"; the code does not).
- Documentation brought in line with the code where the specification already follows it: Gitea/Forgejo support is `codeberg.org` only (a self-hosted Gitea is refused unless the link ends in `.zip`, `.tar.gz` or `.tgz`); a self-hosted GitLab link needs `/-/`; `.meta.json` holds source, SHA-256, commit, `ETag`, `Last-Modified`, version and install time, and no validator output; a plain `.tar` is not supported and the archive kind is decided by its bytes (gzip read as `.tar.gz`, anything else as zip).
- Left to the owner (`design.md`): whether a forge link to a *file* imports that file rather than the repository root (it matters most for saved-roll collections), whether git-imported collections should be updatable (then the commit is recorded), and whether self-hosted Gitea/Forgejo should be recognised.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dice-set-install`: forge archive links, file links and Codeberg subfolders read as meant; whitespace around archive links ignored; subfolders matched by whole segments; the archive of the resolved commit is the one installed.

## Impact

- Code: `dicesets/install` (`InstallSource`, `PackageRoot`, `PackageInstaller`, `RefResolver`), `app` (`PackageDownload`, `CollectionDownload` share `InstallSource.of`).
- Behaviour: links that used to be refused or to install the wrong folder now install the intended one; a link naming a folder that only matched by suffix is now refused. Saved-roll collections share the source parsing and get the same fixes.
- Network: the commit request moves before the download; the number of requests is unchanged.
- Physics: none; fairness record unaffected.
- Docs: `openspec/specs/dice-set-install/design.adoc` ("Installing from a URL or file": the sources table, the install flow's `.meta.json` step), `SECURITY.md` if it names the forges.
- Device runs: `dicesets:install`'s device suite, and one real install from each forge on the phone.

Source: docs/TODO.adoc, Coverage, test pass of 2026-10-05, "`InstallSource.gitea` drops a `src/branch/<ref>/<folder>` subfolder"
Source: docs/TODO.adoc, Coverage, test pass of 2026-11-06, "PackageRoot: endsWith has no path boundary"
Source: docs/TODO.adoc, Coverage, test pass of 2026-11-06, "InstallSource: an archive link with surrounding whitespace is refused"
Source: docs/TODO.adoc, Open questions, Sets and collections, "Should a forge link to a file import that file"
Source: docs/TODO.adoc, Open questions, Sets and collections, "Should git-imported collections be updatable?"
Source: findings (dice-set-format/install/validation/face-designer agent), "forge downloads tarball for ref, commit asked separately after"
Source: findings (dice-set-format/install/validation/face-designer agent), "Gitea/Forgejo = codeberg.org only; Codeberg ignores subfolder; self-hosted GitLab needs /-/"
Source: findings (dice-set-format/install/validation/face-designer agent), ".meta.json no validator output"
Source: findings (dice-set-format/install/validation/face-designer agent), "archive type by bytes, plain .tar unsupported"
