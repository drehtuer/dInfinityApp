## Context

`LabelRoom.centred` (`core/glyphs`) solves the largest box of the label's own proportions that fits inside the face's polygon, scaled by `share`, in `LabelRoom.on`, and positions the centre clear of it; it then prints at `share × room.height` again. So with `FACE_SHARE = 0.78` a numeral is 0.78² ≈ 0.608 of its face's room. Applying it once would make every number 0.78 / 0.608 ≈ 1.28 times taller: 28 % bigger.

The KDoc keeps it on purpose: "That is what the tray has always done and what the size on the Pixel 10a was judged against, so it is kept rather than quietly corrected here; whether to apply it once and re-judge the fraction is open". The tray (`DieNumbers.centred`) and the designer (`FaceStamp`, "Fill all with numbers" and the stamp) share `LabelRoom` so they agree about where a `6` sits (decision 45). The stamp sizes are multiples of the printed size: Small 0.6, Medium 1, Large 1.4 (`StampSize`; `face-designer` "Stamp"), and "the largest still fits inside the face when it is stamped in the middle".

## Goals / Non-Goals

**Goals:**

- One decision on how big a printed numeral is, judged on the phone.
- Code whose constant means what its name says.
- Tray and designer unchanged relative to each other.

**Non-Goals:**

- Per-shape fractions. "Label size fits the face" requires one fraction common to all dice.

## Decisions

1. **The size is solved in one place and the fraction applied once in the code**, whatever number wins: if today's size is kept, the constant becomes ≈ 0.61 (or is written as `0.78 * 0.78`) and is applied once; the centre solve uses the same box. This makes the code honest without changing a pixel under option A.
2. **Judged on the phone, not by argument**, as the first size was: `tools/gallery.sh` and a few throws of every shape at arm's length.

## Risks / Trade-offs

- **The Large stamp overflows at 0.78.** Large is 1.4 × the printed size: 1.4 × 0.608 ≈ 0.85 of the room today, but 1.4 × 0.78 ≈ 1.09 under option B — bigger than the face. `StampSize.LARGE` would have to fall to at most 1 / 0.78 ≈ 1.28 (a delta on `face-designer`'s "Stamp"), or the stamp's sizes be re-based.
- **Existing drawings do not move.** Stamps and filled numbers are stored as vector marks in fractions of the canvas (`face-designer` "Vector marks"), so drafts made before the change keep the old size while freshly printed labels change — a set mixing printed faces and stamped ones would disagree. Installed packages' atlases are pictures and do not move either.
- **The centre moves with the size.** The position is solved clear of a box of the shared size; a bigger box shifts the centre on kites (d10, d18) and triangles (d20) — `PrintedNumbersDeviceTest` must still hold every number inside its face.
- **Ambiguous marks.** `6.` and `9.` are measured with their mark on; a bigger numeral brings the dot nearer the edge.

## Open Questions

1. **Which size?** (owner)
   - *A. Keep 0.78² (≈ 0.61).* No visual change; costs a rename and a test. The size the phone was judged against stays.
   - *B. Apply 0.78 once.* Every number 28 % bigger, on the tray and in the designer; costs re-capping the Large stamp, re-running `PrintedNumbersDeviceTest`, and the mismatch with older drawings above.
   - *C. Apply once at a new fraction between (e.g. 0.68–0.72)*, judged in the gallery: same costs as B, smaller.
