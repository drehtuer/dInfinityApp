## 1. Fix what is already known

- [ ] 1.1 Correct the KDoc of `SetDetailPresenter.personal` in `feature/sets`: true for "My dice" and every named personal set, the sets with something to export (`8c`) — verified by review in the PR and `./gradlew :feature:sets:ktlintCheck :feature:sets:detekt`
- [ ] 1.2 Drop "more than one personal set" from `docs/STATUS.adoc`'s decisions pending (decision 79 took it; the copy-in-"My dice" judgement is `review-sets-and-designer-on-phone` 3.5) and refresh `Last updated` — verified by review in the PR
- [ ] 1.3 The flat canvas: the design confirms that the canvas is painted on the die's body colour whatever the theme (decision 97); then remove the question "The designer's canvas paper is white" from `docs/design-handover.adoc` and correct "The flat editor draws every face on white" in `openspec/specs/face-designer/design.adoc` ("The solid, not just the face") — verified by the design's answer and review in the PR

## 2. The owner's answers

- [ ] 2.1 Draggable stamp after it is put down, as in `1v` — verified by the owner's answer recorded in `design.md` and in `openspec/specs/face-designer/design.adoc` ("The stamp")
- [ ] 2.2 Oversized stamp on a narrow face: keep clipping or shrink to fit — verified by the owner's answer recorded in `design.md` and in `openspec/specs/face-designer/design.adoc` ("The stamp")
- [ ] 2.3 "Doodle this die" on the picker's long press as well — verified by the owner's answer recorded in `design.md` and in `openspec/specs/face-designer/design.adoc` ("Quick mode")
- [ ] 2.4 The author's name in an exported package: none, once in Settings, or per export — verified by the owner's answer recorded in `design.md` and in `openspec/specs/face-designer/design.adoc` ("The licence, and why it is a gate")
- [ ] 2.5 Where a load-time texture report is shown — verified by the owner's answer recorded in `design.md` and in `openspec/specs/dice-set-validation/design.adoc`

## 3. Turn answers into work

- [ ] 3.1 For each answer that changes behaviour, open an OpenSpec change with delta specs (prototype first where it changes a screen), each with its own Robolectric or JVM tests so coverage does not fall; for each answer that keeps today's behaviour, remove the "open question" wording from the capability's `design.adoc` — verified by the change names listed in the PR description and `openspec validate --strict` passing for each

## Workflow follow-up

- Update `docs/STATUS.adoc` (decisions pending).
- Archive the change in the PR that records the answers.
