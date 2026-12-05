## Context

`openspec/specs/tray-rendering/design.adoc`, "There is no ambient occlusion, because the table may not shade itself": occlusion was there for the darkening where a die meets the felt — a cast shadow puts a die *above* the table, contact occlusion puts it *down on* it. But occlusion darkens every concave corner it can see, and the largest one is the tray's own wall–floor join, so the felt wore a dark band along the rim that read as the rim throwing a shadow. Filament's occlusion is a property of the view, so it cannot be asked for on the dice and not on the tray. Rendered both ways on the Pixel 10a, the felt was clean without it *and the die kept its cast shadow, which turned out to be what was doing the work*. Screen-space contact shadows are off for the same reason (they march through the depth buffer, and the wall is in it).

Since decision 108 a tone pass of our own reads the whole frame (`TonePass`, about 1 ms of GPU), and since decision 111 a mask view draws chosen dice alone at half size (`GlowPass`). Either is a place a masked effect could go.

## Goals / Non-Goals

**Goals:**

- Contact shading where a die meets the felt, and where dice touch, caused by the dice alone.
- No band along any wall: `StudioLightDeviceTest`'s strips hold, with and without dice.
- A measured cost, against Step 5.7's targets, before anything is adopted.

**Non-Goals:**

- Turning Filament's view-level occlusion or contact shadows back on.
- Changing the key light's PCF shadow (decision 89).

## Decisions

1. **Occluders are the dice, receivers are everything.** The effect computes occlusion only from samples that belong to a die (a mask, as `GlowPass` draws one), so the felt next to a die darkens and the felt next to a wall does not. Masking the *receivers* to the dice instead would darken the dice but never the felt under them, which is the half that says "on the table".
2. **In our own pass, behind a switch.** The prototype runs off by default (a developer setting or a test flag), so the gallery can draw before and after from one build.
3. **One effect at a time.** Each further screen-space effect gets the same treatment — gallery, harness, owner's verdict — and its own entry here.

## Risks / Trade-offs

- A dice mask on every frame with dice in view is a second scene draw (the glow mask is drawn only when a glowing die is) → measured; a half-size mask as `GlowPass` uses keeps it cheaper.
- Screen-space occlusion flickers as dice tumble and can halo at depth edges → judged on moving throws, not stills; a settled die must not shimmer (the reason TAA is off).
- An analytic alternative — a soft dark disc under each die from its known pose — costs almost nothing but is not screen-space and does not handle dice touching dice.

## Open Questions

1. **Is contact shading wanted at all?** The device session behind "There is no ambient occlusion" found the cast shadow does the work. Options: (a) try the masked pass and judge it; (b) try the analytic disc first, cheaper; (c) close this as not wanted, which removes the item and leaves the requirement as it is.
2. **Which other screen-space effects are worth a trial?** None is named; each would be listed here before it is built.
