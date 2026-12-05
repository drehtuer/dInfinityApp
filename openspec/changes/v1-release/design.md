## Context

The app ships English only (`accessibility`, `English only ships`). Every word a person reads is a string resource, except refusal sentences assembled in plain-Kotlin modules that may not depend on Android — the notation reference, the dice-set install and atlas-decoding messages, and the app's download and file-reading messages — which are exempted by name. Releases are cut by pushing `vX.Y.Z`; the release workflow refuses a tag whose physics fingerprint (`./gradlew physicsFingerprint`) has no passing `fairness/record.txt`. The latest release is `v0.3.0`; `v0.5.0` is the next, carrying the long d4 (decision 109, a breaking change to set files).

## Goals / Non-Goals

**Goals:** a v1 a TalkBack user can use end to end, store material that shows the real app, a privacy statement that is true, and a tag the release workflow accepts.

**Non-Goals:** shipping a second language in v1; anything listed under "After v1" in the old plan.

## Decisions

- **Screenshots from the real app**, on the Pixel 10a, never from the prototype.
- **The privacy statement follows the code**: statistics, history, saved rolls and settings stay on the phone; exports go only where the player sends them; seeds and shake recordings are never exported (`statistics`, `Exports are snapshots without seeds`).
- **Version**: `v1.0.0` follows semantic versioning; it is a new major only in name if no file format breaks after `v0.5.0`.

## Risks / Trade-offs

- A physics change late in Step 5 makes the fairness record stale; the run costs about 21 minutes on the phone and must be repeated after every such change before the tag.
- Typed refusal reasons touch every validator message and their tests; doing it before a second language exists is cost without a reader.

## Open Questions

1. **Refusals: English words or typed reasons?** (a) Keep English sentences in the plain-Kotlin modules and translate nothing there — cheap, but those messages stay English in every language; (b) give each refusal a typed reason (`ValidationMessage`, `core/collection`'s `CollectionCode`, `NotationReference`, download and file helpers) and let the screen phrase it from resources — a design change across modules, and what translation waits on.
2. **Is percent typography text?** `"0 %"`, `"< 0.1 %"`, `"%.1f %%"` and `"—"` are renderings of the same idea and the space before `%` differs by language. (a) Keep them in code as number formats (`accessibility`, `What is not translatable text`); (b) make them string resources a translator can change.
3. **The colour picker's 44 dp sliders in v1?** (a) Ship with the recorded exception; (b) wait for Material to offer a 48 dp slider; (c) draw our own slider (also answers "the slider has no design", `design-system-alignment`).
4. **Privacy statement**: where it lives (a `docs/` page linked from `README.adoc`, the store listing, or both) and its exact wording — the owner's.
