package de.drehtuer.dinfinity

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.drehtuer.dinfinity.feature.roll.RollTestTags
import de.drehtuer.dinfinity.feature.roll.ShakeInput
import de.drehtuer.dinfinity.feature.roll.TestHand
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

/**
 * A roll that is interrupted finishes or is given up, and never stops half way
 * (`openspec/changes/`, Step 5.3).
 *
 * The four interruptions that item names are a call, backgrounding, rotation
 * and low memory. Three of them reach an app as lifecycle events and are
 * delivered here as lifecycle events; the fourth is the process being killed,
 * which no test can survive to report on and which is covered by there being
 * nothing to leave half-written (`StatisticsRepository` writes a roll in one
 * transaction or not at all).
 *
 * **What is actually at stake is the frames.** The frame callback is what steps
 * the simulation, so a roll that stops being asked for frames is a roll that
 * stops — never read, never reported, never over, with the screen on "Rolling…"
 * for good. That the roll thread's `Choreographer` goes on delivering vsync to
 * a backgrounded process is an assumption the whole design rests on and that
 * nothing has ever checked. This checks it on the phone, which is the only
 * place the question means anything: the JVM tests drive the clock themselves.
 */
@RunWith(AndroidJUnit4::class)
class InterruptedRollTest {
    /**
     * A hand where the sensors would be, installed before the activity is
     * launched — the roll screen asks for its shake input when it is resumed,
     * which is inside the compose rule — and the sensors put back after it.
     *
     * A shake is the only way to roll (`docs/architecture.adoc`, decision 66) and
     * a phone on a desk cannot be shaken on cue, so this stands where the
     * sensors would and reaches the roll by the calls they make (`ShakeInput`).
     */
    private val hand = TestHand()

    @get:Rule(order = 0)
    val shaking =
        object : ExternalResource() {
            override fun before() {
                ShakeInput.current = hand
            }

            override fun after() {
                ShakeInput.current = ShakeInput.SENSORS
            }
        }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun aRollThatIsBackgroundedMidThrowStillLands() {
        throwSomething()

        // Out of sight, the way a call or the home button leaves it.
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.waitForIdle()
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        // Not "the screen came back" — the dice have to have come to rest. A roll
        // that stopped being stepped sits on "Rolling…" and this is what says so.
        landEveryDie()
        resolved()
    }

    @Test
    fun aRollGoesOnBeingSteppedWhileTheAppIsAway() {
        // The same question asked the other way round: the dice must land *while*
        // the app is away rather than only once it is looked at again. A roll
        // resumed by being watched would pass the test above and still be a roll
        // that froze in the player's pocket.
        throwSomething()

        // Waited out rather than polled: there is no composition to ask while the
        // activity is stopped, which is the same reason this could never have been
        // a Robolectric test.
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Thread.sleep(SETTLE)

        // And read the instant it is back, with nothing waited for. A roll that had
        // frozen in the player's pocket would still say "Rolling…" here and would
        // need the frames that resuming brings before it could say anything else.
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        compose.onNodeWithTag(RollTestTags.ROLLING).assertDoesNotExist()
        // A throw that stopped on a die it could not read did land while the app
        // was away: it is waiting for the player's shake, not for frames. The rest
        // of the dice are the player's to throw.
        if (waitingForAShake()) landEveryDie()
        resolved()
    }

    @Test
    fun aRollSurvivesTheScreenBeingStoppedAndStartedRepeatedly() {
        // A phone locked and unlocked and locked again while the dice are in the
        // air: each of those takes the surface away and hands one back, and a tray
        // that mishandled the second would be a black tray or a crash in the
        // driver rather than a slow one.
        throwSomething()

        repeat(THREE) {
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        }

        landEveryDie()
        compose.onNodeWithTag(RollTestTags.TRAY).assertIsDisplayed()
        resolved()
    }

    @Test
    fun aRollThatTheActivityIsRecreatedUnderIsGivenUpRatherThanLeftHalfWay() {
        // Recreation is what a config change outside the declared list does, and
        // what "don't keep activities" does to every one of them. The roll does not
        // survive it and is not meant to — a throw the player walked away from
        // never landed — so what this asserts is that the screen comes back usable
        // rather than stuck on a roll that is still notionally in the air.
        throwSomething()

        compose.activityRule.scenario.recreate()
        compose.waitForIdle()

        compose.onNodeWithTag(RollTestTags.SCREEN).assertIsDisplayed()
        compose.onNodeWithTag(RollTestTags.TRAY).assertIsDisplayed()
        // Throwable again, which a screen wedged on "Rolling…" would not be.
        compose.waitUntil(SETTLE) { throwable() }
    }

    /** Types a formula and throws it, leaving the dice in the air. */
    private fun throwSomething() {
        compose.onNodeWithTag(RollTestTags.SCREEN).assertIsDisplayed()
        // A phone that has never had this app on it opens on the welcome, and a
        // phone that has does not. Which of those the test is running against is
        // not the test's business, so it handles both.
        if (showing(RollTestTags.WELCOME)) {
            compose.onNodeWithTag(RollTestTags.WELCOME_DISMISS).performClick()
            compose.waitForIdle()
        }
        // The field is behind the tab: the formula is put away until it is asked
        // for, and pressing the tab is what slides it in and brings the keyboard
        // up (`openspec/specs/roll-screen/design.adoc`, "What is drawn over the table").
        compose.onNodeWithTag(RollTestTags.FORMULA_TAB).performClick()
        compose.onNodeWithTag(RollTestTags.FORMULA).performTextInput(FORMULA)
        shake()
        compose.waitUntil(SETTLE) { showing(RollTestTags.ROLLING) || landed() }
    }

    /** Shakes the phone, which is the only way to throw. */
    private fun shake() {
        assertTrue("the shake threw nothing", compose.runOnUiThread { hand.shake() })
        compose.waitForIdle()
    }

    /**
     * True once the screen would take another throw, which is what a usable
     * screen is: a roll screen resumed and listening for a shake, and no roll
     * still notionally in the air.
     */
    private fun throwable(): Boolean = compose.runOnUiThread { hand.heard } && !showing(RollTestTags.ROLLING)

    private fun showing(tag: String): Boolean = compose.onAllNodes(hasTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /**
     * The roll came to an answer, and is not still notionally in the air.
     *
     * Both halves, because "never half-resolved" is the claim: a total that
     * arrived while the screen still says "Rolling…" would be a roll that
     * reported twice, and a screen that says neither is one that stopped.
     *
     * The total is asserted to *exist* rather than to be displayed. The keyboard
     * is up — the formula was typed to get here — and where the sheet sits under
     * it is a layout question, where this is asking whether the dice stopped.
     */
    private fun resolved() {
        compose.onNodeWithTag(RollTestTags.TOTAL).assertExists()
        compose.onNodeWithTag(RollTestTags.ROLLING).assertDoesNotExist()
    }

    /** Whether the dice have come to rest and a total is on the screen. */
    private fun landed(): Boolean = showing(RollTestTags.TOTAL)

    /**
     * Whether the throw stopped with dice it could not read, waiting for a
     * shake to throw them (`docs/architecture.adoc`, decision 70).
     */
    private fun waitingForAShake(): Boolean = showing(RollTestTags.THROW_AGAIN)

    /**
     * Waits for the roll to come to a total, shaking again — as a player would —
     * whenever a throw stops with a die it could not read. Twenty dice land
     * cocked or on one another often enough that a test which only waited would
     * pass or time out on the dice rather than on the app.
     */
    private fun landEveryDie() {
        repeat(MOST_SHAKES) {
            compose.waitUntil(SETTLE) { landed() || waitingForAShake() }
            if (landed()) return
            shake()
        }
        compose.waitUntil(SETTLE) { landed() }
    }

    private fun hasTag(tag: String) = androidx.compose.ui.test.SemanticsMatcher.expectValue(
        androidx.compose.ui.semantics.SemanticsProperties.TestTag,
        tag,
    )

    private companion object {
        /**
         * Enough dice that the throw is still going when the app is put away, and
         * few enough that it lands well inside the twelve-second cap.
         */
        const val FORMULA = "20d6"

        /** The cap is twelve seconds; this is that with room for a busy phone. */
        const val SETTLE = 20_000L

        const val THREE = 3

        /** More shakes than twenty dice have ever needed to all be read. */
        const val MOST_SHAKES = 8
    }
}
