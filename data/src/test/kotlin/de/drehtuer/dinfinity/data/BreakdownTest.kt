package de.drehtuer.dinfinity.data

import de.drehtuer.dinfinity.core.model.DieNote
import de.drehtuer.dinfinity.core.model.RollResult
import de.drehtuer.dinfinity.core.model.RolledDie
import de.drehtuer.dinfinity.core.model.RolledGroup
import de.drehtuer.dinfinity.core.model.Rounding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A roll's breakdown, as it is stored (`openspec/specs/statistics/design.adoc`, "Storage").
 *
 * The property that matters is not "it round-trips" but **what it carries**: a
 * breakdown means what it meant then, so everything the history screen shows
 * has to be in the text, and nothing may need looking up to draw a past roll.
 */
class BreakdownTest {
    @Test
    fun `a breakdown comes back as it went in`() {
        val read = Breakdown.read(Breakdown.of(fourD6DropLowest())).groups

        assertEquals(1, read.size)
        assertEquals("4d6dl1", read.single().notation)
        assertEquals(listOf(6, 5, 4, 1), read.single().dice.map { it.value })
        assertEquals(15L, read.single().subtotal)
    }

    @Test
    fun `a braced group keeps its braces, and the set it named`() {
        // The heading a history entry draws is the notation as written, so
        // `3{brass:skull-d6}kh1` has to come back as exactly that
        // (`openspec/specs/dice-notation/design.adoc`, "A set's own dice").
        val group =
            RolledGroup(
                id = 0,
                notation = "3{brass:skull-d6}kh1",
                setId = "brass",
                requestedSetId = "brass",
                subtotal = 6,
                dice = listOf(RolledDie(instanceIndex = 0, dieId = "skull-d6", value = 6, label = "☠")),
            )
        val result = RollResult(formula = "3{brass:skull-d6}kh1 + 1", total = 7, groups = listOf(group))

        val read = Breakdown.read(Breakdown.of(result)).groups.single()

        assertEquals("3{brass:skull-d6}kh1", read.notation)
        assertEquals("brass", read.setId)
        assertEquals("skull-d6", read.dice.single().dieId)
    }

    @Test
    fun `a dropped die is kept, not hidden — a player wants to see the 1`() {
        val read = Breakdown.read(Breakdown.of(fourD6DropLowest())).groups.single()

        assertEquals(4, read.dice.size)
        assertEquals(listOf(6, 5, 4), read.kept.map { it.value })
        assertTrue(DieNote.Dropped in read.dice.last().notes)
    }

    @Test
    fun `a natural maximum survives, because the history paints it`() {
        val read = Breakdown.read(Breakdown.of(fourD6DropLowest())).groups.single()

        assertTrue(read.dice.first().naturalMax)
        assertTrue(read.dice.last().naturalMin)
    }

    @Test
    fun `the label a face carried is stored, because the die may be gone tomorrow`() {
        // A die with symbols on it is the case the whole design is for: "☠" cannot
        // be recomputed from the value once the set is uninstalled.
        val result = one(RolledDie(instanceIndex = 0, dieId = "skull", value = 1, label = "☠"))

        assertEquals(
            "☠",
            Breakdown
                .read(Breakdown.of(result))
                .groups
                .single()
                .dice
                .single()
                .label,
        )
    }

    @Test
    fun `a label that is only the value again is not stored twice`() {
        // Fifty rolls a session is a lot of rows to store the same number in twice.
        val result = one(RolledDie(instanceIndex = 0, dieId = "d6", value = 4))

        assertFalse("\"label\"" in Breakdown.of(result))
        assertEquals(
            "4",
            Breakdown
                .read(Breakdown.of(result))
                .groups
                .single()
                .dice
                .single()
                .label,
        )
    }

    @Test
    fun `which set the dice came from is stored, and so is the one that was asked for`() {
        val result =
            RollResult(
                formula = "brass:1d20",
                total = 20,
                groups =
                listOf(
                    RolledGroup(
                        id = 0,
                        notation = "brass:1d20",
                        setId = "builtin",
                        requestedSetId = "brass",
                        dice = listOf(RolledDie(instanceIndex = 0, dieId = "d20", value = 20)),
                        subtotal = 20,
                    ),
                ),
            )

        val read = Breakdown.read(Breakdown.of(result)).groups.single()
        assertEquals("builtin", read.setId)
        assertEquals("brass", read.requestedSetId)
        assertTrue(read.fellBack)
    }

    @Test
    fun `a group that did not fall back does not say so twice`() {
        val read = Breakdown.read(Breakdown.of(fourD6DropLowest())).groups.single()

        assertFalse(read.fellBack)
        assertEquals(read.setId, read.requestedSetId)
    }

    @Test
    fun `the total and the rounding it was computed under are in the text`() {
        val json = Breakdown.of(fourD6DropLowest().copy(rounding = Rounding.Nearest))

        assertTrue("15" in json)
        assertTrue("Nearest" in json)
    }

    @Test
    fun `the seed is never in it`() {
        // Determinism is for tests and bug reports, not a feature: the history has
        // no replay and never shows a seed (decision 13).
        assertFalse("seed" in Breakdown.of(fourD6DropLowest()))
    }

    @Test
    fun `something unreadable comes back empty rather than losing the roll`() {
        // A breakdown written by an older version is still a record of a roll
        // somebody made. The total is in its own column and still draws.
        assertEquals(emptyList<StoredGroup>(), Breakdown.read("not json at all").groups)
        assertEquals(emptyList<StoredGroup>(), Breakdown.read("").groups)
        assertEquals(emptyList<StoredGroup>(), Breakdown.read("""{"groups":"not a list"}""").groups)
    }

    @Test
    fun `a breakdown with a field this version does not know still reads`() {
        val json = """{"total":7,"groups":[{"notation":"1d6","set":"builtin","subtotal":7,"mood":"smug","dice":[]}]}"""

        assertEquals(
            "1d6",
            Breakdown
                .read(json)
                .groups
                .single()
                .notation,
        )
    }

    @Test
    fun `a die with fields missing or garbled reads as far as it can rather than not at all`() {
        // An older version, a hand edit or a truncated write: the group is still a
        // record of dice somebody threw, so every field that cannot be read falls
        // back on its own instead of taking the group — or the roll — with it.
        val json =
            """
      {"groups":[{"notation":"2d6","set":"brass","dice":[
        {"die":"d6","value":"six","max":"yes","notes":["Dropped","Vanished"]},
        {"die":"d6"}
      ]}]}
            """.trimIndent()

        val group = Breakdown.read(json).groups.single()

        assertEquals("a group that never said what it asked for asked for its own set", "brass", group.requestedSetId)
        assertEquals(0L, group.subtotal)
        val (garbled, bare) = group.dice
        assertEquals(0, garbled.value)
        assertEquals("the label is the value again when none was stored", "0", garbled.label)
        assertFalse("a flag that is not a boolean was read as one", garbled.naturalMax)
        assertEquals("a note this version does not know was kept", setOf(DieNote.Dropped), garbled.notes)
        assertEquals(StoredDie(dieId = "d6", value = 0, label = "0"), bare)
    }

    @Test
    fun `a roll's label is written down with it, and only when it has one`() {
        assertTrue("Fireball" in Breakdown.of(fourD6DropLowest().copy(label = "Fireball")))
        assertFalse("\"label\":" in Breakdown.of(RollResult(formula = "4 + 4", total = 8)))
    }

    @Test
    fun `a roll of nothing but arithmetic stores no groups and reads back as none`() {
        val result = RollResult(formula = "4 + 4", total = 8)

        assertEquals(emptyList<StoredGroup>(), Breakdown.read(Breakdown.of(result)).groups)
    }

    @Test
    fun `the numbers a formula added are written down with it`() {
        // Without them a past roll of `4d6dl1 + 4` shows rows adding to fifteen
        // under a total of nineteen (`openspec/specs/dice-notation/design.adoc`, "Evaluation").
        val withFour = fourD6DropLowest().copy(total = 19, adjustments = listOf(4L))

        val read = Breakdown.read(Breakdown.of(withFour))

        assertEquals(listOf(4L), read.adjustments)
        assertEquals(
            "the rows do not add up to the total",
            withFour.total,
            read.groups.sumOf { it.subtotal } + read.adjustments.sum(),
        )
    }

    @Test
    fun `taking away is written down as taking away`() {
        val lessTwo = fourD6DropLowest().copy(total = 13, adjustments = listOf(-2L))

        assertEquals(listOf(-2L), Breakdown.read(Breakdown.of(lessTwo)).adjustments)
    }

    @Test
    fun `a formula that added nothing writes the text it always wrote`() {
        // A roll with no modifiers must not grow a key it does not need — every
        // one of these is a row in a table that holds fifty thousand of them.
        assertFalse(ADJUSTMENTS in Breakdown.of(fourD6DropLowest()))
        assertEquals(emptyList<Long>(), Breakdown.read(Breakdown.of(fourD6DropLowest())).adjustments)
    }

    @Test
    fun `a roll recorded before these were written down has none, and says so by not adding up`() {
        // The honest answer rather than a guess: nobody knows what that roll
        // added, because at the time nothing wrote it down. Inventing the
        // difference would be the app making up a number.
        val before = Breakdown.of(fourD6DropLowest())

        val read = Breakdown.read(before)

        assertEquals(emptyList<Long>(), read.adjustments)
        assertEquals(15L, read.groups.sumOf { it.subtotal } + read.adjustments.sum())
    }

    @Test
    fun `an adjustments field that is not a list of numbers is ignored rather than fatal`() {
        // A breakdown written by something else, or corrupted. The rest of the
        // roll is still a record of a roll somebody made.
        val mangled = """{"total":19,"groups":[],"adjustments":["four",true,7]}"""

        assertEquals(listOf(7L), Breakdown.read(mangled).adjustments)
    }

    @Test
    fun `a breakdown that never listed its groups keeps the numbers it did write down`() {
        assertEquals(
            StoredBreakdown(groups = emptyList(), adjustments = listOf(4L)),
            Breakdown.read("""{"total":4,"adjustments":[4]}"""),
        )
    }

    @Test
    fun `a group that never listed its dice still says what it was and what it came to`() {
        val group = Breakdown.read("""{"groups":[{"notation":"1d6","set":"brass","subtotal":5}]}""").groups.single()

        assertEquals("1d6", group.notation)
        assertEquals(5L, group.subtotal)
        assertEquals(emptyList<StoredDie>(), group.dice)
    }

    @Test
    fun `a group that lost its names keeps its dice, and does not claim to have fallen back`() {
        // Fell back is "the set differs from the one asked for". Two blanks do not
        // differ, and the history must not say a set stood in when nobody knows.
        val group = Breakdown.read("""{"groups":[{"subtotal":5,"dice":[{"value":5}]}]}""").groups.single()

        assertEquals("", group.notation)
        assertEquals("", group.setId)
        assertFalse(group.fellBack)
        assertEquals(StoredDie(dieId = "", value = 5, label = "5"), group.dice.single())
    }

    private companion object {
        /** The key a roll with no modifiers must not grow. */
        const val ADJUSTMENTS = "adjustments"
    }

    private fun fourD6DropLowest() = RollResult(
        formula = "4d6dl1",
        total = 15,
        groups =
        listOf(
            RolledGroup(
                id = 0,
                notation = "4d6dl1",
                setId = "builtin",
                requestedSetId = "builtin",
                subtotal = 15,
                dice =
                listOf(
                    RolledDie(instanceIndex = 0, dieId = "d6", value = 6, naturalMax = true),
                    RolledDie(instanceIndex = 1, dieId = "d6", value = 5),
                    RolledDie(instanceIndex = 2, dieId = "d6", value = 4),
                    RolledDie(
                        instanceIndex = 3,
                        dieId = "d6",
                        value = 1,
                        naturalMin = true,
                        notes = setOf(DieNote.Dropped),
                    ),
                ),
            ),
        ),
    )

    private fun one(die: RolledDie) = RollResult(
        formula = "1d6",
        total = die.value.toLong(),
        groups =
        listOf(
            RolledGroup(
                id = 0,
                notation = "1d6",
                setId = "builtin",
                requestedSetId = "builtin",
                dice = listOf(die),
                subtotal = die.value.toLong(),
            ),
        ),
    )
}
