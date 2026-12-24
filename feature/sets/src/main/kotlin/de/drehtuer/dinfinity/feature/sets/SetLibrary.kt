package de.drehtuer.dinfinity.feature.sets

import de.drehtuer.dinfinity.core.model.DiceSet
import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.notation.DiceCatalog
import de.drehtuer.dinfinity.data.InstalledSetRepository
import de.drehtuer.dinfinity.designer.ExportResult
import de.drehtuer.dinfinity.designer.PersonalSets
import de.drehtuer.dinfinity.designer.SetLicense
import de.drehtuer.dinfinity.dicesets.install.InstalledPackage
import de.drehtuer.dinfinity.dicesets.install.InstalledSets
import de.drehtuer.dinfinity.dicesets.install.PackageInstaller
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * The dice sets, as a screen wants them (`openspec/specs/dice-set-format/design.adoc`).
 *
 * **The one place the two halves are joined.** [InstalledSets] says what is on
 * disk and whether it still validates; [InstalledSetRepository] says what the
 * player has switched off. Neither knows about the other, and the rule that
 * relates them — a package with no row is enabled — is written here once
 * rather than in every screen that needs a list.
 *
 * The bundled set is handed in rather than reached for, so `feature/sets` never
 * learns that `dicesets:builtin` exists. It is the only set with no folder, and
 * every path that would touch one refuses it first.
 *
 * Reading means validating every package: TOML parsing and image headers over
 * real files. That is [io]'s job and not the caller's to remember, which is why
 * the dispatcher lives here and not in the presenters
 * (`docs/architecture.adoc`, "Threading"). It has no default: which thread the
 * disk is touched on is a wiring decision, and it belongs where the other
 * wiring decisions are rather than hidden in a parameter list.
 *
 * Seven collaborators, and each of them is one of the things this exists to
 * join: the bundled set, the folder, the registry, the dispatcher, the
 * installer, the default and the drawings. Grouping any of them into a holder
 * would be a type whose only purpose is to make a counter smaller, so the
 * warning is suppressed rather than designed around.
 */
@Suppress("LongParameterList")
class SetLibrary(
    private val bundled: DiceSet,
    private val installed: InstalledSets,
    private val registry: InstalledSetRepository,
    private val io: CoroutineDispatcher,
    private val installer: PackageInstaller,
    private val defaultSetId: () -> String,
    /**
     * The personal packages, built from the drawings on the phone: "My dice"
     * and every set somebody named (`openspec/specs/face-designer/design.adoc`; design `8c`;
     * `docs/architecture.adoc`, decision 79).
     *
     * Here because this is already the place where "what is on disk" is
     * answered, and each of them is a folder in the same `dicesets/` as
     * everything else — so the one thing that has to happen is that they are
     * written *before* the folder is read. Every other screen then sees ordinary
     * packages and needs to know nothing about drawings.
     *
     * Null for a library with no designer behind it, which is what the tests and
     * a bundled-only install are.
     */
    private val personal: PersonalSets? = null,
) {
    /**
     * The sets whose dice may be handed out: the bundled one, and every
     * installed package that is **on and valid**.
     *
     * The same question [SetRow.usable] answers for a row, because a set the
     * player switched off and a set that stopped validating are both sets whose
     * dice must not be offered.
     *
     * Rebuilt by [all], and only by [all]. Reading the folder and deciding what
     * a `d20` means are the same facts, and keeping them apart is how a set
     * comes to be listed as installed and still not roll.
     *
     * Starts as the bundled set alone: that is what is true before anything has
     * been read, and it is the floor everything falls back to in any case.
     */
    @Volatile
    private var usable: List<DiceSet> = listOf(bundled)

    private val revisions = MutableStateFlow(0)

    /**
     * Counts up each time [all] finds a different list of usable sets, so a
     * screen that was opened before the folder was read — the roll screen, on
     * every cold start — can take up the new [catalogue] rather than keep the
     * bundled set it opened with.
     */
    val changes: StateFlow<Int> = revisions.asStateFlow()

    /**
     * Which set plain notation reaches for first (`openspec/specs/dice-notation/design.adoc`;
     * design `6a`).
     *
     * The setting [catalogue] is built from, said out loud so a row can be
     * badged with it. It is asked rather than cached for the reason the
     * catalogue is built on the way out: it is a setting somebody changes on
     * another screen without touching a folder.
     */
    val defaultId: String get() = defaultSetId()

    /**
     * What a formula resolves against (`openspec/specs/dice-notation/design.adoc`).
     *
     * Built on the way out rather than cached, because it has two inputs that
     * change at different times: which packages are on disk, which only [all]
     * knows, and which of them is the *default*, which is a setting somebody can
     * change on another screen without touching a folder.
     *
     * **A default that is not installed is not a default.** A set can be removed
     * or switched off while it is still named in the settings, and
     * `DiceCatalog.of` refuses a default it cannot find — rightly, since a
     * catalogue pointing at a set nobody has is a catalogue that cannot resolve
     * `d20`. So the bundled set stands in, and the setting is left alone: a set
     * switched off for an evening should still be the default when it comes back.
     */
    val catalogue: DiceCatalog
        get() {
            val sets = usable
            val wanted = defaultSetId()
            val default = if (sets.any { it.id == wanted }) wanted else DiceSet.BUILTIN_ID
            return DiceCatalog.of(sets, default)
        }

    /**
     * Every set, the bundled one first and the rest by name.
     *
     * By name rather than by id, because the name is what a row shows: two sets
     * whose folders sort one way and whose names sort the other would read as an
     * unsorted list.
     *
     * Reading is also when the registry is reconciled with the disk — the only
     * moment both are in hand. A row about a folder that has gone would switch a
     * *new* package off the moment somebody installed one under the same id.
     */
    suspend fun all(): List<SetRow> {
        val (packages, ours) =
            withContext(io) {
                personal?.bringUpToDate()
                installed.scan() to ours()
            }
        registry.keepOnly(packages.map(InstalledPackage::id))
        val off = registry.disabled()
        val rows =
            listOf(SetRow.bundled(bundled)) +
                packages
                    .map { pack -> SetRow.of(pack, enabled = pack.id !in off, madeHere = pack.id in ours) }
                    .sortedBy { it.name.lowercase() }
        val nowUsable = rows.filter(SetRow::usable).mapNotNull(SetRow::set).distinctBy(DiceSet::id)
        if (nowUsable != usable) {
            usable = nowUsable
            revisions.update { it + 1 }
        }
        return rows
    }

    /**
     * Installs the package in [archive], or leaves the phone exactly as it was
     * (`openspec/specs/dice-set-install/design.adoc`, "Installing from a URL or file"; design `1t`).
     *
     * Nothing here decides whether the package is any good. [PackageInstaller]
     * fetches into a temporary folder, extracts into another, validates *there*,
     * and only then moves the folder into place — so there is no partially
     * installed state to recover from and nothing for this layer to undo.
     *
     * A package that installs under an id already present replaces it, and says
     * so. That is an update, and it is the same operation.
     */
    suspend fun install(archive: File): PackageInstaller.Result = withContext(io) { installer.installFrom(archive) }

    /** The one set called [id], or null when nothing is installed under that name. */
    suspend fun one(id: String): SetRow? {
        if (id == bundled.id) return SetRow.bundled(bundled)
        val (pack, ours) =
            withContext(io) {
                personal?.bringUpToDate()
                installed.find(id) to ours()
            }
        if (pack == null) return null
        return SetRow.of(pack, enabled = pack.id !in registry.disabled(), madeHere = pack.id in ours)
    }

    /** The ids of the sets this phone built, or none for a library with no designer behind it. */
    private fun ours(): Set<String> = personal?.ids().orEmpty()

    /**
     * The personal package [id] as a zip, under the licence its author chose
     * (design `8c`).
     *
     * It goes through the validator on the way out, like every other package —
     * a set the app itself wrote is not a privileged path, and a package that
     * does not validate is a bug caught here rather than an install failure on
     * somebody else's phone (`openspec/specs/dice-set-validation/design.adoc`, "Validation").
     *
     * The licence is written into the installed folder as well as into the file,
     * so the details screen goes on saying what was chosen after the share sheet
     * has closed.
     */
    suspend fun exportPersonal(id: String, license: SetLicense): ExportResult =
        withContext(io) { personal?.find(id)?.export(license) ?: ExportResult.Empty }

    /**
     * What the dice of the personal set [id] are made of — weight, translucency and size
     * (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person sets
     * them").
     *
     * Null for a library with no designer behind it, and that is not the same
     * as the defaults: there is nowhere to write a change to, so the details
     * screen shows the figures a package declares and offers no steppers, which
     * is what it does for everybody else's sets too.
     */
    suspend fun personalPhysical(id: String): DieMaterial? = withContext(io) { personal?.find(id)?.physical() }

    /**
     * Sets them.
     *
     * It writes the *record*, not the folder. The package is built from the
     * records whenever it is read ([all], [one]), so the next reading is what
     * puts the new weight into `dicesets/<id>/diceset.toml` — the same path a
     * newly drawn face takes, and the reason there is nothing here to keep in
     * step by hand.
     */
    suspend fun setPersonalPhysical(id: String, material: DieMaterial) {
        withContext(io) { personal?.find(id)?.setPhysical(material) }
    }

    /**
     * Switches a set on or off.
     *
     * The folder is untouched, and so is every statistic recorded against the
     * set's dice. That is what makes it the reversible one of the two things a
     * player can do to a set.
     */
    suspend fun setEnabled(row: SetRow, enabled: Boolean) {
        if (row.bundled) return
        registry.setEnabled(row.id, enabled)
    }

    /**
     * Takes a set off the phone: the folder, then the registry row.
     *
     * The folder first, because a row about a folder that is still there is a
     * set the player was told had gone and has not; the other order leaves a row
     * that the next reading prunes anyway.
     *
     * Statistics are kept. They are keyed by set id and die id rather than by
     * anything on disk, so the rolls this set made last week stay the player's
     * (`openspec/specs/statistics/design.adoc`).
     */
    suspend fun remove(row: SetRow) {
        if (row.bundled) return
        withContext(io) {
            // A named personal set takes its records with it, or the next reading
            // would build it straight back (`PersonalSets.forget`).
            personal?.forget(row.id)
            installed.remove(row.id)
        }
        registry.forget(row.id)
    }
}
