package de.drehtuer.dinfinity.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import de.drehtuer.dinfinity.core.notation.NotationError
import de.drehtuer.dinfinity.core.notation.NotationErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The formula field three screens share
 * (`design/dInfinity.dc.html`, options 2a, 6f and 9c).
 *
 * It had no tests of its own: the tray, the editor and the graph each tested
 * it through themselves, which meant three tests of *their* use of it and none
 * of the thing itself. A piece of furniture that exists so three screens agree
 * about a mistake should be asserted once, here, rather than three times in
 * three different words.
 */
@RunWith(RobolectricTestRunner::class)
class FormulaFieldTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a field asked to take the focus has it as soon as it appears`() {
        compose.setContent { FormulaField(text = "", onChange = {}, takeFocus = true) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsFocused()
    }

    @Test
    fun `a field nobody asked leaves the focus alone`() {
        compose.setContent { FormulaField(text = "", onChange = {}) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsNotFocused()
    }

    @Test
    fun `what is typed is handed straight out`() {
        val typed = mutableListOf<String>()
        compose.setContent { FormulaField(text = "", onChange = typed::add) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("2d6")

        assertEquals(listOf("2d6"), typed)
    }

    @Test
    fun `the field shows the formula it was given`() {
        // With neither a label nor a hint, which is how the graph opens it.
        compose.setContent { FormulaField(text = "3d6 + 1d20 - 4", onChange = {}) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertTextContains("3d6 + 1d20 - 4")
    }

    @Test
    fun `a formula with nothing wrong with it says nothing`() {
        compose.setContent { FormulaField(text = "2d6", onChange = {}) }

        compose.onNodeWithTag(FormulaTestTags.ERROR, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a mistake is printed under the formula, with the formula repeated`() {
        // Repeated rather than marked up in the field, because a squiggle that
        // moves under the cursor while somebody types is a squiggle that fights
        // them.
        compose.setContent { FormulaField(text = "2d6 + 1d7", onChange = {}, error = noSuchDie()) }

        compose
            .onNodeWithTag(FormulaTestTags.ERROR, useUnmergedTree = true)
            .assertTextContains("2d6 + 1d7", substring = true)
        compose
            .onNodeWithTag(FormulaTestTags.ERROR, useUnmergedTree = true)
            .assertTextContains("this set has no d7", substring = true)
    }

    @Test
    fun `an obvious correction is one tap, and arrives as text to be typed`() {
        // The fix goes back through the same path a keystroke does, so a suggested
        // formula is validated exactly like one somebody wrote.
        val taken = mutableListOf<String>()
        compose.setContent {
            FormulaField(text = "2d6 + 1d7", onChange = {}, error = noSuchDie(), onSuggestion = taken::add)
        }

        compose.onNodeWithTag(FormulaTestTags.SUGGESTION).performClick()

        assertEquals(listOf("2d6 + 1d8"), taken)
    }

    @Test
    fun `taking a correction goes to onChange when nobody said otherwise`() {
        // The default: a screen that does not care where a fix comes from gets it
        // through the same callback as a keystroke, which is the honest default.
        val typed = mutableListOf<String>()
        compose.setContent { FormulaField(text = "2d6 + 1d7", onChange = typed::add, error = noSuchDie()) }

        compose.onNodeWithTag(FormulaTestTags.SUGGESTION).performClick()

        assertEquals(listOf("2d6 + 1d8"), typed)
    }

    @Test
    fun `a label is shown when there is one`() {
        compose.setContent { FormulaField(text = "", onChange = {}, label = "Formula") }

        compose.onNodeWithText("Formula").assertIsDisplayed()
    }

    @Test
    fun `a hint is shown while the field is empty`() {
        compose.setContent { FormulaField(text = "", onChange = {}, hint = "8d6 [Fire]") }

        compose.onNodeWithText("8d6 [Fire]").assertIsDisplayed()
    }

    @Test
    fun `a hint is not shown once something has been typed`() {
        compose.setContent { FormulaField(text = "2d6", onChange = {}, hint = "8d6 [Fire]") }

        compose.onNodeWithText("8d6 [Fire]").assertDoesNotExist()
    }

    @Test
    fun `a formula can be marked wrong without a mistake to point at`() {
        // What a throw the table cannot hold looks like: the formula reads
        // perfectly well, the field is marked, and what is wrong is said where the
        // total goes rather than under the field.
        compose.setContent { FormulaField(text = "500d6", onChange = {}, error = null, wrong = true) }

        compose.onNodeWithTag(FormulaTestTags.ERROR, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsDisplayed()
    }

    @Test
    fun `the field does not take focus by itself`() {
        // The editor and the graph put it on screen with everything else, and a
        // keyboard that appears uninvited is a keyboard covering what somebody
        // came to read.
        compose.setContent { FormulaField(text = "", onChange = {}, hint = "3d6") }

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsNotFocused()
    }

    @Test
    fun `and does when it has been asked for`() {
        // The tray's editor appears because somebody tapped the formula, so the
        // keyboard should be up without a second tap
        // (`design/dInfinity.dc.html`, option 2a).
        compose.setContent { FormulaField(text = "", onChange = {}, hint = "3d6", takeFocus = true) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsFocused()
    }

    @Test
    fun `the key says Done on every field, and never Go`() {
        // No field's key throws anything: a shake is the only way to start a roll
        // (`docs/architecture.adoc`, decision 66), so the key promises no more than
        // putting the keyboard away.
        compose.setContent { FormulaField(text = "3d6", onChange = {}, onDone = {}) }

        val ime =
            compose
                .onNodeWithTag(FormulaTestTags.FIELD)
                .fetchSemanticsNode()
                .config[SemanticsProperties.ImeAction]
        assertEquals(ImeAction.Done, ime)
    }

    @Test
    fun `Done is passed on to whoever asked for it`() {
        val done = mutableListOf<Unit>()
        compose.setContent { FormulaField(text = "3d6", onChange = {}, onDone = { done += Unit }) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).performImeAction()

        assertEquals(1, done.size)
    }

    @Test
    fun `and with nobody asking it just puts the keyboard away`() {
        // The editor and the graph have nothing for the key to do. Pressing it is
        // not an error and does not change the text.
        compose.setContent { FormulaField(text = "3d6", onChange = { error("the text changed") }) }

        compose.onNodeWithTag(FormulaTestTags.FIELD).performImeAction()

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertTextContains("3d6")
    }

    @Test
    fun `a recomposition around it that changes nothing leaves it alone`() {
        // Every parameter is a branch that says "nothing changed, skip it", and
        // three screens share this one (`openspec/changes/`, Coverage).
        var tick by mutableStateOf(0)
        compose.setContent {
            Column {
                Text("tick $tick")
                FormulaField(text = "3d6", onChange = {}, hint = "3d6", error = noSuchDie())
            }
        }

        compose.runOnIdle { tick++ }

        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsDisplayed()
        compose.onNodeWithTag(FormulaTestTags.ERROR, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `an empty field has no cross`() {
        // There is nothing for it to clear.
        compose.setContent { FormulaField(text = "", onChange = {}, hint = "3d6") }

        compose.onNodeWithTag(FormulaTestTags.CLEAR).assertDoesNotExist()
    }

    @Test
    fun `a field with something in it has one`() {
        compose.setContent { FormulaField(text = "3d6", onChange = {}) }

        compose.onNodeWithTag(FormulaTestTags.CLEAR).assertIsDisplayed()
    }

    @Test
    fun `the cross hands out an empty formula, the way the last backspace would`() {
        // Not a second way to empty a formula: the caller hears exactly what it
        // hears when the text is deleted by hand, and does whatever it does then.
        var text by mutableStateOf("8d6 [Fire]")
        val typed = mutableListOf<String>()
        compose.setContent {
            FormulaField(
                text = text,
                onChange = {
                    typed += it
                    text = it
                },
            )
        }

        compose.onNodeWithTag(FormulaTestTags.CLEAR).performClick()

        assertEquals(listOf(""), typed)
        compose.onNodeWithTag(FormulaTestTags.CLEAR).assertDoesNotExist()
    }

    @Test
    fun `and leaves the cursor in the field for the next formula`() {
        // Emptying it is for typing something else, so the keyboard stays — or
        // comes up, on a field nobody had tapped yet.
        var text by mutableStateOf("3d6")
        compose.setContent { FormulaField(text = text, onChange = { text = it }) }

        compose.onNodeWithTag(FormulaTestTags.CLEAR).performClick()

        compose.onNodeWithTag(FormulaTestTags.FIELD).assertIsFocused()
        compose.onNodeWithTag(FormulaTestTags.FIELD).performTextInput("1d20")
        assertEquals("1d20", text)
    }

    @Test
    fun `the cross says what it does, and is big enough to press`() {
        // A drawing has no words (`docs/architecture.adoc`, "Accessibility"), and
        // an 18 dp mark is not a thumb's worth ("Touch targets").
        compose.setContent { FormulaField(text = "3d6", onChange = {}) }

        compose
            .onNodeWithTag(FormulaTestTags.CLEAR)
            .assertContentDescriptionEquals("Clear the formula")
            .assertWidthIsAtLeast(TOUCH_TARGET)
            .assertHeightIsAtLeast(TOUCH_TARGET)
    }

    /**
     * The × is drawn rather than fetched — the app ships no icon set — so the
     * drawing is checked where a cross differs from a box or a bar: ink where
     * its two strokes meet, and none half way along the top edge of the glyph,
     * which is where the strokes are furthest apart.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "xxhdpi")
    fun `the cross is drawn as a cross`() {
        compose.setContent { FormulaField(text = "3d6", onChange = {}) }

        val drawn = compose.onNodeWithTag(FormulaTestTags.CLEAR).captureToImage().toPixelMap()
        val ground = drawn[0, 0]
        val glyph = with(compose.density) { CROSS.toPx() }
        val middle = drawn.width / 2
        val centre = drawn.height / 2

        assertNotEquals("the strokes do not cross", ground, drawn[middle, centre])
        assertEquals("there is ink between the cross's arms", ground, drawn[middle, (centre - glyph / 4).toInt()])
    }

    private fun noSuchDie() = NotationError(
        code = NotationErrorCode.UnknownDie,
        message = "this set has no d7",
        range = 6..8,
        suggestion = "2d6 + 1d8",
    )

    private companion object {
        /** The prototype's 18 px ×. */
        val CROSS = 18.dp
    }
}
