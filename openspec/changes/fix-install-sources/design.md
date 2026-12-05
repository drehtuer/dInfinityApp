## Context

`InstallSource.of` parses a pasted link into a kind (GitHub, GitLab, Gitea, Archive), an archive URL, an optional subfolder, a ref and a commit endpoint. Today:

- GitHub and GitLab take everything after `tree/<ref>` as the folder, and everything else after the repository as the folder too, so `blob/main/x/diceset.toml`, `archive/refs/tags/v1.tar.gz` and `releases/download/v1/set.zip` all become folders named after themselves, which `PackageRoot` then cannot find.
- Gitea (`codeberg.org` only, `GITEA_HOSTS`) reads the ref from `src/<kind>/<ref>` and drops the rest.
- The forge kinds trim the link; `archive(url)` does not, so `URI(" https://…zip")` fails and the link is refused.
- `PackageRoot.DiceSet` takes the first folder whose path `endsWith(wanted)` as a string.
- `PackageInstaller` downloads `archiveUrl` (the tarball of the *ref*) and asks `RefResolver` for the commit separately, so the commit recorded is whatever the ref pointed at when asked.

## Goals / Non-Goals

**Goals:**

- Every link a person copies from a forge page installs what it points at, or is refused with a sentence that says so.
- The recorded commit is the installed commit.

**Non-Goals:**

- New forges, or self-hosted Gitea/Forgejo (an open question below).
- Plain `.tar` archives.

## Decisions

- **Resolve, then download the commit.** The commit endpoint is already asked; asking it first and putting the SHA in the archive URL (GitHub `tarball/<sha>`, GitLab `archive.tar.gz?sha=<sha>`, Gitea `archive/<sha>.tar.gz`) costs no extra request and closes the race. When resolution fails the ref's archive is downloaded as today and no commit is recorded, so a forge with a broken API still installs.
- **An archive suffix wins over a forge host.** Whatever host it is on, a path ending in `.zip`, `.tar.gz` or `.tgz` is a file somebody wants downloaded; reading it as a repository folder can never be right. It is then a plain archive with `ETag`/`Last-Modified` for updates, like any other.
- **A file link means its folder** (proposed; confirmed by the owner with the first open question). For a dice set the only file worth linking to is `diceset.toml`, and its folder is the package. On Codeberg `src/…` names files and folders alike, so a last segment carrying one of the allowlist's extensions is taken as a file.
- **Whole segments.** The subfolder matches when the folder's path, split on `/`, ends with the subfolder's segments.
- **Documentation follows the code** for codeberg-only Gitea, GitLab's `/-/`, `.meta.json`'s fields and the archive kind by bytes: the specification already says so, `design.adoc` does not.

## Risks / Trade-offs

- [A link that used to install by suffix match (`skulls` finding `old-skulls`) is now refused] → it installed the wrong folder before; the refusal says no `diceset.toml` was found at that folder.
- [GitHub's `tarball/<sha>` and the wrapper folder name change with the SHA] → `PackageRoot` finds the set wherever it is, so the wrapper name does not matter.

## Open Questions

- **Should a forge link to a file import that file, not the repository root?** For a dice set, the proposal reads a link to `diceset.toml` as its folder. For a saved-roll collection (one `*.dinfinity.json` at the repository root) the options are: (a) import exactly the linked file, wherever it is in the repository: what the person pointed at, costs a "named file" in place of "the root's only collection" in `CollectionDownload`; (b) keep root-only and refuse a file link elsewhere with a sentence saying so: no new path; (c) read the file's folder as the root, as for sets.
- **Should git-imported collections be updatable? Then record the commit.** Today a collection is imported and its unpacked folder deleted; nothing is recorded. (a) Yes: keep a record per imported collection (source, commit) and offer "Check for updates" on the saved rolls, which also needs a rule for rolls the player has edited since. (b) No: an import is a copy, and re-importing is the update.
- **Self-hosted Gitea/Forgejo.** (a) Keep `codeberg.org` only and say so (this change's documentation); (b) recognise a self-hosted one by its URL shape (`/src/branch/…`), at the cost of misreading other sites that use the same shape; (c) ask the host's `/api/v1/version` before deciding, which sends a request to a stranger's host before anything is downloaded.
