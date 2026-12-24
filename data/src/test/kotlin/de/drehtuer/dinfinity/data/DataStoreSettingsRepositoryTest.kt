package de.drehtuer.dinfinity.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import de.drehtuer.dinfinity.core.model.AccentColor
import de.drehtuer.dinfinity.core.model.AppSettings
import de.drehtuer.dinfinity.core.model.Appearance
import de.drehtuer.dinfinity.core.model.Rounding
import de.drehtuer.dinfinity.core.model.SavedRollGroup
import de.drehtuer.dinfinity.core.model.TablePin
import de.drehtuer.dinfinity.core.model.TableView
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DataStoreSettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun dataStore(scope: TestScope): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = TestScope(scope.testScheduler + UnconfinedTestDispatcher(scope.testScheduler)),
        produceFile = { File(temporaryFolder.root, "${DataStoreSettingsRepository.FILE_NAME}.preferences_pb") },
    )

    @Test
    fun `an empty store reads as the default accent`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        assertEquals(AccentColor.Default, repository.settings.first().accentColor)
    }

    @Test
    fun `every accent survives the round trip`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        AccentColor.entries.forEach { accent ->
            repository.setAccentColor(accent)
            assertEquals(accent, repository.settings.first().accentColor)
        }
    }

    @Test
    fun `power saving is off until it is turned on, and is read back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        assertFalse("a new install started without drawing the dice", repository.settings.first().powerSaving)

        repository.setPowerSaving(true)
        assertTrue("power saving did not survive being written", repository.settings.first().powerSaving)

        repository.setPowerSaving(false)
        assertFalse("power saving could be turned on but not off", repository.settings.first().powerSaving)
    }

    @Test
    fun `the first launch is remembered as having happened`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        assertFalse("a new install had already been welcomed", repository.settings.first().welcomeSeen)

        repository.setWelcomeSeen()

        assertTrue("the welcome would have come back", repository.settings.first().welcomeSeen)
    }

    @Test
    fun `observers see a change without re-reading`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        repository.settings.test {
            assertEquals(AccentColor.Default, awaitItem().accentColor)
            repository.setAccentColor(AccentColor.Cobalt)
            assertEquals(AccentColor.Cobalt, awaitItem().accentColor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * Every key, and the exact string stored under it.
     *
     * What is on disk is what a future version has to go on understanding, so
     * this asserts the stored form rather than a round trip: renaming an enum
     * constant, or an id, would otherwise quietly reset every install.
     *
     * All the keys are written on every change — `edit` is one transaction
     * either way, and writing the whole of what was decided means a setting
     * cannot be half-applied — so all of them are asserted here.
     */
    @Test
    fun `every setting is stored under a stable key, in a stable form`() = runTest {
        val store = dataStore(this)
        DataStoreSettingsRepository(store).setAccentColor(AccentColor.Amber)

        val stored =
            store.data
                .first()
                .asMap()
                .mapKeys { (key, _) -> key.name }
        assertEquals(
            mapOf(
                "accent_colour" to "amber",
                "appearance" to "system",
                "power_saving" to false,
                "haptics" to true,
                "sound" to true,
                "rounding" to "down",
                "table_view" to "straight_down",
                "developer_tools" to false,
                "welcome_seen" to false,
                "active_group" to "unfiled",
                "active_session" to "default",
                "default_set" to "builtin",
            ),
            stored,
        )
    }

    @Test
    fun `the set a plain d20 comes from is read back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))

        assertEquals(
            "a fresh install did not start on the bundled dice",
            "builtin",
            settingsOf(repository).defaultSetId,
        )

        // Stored whatever it names, installed or not: that is a question for
        // the moment a formula is resolved, not for the moment somebody taps a
        // button, and a set switched off for an evening should still be the
        // default when it comes back.
        repository.setDefaultSet("a-set-nobody-has")

        assertEquals("a-set-nobody-has", settingsOf(repository).defaultSetId)
    }

    @Test
    fun `the group and the session the app is in come back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))
        assertEquals(SavedRollGroup.UNFILED_ID, settingsOf(repository).activeGroupId)
        assertEquals(AppSettings.DEFAULT_SESSION_ID, settingsOf(repository).activeSessionId)

        repository.setActiveGroup("thorin")
        repository.setActiveSession("tuesday")

        assertEquals("thorin", settingsOf(repository).activeGroupId)
        assertEquals("tuesday", settingsOf(repository).activeSessionId)
    }

    @Test
    fun `a chosen table is stored as two keys, and choosing none takes both away`() = runTest {
        // Two keys rather than one joined string, because a table id may contain
        // anything a slug may. Putting the choice back to the bundled default
        // leaves neither behind, so nothing half-remembers a table.
        val store = dataStore(this)
        val repository = DataStoreSettingsRepository(store)
        assertNull("a fresh install had a table chosen", settingsOf(repository).defaultTable)

        repository.setDefaultTable(TablePin(setId = "brass", tableId = "felt"))
        assertEquals(TablePin(setId = "brass", tableId = "felt"), settingsOf(repository).defaultTable)
        assertEquals("brass", stored(store)["table_set"])
        assertEquals("felt", stored(store)["table_id"])

        repository.setDefaultTable(null)
        assertNull(settingsOf(repository).defaultTable)
        assertFalse("table_set" in stored(store))
        assertFalse("table_id" in stored(store))
    }

    @Test
    fun `half a table pin names no table`() = runTest {
        // A file edited by hand, or cut short: a package with no table in it is
        // not a table, and reading it as one would put the tray on nothing.
        val store = dataStore(this)
        store.edit { preferences -> preferences[stringPreferencesKey("table_set")] = "brass" }

        assertNull(settingsOf(DataStoreSettingsRepository(store)).defaultTable)
    }

    @Test
    fun `the appearance comes back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))

        repository.setAppearance(Appearance.Dark)

        assertEquals(Appearance.Dark, repository.settings.first().appearance)
    }

    @Test
    fun `an install from when shake could be turned off still loads, and the old key is left alone`() = runTest {
        // Shake is the only way to roll, so there is no switch for it any more
        // (`docs/architecture.adoc`, decision 66). A phone that had turned it off
        // still has the key on disk; it must neither break the read nor be
        // mistaken for anything else, and nothing is gained by deleting it.
        val store = dataStore(this)
        store.edit { preferences ->
            preferences[booleanPreferencesKey("shake_to_roll")] = false
            preferences[booleanPreferencesKey("haptics")] = false
        }
        val repository = DataStoreSettingsRepository(store)

        assertEquals(AppSettings(haptics = false), repository.settings.first())

        repository.setSound(false)
        val stored =
            store.data
                .first()
                .asMap()
                .mapKeys { (key, _) -> key.name }
        assertEquals(false, stored["shake_to_roll"])
    }

    @Test
    fun `haptics and sound are on until somebody turns them off`() = runTest {
        // A fresh install has neither key, and reading an absent boolean as false would ship a silent
        // app to everybody who had never opened Settings.
        val repository = DataStoreSettingsRepository(dataStore(this))

        assertEquals(true, repository.settings.first().haptics)
        assertEquals(true, repository.settings.first().sound)

        repository.setHaptics(false)
        assertEquals(false, repository.settings.first().haptics)
        assertEquals("turning haptics off silenced the sound too", true, repository.settings.first().sound)

        repository.setSound(false)
        assertEquals(false, repository.settings.first().sound)
    }

    @Test
    fun `the debugging tools are off until somebody turns them on`() = runTest {
        // Absent means off, which is the opposite of the haptics and the sound
        // above — and right for the same reason those are on: it is
        // what a fresh install should be (`openspec/specs/debug-tooling/design.adoc`,
        // "Debug tooling").
        val repository = DataStoreSettingsRepository(dataStore(this))

        assertEquals(false, repository.settings.first().developerTools)

        repository.setDeveloperTools(true)
        assertEquals(true, repository.settings.first().developerTools)

        repository.setDeveloperTools(false)
        assertEquals(false, repository.settings.first().developerTools)
    }

    @Test
    fun `the default rounding comes back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))

        repository.setRounding(Rounding.Nearest)

        assertEquals(Rounding.Nearest, repository.settings.first().rounding)
    }

    @Test
    fun `how far the table leans comes back`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore(this))

        assertEquals(TableView.StraightDown, repository.settings.first().tableView)

        repository.setTableView(TableView.Angled)
        assertEquals(TableView.Angled, repository.settings.first().tableView)

        repository.setTableView(TableView.StraightDown)
        assertEquals(TableView.StraightDown, repository.settings.first().tableView)
    }

    @Test
    fun `two settings changed one after the other both survive`() = runTest {
        // The whole reason `update` reads and writes together: a write that only
        // knew about its own field would drop the other.
        val repository = DataStoreSettingsRepository(dataStore(this))

        repository.setAppearance(Appearance.Light)
        repository.setRounding(Rounding.Up)

        val settings = repository.settings.first()
        assertEquals(Appearance.Light, settings.appearance)
        assertEquals(Rounding.Up, settings.rounding)
    }

    @Test
    fun `a stored value this version does not know falls back rather than throwing`() = runTest {
        // A preferences file written by a newer version, or edited by hand.
        val store = dataStore(this)
        store.edit { preferences ->
            preferences[stringPreferencesKey("appearance")] = "sepia"
            preferences[stringPreferencesKey("rounding")] = "sideways"
            preferences[stringPreferencesKey("table_view")] = "isometric"
        }

        val settings = DataStoreSettingsRepository(store).settings.first()
        assertEquals(Appearance.System, settings.appearance)
        assertEquals(Rounding.Default, settings.rounding)
        assertEquals(TableView.Default, settings.tableView)
    }

    private suspend fun settingsOf(repository: DataStoreSettingsRepository) = repository.settings.first()

    /** What is on disk, by key name. */
    private suspend fun stored(store: DataStore<Preferences>): Map<String, Any> = store.data
        .first()
        .asMap()
        .mapKeys { (key, _) -> key.name }
}
