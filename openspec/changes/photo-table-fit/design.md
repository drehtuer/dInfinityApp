## Context

*Use a photo* (`design/dInfinity.dc.html`, option `1u`) writes a `[[table]]` entry into the personal package `mine`: the photo scaled to at most 2,048 pixels on its long side, aspect kept, WebP at quality 80 (`tables` "Photo size and format"), floor tiling `[1, 1]`, a white floor tint so it shows as taken, `plain`'s grey walls, `sound = "felt"`, `light = "neutral"`, default physics (`tables` "Photo table look"; `PhotoTable`). `[1, 1]` stretches the one picture over the whole floor.

The tray's long side is 240 mm on every phone; its short side is 240 mm × the screen's short-to-long aspect, clamped to 0.40–0.75 (`tables` "Tray size follows the screen's aspect only") — 96 to 180 mm. A phone photo is usually 4:3 (0.75) or 16:9 (0.56). `*_tile_mm` exists already: "a picture larger than the floor covers it once without a seam", laid from the floor's corner. A picker thumbnail is drawn for the thumbnail's own shape, not the phone's (`tables/design.adoc`, "What the picture is of").

`docs/design-handover.adoc`: "Cropped at import, losing pixels somebody chose, or mapped at draw time, which needs the tray's aspect — and the tray's aspect changes with the phone."

## Goals / Non-Goals

**Goals:**

- A photo is never squashed or stretched out of its own proportions.
- The tray, the thumbnail and an exported package agree about what part of the photo shows, as far as the phones' aspects allow.

**Non-Goals:**

- Tiling or repeating a photo.
- Editing (cropping, rotating) the photo inside the app beyond the chosen rule.

## Decisions

Pending the owner (Open Questions). Whatever is chosen gets a key decision in `docs/architecture.adoc`.

## Risks / Trade-offs

- Anything computed at draw time crops differently on a squat phone and a tall one, and in the thumbnail; an exported package shows a friend a different crop.
- Cropping at import is fixed for one aspect and still has to be mapped on a phone of another.
- A fit that leaves part of the floor bare needs a colour for the rest (the white tint shows white).

## Open Questions

1. **How does the photo sit?** (owner)
   - *Stretch (today).* Nothing to build; distorts every photo whose aspect is not the tray's.
   - *Centre (cover).* Scaled until it covers the floor, centred, the overflow cut off evenly; no bare floor, no distortion; loses the photo's edges, more on a squat phone. Draw-time maths only; no format change if it is the rule for every `[1, 1]` single-picture floor, or a key if not.
   - *Fit width.* The photo's width is the tray's short side; a photo taller than the tray loses its top and bottom, a shorter one leaves bare floor above and below (in the floor colour).
   - *Fit height (the `1u` wording).* The photo's height is the tray's 240 mm; a wide photo loses its sides, a narrow one leaves bare strips at the sides.
   - *Contain.* The whole photo, letterboxed in the floor colour; nothing lost, bare floor on two sides.
   - *Crop at import* to a chosen aspect (e.g. 0.56): one crop everywhere, the pixels outside thrown away for good; still mapped at draw time on a phone of another aspect.
2. **Is a landscape photo turned** to lie along the tray's long side? Turning wastes less of it; it also turns what is in it on its side.
3. **One rule, or the player's choice per photo?** A choice is a control in the picker or the naming sheet (a design change in `1u` first) and a `[[table]]` key the validator learns (e.g. `floor_fit`), a format addition, not breaking.
