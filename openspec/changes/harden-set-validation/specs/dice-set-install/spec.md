## MODIFIED Requirements

### Requirement: Links and devices refused
A tar entry that is anything but a regular file or a directory — a symbolic link, a hard link, a character or block device, a FIFO or any other kind — SHALL refuse the archive, judged by the kind the entry header declares. The extractor SHALL never create a link from any archive, so a zip entry marked as a link SHALL be written as an ordinary file.

#### Scenario: Tar symlink
- **WHEN** a `.tar.gz` contains a symbolic link entry
- **THEN** the archive is refused

#### Scenario: Tar FIFO
- **WHEN** a `.tar.gz` contains a FIFO entry named `diceset.toml`
- **THEN** the archive is refused and no empty file is written in its place

#### Scenario: Tar device
- **WHEN** a `.tar.gz` contains a character device entry
- **THEN** the archive is refused saying the entry is not a plain file

### Requirement: Expansion limits
An archive whose entries expand to more than 64 MiB in total, or which holds more than 500 entries, SHALL be refused, counted as the archive is read so that extraction stops at the point the limit is passed. Every entry SHALL count, including directories and files skipped by the extension allowlist, and every byte decompressed SHALL count, whether it is written or discarded.

#### Scenario: Zip bomb
- **WHEN** an archive expands to many gigabytes
- **THEN** extraction stops once 64 MiB have been decompressed and the archive is refused

#### Scenario: Bomb under a skipped name
- **WHEN** an archive holds a `diceset.toml` and a `filler.bin` that expands to several gigabytes
- **THEN** extraction stops once 64 MiB have been decompressed, though `filler.bin` is never written, and the archive is refused

#### Scenario: Many skipped entries
- **WHEN** an archive holds a `diceset.toml` and 600 files ending in `.bin`
- **THEN** the archive is refused for holding more than 500 entries
