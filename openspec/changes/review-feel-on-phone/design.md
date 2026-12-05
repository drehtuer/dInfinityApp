## Context

Every number below is in the code and tested; what no test can say is whether it is *right*. The owner judges on the Pixel 10a. The constants each judgement would move, as they stand:

| Judgement | Constants | Where |
| --- | --- | --- |
| Pace | `RollPace.WATCHED` = 0.4 (was 0.5, #357); eased in over 36 steps after the let-go | `simulation/api/RollPace.kt`; decision 65 |
| Quicker tail | `RollPace.TAIL_FROM_DICE` = 10, `TAIL_STARTS` = 0.25, `TAIL_ENDS` = 0.10 | decision 88 |
| Haptics | 45 ms rate limit; 8–22 ms ticks | `openspec/specs/impact-feedback/design.adoc`, "Haptics" |
| Sound | five presets, pitch by die size and strength | `openspec/specs/impact-feedback/design.adoc`, "Sound" |
| Legibility | `DieNumbers.FACE_SHARE` (0.78, applied twice by `LabelRoom.centred`, ~0.61 of the room) | `core/glyphs`, `render/filament` |
| Exploding rolls | added die dropped from 25 mm (`SpawnLayout.ADDED_DROP_HEIGHT_MM`); `ClearSpace` picks the clearest point | `openspec/specs/roll-physics/design.adoc` |
| Board drops | `BoardDrops.DROP_SPOT` (the middle of the tray), `SPOT_JITTER_MM` 1.5, `DROP_INTERVAL_SECONDS` 0.1, `LONGEST_STREAM_SECONDS` 4, `DROP_HEIGHT_MM` 60, `LEAST_SLIDE_MM_PER_SECOND`–`MOST_SLIDE_MM_PER_SECOND` 40–150, `MOST_DOWNWARD_MM_PER_SECOND` 150, `LEAST_SPIN_RADIANS_PER_SECOND`–`MOST_SPIN_RADIANS_PER_SECOND` 9–18 | `simulation/api/BoardDrops.kt`; `openspec/specs/roll-screen/design.adoc`, "The dice waiting to be thrown" |
| A real hand | swing correction (`SwingCorrection`, `DAMPING` 20 (rad/s)⁴·s, pivot within 300 mm) | decision 87 |

The tumble itself (60–120 rad/s of spin, die restitution 0.55) is approved. With 0.4, a 0.96 s 20d20 throw takes 2.4 s to watch.

## Where the old wording no longer matches the code

- *"Does a second shake at tumbling dice still answer instantly?"* Since decision 105 the hand lets go once per throw, and after that a shake drives nothing and tosses nothing; a shake in the air spawns nothing. The question that is still open is whether the pace drops *off* immediately while the hand is still shaking (driven rolls are never paced), and whether a shake after the toss doing nothing reads as intended. The stale design text is rewritten by `hand-toss-tuning`.
- *"Is power-saving's one-second replay a throw or an effect?"* — still valid: power-saving plays the real impacts back over about one second after the throw (`power-saving`, "Impacts played back after the throw").

## Goals / Non-Goals

**Goals:**

- Every 5.6 judgement (except the rendering polish, which is tray-rendering's) and the 5.3 hand-held test asked, with what to look for, and the verdict recorded.

**Non-Goals:**

- Changing numbers here. A "no" opens a change of its own; the "0.78 or 0.78 squared" question for `FACE_SHARE` is an open question of its own (TODO, "Open questions — Rendering and physics") and is only informed by the legibility verdict.
- Rendering polish (decisions 89–92, 106) — judged with `tools/gallery.sh` in the tray-rendering work.

## Decisions

- **Judge on a debug build with developer tools on**, so the overlay's figures are there if a verdict needs a number.
- **Read `BoardSettlerTest`'s timings from logcat** (`dinfinity.board`) alongside the visual verdict, so a "too slow" has a figure next to it.

## Risks / Trade-offs

- [Pace and tail interact] → judge the pace on small rolls (`1d20`, `5d6`) and the tail on big ones (`100d4`, `40d6`) in the same session.
- [Sound depends on the phone's volume and speaker] → judge at a fixed media volume, phone on a table and in the hand.
