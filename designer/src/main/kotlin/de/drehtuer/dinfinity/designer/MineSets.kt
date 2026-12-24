package de.drehtuer.dinfinity.designer

import de.drehtuer.dinfinity.core.model.Die
import de.drehtuer.dinfinity.core.model.DieMaterial
import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.dicesets.format.DiceSetValidator
import de.drehtuer.dinfinity.dicesets.format.PackageFiles
import de.drehtuer.dinfinity.dicesets.format.ValidationMessage
import de.drehtuer.dinfinity.dicesets.format.ValidationResult
import java.io.File

/** A file on its way out of the app, which is a name and some bytes. */
class PackageFile(val name: String, val bytes: ByteArray)

/** What came of asking for the personal package as a file (design `8c`). */
sealed interface ExportResult {
    /** Here it is. What happens to it next is the share sheet's business. */
    class Ready(val file: PackageFile) : ExportResult

    /**
     * The package the app itself built does not validate.
     *
     * It should be impossible, and it is reported as a report rather than
     * swallowed precisely because of that: a drawing that produces an invalid
     * set is a bug, and the person looking at it can read the lines and say
     * which one.
     */
    data class Rejected(val report: List<ValidationMessage>) : ExportResult

    /** Nothing has been drawn, so there is no set to export. */
    data object Empty : ExportResult
}

/**
 * What came of making a table out of a photograph
 * (`openspec/specs/tables/design.adoc`, "Your own photo").
 *
 * Every refusal is a *reason*, never a silent nothing: the photo was chosen on
 * purpose and the player is owed an answer. [Rejected] carries the validator's
 * own report, because a photo is written into the personal package and the
 * package is then checked exactly as a downloaded one is — so the lines that
 * come back are the lines a failed install would show.
 */
sealed interface PhotoResult {
    /** It is in the package, and this is the look the picker will list. */
    data class Added(val look: TableLook) : PhotoResult

    /** The package the photo would have made does not validate, and here is why. */
    data class Rejected(val report: List<ValidationMessage>) : PhotoResult

    /** [PhotoTable.MAX_PHOTOS] are already kept; one has to go before another fits. */
    data class NoRoom(val kept: Int) : PhotoResult

    /** There is no name to call it by. */
    data object Unnamed : PhotoResult

    /** The disk would not take it, and nothing was left behind. */
    data object NotWritten : PhotoResult
}

/**
 * A personal set: "My dice" (`openspec/specs/face-designer/design.adoc`, "Flow", step 5;
 * design option `8c`), or one somebody named in the face designer, which is
 * the same class on records of its own ([PersonalSets];
 * `docs/architecture.adoc`, decision 79).
 *
 * It is an ordinary installed package in an ordinary folder, built from the
 * drawings on the phone. Everything that reads dice sets therefore reads it
 * without knowing it is special: the sets list shows it, the details screen
 * shows what is in it, notation resolves `mine:d20`, and removing it is the
 * same tap as removing anybody else's package.
 *
 * **It is built, not accumulated.** The drafts are the record; the folder is a
 * view of them. So there is nothing to keep in step by hand and no way for the
 * two to disagree — a drawing deleted is a die gone from the package at the
 * next reading.
 *
 * @param drafts the drawings, which are what the package is made of.
 * @param root the app's `dicesets/` folder.
 * @param painter the one part of this that needs a device.
 * @param dice every die a draft may name, from the installed catalogue. A
 *   draft stores its die by id rather than carrying a copy, so this is how one
 *   is turned back into a die; a draft whose die is not installed is not in
 *   the package, and its file is kept (`openspec/specs/face-designer/design.adoc`).
 * @param author what to write in the `author` field, or null for none.
 * There are three records and each of them has a way in and a way out, which
 * is what carries this class past detekt's count: the functions are a package
 * being built, a photo being added or forgotten, an export, and the three
 * numbers being read and set. Grouping any of them behind a type would be a
 * type whose only purpose is to make a counter smaller.
 *
 * @param photos the photographs somebody has made tables of. The second record
 *   this package is built from, beside the drafts, and kept apart from the
 *   folder for the same reason they are: the package is a view of both
 *   (`openspec/specs/tables/design.adoc`, "Your own photo").
 * @param physical what the dice are made of — weight, translucency and size,
 *   as the steppers on the details screen set them. The third record, kept
 *   apart from the folder for exactly the reason the other two are: a number
 *   written only into `dicesets/mine/diceset.toml` would be rewritten away by
 *   the next stroke somebody drew (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency
 *   and size, as a person sets them").
 * @param id which personal set this is. [MinePackage.ID] — "My dice", whose
 *   records are where they have always been — unless [PersonalSets] made it
 *   for a set somebody named (`docs/architecture.adoc`, decision 79).
 * @param name what the set is called on the sets screen and in the sheet.
 * @param keepEmpty true for a set somebody made on purpose: its package is
 *   written even with nothing in it, so it is on the list, in the picker and
 *   in notation the moment it is named. "My dice" is false — a phone nobody
 *   has drawn on has no `mine`, as it never has.
 */
@Suppress("LongParameterList", "TooManyFunctions")
class MineSets(
    private val drafts: DraftStore,
    internal val root: File,
    private val painter: AtlasPainter,
    private val dice: () -> List<Die>,
    private val photos: PhotoStore,
    private val physical: Physicals = Physicals.NONE,
    private val author: () -> String? = { null },
    val id: String = MinePackage.ID,
    val name: String = MinePackage.NAME,
    private val keepEmpty: Boolean = false,
) {
    /**
     * The stamp of the drawings the folder was last built from.
     *
     * In memory rather than on disk, so the first reading in a sitting always
     * rebuilds. That is not laziness: a folder left by an older version of the
     * app was written by a different exporter, and the cheapest way to be sure
     * it says what this version would say is to write it again.
     */
    private var builtFrom: Long = UNBUILT

    /**
     * Where the package goes, and the rule that a half-written one never exists
     * ([PackageFolder]).
     */
    private val into = PackageFolder(root, id)

    /**
     * Writes the personal package if the drawings have moved on since it was
     * last written.
     *
     * Called before the sets folder is read, because that is the moment the
     * answer matters and the only moment it is worth paying for: rasterising
     * every drawn face is far too much to do after every stroke, and a package
     * rebuilt when nobody is looking at the list is a package rebuilt for
     * nobody.
     */
    fun bringUpToDate() {
        val stamp = stamp()
        if (stamp == builtFrom) return
        builtFrom = stamp
        val drawings = drawings()
        val pictures = photos.photos()
        if (drawings.isEmpty() && pictures.isEmpty() && !keepEmpty) {
            into.remove()
            return
        }
        // The licence already on disk, so that a choice somebody made survives the
        // next stroke they draw. A rebuild that reset it to "unspecified" would
        // un-answer a question they had answered.
        build(drawings, pictures, licenseOnDisk() ?: SetLicense.UNSPECIFIED)
    }

    /**
     * Makes a table out of a photograph that has already been cut down to size
     * ([PhotoScaling]), or says why it could not.
     *
     * The order is the whole of it, and it is the order an install follows. The
     * picture is written to the store, the *whole* personal package is rebuilt
     * from the drawings and every photo including this one, and that package goes
     * through `DiceSetValidator` — the same validator, with no argument to say
     * the app wrote it. Only a package that comes back valid is installed.
     *
     * A package that does not validate takes the photo back out of the store
     * again, so a refusal leaves the phone exactly as it was. That matters more
     * here than anywhere else in this class: the store is the record the package
     * is rebuilt from, so a photo left behind after a refusal would make *every
     * later* rebuild fail, taking the drawn dice down with it.
     */
    fun addPhoto(name: String, image: ByteArray): PhotoResult {
        val called = PhotoTable.nameOf(name)
        if (called.isEmpty()) return PhotoResult.Unnamed
        if (!photos.hasRoom()) return PhotoResult.NoRoom(photos.limit)
        val id = PhotoTable.idOf(called, photos.ids())
        val stored = photos.add(TablePhoto(id = id, name = called, image = image))
        return if (stored) installed(id, called) else PhotoResult.NotWritten
    }

    /**
     * Takes a photo table off the phone.
     *
     * The picture goes and the package is rebuilt without it, which is what
     * makes this the same operation as deleting a drawing: there is one record,
     * and the folder follows it.
     */
    fun removePhoto(id: String) {
        if (id !in photos.ids()) return
        photos.forget(id)
        bringUpToDate()
    }

    /** The package [id] would make, validated and installed, or the reason it was not. */
    private fun installed(id: String, called: String): PhotoResult {
        val files = files(drawings(), photos.photos(), licenseOnDisk() ?: SetLicense.UNSPECIFIED)
        val checked = DiceSetValidator.validate(PackageFiles.of(files))
        if (checked is ValidationResult.Rejected) {
            photos.forget(id)
            return PhotoResult.Rejected(checked.messages)
        }
        if (!into.install(files)) {
            photos.forget(id)
            return PhotoResult.NotWritten
        }
        builtFrom = stamp()
        // The look as the validator read it, which is the one the picker lists —
        // and the one that knows which package its picture is in.
        val read = (checked as? ValidationResult.Valid)?.set?.table(id)
        return PhotoResult.Added(read ?: PhotoTable.lookOf(id, called))
    }

    /**
     * One number over all three records.
     *
     * Multiplied rather than added, so that a stroke drawn and a photo deleted
     * in the same moment cannot cancel each other out into "nothing changed".
     */
    private fun stamp(): Long = (drafts.stamp() * STAMP_MIX + photos.stamp()) * STAMP_MIX + physical.stamp()

    /**
     * The personal package as a zip, under [license] (design `8c`).
     *
     * The licence is not a decoration on the way out: it is written into the
     * `diceset.toml` inside the archive, and the same files are written back to
     * the installed folder, so what the author chose is what the sets screen
     * says afterwards and what the next person to install it reads.
     *
     * Validated before it is offered, like every other package
     * (`openspec/specs/dice-set-validation/design.adoc`, "Validation").
     */
    fun export(license: SetLicense): ExportResult {
        val drawings = drawings()
        val pictures = photos.photos()
        if (drawings.isEmpty() && pictures.isEmpty()) return ExportResult.Empty
        val files = files(drawings, pictures, license.id)
        return when (val checked = DiceSetValidator.validate(PackageFiles.of(files))) {
            is ValidationResult.Rejected -> ExportResult.Rejected(checked.messages)
            is ValidationResult.Valid -> {
                // The folder says the same thing as the file that just left, which is
                // what makes the licence stick.
                into.install(files)
                builtFrom = stamp()
                ExportResult.Ready(PackageFile(name = MinePackage.fileNameOf(id), bytes = PackageZip.of(files)))
            }
        }
    }

    /** Every drawing that has something on it, as a draft on the die it was drawn on. */
    private fun drawings(): List<Draft> {
        val known = dice().associateBy(Die::id)
        return drafts
            .known()
            .mapNotNull { id -> known[id] }
            .map(drafts::load)
            .filterNot(Draft::blank)
            .sortedBy { it.die.id }
    }

    /** The licence the installed package declares, or null when there is no package. */
    private fun licenseOnDisk(): String? =
        (DiceSetValidator.validate(PackageFiles.of(into.folder)) as? ValidationResult.Valid)?.set?.license

    /** Builds and installs, or leaves what is there alone. */
    private fun build(drawings: List<Draft>, pictures: List<TablePhoto>, license: String) {
        val files = files(drawings, pictures, license)
        if (DiceSetValidator.validate(PackageFiles.of(files)) is ValidationResult.Valid) into.install(files)
    }

    /** The package's files, from all three records at once. */
    private fun files(drawings: List<Draft>, pictures: List<TablePhoto>, license: String): Map<String, ByteArray> =
        MinePackage.of(drawings, license, author(), painter, pictures, physical.material(), id = id, name = name)

    /**
     * Writes [draft] into this set's own record, where it waits for the next
     * reading to build it into the package.
     *
     * For "My dice" that record is the designer's drafts folder, so this is the
     * write the canvas makes anyway; for a named set it is that set's copy of
     * the drawing (`openspec/specs/face-designer/design.adoc`, "Save to set").
     */
    fun keep(draft: Draft) {
        drafts.save(draft)
    }

    /** True when this set has a drawing in its record — what tells "nothing drawn" from "not written". */
    fun drawn(): Boolean = drafts.known().isNotEmpty()

    /**
     * The set made by [PersonalSets] for the name somebody typed, with its
     * records in [records] and its package beside this one's.
     *
     * Here rather than in [PersonalSets] because everything a personal set needs
     * apart from its records — where packages go, the painter, the dice a draft
     * may name, the author — is already in hand, and is the same for every one
     * of them.
     */
    internal fun sibling(id: String, name: String, records: File): MineSets = MineSets(
        drafts = DraftStore(File(records, DraftStore.DIRECTORY)),
        root = root,
        painter = painter,
        dice = dice,
        photos = PhotoStore(File(records, PhotoStore.DIRECTORY)),
        physical = PhysicalStore(File(records, PersonalSets.PHYSICAL_FILE)),
        author = author,
        id = id,
        name = name,
        keepEmpty = true,
    )

    /**
     * The files an empty package of [id] called [name] would be, for checking a
     * new set's name with the validator before anything is written.
     */
    internal fun emptyPackageOf(id: String, name: String): Map<String, ByteArray> =
        MinePackage.of(emptyList(), SetLicense.UNSPECIFIED, author(), painter, id = id, name = name)

    /** Takes the package off the disk. For a named set being removed; never "My dice"'s records. */
    internal fun removePackage() {
        into.remove()
    }

    /**
     * What the dice are made of, as the details screen shows and sets it
     * (`openspec/specs/dice-set-format/design.adoc`, "Weight, translucency and size, as a person sets
     * them").
     *
     * Reading goes to the record rather than to the folder, because the record
     * is what the folder is built from; writing only touches the record, and the
     * package catches up at the next reading like every other change to a
     * drawing does.
     */
    fun physical(): DieMaterial = physical.material()

    /** Sets what the dice are made of. The package is rebuilt when it is next read. */
    fun setPhysical(material: DieMaterial) {
        physical.set(material)
    }

    private companion object {
        /** No reading of the drafts can produce this, so the first one always rebuilds. */
        const val UNBUILT = -1L

        /** An odd multiplier, so two records' changes cannot cancel out. */
        const val STAMP_MIX = 31L
    }
}
