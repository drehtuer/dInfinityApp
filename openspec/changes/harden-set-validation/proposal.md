## Why

The test passes of 2026-10-05 and 2026-11-06 found two holes in the extractor that a stranger's archive can reach: a tar device or FIFO entry passes as an empty file, and entries skipped by the allowlist are decompressed without counting against the 500-entry and 64 MiB caps. The spec writers found a third: the 4-character label limit counts UTF-16 units, so an emoji counts two and can be cut in half.

## What Changes

- `SafeExtractor` refuses every tar entry that is not a regular file or a directory. Today `TarArchiveEntry.isFile` is true for anything not a directory, so the documented refusal of "a link or a device" never fires for devices and FIFOs; they are written as empty files. Not exploitable (the extractor writes the bytes itself), but the validator should refuse anything but a regular file or a directory.
- `SafeExtractor` counts every entry (directories and skipped files included) against the 500-entry cap, and every decompressed byte (discarded ones included) against the 64 MiB cap. Today an entry off the allowlist is decompressed and discarded without touching either, so a big gzip named `.bin` costs time without limit; nothing reaches the disk. The same caps apply to saved-roll collections, with their own 1 MiB.
- The validator counts a label's characters as a reader sees them and never splits one when it cuts.
- Already in the specification, nothing new to add: `diceset.toml` over 1 MiB refused before parsing (`dice-set-validation`, "Set file present and bounded") and a `labels` list whose length is not the face count (`dice-set-validation`, "Shape and face errors"; `dice-set-format`, "Face labels"). Only `openspec/specs/dice-set-validation/design.adoc`'s list of errors still lacks them.
- Decided: all of it follows from the documented rules; no owner decision is needed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dice-set-install`: "Links and devices refused" names every non-regular kind; "Expansion limits" counts skipped entries and discarded bytes.
- `dice-set-validation`: "Label truncation warned" counts characters as a reader sees them.
- `dice-set-format`: "Label length" says the same.

## Impact

- Code: `dicesets/install` (`SafeExtractor`), `dicesets/format` (`DieReader`, `DiceSetLimits.MAX_LABEL_LENGTH` unchanged at 4).
- Behaviour: an archive that installed before may now be refused if it held more than 500 entries counting directories and skipped files, or expanded past 64 MiB counting skipped files. The five sample sets and `examples/` are far inside both; a forge repository with a large unrelated history tarball could be refused where it was not.
- Physics: none; fairness record unaffected.
- Docs: `openspec/specs/dice-set-install/design.adoc` (the extraction steps), `openspec/specs/dice-set-validation/design.adoc` (the error and warning lists), `SECURITY.md` if it lists the extractor's refusals.
- Device runs: `dicesets:install`'s device suite on the emulator and the phone.

Source: docs/TODO.adoc, Coverage, test pass of 2026-10-05, "SafeExtractor lets a tar device or FIFO entry through"
Source: docs/TODO.adoc, Coverage, test pass of 2026-11-06, "SafeExtractor does not count skipped entries against its caps"
Source: findings (dice-set-format/install/validation/face-designer agent), "4-char label limit counts UTF-16 units (emoji split)"
Source: findings (dice-set-format/install/validation/face-designer agent), "undocumented refusals: diceset.toml > 1 MiB, labels length != face count"
