## Context

`size_mm` is the diameter of the sphere a die's corners lie on (`dice-set-format`, "Size is the circumscribed diameter"), chosen so that `size_mm = 16` means "a 16 mm die" for every shape and a d12 is not 45 mm across. A dice maker quotes the edge instead, which is where the design's figures come from: its Physical block quotes 4.2 g for a built-in d6, Brass & Bone 6.8 g, Nordic runes 9.1 g. In this app a 16 mm d6 is a 9.2 mm cube and the block prints 0.9 g for it; a set that wants shop-sized dice writes `size_mm = 28`, whose d6 weighs 4.9 g (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person sets them").

16 mm is everywhere: the format default, the built-in set's `diceset.toml` (`size_mm = 16`), all five sample sets, `examples/diceset.toml`, the roll-physics default, the 100 % of the Size percentage, the centre of the personal sets' 50–150 % stepper (8–24 mm), and the capacity rule's footprints. The capacity rule barely bites today: the 100-body cap refuses long before the floor would (~241 dice).

## Goals / Non-Goals

**Goals:**

- One recorded decision on how big the built-in dice are, with its physics cost paid in the same change.

**Non-Goals:**

- Changing what `size_mm` means (the circumscribed diameter stays; decided and written).
- Per-material weight (change `material-weight`).

## Decisions

None taken yet; the decision is the owner's.

## Risks / Trade-offs

- [Every golden case, harness figure and the fairness record move] → re-record and re-run in this change, never in a later one.
- [Larger dice make the capacity rule bite: at 28 mm about 79 dice fill the floor, below the 100-body cap] → the too-many-dice refusal becomes something players meet; check that its message and the shrink-to-fit scale (refused below 0.40) still read right.
- [A larger die falls and tumbles differently; the pace (`RollPace.WATCHED` 0.4) and hand-toss constants were tuned at 16 mm] → the owner re-judges the feel on the phone.

## Open Questions

- **The built-in set's size.** (a) Keep 16: nothing moves; the screen keeps saying 0.9 g, which is the true mass of the die thrown, and the design's 4.2 g is corrected instead. (b) About 28: shop-sized dice, a 4.9 g d6; costs the re-records and re-runs above, a capacity that bites at ~79 dice, and lower-pitched impacts. (c) Something between (20–24 mm): a compromise on both counts, and inside the personal sets' stepper range.
- **What moves with it.** If the built-in set moves: do the five sample sets move too (each a new version), does the format default move (**breaking** for sets that omit `size_mm`), and is the Size percentage's "average die" still 16 mm or the new size (which moves the personal sets' 50–150 % range with it)? Each extra one widens the change; the cheapest is the built-in `diceset.toml` alone, which leaves the built-in set at a Size other than 100 %.
