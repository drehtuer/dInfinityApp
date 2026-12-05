## 1. Tar entry kinds

- [ ] 1.1 Replace `SafeExtractor.linkRefusal` with an allow-list: a tar entry that is not a regular file or a directory is refused as `NotAPlainFile`, its message saying it is not a plain file — verified by JVM tests in `dicesets/install` building tar archives with a symlink, a hard link, a character device, a block device and a FIFO entry, each refused with nothing written, and a plain file and a directory still accepted (both branches)
- [ ] 1.2 Update `openspec/specs/dice-set-install/design.adoc` (the extraction steps: "anything but a regular file or a directory") — verified by review in the PR

## 2. Caps count everything read

- [ ] 2.1 Count every entry, directories and skipped files included, against `maxEntries`, and drain skipped entries through the counting copy so their bytes count against `maxExtractedBytes` — verified by JVM tests: an archive with a `diceset.toml` and a gzip-bombed `filler.bin` refused at 64 MiB; one with 600 `.bin` files refused at 500 entries; a collection archive with a skipped entry over 1 MiB refused at its 1 MiB cap; the five sample-set zips and `examples/` still extract
- [ ] 2.2 Update the KDoc on `SafeExtractor` and `openspec/specs/dice-set-install/design.adoc` ("Reject total uncompressed size > 64 MiB or > 500 entries": every entry and every byte read) — verified by review in the PR

## 3. Labels counted as characters

- [ ] 3.1 Count and cut labels by grapheme cluster in `DieReader` (`BreakIterator`), keeping `DiceSetLimits.MAX_LABEL_LENGTH` at 4 — verified by JVM tests in `dicesets/format`: `"crit!"` cut to `crit`, three skulls kept without a warning, five skulls cut to four whole ones, an `e` plus combining accent counted as one
- [ ] 3.2 Update `openspec/specs/dice-set-validation/design.adoc` (warnings: "Label longer than 4 characters", counted as a reader sees them; errors: add `diceset.toml` over 1 MiB refused before parsing and a `labels` list whose length is not the face count, both already in the spec but missing from the list) and `openspec/specs/dice-set-format/design.adoc` (`die.labels` field) — verified by review in the PR

## 4. Checks and device run

- [ ] 4.1 Linters and the JVM suites of `dicesets/install` and `dicesets/format`; function and branch coverage must not fall (every new branch has its test above) — verified by `./gradlew check` and CI's coverage comparison
- [ ] 4.2 `./gradlew :dicesets:install:connectedDebugAndroidTest` on the emulator, then on the Pixel 10a; all pass, and the five sample sets install on a fresh launch — verified by the run's output

## Workflow follow-up

- Update `docs/STATUS.adoc` if it mentions the extractor; remove nothing else.
- Archive the change in the PR that finishes it.
