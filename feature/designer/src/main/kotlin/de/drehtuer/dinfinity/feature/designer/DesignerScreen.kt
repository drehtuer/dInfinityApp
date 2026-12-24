package de.drehtuer.dinfinity.feature.designer

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.model.Hex
import de.drehtuer.dinfinity.designer.Dot
import de.drehtuer.dinfinity.designer.Draft
import de.drehtuer.dinfinity.designer.FaceTransform
import de.drehtuer.dinfinity.designer.MaterialPreset
import de.drehtuer.dinfinity.designer.NewSet
import de.drehtuer.dinfinity.designer.PaperInk
import de.drehtuer.dinfinity.designer.Stamp
import de.drehtuer.dinfinity.designer.StampSize
import de.drehtuer.dinfinity.designer.Stroke
import de.drehtuer.dinfinity.ui.common.ColourPicker
import de.drehtuer.dinfinity.ui.common.ColourPickerTags
import de.drehtuer.dinfinity.ui.common.Ink
import de.drehtuer.dinfinity.ui.common.Modernist
import de.drehtuer.dinfinity.ui.common.ModernistButton
import de.drehtuer.dinfinity.ui.common.ModernistButtonKind
import de.drehtuer.dinfinity.ui.common.ModernistIconButton
import de.drehtuer.dinfinity.ui.common.OptionBox
import de.drehtuer.dinfinity.ui.common.SegmentedControl
import de.drehtuer.dinfinity.ui.common.Sheet
import de.drehtuer.dinfinity.ui.common.TOUCH_TARGET

/**
 * Drawing the faces of a die (`design/dInfinity.dc.html`, options `1v`, `4c`
 * and `8d`; `openspec/specs/face-designer/design.adoc`).
 *
 * One face at a time on a square canvas, with the face's outline masked in and
 * its number under the drawing as something to trace or turn off. The strip at
 * the bottom moves between faces, and each of its squares is the face itself
 * rather than a word for it.
 *
 * **The tools are pictures.** Every glyph on the screen is one of the
 * prototype's own (`DesignerIcons`), and what draws them is the design
 * system's two shapes for the two kinds of control there are: an option that
 * inverts when it is chosen (`OptionBox` — the pens, the eraser, the bucket,
 * the stamp; the guide, which keeps its word) and an action that simply happens
 * (`ModernistIconButton` — undo, redo, clear, copy, paste). Deciding which of
 * the twenty-one controls was which is what the row needed before it could be
 * drawn at all; it is why there was a `design-system-exception` here for as
 * long as there was, and why there is none now.
 */
@Composable
fun DesignerScreen(
    presenter: DesignerPresenter,
    modifier: Modifier = Modifier,
    onRoll: (String) -> Unit = {},
    menu: @Composable () -> Unit = {},
) {
    val state = presenter.state
    Turning(state, presenter)
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(DesignerTestTags.SCREEN),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Header(state, presenter, menu)
        Steps(state, presenter)

        Column(
            // Everything between the step bar and the strip scrolls, as the body
            // does in the prototype: a square canvas and its rows of tools do not
            // fit on a short phone, and a control squeezed off the bottom is one
            // nobody can reach.
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.step) {
                DesignerStep.Shape -> {
                    BaseDice(state, presenter)
                    SolidPane(state, presenter)
                }
                DesignerStep.Material -> {
                    SolidPane(state, presenter)
                    FinishPane(state, presenter)
                }
                DesignerStep.Faces -> {
                    ViewTabs(state, presenter)
                    if (state.view == DesignerView.Face) Editor(state, presenter) else SolidPane(state, presenter)
                }
            }
        }
        // The strip stays on the Faces step: which face is in front of the player
        // is where that step is steered from, and a steering wheel that scrolls
        // away is not one.
        if (state.step == DesignerStep.Faces) FaceStrip(state, presenter)
        Footer(state, presenter, onRoll)
    }
    if (state.saving != null) SaveSheet(state.saving, presenter)
}

/**
 * The three steps, as one control that says where the player is and takes
 * them anywhere (`openspec/specs/face-designer/design.adoc`, "Flow").
 *
 * The design system's segmented control, as the two tabs are: a choice of a
 * fixed few, butted together, the one in front inverted. **Back** and
 * **Next** in the footer walk it in order; this is for going straight back to
 * the colour from the fortieth stroke.
 *
 * `@NonRestartableComposable`, like the other small pieces of this screen that
 * take the whole [DesignerState]: a state that is a new value after every
 * stroke is a state they can never usefully skip on.
 */
@Composable
@NonRestartableComposable
private fun Steps(state: DesignerState, presenter: DesignerPresenter) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(DesignerTestTags.STEPS)) {
        SegmentedControl(
            options = DesignerStep.entries,
            selected = state.step,
            label = { step ->
                stringResource(R.string.designer_step_numbered, step.ordinal + 1, stringResource(labelOf(step)))
            },
            onSelect = presenter::go,
            tagOf = DesignerTestTags::stepOf,
        )
    }
}

/**
 * The die turning on its own whenever it is on the screen, a frame at a time
 * rather than as an animation of its own: what it turns by is the presenter's
 * arithmetic over how long the frame took, so it is the same turn on a 60 Hz
 * panel and on a 120 Hz one (`SolidTurn`).
 *
 * `withInfiniteAnimationFrameNanos` rather than `withFrameNanos`, because this
 * turn has no end: it is what says so, so a test waiting for the screen to
 * settle is not waiting for a die to stop.
 */
@Composable
@NonRestartableComposable
private fun Turning(state: DesignerState, presenter: DesignerPresenter) {
    LaunchedEffect(state.showsSolid, state.spinning) {
        if (!state.showsSolid || !state.spinning) return@LaunchedEffect
        var last = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                if (last != 0L) presenter.spun((now - last) / NANOS_A_SECOND)
                last = now
            }
        }
    }
}

/**
 * The two ways of looking at the die being drawn
 * (`openspec/specs/face-designer/design.adoc`, "The solid, not just the face").
 *
 * A segmented control rather than a Material tab row: this system's answer to
 * a choice of a fixed few is a single box with its options butted together,
 * and a tab row is an underline and a ripple.
 */
@Composable
private fun ViewTabs(state: DesignerState, presenter: DesignerPresenter) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        SegmentedControl(
            options = DesignerView.entries,
            selected = state.view,
            label = { view -> stringResource(labelOf(view)) },
            onSelect = presenter::look,
            tagOf = DesignerTestTags::viewOf,
        )
    }
}

/**
 * The flat editor: the canvas, the taking-back and the ink
 * (`design/dInfinity.dc.html`, option `1v`).
 *
 * Its own composable so that the Solid tab is one line beside it rather than a
 * six-branch `if` in the middle of the screen.
 */
@Composable
private fun Editor(state: DesignerState, presenter: DesignerPresenter) {
    FaceCanvas(state = state, onStroke = presenter::drew)
    Warning(state)
    Tools(state, presenter)
    StampBar(state, presenter)
    Clipboard(state, presenter)
    Palette(state, presenter)
}

/**
 * The title, which face is in front of the player, the taking-back, and the
 * menu (`docs/design-handover.adoc`: "undo and redo belong in the app bar with
 * *face N of M* beside the title").
 *
 * **Undo and redo are up here rather than in the tool row**, and that is the
 * design's decision rather than a tidy-up: they are not tools, they are what
 * undoes a tool, and a row that mixed the two is what the row was before. It
 * also buys the six pens and brushes a row of their own, which is what the
 * design draws.
 *
 * "Face 3 of 20" sits under the title rather than beside it. Beside it is
 * where the design puts it, and beside it on a 360 dp phone is a title, a
 * count and three 48 dp targets on one line — so the header is two tiers, the
 * way the dice-set details header already is.
 */
@Composable
private fun Header(state: DesignerState, presenter: DesignerPresenter, menu: @Composable () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.designer_title),
                // `titleLarge` is already the heading font at 800; a `Bold` here pulled
                // it back to Material's 700 (`--font-heading-weight: 800`).
                style = MaterialTheme.typography.titleLarge,
                color = ink,
            )
            if (state.step == DesignerStep.Faces) {
                Text(
                    text = stringResource(R.string.designer_which_face, state.label, state.draft.cells),
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.muted,
                    modifier = Modifier.testTag(DesignerTestTags.WHICH_FACE),
                )
            } else {
                Text(
                    text =
                    stringResource(
                        R.string.designer_step_of,
                        state.step.ordinal + 1,
                        DesignerStep.entries.size,
                        state.die.id,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.muted,
                    modifier = Modifier.testTag(DesignerTestTags.WHICH_STEP),
                )
            }
        }
        if (state.step == DesignerStep.Faces) TakingBack(state, presenter, ink)
        menu()
    }
}

/** Undo and redo, which only the Faces step has anything to take back of. */
@Composable
@NonRestartableComposable
private fun TakingBack(state: DesignerState, presenter: DesignerPresenter, ink: Color) {
    ModernistIconButton(
        contentDescription = stringResource(R.string.designer_undo),
        onClick = { presenter.take(Step.Back) },
        enabled = state.canUndo,
        modifier = Modifier.testTag(DesignerTestTags.UNDO),
    ) {
        Glyph(DesignerIcons.UNDO, ink)
    }
    ModernistIconButton(
        contentDescription = stringResource(R.string.designer_redo),
        onClick = { presenter.take(Step.Forward) },
        enabled = state.canRedo,
        modifier = Modifier.testTag(DesignerTestTags.REDO),
    ) {
        Glyph(DesignerIcons.REDO, ink)
    }
}

/**
 * The way through the steps and the two ways out of the screen, on the bottom
 * edge where the prototype puts them (`design/dInfinity.dc.html`, option `1v`:
 * a footer with one filled button in it).
 *
 * **Back** on every step but the first; **Next**, filled, on the first two;
 * and on the last, the two ways out.
 *
 * **Roll it** is the filled one, because it is the one thing the screen is
 * for; it is absent rather than dead for a die notation cannot name — a
 * button that is there and does nothing is worse than one that is not.
 * **Save to set** is beside it, and absent when there is nowhere to save.
 */
@Composable
private fun Footer(state: DesignerState, presenter: DesignerPresenter, onRoll: (String) -> Unit) {
    val rollable = presenter.rollable
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.step.previous != null) {
            ModernistButton(
                text = stringResource(R.string.designer_back),
                onClick = presenter::back,
                kind = ModernistButtonKind.Ghost,
                modifier = Modifier.testTag(DesignerTestTags.BACK),
            )
        }
        if (state.step.next != null) {
            // The one filled button on the first two steps: going on is what they
            // are for.
            ModernistButton(
                text = stringResource(R.string.designer_next),
                onClick = presenter::next,
                kind = ModernistButtonKind.Primary,
                modifier = Modifier.testTag(DesignerTestTags.NEXT),
            )
            return@Row
        }
        if (presenter.writable.isNotEmpty()) {
            ModernistButton(
                text = stringResource(R.string.designer_save),
                onClick = presenter::offerSave,
                kind = ModernistButtonKind.Secondary,
                modifier = Modifier.testTag(DesignerTestTags.SAVE),
            )
        }
        if (rollable != null) {
            // `btn btn-primary` in the prototype's footer — the one filled button
            // on the screen. What it hands up is the presenter's to decide, because
            // making the drawing real is part of throwing it (`DesignerPresenter.roll`).
            ModernistButton(
                text = stringResource(R.string.designer_roll),
                onClick = { presenter.roll(onRoll) },
                kind = ModernistButtonKind.Primary,
                modifier = Modifier.testTag(DesignerTestTags.ROLL),
            )
        }
    }
}

/**
 * Where the drawings go (`openspec/specs/face-designer/design.adoc`, "Save to set").
 *
 * It lists the sets that can be **written to**, which is a set this phone
 * built and never one somebody installed — "My dice" and every set named
 * here — and last of all **New set…**, which turns Save into "make a set
 * called this and put the drawing in it". The id the name will come to is
 * said under the field while it is typed, because the id is what notation
 * calls the set and the rule that makes it is not one anybody should have to
 * guess (`docs/architecture.adoc`, decision 79).
 *
 * **It stays open on the answer.** A save that was refused has a reason worth
 * reading and one that worked has a set worth naming; "something happened" is
 * not what somebody pressing Save is asking.
 */
@Composable
private fun SaveSheet(saving: Saving, presenter: DesignerPresenter) {
    Sheet(
        title = stringResource(R.string.designer_save_title),
        onDismiss = presenter::stopSaving,
        modifier = Modifier.testTag(DesignerTestTags.SAVE_SHEET),
        actions = {
            ModernistButton(
                text = stringResource(R.string.designer_save_do),
                onClick = presenter::save,
                kind = ModernistButtonKind.Primary,
                enabled = saving.canSave,
                modifier = Modifier.testTag(DesignerTestTags.SAVE_DO),
            )
            ModernistButton(
                text = stringResource(R.string.designer_save_close),
                onClick = presenter::stopSaving,
                kind = ModernistButtonKind.Ghost,
                modifier = Modifier.testTag(DesignerTestTags.SAVE_CLOSE),
            )
        },
    ) {
        Text(
            text = stringResource(R.string.designer_save_where),
            style = MaterialTheme.typography.labelSmall,
            color = Ink.muted,
        )
        presenter.writable.forEach { set ->
            OptionBox(
                text = set.name,
                selected = set.id == saving.into,
                onClick = { presenter.saveInto(set.id) },
                modifier = Modifier.fillMaxWidth().testTag(DesignerTestTags.saveInto(set.id)),
            )
        }
        NewSetChoice(saving, presenter)
        if (saving.busy) {
            Text(
                text = stringResource(R.string.designer_save_busy),
                style = MaterialTheme.typography.labelSmall,
                color = Ink.muted,
                modifier = Modifier.testTag(DesignerTestTags.SAVE_BUSY),
            )
        }
        saving.done?.let { done ->
            Text(
                text = stringResource(sentenceOf(done), wordOf(done)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (done is SaveResult.Saved) MaterialTheme.colorScheme.onSurface else Ink.accent,
                modifier = Modifier.testTag(DesignerTestTags.SAVE_SAID),
            )
        }
    }
}

/**
 * Which sentence a save came to (`openspec/specs/face-designer/design.adoc`, "Save to set").
 *
 * Plain Kotlin rather than a composable that looks three strings up, which is
 * the line this module draws everywhere: what can be *wrong* is which of the
 * three is said, and that is a `when` a unit test reads
 * (`docs/architecture.adoc`, "The decision, then the drawing"). Every one of
 * them takes the set's name, so the one that has no set to name is handed an
 * empty string it does not print.
 */
internal fun sentenceOf(done: SaveResult): Int = when (done) {
    is SaveResult.Saved -> R.string.designer_save_done
    SaveResult.Blank -> R.string.designer_save_blank
    SaveResult.Refused -> R.string.designer_save_refused
    is SaveResult.NotMade -> sentenceOf(done.why)
}

/** Which sentence says why a new set was not made. */
internal fun sentenceOf(why: NewSet): Int = when (why) {
    NewSet.Unnamed -> R.string.designer_save_new_unnamed
    NewSet.NameTooLong -> R.string.designer_save_new_long
    is NewSet.BadId -> R.string.designer_save_new_bad_id
    is NewSet.Taken -> R.string.designer_save_new_taken
    is NewSet.Made, is NewSet.Rejected, NewSet.NotWritten -> R.string.designer_save_new_refused
}

/**
 * The one word a save's sentence is filled in with: the set it went into, the
 * id a refused name came to, or nothing for a sentence that names neither.
 */
internal fun wordOf(done: SaveResult): String = when (done) {
    is SaveResult.Saved -> done.set.name
    is SaveResult.NotMade ->
        when (val why = done.why) {
            is NewSet.BadId -> why.id
            is NewSet.Taken -> why.id
            else -> ""
        }
    else -> ""
}

/**
 * **New set…**, and the name field it opens (`openspec/specs/face-designer/design.adoc`, "Save
 * to set").
 *
 * Its own composable so the sheet stays short enough to read; the decisions
 * in it — what the id will be, whether Save can be pressed — are [Saving]'s.
 */
@Composable
private fun NewSetChoice(saving: Saving, presenter: DesignerPresenter) {
    OptionBox(
        text = stringResource(R.string.designer_save_new),
        selected = saving.naming,
        onClick = presenter::nameNewSet,
        modifier = Modifier.fillMaxWidth().testTag(DesignerTestTags.SAVE_NEW),
    )
    if (!saving.naming) return
    val label = stringResource(R.string.designer_save_new_name)
    OutlinedTextField(
        value = saving.name,
        onValueChange = presenter::newSetName,
        label = { Text(label) },
        singleLine = true,
        isError = saving.done is SaveResult.NotMade,
        modifier =
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .testTag(DesignerTestTags.SAVE_NEW_NAME),
    )
    if (saving.newId.isNotEmpty()) {
        Text(
            text = stringResource(R.string.designer_save_new_id, saving.newId),
            style = MaterialTheme.typography.labelSmall,
            color = Ink.muted,
            modifier = Modifier.testTag(DesignerTestTags.SAVE_NEW_ID),
        )
    }
}

/**
 * Which die is being drawn on (`openspec/specs/face-designer/design.adoc`, "Flow").
 *
 * Every die of every usable set, so somebody else's d18 can be drawn on as
 * readily as the bundled d6. Above the canvas rather than below it, because it
 * is the first decision and everything under the canvas is about the drawing.
 *
 * Its own composable rather than inline, unlike the dialog below: folded in it
 * takes `DesignerScreen` past detekt's length limit, and a screen that has to
 * be read in one sitting is worth more than two skip branches.
 *
 * It scrolls: a set may define a dozen dice and a name is as long as its author
 * made it. A die's id is its own word and there is no picture of a `d18`, so
 * these stay lettered where the tool row does not.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaseDice(state: DesignerState, presenter: DesignerPresenter) {
    val dice = state.choosable.ifEmpty { listOf(state.die) }
    // Wrapping now it has a step to itself: a die hidden off the edge of a row
    // is a die nobody finds.
    FlowRow(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag(DesignerTestTags.BASES),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        dice.forEach { die ->
            OptionBox(
                text = die.id,
                selected = die.id == state.die.id,
                onClick = { presenter.base(die) },
                modifier = Modifier.testTag(DesignerTestTags.baseOf(die.id)),
            )
        }
    }
}

/**
 * The square the drawing happens on.
 *
 * The outline is a clip rather than a border: drawing outside it would be
 * drawing on a part of the atlas no face shows, so the mask is the rule rather
 * than a hint about it.
 */
@Composable
private fun FaceCanvas(state: DesignerState, onStroke: (List<Dot>) -> Unit) {
    // The stroke in progress, which is the screen's business until the finger
    // lifts: the model takes a whole stroke, so that one undo is one line.
    var drawing by remember { mutableStateOf(emptyList<Dot>()) }
    val outline = state.draft.outline
    // The guide is ink that reads on the *paper*, not on the page: in the
    // page's own ink it was a pale grey on a dark theme, which on white paper is
    // nothing at all — and a guide nobody can see is a button that does nothing.
    val paper = Color(state.bodyArgb)
    val guideColour = guideOn(paper)
    val edge = MaterialTheme.colorScheme.outline

    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .aspectRatio(1f)
            // `outline:2px solid var(--color-divider)`. The system draws rules,
            // not hairlines.
            .border(Modernist.rule, edge)
            .testTag(DesignerTestTags.CANVAS)
            .pointerInput(state.cell, state.nib, state.colorArgb, state.stamping) {
                // One gesture or the other, never both: the pens answer a drag and
                // the bucket and the stamp answer a tap, and a detector that
                // listened for both would make a slow tap with a pen into a dot of
                // ink.
                if (state.nib.taps) {
                    detectTapGestures { at -> onStroke(listOf(at.asDot(size.width.toFloat(), size.height.toFloat()))) }
                } else {
                    detectDragGestures(
                        onDragStart = { at -> drawing = listOf(at.asDot(size.width.toFloat(), size.height.toFloat())) },
                        onDragEnd = {
                            onStroke(drawing)
                            drawing = emptyList()
                        },
                        onDragCancel = { drawing = emptyList() },
                    ) { change, _ ->
                        drawing = drawing + change.position.asDot(size.width.toFloat(), size.height.toFloat())
                    }
                }
            },
    ) {
        val face = Path().apply { follow(outline, size.width, size.height) }
        clipPath(face) {
            drawRect(color = paper)
            state.guide.forEach { mark -> drawGuide(mark, guideColour) }
            state.face.marks.forEach { mark -> drawMark(mark, paper) }
            if (drawing.size > 1) {
                drawStroke(Stroke(drawing, state.colorArgb, state.nib.width, state.nib.erases), paper)
            }
        }
    }
}

@Composable
private fun Warning(state: DesignerState) {
    if (!state.nearlyFull) return
    Text(
        text = stringResource(if (state.full) R.string.designer_face_full else R.string.designer_face_nearly_full),
        style = MaterialTheme.typography.labelSmall,
        color = Ink.accent,
        modifier = Modifier.padding(horizontal = 24.dp).testTag(DesignerTestTags.WARNING),
    )
}

/**
 * What the next touch does, as six pictures (`docs/design-handover.adoc`: "six
 * 44 × 44 dp bordered buttons, the chosen one inverted").
 *
 * Six because that is how many there are: three pens, the eraser, the bucket
 * and the stamp. Every one of them is an **option** — the state the canvas is
 * in until somebody chooses another — so every one of them is an `OptionBox`,
 * and the chosen one inverts. The guide is on the end: it is a two-state thing
 * that is not a pen, and says so by being drawn as what it is. Clearing the
 * face used to be a cross here and is now `Clear face` under the strip
 * ([FaceStrip]): a cross among the pens was not read as "take everything off
 * this face".
 *
 * The three pens are one glyph at three widths, which is the honest picture:
 * what separates them is how wide they draw.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tools(state: DesignerState, presenter: DesignerPresenter) {
    // Wrapping rather than scrolling sideways: a tool hidden off the edge of a
    // row is a tool nobody finds, and there are seven of them.
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Nib.entries.forEach { nib ->
            OptionBox(
                contentDescription = stringResource(labelOf(nib)),
                selected = state.nib == nib,
                onClick = { presenter.use(nib) },
                modifier = Modifier.testTag(DesignerTestTags.nibOf(nib)),
            ) { tint ->
                Glyph(glyphOf(nib), tint, ink = inkOf(nib))
            }
        }
        OptionBox(
            // **A word, not a picture.** It was the prototype's `#ic-image` — a
            // framed landscape — which is what "add a picture" looks like, and it
            // was read as exactly that: an image loader that loaded nothing. The
            // prototype itself labels this "Guide" beside a checkbox.
            text = stringResource(R.string.designer_guide),
            selected = state.guideShown,
            onClick = { presenter.showGuide(!state.guideShown) },
            // A tap turns it back off again, so it is a checkbox rather than one
            // option of a set: saying "radio button" would promise a choice that
            // cannot be unmade.
            role = Role.Checkbox,
            modifier = Modifier.testTag(DesignerTestTags.GUIDE),
        )
    }
}

/**
 * What the stamp will put down, and how big (`openspec/specs/face-designer/design.adoc`, "The
 * stamp"; `design/dInfinity.dc.html`, option `1v`).
 *
 * Only while the stamp is in hand, which is what the prototype does: it is two
 * more rows on a screen that already scrolls, and they mean nothing to a pen.
 *
 * The field opens on the face's own number and follows the face until somebody
 * types — so the commonest stamp of all is one tap, and an edit of it survives
 * moving to the next face.
 *
 * The three sizes keep their words. Small, medium and large are *the same
 * picture* at three sizes, and three boxes of one glyph differing by a few
 * pixels is a row nobody can read at arm's length — where three pens differing
 * by a few pixels of *stroke* is exactly what a pen row looks like.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StampBar(state: DesignerState, presenter: DesignerPresenter) {
    if (!state.nib.stamps) return
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag(DesignerTestTags.STAMP_BAR),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val name = stringResource(R.string.designer_stamp_text)
        OutlinedTextField(
            value = state.stamping,
            onValueChange = { presenter.stamp(text = it) },
            label = { Text(name) },
            singleLine = true,
            isError = !state.canStamp,
            modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = name }
                .testTag(DesignerTestTags.STAMP_TEXT),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            StampSize.entries.forEach { size ->
                OptionBox(
                    text = stringResource(labelOf(size)),
                    selected = state.stampSize == size,
                    onClick = { presenter.stamp(size = size) },
                    modifier = Modifier.testTag(DesignerTestTags.stampSizeOf(size)),
                )
            }
        }
        // Said before the tap rather than after it: the font draws digits and a
        // few signs, and a tap that quietly left nothing behind would read as a
        // canvas that had stopped working.
        if (!state.canStamp) {
            Text(
                text = stringResource(R.string.designer_stamp_refused),
                style = MaterialTheme.typography.labelSmall,
                color = Ink.accent,
                modifier = Modifier.testTag(DesignerTestTags.STAMP_REFUSED),
            )
        }
    }
}

/**
 * Copying a face and putting it down on another (`openspec/specs/face-designer/design.adoc`,
 * "Copy and paste").
 *
 * The turn and the mirror are the **screen's** state rather than the
 * presenter's: they are how the next press of Paste will behave, like the pen
 * width is how the next stroke will, and nothing on the die changes until
 * something is pasted. So copy and paste are actions and the two between them
 * are options, and the row is drawn as the two kinds of thing it is.
 *
 * The turn is a whole step of the cell's own symmetry, so a die whose cells
 * have no turn — the d10 and the d18, whose faces are kites — is offered the
 * mirror and no turn at all. It is *disabled* rather than absent, because a
 * row whose buttons move about as the base die changes is a row nobody learns.
 * It also keeps its words, because `Turn 3/4` is a **count**: a picture of a
 * rotation cannot say which of four turns the next paste will land on.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Clipboard(state: DesignerState, presenter: DesignerPresenter) {
    var transform by remember { mutableStateOf(FaceTransform()) }
    val steps = state.turnsOffered
    val ink = MaterialTheme.colorScheme.onBackground
    FlowRow(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag(DesignerTestTags.CLIPBOARD),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModernistIconButton(
            contentDescription = stringResource(R.string.designer_copy),
            onClick = presenter::copyFace,
            enabled = state.canCopy,
            modifier = Modifier.testTag(DesignerTestTags.COPY),
        ) {
            Glyph(DesignerIcons.COPY, ink)
        }
        OptionBox(
            text = stringResource(R.string.designer_turn, transform.turns + 1, steps),
            selected = transform.turns != 0,
            onClick = { transform = transform.copy(turns = (transform.turns + 1) % steps) },
            enabled = steps > 1,
            role = Role.Checkbox,
            modifier = Modifier.testTag(DesignerTestTags.TURN),
        )
        OptionBox(
            contentDescription = stringResource(R.string.designer_mirror),
            selected = transform.mirrored,
            onClick = { transform = transform.copy(mirrored = !transform.mirrored) },
            role = Role.Checkbox,
            modifier = Modifier.testTag(DesignerTestTags.MIRROR),
        ) { tint ->
            Glyph(DesignerIcons.MIRROR, tint)
        }
        ModernistIconButton(
            contentDescription = stringResource(R.string.designer_paste),
            onClick = { presenter.paste(transform) },
            enabled = state.canPaste,
            modifier = Modifier.testTag(DesignerTestTags.PASTE),
        ) {
            Glyph(DesignerIcons.PASTE, ink)
        }
    }
}

/**
 * The twelve presets, and the way past them (`design/dInfinity.dc.html`,
 * option `4c`).
 *
 * Twelve is what a finger can hit without a dialog, so they stay the fast
 * path and the picker sits after them — which is where the design puts it.
 * The swatch showing what is in the pen is the picker's own: it opens on the
 * colour being drawn with rather than on a colour nobody chose.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Palette(state: DesignerState, presenter: DesignerPresenter) {
    var picking by remember { mutableStateOf(false) }
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PRESETS.forEach { argb ->
            Swatch(
                argb = argb,
                chosen = state.colorArgb == argb && !state.nib.erases,
                label = stringResource(R.string.designer_ink, Hex.of(argb)),
                tag = DesignerTestTags.colourOf(argb),
                onChoose = { presenter.ink(argb) },
            )
        }
        Swatch(
            argb = state.colorArgb,
            chosen = state.colorArgb !in PRESETS && !state.nib.erases,
            label = stringResource(R.string.designer_colour_more, Hex.of(state.colorArgb)),
            tag = DesignerTestTags.MORE_COLOURS,
            onChoose = { picking = true },
        )
        Text(
            text = Hex.of(state.colorArgb),
            style = MaterialTheme.typography.labelSmall,
            color = Ink.muted,
            modifier = Modifier.testTag(DesignerTestTags.INK_HEX),
        )
    }
    if (picking) {
        ColourPicker(
            start = state.colorArgb,
            title = stringResource(R.string.designer_colour_title),
            tags = DesignerTestTags.PICKER,
            onDismiss = { picking = false },
            onChosen = {
                presenter.ink(it)
                picking = false
            },
        )
    }
}

/**
 * One colour to draw with.
 *
 * A square, because `--radius-*` is `0px` and nothing in this system has a
 * rounded corner — the circle this used to draw was the one shape the
 * Modernist palette has no room for.
 *
 * **Which colour is in the pen is said by the edge, not by the size.** The
 * prototype gives every swatch the same 26 px and switches its 2 px border
 * from `--color-divider` to `--color-text`; a swatch that grew when it was
 * chosen made the row reflow under the finger that chose it.
 *
 * The swatch is as small as the design draws it and the thing a finger hits is
 * not: the touch target is a full [TOUCH_TARGET] whatever the swatch inside it
 * measures, which is the floor Android asks for and the reason the row is
 * spaced rather than crowded.
 */
@Composable
internal fun Swatch(argb: Int, chosen: Boolean, label: String, tag: String, onChoose: () -> Unit) {
    Box(
        modifier =
        Modifier
            .size(TOUCH_TARGET)
            .clickable(onClick = onChoose)
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
            Modifier
                .size(SWATCH)
                .background(Color(argb))
                .border(
                    width = Modernist.rule,
                    color =
                    if (chosen) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                ),
        )
    }
}

/**
 * Which face is in front of the player, and the taps that letter them all
 * (`openspec/specs/face-designer/design.adoc`, "Flow", "The stamp" and "Fill all with eyes").
 *
 * **Each face is the face, not a word for it** (`docs/design-handover.adoc`:
 * "the face strip should be 52 × 52 dp thumbnails"). A strip of twenty `3`s
 * and `17`s tells somebody which face they are going to, and a strip of twenty
 * *drawings* tells them which they have drawn — which is the question the
 * strip is actually asked. The label stays under the picture, because a set
 * may call a face `crit` and no thumbnail says that; the design's own
 * hand-over asked for exactly this pairing.
 *
 * **The strip has the row to itself and the buttons have the next one.** They
 * used to share a line, with the strip given whatever the three buttons left —
 * which on a phone is about one face of a d20. The buttons are outside the
 * scroll, because they are about *every* face and a control that scrolls away
 * with the twentieth one is a control nobody finds.
 *
 * **The eyes are offered only where they mean something.** A pip pattern
 * writes one to six and nothing else, so the eye button is on the screen for a
 * d6 and absent for every other die, rather than there and refusing.
 *
 * **`Clear face` is beside them, for every die.** It takes everything off the
 * face in front of the player — strokes, fills, numerals, pips — in one step
 * that one press of undo returns, and leaves every other face alone. It is
 * dead on a blank face. There is no "clear the die": leaving the designer or
 * choosing another base die does that.
 *
 * They keep their words: "fill all with numbers" is not a thing there is a
 * picture of, and the cross that used to stand for clearing was not read as
 * one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaceStrip(state: DesignerState, presenter: DesignerPresenter) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.draft.die.faces.forEach { face ->
                FaceThumbnail(
                    draft = state.draft,
                    cell = face.index,
                    label = face.label,
                    chosen = face.index == state.cell,
                    onChoose = { presenter.show(face.index) },
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModernistButton(
                text = stringResource(R.string.designer_fill_numbers),
                onClick = presenter::fillNumbers,
                modifier = Modifier.testTag(DesignerTestTags.FILL_NUMBERS),
            )
            if (state.canPip) {
                ModernistButton(
                    text = stringResource(R.string.designer_fill_eyes),
                    onClick = presenter::fillEyes,
                    modifier = Modifier.testTag(DesignerTestTags.FILL_EYES),
                )
            }
            ModernistButton(
                text = stringResource(R.string.designer_clear_face),
                onClick = { presenter.take(Step.Clear) },
                enabled = !state.face.blank,
                modifier = Modifier.testTag(DesignerTestTags.CLEAR),
            )
        }
    }
}

/**
 * One face of the strip: the drawing on it, at the size of a thumb.
 *
 * The same three steps the canvas takes — mask to the outline, paper, marks —
 * at a fiftieth of the area, which is what makes it *the* face rather than a
 * picture of one. The guide is left off: a faint number to trace means nothing
 * at 52 dp, and a strip in which every undrawn face carried its numeral would
 * be a strip that could not be told from a drawn one at a glance.
 *
 * The whole thing is one node to a screen reader — the picture has no words
 * and the label under it is part of the same control, not a caption beside it.
 */
@Composable
private fun FaceThumbnail(draft: Draft, cell: Int, label: String, chosen: Boolean, onChoose: () -> Unit) {
    val name = stringResource(R.string.designer_face, label)
    val edge = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val marks = draft.face(cell).marks
    val outline = draft.outline
    val paper = Color(draft.shownFinish.colorArgb)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
        Modifier
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onChoose)
            .semantics(mergeDescendants = true) { contentDescription = name }
            .testTag(DesignerTestTags.faceOf(cell)),
    ) {
        Canvas(modifier = Modifier.size(THUMBNAIL).border(Modernist.rule, edge)) { drawFace(outline, marks, paper) }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (chosen) MaterialTheme.colorScheme.primary else Ink.muted,
        )
    }
}

private fun labelOf(step: DesignerStep): Int = when (step) {
    DesignerStep.Shape -> R.string.designer_step_shape
    DesignerStep.Material -> R.string.designer_step_material
    DesignerStep.Faces -> R.string.designer_step_faces
}

private fun labelOf(view: DesignerView): Int = when (view) {
    DesignerView.Face -> R.string.designer_view_face
    DesignerView.Solid -> R.string.designer_view_solid
}

private fun labelOf(nib: Nib): Int = when (nib) {
    Nib.Fine -> R.string.designer_nib_fine
    Nib.Medium -> R.string.designer_nib_medium
    Nib.Broad -> R.string.designer_nib_broad
    Nib.Eraser -> R.string.designer_eraser
    Nib.Bucket -> R.string.designer_bucket
    Nib.Stamp -> R.string.designer_stamp
}

private fun labelOf(size: StampSize): Int = when (size) {
    StampSize.Small -> R.string.designer_stamp_small
    StampSize.Medium -> R.string.designer_stamp_medium
    StampSize.Large -> R.string.designer_stamp_large
}

/** Which of the prototype's glyphs stands for a tool (`DesignerIcons`). */
private fun glyphOf(nib: Nib): String = when (nib) {
    Nib.Fine, Nib.Medium, Nib.Broad -> DesignerIcons.PENCIL
    Nib.Eraser -> DesignerIcons.ERASER
    Nib.Bucket -> DesignerIcons.BUCKET
    Nib.Stamp -> DesignerIcons.TYPE
}

/**
 * How wide a pen's own glyph is drawn, in the sprite's 24-unit box.
 *
 * The one thing that separates three pens is how wide they draw, so it is the
 * one thing that separates their pictures. [DesignerIcons.INK] is the
 * prototype's own width and belongs to the medium pen; everything that is not
 * a pen keeps it too.
 */
private fun inkOf(nib: Nib): Float = when (nib) {
    Nib.Fine -> FINE_INK
    Nib.Broad -> BROAD_INK
    else -> DesignerIcons.INK
}

private const val GUIDE_ALPHA = 0.35f

/**
 * The paper a face is drawn on when nothing says what colour the die is —
 * which is only ever a drawing helper called without one: the screen always
 * draws on the die's own body colour.
 */
internal val PAPER: Color = Color(DieMaterial.DEFAULT_COLOR_ARGB)

/**
 * The guide's colour on [paper]: black or white, whichever reads on it
 * (`PaperInk`), faint enough to draw over.
 */
internal fun guideOn(paper: Color): Color = Color(PaperInk.on(paper.toArgb())).copy(alpha = GUIDE_ALPHA)

/** The fine pen's glyph, thinner than the sprite's own stroke. */
private const val FINE_INK = 1.1f

/** The broad pen's, thicker. */
private const val BROAD_INK = 3.4f

/** Nanoseconds in a second, which is what a frame's stamp is counted in. */
private const val NANOS_A_SECOND = 1_000_000_000f

/**
 * How big a colour swatch is drawn (`width:26px;height:26px`).
 *
 * This screen's own measurement rather than a token of the design system:
 * nothing else in the app draws a swatch, so there is nothing for it to stay
 * equal to.
 */
private val SWATCH = 26.dp

/** How big a face of the strip is drawn (`docs/design-handover.adoc`: 52 × 52 dp). */
private val THUMBNAIL = 52.dp

/** The twelve the design shows (`design/dInfinity.dc.html`, option `4c`). */
internal val PRESETS =
    listOf(
        0xFF000000,
        0xFFFFFFFF,
        0xFFEC3013,
        0xFFE15B47,
        0xFFF5A623,
        0xFFF8E71C,
        0xFF7ED321,
        0xFF1F5E3A,
        0xFF50E3C2,
        0xFF4A90D9,
        0xFF9013FE,
        0xFF8B572A,
    ).map { it.toInt() }

/** What the tests reach for. */
object DesignerTestTags {
    const val SCREEN: String = "designer:screen"
    const val CANVAS: String = "designer:canvas"
    const val SOLID: String = "designer:solid"
    const val SOLID_NOTE: String = "designer:solid:note"
    const val SPIN: String = "designer:solid:spin"
    const val WHICH_FACE: String = "designer:which-face"
    const val WHICH_STEP: String = "designer:which-step"
    const val STEPS: String = "designer:steps"
    const val NEXT: String = "designer:next"
    const val BACK: String = "designer:back"
    const val UNDO: String = "designer:undo"
    const val REDO: String = "designer:redo"
    const val CLEAR: String = "designer:clear"
    const val GUIDE: String = "designer:guide"
    const val WARNING: String = "designer:warning"
    const val BASES: String = "designer:bases"
    const val ROLL: String = "designer:roll"
    const val SAVE: String = "designer:save"
    const val SAVE_SHEET: String = "designer:save:sheet"
    const val SAVE_DO: String = "designer:save:do"
    const val SAVE_CLOSE: String = "designer:save:close"
    const val SAVE_BUSY: String = "designer:save:busy"
    const val SAVE_SAID: String = "designer:save:said"
    const val SAVE_NEW: String = "designer:save:new"
    const val SAVE_NEW_NAME: String = "designer:save:new:name"
    const val SAVE_NEW_ID: String = "designer:save:new:id"
    const val CLIPBOARD: String = "designer:clipboard"
    const val COPY: String = "designer:copy"
    const val PASTE: String = "designer:paste"
    const val TURN: String = "designer:turn"
    const val MIRROR: String = "designer:mirror"
    const val STAMP_BAR: String = "designer:stamp"
    const val STAMP_TEXT: String = "designer:stamp:text"
    const val STAMP_REFUSED: String = "designer:stamp:refused"
    const val FILL_EYES: String = "designer:eyes"
    const val FILL_NUMBERS: String = "designer:stamp:fill"
    const val MORE_COLOURS: String = "designer:colour:more"
    const val INK_HEX: String = "designer:colour:hex"
    const val MATERIAL: String = "designer:material"
    const val SWATCH: String = "designer:material:swatch"
    const val FINISH_NOTE: String = "designer:finish:note"
    const val OPACITY: String = "designer:opacity"
    const val OPACITY_SAID: String = "designer:opacity:said"
    const val EDGES: String = "designer:edges"
    const val EDGES_SAID: String = "designer:edges:said"
    const val MORE_BODY_COLOURS: String = "designer:body:more"
    const val BODY_HEX: String = "designer:body:hex"

    /** The colour picker the die's body colour is chosen in, apart from the ink's. */
    val BODY_PICKER: ColourPickerTags = ColourPickerTags("designer:body:picker")

    /**
     * The shared colour picker, and the six controls in it.
     *
     * One tag rather than seven: the sheet is `ui/common`'s now and derives its
     * own children's tags from this one, so there is nowhere for a suffix to be
     * spelled two ways (`ColourPickerTags`).
     */
    val PICKER: ColourPickerTags = ColourPickerTags("designer:picker")

    fun viewOf(view: DesignerView): String = "designer:view:${view.name.lowercase()}"

    fun stepOf(step: DesignerStep): String = "designer:step:${step.name.lowercase()}"

    fun baseOf(dieId: String): String = "designer:base:$dieId"

    fun nibOf(nib: Nib): String = "designer:nib:${nib.name.lowercase()}"

    fun stampSizeOf(size: StampSize): String = "designer:stamp:${size.name.lowercase()}"

    fun colourOf(argb: Int): String = "designer:colour:$argb"

    fun bodyOf(argb: Int): String = "designer:body:$argb"

    fun faceOf(cell: Int): String = "designer:face:$cell"

    fun saveInto(setId: String): String = "designer:save:into:$setId"

    fun materialOf(preset: MaterialPreset): String = "designer:material:${preset.name.lowercase()}"
}
