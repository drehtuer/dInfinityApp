## Context

`openspec/specs/roll-physics/design.adoc`, "Avoiding stacked and cocked dice", lists the prevention levers: dice-on-dice friction below dice-on-floor friction (default dice 0.5, table 0.6, combined by geometric mean); dice scaled down so the table keeps free floor (the capacity rule); spawn positions spread and staggered in height; and a throw with enough energy that a die landing on another slides off while it still has speed. Nothing acts after the dice rest.

Since decision 70, every die prevention misses is a second shake the player is asked for. The latest measured shares are in `rethrow-bar`'s design (20d20 1.03–1.06 %, 60d20 2.20–2.22 % after decision 81) and the overlap history in `die-overlap`'s design. Five spawn height bands instead of three was measured and was neutral.

When a throw leaves dice unread, the screen shows a `THROW AGAIN` plate (how many dice, how many of the throw were read, that a shake throws them), an accent prompt over the felt ("Shake to re-throw N dice") that a screen reader announces, and the tray's spoken description; the dice lie where they fell (decision 84 for the prompt). The design marks last-pass dice; it does not mark dice waiting for a re-throw. The prototype draws the plate by hand as `rollState` `unread`.

## Goals / Non-Goals

**Goals:**

- Lower re-throw share and overlap at 20 and 60 dice, by prevention only.
- The owner's verdict on the cocked-die experience and on 50 recorded rolls.

**Non-Goals:**

- Any action on a die at rest.
- Drawing a marking for waiting dice in this change (a follow-up if wanted).

## Decisions

- **One lever at a time, judged on the breakdown.** Each moves every golden case; a lever earns its fairness run only by measurably lowering "on another die" or "cocked against a die" without lowering turns after landing below the owner-approved tumble.
- **The harness's `--friction` explores friction without a code change**; spawn, energy and scale need branches.

## Risks / Trade-offs

- [More throw energy raises overlap (bouncier dice met harder after the livelier tumble)] → overlap is a scored row; `die-overlap` owns the bar.
- [Smaller dice keep more floor but read less well at arm's length] → scale is the last lever; the owner judges legibility if it moves.

## Open Questions

**Should waiting dice be marked on the tray?** (`docs/design-handover.adoc`)

- **No marking: plate, prompt and the heap as it lies are enough.** Costs nothing; relies on the player seeing which die is cocked.
- **Mark them as the design marks last-pass dice.** Clear about which die the shake is for. Costs a prototype screen first, then a renderer change (`tray-rendering`) and a roll-screen requirement; must not look like the app moving the die.
- **Mark them only in the spoken description.** Helps TalkBack users find the die; costs a string and a Robolectric test.
