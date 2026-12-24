package de.drehtuer.dinfinity

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.dinfinity.core.model.AccentChoice
import de.drehtuer.dinfinity.core.model.AccentColor
import de.drehtuer.dinfinity.core.model.AppSettings
import de.drehtuer.dinfinity.core.model.TableView
import de.drehtuer.dinfinity.feature.graph.GraphTestTags
import de.drehtuer.dinfinity.feature.settings.MenuTestTags
import de.drehtuer.dinfinity.feature.settings.SettingsTestTags
import de.drehtuer.dinfinity.navigation.Destination
import de.drehtuer.dinfinity.navigation.GraphArgument
import de.drehtuer.dinfinity.theme.DInfinityTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DInfinityAppTest {
    @get:Rule
    val compose = createComposeRule()

    /**
     * The whole app, for the few tests here that want a real screen behind a
     * route. Most of this class drives the graph with nothing plugged in, which
     * is the right way to test the graph's own rules.
     */
    private val app = TestApp()

    @After
    fun close() = app.close()

    @Test
    fun `starts on the roll screen`() {
        compose.setContent {
            DInfinityTheme {
                DInfinityApp()
            }
        }
        compose.onNodeWithTag("screen:${Destination.Roll.route}").assertIsDisplayed()
        // Read from the resource rather than repeated here: a test that spells
        // the heading out again is a test that asserts the same typo twice.
        compose
            .onNodeWithText(ApplicationProvider.getApplicationContext<Context>().getString(Destination.Roll.title))
            .assertIsDisplayed()
    }

    @Test
    fun `the menu reaches every screen the app has`() {
        // The graph has had all ten destinations from the first commit; what it
        // did not have was a way in to any of them.
        compose.setContent { DInfinityTheme { DInfinityApp() } }

        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()

        compose.onNodeWithTag(MenuTestTags.SCREEN).assertIsDisplayed()
        Destination.inTheMenu.forEach { destination ->
            compose.onNodeWithTag(MenuTestTags.entryOf(destination.route)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `settings can be reached from the menu and reports the accent chosen there`() {
        val chosen = mutableListOf<AccentChoice>()
        compose.setContent {
            DInfinityTheme {
                DInfinityApp(settings = AppSettings(), onAccentSelected = { chosen += it })
            }
        }

        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()
        compose.onNodeWithTag(MenuTestTags.entryOf(Destination.Settings.route)).performScrollTo().performClick()

        compose.onNodeWithTag(SettingsTestTags.SCREEN).assertIsDisplayed()
        compose.onNodeWithTag(SettingsTestTags.accentSwatch(AccentColor.Amber)).performScrollTo().performClick()
        assertEquals(listOf(AccentColor.Amber), chosen)
    }

    @Test
    fun `the table view chosen in settings is reported back out of the graph`() {
        // The row is the feature module's, but the wire from it to the thing that
        // writes the setting runs through here — and a lambda that stopped halfway
        // would leave a control that looks like it works.
        val chosen = mutableListOf<TableView>()
        compose.setContent {
            DInfinityTheme {
                DInfinityApp(settings = AppSettings(), onTableViewSelected = { chosen += it })
            }
        }

        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()
        compose.onNodeWithTag(MenuTestTags.entryOf(Destination.Settings.route)).performScrollTo().performClick()

        compose.onNodeWithTag(SettingsTestTags.tableViewOf(TableView.Angled)).performScrollTo().performClick()
        assertEquals(listOf(TableView.Angled), chosen)
    }

    @Test
    fun `choosing a screen takes the menu off the way back`() {
        // A menu you have to press back through twice is a detour: back from what
        // the menu opened goes where the menu was opened from.
        lateinit var navigation: NavHostController
        compose.setContent {
            navigation = rememberNavController()
            DInfinityTheme { DInfinityApp(navController = navigation) }
        }
        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()

        compose.onNodeWithTag(MenuTestTags.entryOf(Destination.Settings.route)).performScrollTo().performClick()
        compose.waitForIdle()

        val behind = compose.runOnIdle { navigation.previousBackStackEntry?.destination?.route }
        assertEquals(Destination.Roll, behind?.let(Destination::ofRoute))
    }

    @Test
    fun `choosing the screen you are on does not stack a second copy of it`() {
        lateinit var navigation: NavHostController
        compose.setContent {
            navigation = rememberNavController()
            DInfinityTheme { DInfinityApp(navController = navigation) }
        }

        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()
        compose.onNodeWithTag(MenuTestTags.entryOf(Destination.Roll.route)).performScrollTo().performClick()
        compose.waitForIdle()

        assertNull(compose.runOnIdle { navigation.previousBackStackEntry })
    }

    @Test
    fun `the outcome graph opens on the formula it was asked for`() {
        val navigation = graphApp()

        compose.runOnIdle { navigation.navigate(graphRoute("2d6 + 1d20", total = null)) }

        compose.onNodeWithTag(GraphTestTags.FORMULA).assertTextContains("2d6 + 1d20")
        compose.onNodeWithTag(GraphTestTags.CHART).assertIsDisplayed()
    }

    @Test
    fun `a formula's punctuation survives the trip to the graph`() {
        // `+` and `/` are what a URI reserves. Unencoded, `3d6 + 4` arrives as
        // `3d6   4` and graphs a different roll — or none at all.
        val navigation = graphApp()

        compose.runOnIdle { navigation.navigate(graphRoute("(2d6 + 4) / 2", total = 5L)) }

        compose.onNodeWithTag(GraphTestTags.FORMULA).assertTextContains("(2d6 + 4) / 2")
        compose.onNodeWithTag(GraphTestTags.ROLLED).assertTextContains("5", substring = true)
    }

    @Test
    fun `a graph reached with no arguments is a graph with no formula`() {
        // Every argument is optional, so the menu can open this screen too
        // (`openspec/changes/`, Step 4.10).
        val navigation = graphApp()

        compose.runOnIdle { navigation.navigate(Destination.Graph.route) }

        compose.onNodeWithTag(GraphTestTags.EMPTY).assertIsDisplayed()
    }

    /** The app with a graph behind it, and the controller that drives it. */
    private fun graphApp(): NavHostController {
        lateinit var navigation: NavHostController
        compose.setContent {
            navigation = rememberNavController()
            DInfinityTheme {
                DInfinityApp(
                    screens = app.presenters(),
                    navController = navigation,
                )
            }
        }
        return navigation
    }

    @Test
    fun `the editor can be opened on a new roll with a formula already in it`() {
        // What "Save as roll" on the outcome graph does. Both arguments are
        // optional and they are separate, so the roll id is still the only thing
        // that decides whether an existing roll is being edited.
        assertEquals("editor?formula=2d6%20%2B%203", editorRoute(null, "2d6 + 3"))
        assertEquals("editor?roll=fireball", editorRoute("fireball"))
        // Not in the menu: it is about one roll, and the way to it is that roll.
        assertEquals("editor", editorRoute(null))
        assertEquals(Destination.SavedRollEditor, Destination.ofRoute(editorRoute(null, "2d6 + 3")))
        assertEquals(Destination.SavedRollEditor, Destination.ofRoute(editorRoute("fireball")))
    }

    @Test
    fun `a formula sent to the tray arrives in the field`() {
        // What tapping a saved roll does, and what the graph's way back will do.
        val navigation = graphApp()

        compose.runOnIdle { navigation.navigate(rollRoute("2d6 + 1d20")) }

        assertEquals(
            Destination.Roll,
            compose.runOnIdle { navigation.currentBackStackEntry?.destination?.route }?.let(Destination::ofRoute),
        )
        assertEquals(
            "2d6 + 1d20",
            compose.runOnIdle { navigation.currentBackStackEntry?.arguments?.getString(GraphArgument.FORMULA) },
        )
    }

    @Test
    fun `a throw from the designer carries the die it was drawing, and nothing else does`() {
        // The die is what puts the way back on the tray, so a route that dropped
        // it would be a throw the player cannot get back from
        // (`openspec/specs/face-designer/design.adoc`, "The way back"). It is left off every other
        // way in rather than carried as an empty argument, because an empty
        // argument is a promise the tray would have to check.
        assertEquals("roll?formula=mine%3A1d20&die=d20", rollRoute("mine:1d20", drawing = "d20"))
        assertEquals("roll?formula=2d6", rollRoute("2d6"))
        assertEquals(Destination.Roll, Destination.ofRoute(rollRoute("mine:1d20", drawing = "d20")))
    }

    @Test
    fun `the settings screen shows the accent it was given`() {
        compose.setContent {
            DInfinityTheme {
                DInfinityApp(settings = AppSettings(accentColor = AccentColor.Cobalt))
            }
        }
        compose.onNodeWithTag(MenuTestTags.BUTTON).performClick()
        compose.onNodeWithTag(MenuTestTags.entryOf(Destination.Settings.route)).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTestTags.accentSwatch(AccentColor.Cobalt)).performScrollTo().assertIsSelected()
    }

    @Test
    fun `renders in dark theme too`() {
        compose.setContent {
            DInfinityTheme(darkTheme = true) {
                DInfinityApp()
            }
        }
        compose.onNodeWithTag("screen:${Destination.Roll.route}").assertIsDisplayed()
    }
}
