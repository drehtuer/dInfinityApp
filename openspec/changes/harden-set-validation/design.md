## Context

`SafeExtractor` (`dicesets/install`) streams an archive into a temporary folder. For each entry it skips directories, refuses tar links (`isSymbolicLink || isLink || !isFile`), refuses escaping paths, skips names off the allowlist (`toml, png, webp, obj, md, txt` for a set; `json` for a collection), and counts only written files against `maxEntries` and only written bytes against `maxExtractedBytes`. Commons Compress's `TarArchiveEntry.isFile` is true for every entry that is not a directory, devices and FIFOs included, so `!isFile` never catches them. Advancing the stream past a skipped entry decompresses it in full, uncounted.

`DieReader` cuts a label with `label.length <= MAX_LABEL_LENGTH` and `take(4)`: Kotlin string length counts UTF-16 code units. The format's own example labels a d6 face `💀`.

## Goals / Non-Goals

**Goals:**

- The extractor's refusals match the documented ones, and its caps bound the work done, not just what is written.
- A label is never cut into an invalid string.

**Non-Goals:**

- Raising or lowering any cap.
- Zip entries' unix modes (the central directory is not read by a streaming reader; the extractor never creates a link, so a zip "symlink" is a little file whose contents are a path).

## Decisions

- **Allow-list the tar entry kinds.** Refuse unless the header says regular file (`isFile` and none of `isCharacterDevice`, `isBlockDevice`, `isFIFO`, `isSymbolicLink`, `isLink`) or directory. An allow-list also covers kinds nobody listed (GNU sparse, contiguous files). Alternative: add the three missing checks to today's deny-list; rejected, since a deny-list is what missed them.
- **Count before deciding to skip.** Every entry increments the entry count first; a skipped entry is drained through the same counting copy as a written one, into nothing. So the caps are the cost of reading the archive. Directories count too: 500 is far above any real set, and a cap that skips some entries is a cap with a gap.
- **Characters as a reader sees them: grapheme clusters.** `java.text.BreakIterator.getCharacterInstance()` (in the JDK and on Android, no new dependency) counts `💀` as one and `é` written as `e` plus a combining accent as one. Alternative: Unicode code points (`codePointCount`): simpler, never splits a surrogate pair, but counts a flag or a family emoji as several and may cut one in the middle of its sequence. The cut text is still checked by the printing rule (only the built-in font's characters are printed; anything else prints the value), so this matters for the result sheet and the warning, not for the tray.

## Risks / Trade-offs

- [A forge tarball of a repository with many files beside the set now passes 500 entries and is refused] → the refusal says "more than 500 files"; an author can publish the set in a repository or archive of its own. The sample sets and `examples/` are checked in a test.
- [Draining a skipped entry costs time it already cost] → no change in time, only in what is counted; the 64 MiB cap now bounds it.
