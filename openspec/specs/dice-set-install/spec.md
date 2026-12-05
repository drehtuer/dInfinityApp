# dice-set-install Specification

## Purpose

Defines how a dice-set package reaches the phone — from a git forge, an archive link or a file picked on the device — how it is downloaded, unpacked and moved into place safely, how installed sets are checked for and given updates, and which sets the app installs itself. Rationale and detail: [design.adoc](design.adoc).

## Requirements

### Requirement: Install sources
The app SHALL install a dice set from a pasted `https` URL (a supported forge repository or a direct archive link) or from a single archive file picked with the system file picker.

#### Scenario: Paste a repository link
- **WHEN** the user pastes `https://github.com/ada/brass-and-bone` and fetches it
- **THEN** the set in that repository is downloaded, validated and installed

### Requirement: https only
Any URL that is not `https` SHALL be refused before a request is made, with a message that it is not a link the app installs from.

#### Scenario: Plain http link
- **WHEN** the user pastes `http://example.org/dice/brass.zip`
- **THEN** nothing is downloaded and the install is refused

### Requirement: GitHub repositories
A URL on `github.com` SHALL be read as `owner/repository`, optionally followed by `/tree/<ref>` and a folder inside the repository. The ref SHALL default to the repository's `HEAD`, and the archive SHALL be fetched through the GitHub API's tarball for that ref.

#### Scenario: Subfolder at a tag
- **WHEN** the user pastes `https://github.com/ada/dice/tree/v1.2.0/sets/skulls`
- **THEN** the tarball for `v1.2.0` is fetched and the package in `sets/skulls` is installed

### Requirement: GitLab repositories
A URL on `gitlab.com`, or on any host whose path contains a `/-/` segment (self-hosted GitLab), SHALL be read as a GitLab project, optionally followed by `/-/tree/<ref>` and a folder, and fetched through that host's GitLab API archive for the ref, defaulting to `HEAD`.

#### Scenario: Self-hosted GitLab
- **WHEN** the user pastes `https://git.example.org/group/dice/-/tree/main`
- **THEN** the archive of `main` is fetched from `git.example.org`'s GitLab API

### Requirement: Codeberg repositories
A URL on `codeberg.org` SHALL be read as `owner/repository`, optionally followed by `/src/<kind>/<ref>`, and fetched through the Gitea API archive for that ref, defaulting to the repository's default branch.

#### Scenario: Codeberg branch
- **WHEN** the user pastes `https://codeberg.org/ada/brass-and-bone/src/branch/dev`
- **THEN** the archive of `dev` is fetched through Codeberg's Gitea API

### Requirement: Plain archive links
Any other `https` URL SHALL be treated as a direct archive and MUST have a path ending in `.zip`, `.tar.gz` or `.tgz`; one that does not SHALL be refused before downloading. An unknown host SHALL go through the same extraction and validation as a forge.

#### Scenario: Web page link
- **WHEN** the user pastes `https://example.org/dice/`
- **THEN** the install is refused without downloading anything

#### Scenario: Archive on any server
- **WHEN** the user pastes `https://example.org/dice/brass.tar.gz`
- **THEN** the archive is downloaded directly and installed

### Requirement: Installing a picked file
The file picker SHALL accept one `.zip`, `.tar.gz` or `.tgz` file; a folder SHALL NOT be pickable. A picked file SHALL go through the same extraction and validation as a download.

#### Scenario: Zipped folder on the phone
- **WHEN** the user picks `brass.zip` from the phone's storage
- **THEN** it is extracted, validated and installed like a downloaded archive

### Requirement: Archive kind from content
An archive SHALL be recognised by its bytes rather than its name: gzip data SHALL be read as a gzipped tar and anything else as a zip. Bytes that are neither SHALL be refused as not an archive the app can read.

#### Scenario: Misnamed archive
- **WHEN** a file named `set.zip` is a gzipped tar
- **THEN** it is extracted as a tar

### Requirement: Redirects
Redirects SHALL be followed by the app itself, at most 5, and every hop MUST be `https`; a redirect to any other scheme, a redirect with no target, or a sixth redirect SHALL fail the install.

#### Scenario: Downgrade redirect
- **WHEN** an `https` URL redirects to an `http` URL
- **THEN** the install fails without following it

### Requirement: Download limits
A download SHALL be capped at 64 MiB by the bytes that actually arrive, whatever `Content-Length` the server claims, and SHALL be abandoned after 60 seconds.

#### Scenario: Server understates the size
- **WHEN** a server announces 1 MiB and sends 100 MiB
- **THEN** the download is stopped just past 64 MiB and the install fails

### Requirement: Extraction into a temporary folder
An archive SHALL be extracted into a temporary folder that is deleted however the install ends; nothing SHALL be written into `dicesets/` until the package has passed validation.

#### Scenario: Refused archive leaves nothing
- **WHEN** an install is refused during extraction
- **THEN** no new folder remains in `dicesets/` or the temporary area

### Requirement: Unsafe entry paths refused
An archive entry with an absolute path or a `..` segment, using either `/` or `\` as a separator, SHALL refuse the whole archive.

#### Scenario: Zip slip
- **WHEN** an archive contains the entry `..\..\evil.txt`
- **THEN** the archive is refused and nothing is installed

### Requirement: Links and devices refused
A tar entry that declares itself a symbolic link, hard link or device SHALL refuse the archive. The extractor SHALL never create a link from any archive, so a zip entry marked as a link SHALL be written as an ordinary file.

#### Scenario: Tar symlink
- **WHEN** a `.tar.gz` contains a symbolic link entry
- **THEN** the archive is refused

### Requirement: Expansion limits
An archive whose entries expand to more than 64 MiB in total, or which holds more than 500 entries, SHALL be refused, counted as the archive is read so that extraction stops at the point the limit is passed.

#### Scenario: Zip bomb
- **WHEN** an archive expands to many gigabytes
- **THEN** extraction stops once 64 MiB have been written and the archive is refused

### Requirement: Extension allowlist
Only files ending in `toml`, `png`, `webp`, `obj`, `md` or `txt` SHALL be extracted from a dice-set archive; any other file SHALL be skipped without refusing the archive.

#### Scenario: Repository extras
- **WHEN** an archive contains `.gitignore` and `build.sh` beside `diceset.toml`
- **THEN** those two files are not written and the set installs

### Requirement: Locating the package
The package SHALL be the folder holding `diceset.toml`, found anywhere in the extracted archive. When the URL names a subfolder, only a folder whose path ends with that subfolder SHALL be accepted. An archive with no matching `diceset.toml` SHALL be refused.

#### Scenario: Forge wrapper folder
- **WHEN** a forge tarball wraps the repository in `repo-abc123/` with `diceset.toml` inside it
- **THEN** that folder is used as the package

#### Scenario: No set file
- **WHEN** an archive contains no `diceset.toml`
- **THEN** the install is refused saying there is no `diceset.toml` in the archive

### Requirement: Validation before install
The located package SHALL pass the validator before it is installed. On failure the temporary folder SHALL be deleted and the full report shown under "Nothing was installed."

#### Scenario: Invalid package
- **WHEN** a downloaded package has two errors
- **THEN** nothing is installed and both errors are shown

### Requirement: Install result
A successful install SHALL say the set is installed, and SHALL list any validation warnings under "It installed, with notes:".

#### Scenario: Install with warnings
- **WHEN** a package installs with a clamped value
- **THEN** the result names the set and lists the clamp warning

### Requirement: Install location and replacement
A validated package SHALL be moved to `dicesets/<set.id>/`. An existing set with that id SHALL be replaced without asking and without comparing versions, and the result SHALL say "“`<name>`” was replaced with this one."

#### Scenario: Installing an older version
- **WHEN** version 1.0.0 of `brass` is installed over version 1.2.0
- **THEN** 1.0.0 replaces it and the result says it was replaced

### Requirement: Safe replacement
Replacing SHALL move the old folder aside to `<set.id>.replacing` and delete it only once the new one is in place. If the old folder cannot be moved aside the install SHALL stop before writing anything; if the new one cannot be placed, the old one SHALL be put back, and if that also fails the message SHALL say where the old copy is. A leftover `.replacing` folder SHALL be cleared by the next install.

#### Scenario: Failure while moving into place
- **WHEN** the new folder cannot be moved into `dicesets/`
- **THEN** the previously installed set is restored and the message says it is untouched

### Requirement: Install record
Each installed set SHALL have a `.meta.json` recording its source (the URL as pasted, the file name, or `app:<name>.zip`), the archive's SHA-256 when downloaded, the commit when a forge answered, the `ETag` and `Last-Modified` for a plain archive, the set's version and the install time.

#### Scenario: Forge install record
- **WHEN** a set is installed from a GitHub URL
- **THEN** its `.meta.json` holds the pasted URL, the archive's SHA-256 and the commit hash

### Requirement: Commit resolution
For a forge install the app SHALL ask the forge which commit the ref is at and record it only if the answer is 40 or 64 hexadecimal digits. A forge that cannot be asked or answers with anything else SHALL NOT stop the install; only the update check loses that information.

#### Scenario: Forge API unavailable
- **WHEN** the commit endpoint fails but the archive downloads
- **THEN** the set installs without a recorded commit

### Requirement: Nothing is executed
The app SHALL never run anything from a repository or archive: no scripts and no build steps.

#### Scenario: Repository with a build script
- **WHEN** a repository contains build scripts beside its set
- **THEN** the set installs and nothing in it runs

### Requirement: Checking for updates
"Check for updates" SHALL ask, for every set that recorded something to compare, whether its source has changed: a set with a recorded commit by re-resolving its ref at the forge, any other downloaded set by an HTTP `HEAD` request for its archive. Which question is asked SHALL be decided by what the install recorded.

#### Scenario: Forge moved on
- **WHEN** a set's branch now points at a different commit than the one recorded
- **THEN** the set is marked as having an update available

### Requirement: Archive change detection
For a plain archive the check SHALL compare the server's `ETag`, when both the record and the server have one, and otherwise `Last-Modified`, as opaque strings. When the two sides do not carry the same kind of stamp the set SHALL be left unanswered rather than marked outdated.

#### Scenario: Server stopped sending ETag
- **WHEN** a set was installed with an `ETag` and the server now sends none
- **THEN** the set is not marked as having an update

### Requirement: Sets with nothing to compare
A set installed from a file, or one whose record has nothing to compare, SHALL be skipped by the check, and the "Check for updates" action SHALL NOT be shown when no installed set can be asked.

#### Scenario: Only file-installed sets
- **WHEN** every installed set came from a picked file
- **THEN** no "Check for updates" action is shown

### Requirement: Check summary
After a check the screen SHALL say in a line how many sets were checked and found current, how many have something newer, and how many could not be checked; an unreachable source SHALL be counted as not checked rather than up to date.

#### Scenario: Offline check
- **WHEN** the check runs with no network
- **THEN** the line says the sets could not be checked

### Requirement: Updating a set
A set with an update available SHALL carry an "Update available" badge, and updating it SHALL re-install from the recorded source through the same download, extraction and validation. A refused update SHALL leave the installed set as it was.

#### Scenario: Update fails validation
- **WHEN** a forge's new commit holds an invalid package and the user updates
- **THEN** the update is refused and the previous version stays installed

### Requirement: Download progress
While bytes are arriving the screen SHALL show a progress bar driven by the bytes received, scaled by the server's `Content-Length` when given and never past full, and indeterminate when no length is given. No bar SHALL be shown for a picked file or during validation.

#### Scenario: No Content-Length
- **WHEN** a server sends no `Content-Length`
- **THEN** the bar is indeterminate while downloading

### Requirement: Cancelling a download
A download in progress SHALL be cancellable. Cancelling SHALL stop the download, delete the partial file and install nothing, without showing an error. Once the archive has arrived the install SHALL NOT be cancellable.

#### Scenario: User cancels
- **WHEN** the user presses Cancel halfway through a download
- **THEN** the partial file is deleted, nothing is installed and no error is shown

### Requirement: Saved-roll collections share the path
Saved-roll collections SHALL be fetched from the same forges and links through the same downloader and extractor under the same refusals, with their own bounds: the package is one `*.dinfinity.json` at the repository root, only `json` files are extracted, the expansion cap is 1 MiB, and the unpacked folder is deleted after import.

#### Scenario: Two collections in a repository
- **WHEN** a repository's root holds two `*.dinfinity.json` files
- **THEN** the import is refused rather than choosing one

### Requirement: Sample sets installed on first launch
The app SHALL carry five sample sets — marble, steel, green resin, red glass and Halloween — and install them through the ordinary installer and validator on first launch, recording each one's source as `app:<name>.zip`. Once installed they SHALL be ordinary sets that can be switched off or removed.

#### Scenario: Fresh install
- **WHEN** the app is launched for the first time
- **THEN** the five sample sets appear among the installed sets and `steel:3d6` rolls

### Requirement: Sample sets checked once per app version
The carried archives SHALL be checked on the first launch after the app is installed or updated and not on later launches of the same version. What was installed SHALL be recorded in `preinstalled-sets.txt`.

#### Scenario: Second launch
- **WHEN** the app is launched again at the same version
- **THEN** no sample archive is read

### Requirement: Removed sample sets stay removed
A sample set the app installed and the user removed SHALL NOT be installed again by any later app version.

#### Scenario: Removed and app updated
- **WHEN** the user removes `steel` and the app is updated with a newer `steel`
- **THEN** `steel` is not reinstalled

### Requirement: Sample set versions
A carried sample set SHALL replace an installed copy the app installed earlier when the carried version is newer, and SHALL never replace a copy at the same or a newer version, including one the user installed.

#### Scenario: User has a newer copy
- **WHEN** the user installed `marble` 2.0.0 and the app carries 1.0.0
- **THEN** the user's copy is left alone

### Requirement: Roll screen follows installed sets
The roll screen's set chooser and what typed notation resolves against SHALL follow every change to the installed sets without a restart. Dice already in the air SHALL keep the sets they were thrown with until they land.

#### Scenario: Install while on the roll screen
- **WHEN** a set finishes installing while the roll screen is open
- **THEN** its dice become available in the picker and in notation
