package de.drehtuer.dinfinity

import android.app.Application
import de.drehtuer.dinfinity.core.model.AppSettings
import de.drehtuer.dinfinity.core.model.DiceSet
import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.TablePin
import de.drehtuer.dinfinity.data.CollectionImporter
import de.drehtuer.dinfinity.data.DieStatisticsRepository
import de.drehtuer.dinfinity.data.HistoryRepository
import de.drehtuer.dinfinity.data.InstalledSetRepository
import de.drehtuer.dinfinity.data.RollRecording
import de.drehtuer.dinfinity.data.SavedRollGroupRepository
import de.drehtuer.dinfinity.data.SavedRollLibrary
import de.drehtuer.dinfinity.data.SavedRollRepository
import de.drehtuer.dinfinity.data.SessionRepository
import de.drehtuer.dinfinity.data.SettingsRepository
import de.drehtuer.dinfinity.data.SettingsStorage
import de.drehtuer.dinfinity.data.StatisticsRepository
import de.drehtuer.dinfinity.data.db.DInfinityDatabase
import de.drehtuer.dinfinity.designer.BitmapAtlas
import de.drehtuer.dinfinity.designer.BitmapPhoto
import de.drehtuer.dinfinity.designer.DraftStore
import de.drehtuer.dinfinity.designer.Drafts
import de.drehtuer.dinfinity.designer.MineSets
import de.drehtuer.dinfinity.designer.PersonalSets
import de.drehtuer.dinfinity.designer.PhotoStore
import de.drehtuer.dinfinity.designer.PhysicalStore
import de.drehtuer.dinfinity.dicesets.builtin.BuiltinDiceSet
import de.drehtuer.dinfinity.dicesets.builtin.SampleSets
import de.drehtuer.dinfinity.dicesets.install.InstalledArtwork
import de.drehtuer.dinfinity.dicesets.install.InstalledPackage
import de.drehtuer.dinfinity.dicesets.install.InstalledSets
import de.drehtuer.dinfinity.dicesets.install.PackageInstaller
import de.drehtuer.dinfinity.dicesets.install.PreinstalledSets
import de.drehtuer.dinfinity.feature.sets.SetLibrary
import de.drehtuer.dinfinity.simulation.api.DeveloperLog
import de.drehtuer.dinfinity.simulation.api.DeveloperNotes
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Holds the few things that outlive an activity.
 *
 * Fields on the Application rather than a dependency-injection framework: a
 * handful of things hang off it, each built once and lazily. The list is
 * growing, and `openspec/changes/` says when it becomes a real container — the
 * point is a judgement about honesty, not a count.
 */
class DInfinityApplication : Application() {
    val settingsRepository: SettingsRepository by lazy { SettingsStorage.create(this) }

    /**
     * The one database file, opened once.
     *
     * On the application rather than per screen because it is a file: two
     * screens opening it separately would be two connections to the same
     * SQLite database, and Room's own advice is one instance for the process.
     */
    val database: DInfinityDatabase by lazy { DInfinityDatabase.open(this) }

    /** The saved rolls (`openspec/specs/dice-notation/design.adoc`). */
    val savedRolls: SavedRollRepository by lazy { SavedRollRepository(database) }

    /**
     * The folders they live in.
     *
     * Apart from [savedRolls] rather than beside it: the two grew at different
     * rates and one class had reached the size detekt allows (`openspec/changes/`,
     * 4.3). A screen that needs both takes both.
     */
    val savedRollGroups: SavedRollGroupRepository by lazy { SavedRollGroupRepository(database) }

    /** The two of them together, which is what a screen about saved rolls takes. */
    val savedRollLibrary: SavedRollLibrary by lazy { SavedRollLibrary(savedRolls, savedRollGroups) }

    /**
     * Taking a collection of saved rolls in.
     *
     * Its own thing rather than a method on [savedRolls], because importing is a
     * transaction with a refusal in front of it rather than a repository
     * operation (`docs/architecture.adoc`, decision 15).
     */
    val collectionImporter: CollectionImporter by lazy { CollectionImporter(database) }

    /** Statistics and history, written in one transaction per roll. */
    val statistics: StatisticsRepository by lazy { StatisticsRepository(database) }

    /**
     * What turns a finished throw into rows (`openspec/specs/statistics/design.adoc`).
     *
     * The active session is read per roll rather than captured, because it is a
     * preference and a preference changes while the app is running: a recorder
     * that took it once would file an evening's rolls under whichever session
     * was current when the roll screen opened.
     *
     * And checked against the sessions there actually are, because a preference
     * outlives the thing it names — a session deleted while some other screen
     * was in front would otherwise leave every throw filed under an id that is
     * not there.
     */
    val recording: RollRecording by lazy {
        RollRecording(statistics, sessions = sessions, sessionOf = { activeSession })
    }

    /**
     * The session new rolls are filed under, as last read from the settings.
     *
     * A field written from the activity rather than a flow collected here: the
     * application has no scope of its own to collect on, and the one thing that
     * reads it is called from a thread that cannot suspend.
     */
    @Volatile
    var activeSession: String = AppSettings.DEFAULT_SESSION_ID

    /**
     * The set plain notation resolves against first
     * (`openspec/specs/dice-set-format/design.adoc`, design `6a`).
     *
     * A field for the same reason [activeSession] is one: it is a preference,
     * and what reads it is `SetLibrary` building a catalogue rather than a
     * composable that could collect a flow. The activity keeps it in step.
     */
    @Volatile
    var defaultSet: String = DiceSet.BUILTIN_ID

    /** Past rolls, to read. Apart from the one that writes them, and smaller. */
    val history: HistoryRepository by lazy { HistoryRepository(database) }

    /** What every die has done, to read. */
    val dieStatistics: DieStatisticsRepository by lazy { DieStatisticsRepository(database) }

    /** The buckets statistics are filtered by (`openspec/specs/statistics/design.adoc`). */
    val sessions: SessionRepository by lazy { SessionRepository(database) }

    /**
     * What the developer toggle remembers while the app runs: the anomalies,
     * which should never have any, and the last throw, which replays it
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * Held here rather than per visit because both outlive the roll screen, and
     * **in memory rather than in the database** because it carries seeds: a
     * stored seed is a replay waiting to be written into a screen a player can
     * reach, which decision 13 exists to prevent (`docs/architecture.adoc`).
     *
     * It is filled whatever the toggle says, because the toggle is read when the
     * roll screen opens and an anomaly is worth having from the throw *before*
     * somebody went looking. It is only ever read from the developer screen.
     */
    val developerLog: DeveloperLog by lazy { DeveloperNotes() }

    /** The roll screen's engine and catalogue, named in one place (`RollWiring`). */
    val rolls: RollWiring by lazy {
        // Both named, and the trailing lambda given up deliberately: `catalogue`
        // used to be last, so `RollWiring(this, recording) { ... }` bound to it.
        // Adding a parameter after it would have moved that lambda silently onto
        // the new one.
        RollWiring(
            context = this,
            recording = recording,
            catalogue = { setLibrary.catalogue },
            chosenTable = { chosenTable },
            developer = developerLog,
            artwork = DieArtwork(stamped = artwork::stamp, read = artwork::read),
        )
    }

    /**
     * A die's artwork and a table's pictures, read out of the package they came
     * in (`openspec/specs/dice-set-format/design.adoc`, "Textures").
     *
     * Here rather than in [RollWiring] because it is made of [packages], which
     * is this class's one Android-shaped fact — where `dicesets/` is — and
     * because the face designer writes into the same folder, so "My dice" is
     * found by exactly the same scan as anything downloaded.
     */
    private val artwork: InstalledArtwork by lazy {
        // The bundled package is never put on disk, so its pictures — the felt and
        // the oak — are read from the files it was validated from
        // (`openspec/specs/tables/design.adoc`, "Textures").
        InstalledArtwork(
            installed = packages,
            bundled = InstalledArtwork.BundledPackage(BuiltinDiceSet.set, BuiltinDiceSet.files()),
        )
    }

    /**
     * The table look the player chose, as last read from the settings.
     *
     * A field for the reason [activeSession] and [defaultSet] are fields: it is
     * a preference, and what reads it is `RollWiring` building a tray rather
     * than a composable that could collect a flow. The activity keeps it in
     * step.
     */
    @Volatile
    var chosenTable: TablePin? = null

    /** Which sets the player has switched off (`openspec/specs/dice-set-format/design.adoc`, design `5a`). */
    val installedSets: InstalledSetRepository by lazy { InstalledSetRepository(database) }

    /**
     * The packages on disk (`docs/architecture.adoc`, "Storage layout").
     *
     * `filesDir/dicesets/` is named here and nowhere else: every module below
     * takes the folder as a parameter, because which directory it is is the one
     * Android-shaped fact about it.
     */
    val packages: InstalledSets by lazy { InstalledSets(File(filesDir, DICE_SETS_FOLDER)) }

    /**
     * The two joined, which is what a screen asks for (`SetLibrary`).
     *
     * The bundled set is handed in here, so `feature/sets` never learns that
     * `dicesets:builtin` exists.
     */
    val setLibrary: SetLibrary by lazy {
        SetLibrary(
            bundled = BuiltinDiceSet.set,
            installed = packages,
            registry = installedSets,
            io = Dispatchers.IO,
            installer = PackageInstaller(File(filesDir, DICE_SETS_FOLDER)),
            defaultSetId = { defaultSet },
            personal = personalSets,
        )
    }

    /**
     * Every personal set: "My dice" and every set somebody named in the face
     * designer (`docs/architecture.adoc`, decision 79).
     *
     * "My dice" keeps the records it has always had — `drafts/`,
     * `table-photos/`, `mine-physical.txt` — and a named set keeps its own under
     * `personal-sets/<id>/`, which an install that never names a set never
     * creates. Nothing moves, so nothing on the disk can be lost by an update.
     */
    val personalSets: PersonalSets by lazy {
        PersonalSets(mine = mineSets, records = File(filesDir, PersonalSets.DIRECTORY))
    }

    /**
     * "My dice": the drawings on this phone, as an installed package
     * (`openspec/specs/face-designer/design.adoc`; design `8c`).
     *
     * Built here because it is the one place that has all four of the things it
     * needs — the drafts folder, the `dicesets/` folder, a device to rasterise on
     * and the catalogue a draft's die id is resolved against — and because each
     * of those is the Android-shaped half of something `designer/` should not
     * have to carry.
     *
     * The dice are read by scanning the folder rather than off [setLibrary]'s
     * catalogue, and that is deliberate: the catalogue is the bundled set alone
     * until the first reading finishes, so a draft drawn on somebody else's d18
     * would be dropped from the package exactly once and then never looked at
     * again. The scan costs nothing in the usual case, because nothing asks for
     * the dice unless a drawing has actually changed.
     */
    val mineSets: MineSets by lazy {
        MineSets(
            drafts = draftStore,
            root = File(filesDir, DICE_SETS_FOLDER),
            painter = BitmapAtlas(),
            dice = { drawableDice() },
            photos = photoStore,
            physical = physicalStore,
        )
    }

    /**
     * What the dice of "My dice" are made of, as the details screen's steppers
     * set them (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person
     * sets them").
     *
     * The third record the personal package is built from, and under the app's
     * own files beside the drafts for the reason the photographs are: everything
     * in `dicesets/` is scanned as a package, and a loose file in it would be
     * listed as a dice set that does not validate.
     */
    private val physicalStore: PhysicalStore by lazy { PhysicalStore(File(filesDir, PhysicalStore.FILE_NAME)) }

    /**
     * The photographs somebody has made tables of (`openspec/specs/tables/design.adoc`, "Your own
     * photo").
     *
     * Under the app's own files beside the drafts, and deliberately **not**
     * inside `dicesets/`: everything in that folder is scanned as a package, so
     * a folder of loose pictures in it would be listed as a dice set that does
     * not validate.
     */
    private val photoStore: PhotoStore by lazy { PhotoStore(File(filesDir, PhotoStore.DIRECTORY)) }

    /**
     * Turning a chosen photograph into a table, joined up (`TablePhotoLibrary`).
     *
     * Here rather than in `ScreenWiring` because it outlives a visit in exactly
     * the way [mineSets] does — it is the personal package with a decoder beside
     * it — and because this is the one place that has all three of the things it
     * needs.
     */
    val tablePhotos: TablePhotoLibrary by lazy {
        TablePhotoLibrary(mine = mineSets, refresh = { setLibrary.all() }, scaler = BitmapPhoto(), io = Dispatchers.IO)
    }

    /**
     * Every die a draft can have been drawn on: the installed packages first and
     * the bundled set behind them.
     *
     * That order is the fallback rule (`openspec/specs/dice-notation/design.adoc`): a set that
     * defines a `d20` is what `d20` means, and the bundled die stands in for
     * anything nobody else defines.
     */
    private fun drawableDice(): List<Die> = (
        packages.scan().filterIsInstance<InstalledPackage.Ready>().map(InstalledPackage.Ready::set) +
            BuiltinDiceSet.set
        )
        .flatMap(DiceSet::dice)
        .distinctBy(Die::id)

    /**
     * Reads what is installed, once, as the process starts.
     *
     * The roll screen is home, so the first formula can be typed a moment after
     * launch — and what a `d20` means depends on which packages are on disk and
     * still validate. Reading it here rather than when the dice-set screen is
     * first opened is the difference between a set that installs and rolls and a
     * set that installs and does nothing until somebody happens to visit a list.
     *
     * On a scope of the application's own, because nothing else here has one and
     * a scan must not hold up `onCreate`. A failure is not fatal: the catalogue
     * starts as the bundled set alone, which is what everything falls back to
     * anyway (`openspec/specs/dice-notation/design.adoc`).
     */
    override fun onCreate() {
        super.onCreate()
        background.launch {
            // Before the first scan, so a fresh install's first catalogue has the
            // sample sets in it. A failure installs fewer of them and is not fatal.
            runCatching { seedSampleSets() }
            runCatching { setLibrary.all() }
        }
    }

    /**
     * Installs the sample sets the app carries ([SampleSets]) on the first
     * launch of this install or update, through the installer a picked file
     * goes through (`openspec/specs/dice-set-install/design.adoc`, "Sets that come installed").
     */
    private fun seedSampleSets() {
        val info = packageManager.getPackageInfo(packageName, 0)
        PreinstalledSets(
            installer = PackageInstaller(File(filesDir, DICE_SETS_FOLDER)),
            record = File(filesDir, PREINSTALLED_RECORD),
            workspace = File(cacheDir, PREINSTALL_WORKSPACE),
        ).seed(
            stamp = "${info.versionName}@${info.lastUpdateTime}",
            archives = SampleSets.ARCHIVES.map { name -> PreinstalledSets.Archive(name) { SampleSets.read(name) } },
            installed = { PreinstalledSets.versionsOf(packages.scan()) },
        )
    }

    /**
     * The designer's drafts, kept under the app's own files
     * (`openspec/specs/face-designer/design.adoc`, "Drawing tools").
     *
     * On the application because the folder is one thing whichever screen is
     * looking at it, and the writes go to [background] so a stroke is never
     * waiting on a disk.
     */
    val drafts: Drafts by lazy { SavedDrafts(draftStore, background) }

    /**
     * The drafts on disk, which three things read: the designer, through
     * [drafts]; the exporter, which builds the personal package out of all of
     * them; and `DrawnSets`, which writes the drawing on the canvas down
     * **before** the package is rebuilt from it.
     *
     * That third reader is why it is not private. [drafts] launches its writes
     * and does not wait for them (`SavedDrafts`), which is right for a stroke
     * and wrong for a save: a package built from the files a moment before the
     * last stroke reached them is a package missing that stroke.
     */
    val draftStore: DraftStore by lazy { DraftStore(File(filesDir, DraftStore.DIRECTORY)) }

    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private companion object {
        const val DICE_SETS_FOLDER = "dicesets"
        const val PREINSTALLED_RECORD = "preinstalled-sets.txt"
        const val PREINSTALL_WORKSPACE = "preinstall"
    }
}
