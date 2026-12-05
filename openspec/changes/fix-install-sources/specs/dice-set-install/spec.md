## ADDED Requirements

### Requirement: Archive links on a forge
A link on a recognised forge host whose path ends in `.zip`, `.tar.gz` or `.tgz` — a forge's own `archive/…` link or a release download — SHALL be downloaded as that archive, exactly as a plain archive link, and SHALL NOT be read as a folder inside a repository.

#### Scenario: GitHub archive link
- **WHEN** the user pastes `https://github.com/ada/dice/archive/refs/tags/v1.2.0.tar.gz`
- **THEN** that archive is downloaded and installed as a plain archive, with no subfolder

## MODIFIED Requirements

### Requirement: GitHub repositories
A URL on `github.com` SHALL be read as `owner/repository`, optionally followed by `/tree/<ref>` and a folder inside the repository, or by `/blob/<ref>/` and a file, whose folder is then the folder installed from. The ref SHALL default to the repository's `HEAD`, and the archive SHALL be fetched through the GitHub API's tarball for the commit the ref resolves to.

#### Scenario: Subfolder at a tag
- **WHEN** the user pastes `https://github.com/ada/dice/tree/v1.2.0/sets/skulls`
- **THEN** the tarball for `v1.2.0` is fetched and the package in `sets/skulls` is installed

#### Scenario: Link to the set file
- **WHEN** the user pastes `https://github.com/ada/dice/blob/main/sets/skulls/diceset.toml`
- **THEN** the tarball for `main` is fetched and the package in `sets/skulls` is installed, not a folder named `blob/main/…`

### Requirement: GitLab repositories
A URL on `gitlab.com`, or on any host whose path contains a `/-/` segment (self-hosted GitLab), SHALL be read as a GitLab project, optionally followed by `/-/tree/<ref>` and a folder, or by `/-/blob/<ref>/` and a file whose folder is then the folder installed from, and fetched through that host's GitLab API archive for the commit the ref resolves to, defaulting to `HEAD`. A self-hosted GitLab link without `/-/` SHALL be read as a plain archive link.

#### Scenario: Self-hosted GitLab
- **WHEN** the user pastes `https://git.example.org/group/dice/-/tree/main`
- **THEN** the archive of `main` is fetched from `git.example.org`'s GitLab API

#### Scenario: GitLab file link
- **WHEN** the user pastes `https://gitlab.com/ada/dice/-/blob/main/sets/skulls/diceset.toml`
- **THEN** the package in `sets/skulls` at `main` is installed

### Requirement: Codeberg repositories
A URL on `codeberg.org` SHALL be read as `owner/repository`, optionally followed by `/src/<kind>/<ref>` and a folder inside the repository, which SHALL be the folder installed from (a path ending in a file names that file's folder). It SHALL be fetched through the Gitea API archive for the commit the ref resolves to, defaulting to the repository's default branch.

#### Scenario: Codeberg branch
- **WHEN** the user pastes `https://codeberg.org/ada/brass-and-bone/src/branch/dev`
- **THEN** the archive of `dev` is fetched through Codeberg's Gitea API

#### Scenario: Codeberg subfolder
- **WHEN** the user pastes `https://codeberg.org/ada/dice/src/branch/main/sets/skulls`
- **THEN** the package in `sets/skulls` is installed, not the first `diceset.toml` in the repository

### Requirement: Plain archive links
Any other `https` URL SHALL be treated as a direct archive and MUST have a path ending in `.zip`, `.tar.gz` or `.tgz`; one that does not SHALL be refused before downloading. An unknown host SHALL go through the same extraction and validation as a forge. Whitespace around a pasted link SHALL be ignored, for an archive link as for a forge link.

#### Scenario: Web page link
- **WHEN** the user pastes `https://example.org/dice/`
- **THEN** the install is refused without downloading anything

#### Scenario: Archive on any server
- **WHEN** the user pastes `https://example.org/dice/brass.tar.gz`
- **THEN** the archive is downloaded directly and installed

#### Scenario: Pasted with a trailing space
- **WHEN** the user pastes `https://example.org/dice/brass.zip` followed by a space
- **THEN** the archive is downloaded and installed

### Requirement: Locating the package
The package SHALL be the folder holding `diceset.toml`, found anywhere in the extracted archive. When the URL names a subfolder, only a folder whose path ends with that subfolder's whole path segments SHALL be accepted. An archive with no matching `diceset.toml` SHALL be refused.

#### Scenario: Forge wrapper folder
- **WHEN** a forge tarball wraps the repository in `repo-abc123/` with `diceset.toml` inside it
- **THEN** that folder is used as the package

#### Scenario: No set file
- **WHEN** an archive contains no `diceset.toml`
- **THEN** the install is refused saying there is no `diceset.toml` in the archive

#### Scenario: Similar folder names
- **WHEN** the URL names `sets/skulls` and the archive holds `old-sets/skulls/diceset.toml` and `sets/old-skulls/diceset.toml` but no `sets/skulls`
- **THEN** neither is installed and the install is refused

### Requirement: Commit resolution
For a forge install the app SHALL ask the forge which commit the ref is at before downloading, accept the answer only if it is 40 or 64 hexadecimal digits, and then download the archive of that commit and record it, so the recorded commit is the one installed. A forge that cannot be asked or answers with anything else SHALL NOT stop the install: the archive of the ref is downloaded and no commit is recorded.

#### Scenario: Forge API unavailable
- **WHEN** the commit endpoint fails but the archive downloads
- **THEN** the set installs without a recorded commit

#### Scenario: Branch moves during the install
- **WHEN** a branch gains a commit between the app asking for its commit and the download finishing
- **THEN** the installed files are those of the recorded commit, and the next update check finds the newer one
