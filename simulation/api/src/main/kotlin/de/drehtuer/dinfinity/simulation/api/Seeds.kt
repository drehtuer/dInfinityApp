package de.drehtuer.dinfinity.simulation.api

import kotlin.random.Random

/**
 * Where every random number in a roll comes from
 * (`openspec/specs/roll-physics/design.adoc`, "Timestep and determinism").
 *
 * A roll has one seed and needs several streams from it: where each die starts
 * and how hard it is thrown, the nudge a die in trouble gets, the throw an
 * exploding die adds. Each of those has to be its own stream — a die's numbers
 * must not depend on how many dice were drawn before it — and each has to come
 * back the same way every time the same roll is replayed.
 *
 * **The seed is stirred, and that is the whole of why this exists.** A seed
 * handed to `kotlin.random.Random` becomes an xorwow state by way of sixty-four
 * warm-up steps, and sixty-four steps is not enough to separate two seeds that
 * differ only in their low bits: 200,000 d18 throws seeded `0, 1, 2, …` start
 * in orientations spread *more* evenly than chance allows — χ² of 0.73 against
 * 17 degrees of freedom, where a fair sample sits near 17. Too even is a
 * correlation like any other, and it is the correlation that matters here:
 * a roll and the throws its explosions add used to be seeded `s`, `s + 1`,
 * `s + 2`, so every exploding die was thrown by a stream related to the one
 * that set it off.
 *
 * SplitMix64's finaliser fixes it in three lines and is the standard answer to
 * exactly this — a seed sequence that is a counter. It is a bijection, so two
 * different seeds still give two different streams, and it is pure arithmetic,
 * so the same seed still gives the same roll on every device
 * (`docs/architecture.adoc`, decision 43).
 */
object Seeds {
    /**
     * The stream for one die's [purpose] within the roll seeded [seed].
     *
     * [dieIndex] goes in so that one die's numbers never depend on how many dice
     * were drawn before it — adding a die to a throw must not silently re-roll
     * the ones already in it.
     */
    fun stream(seed: Long, dieIndex: Int, purpose: Long): Random =
        Random(stir(seed xor (dieIndex.toLong() shl DIE_SHIFT) xor purpose))

    /**
     * The stream die [dieIndex] of the visit's [board]th board is dropped with
     * (`openspec/specs/roll-screen/design.adoc`, "The dice waiting to be thrown").
     *
     * Seeded by the board's number rather than by a throw's seed, because a
     * board has none: every board is built from a spec seeded nought, and a d6
     * taken off and put back would otherwise be let go turned, drifting and
     * spinning the same way every time. Through [WAITING], so it can never be a
     * roll's stream.
     */
    fun waiting(board: Int, dieIndex: Int): Random = stream(board.toLong(), dieIndex, WAITING)

    /**
     * The seed of the [nth] extra throw a roll needed — an exploding die's
     * next die, or a re-throw.
     *
     * A seed rather than a stream, because what needs it is a whole throw of its
     * own with its own spawn and its own corrections (`openspec/specs/dice-notation/design.adoc`,
     * "Evaluation").
     */
    fun derived(seed: Long, nth: Int): Long = stir(seed xor (nth.toLong() shl EXTRA_SHIFT) xor EXTRA)

    /**
     * The seed of the [pass]th throw of the dice a throw seeded [seed] could not
     * read — the throw the player's next shake makes ([Passes]).
     *
     * Its own purpose rather than [derived]'s, because both count from one and
     * a roll can need both: the first explosion of `8d6!` and the first
     * re-throw of the same throw would otherwise be thrown by one stream. Keyed
     * by the throw rather than the roll, so a throw replays its re-throws the
     * same way whether it was the roll's first throw or a die a chain added.
     */
    fun again(seed: Long, pass: Int): Long = stir(seed xor (pass.toLong() shl EXTRA_SHIFT) xor AGAIN)

    /**
     * The seed of the [nth] throw of dice a player picked up by hand out of a
     * roll seeded [seed] (`openspec/specs/die-rethrow/design.adoc`, "Picking a die up and
     * throwing it again").
     *
     * A purpose of its own for the reason [again] has one: a roll can be thrown
     * again by hand after an explosion or a re-throw, and all three count from
     * one, so the first hand throw must not be thrown by the first explosion's
     * stream.
     */
    fun byHand(seed: Long, nth: Int): Long = stir(seed xor (nth.toLong() shl EXTRA_SHIFT) xor HAND)

    /**
     * SplitMix64's finaliser: a bijection on 64 bits that spreads a change in
     * any one of them across all of them.
     *
     * Published constants, used as published. It is not a generator — there is
     * no state and no sequence — it is the mixing half of one, which is the part
     * that is wanted here.
     */
    fun stir(value: Long): Long {
        var z = value
        z = (z xor (z ushr FIRST_SHIFT)) * FIRST_MIX
        z = (z xor (z ushr SECOND_SHIFT)) * SECOND_MIX
        return z xor (z ushr LAST_SHIFT)
    }

    /**
     * Where a die's spawn numbers come from.
     *
     * "SPAWN" in ASCII: any distinct number would do, and one that reads as a
     * word is one nobody later mistakes for a tuning constant.
     */
    const val SPAWN: Long = 0x53_50_41_57_4E

    /**
     * And a re-thrown die's, from when the roll threw dice again by itself.
     *
     * Nothing draws from it since the player's shake does that (decision 70,
     * [again]). It stays reserved so that no new purpose takes the number and
     * quietly shares a stream with recorded throws that used it.
     */
    const val RETHROW: Long = 0x52_45_54_48_52_4F

    /**
     * And which way a hand that moved no way in particular throws ([Release]).
     *
     * Drawn once per throw rather than per die, so the dice of one throw leave
     * the hand together; a stream of its own, so a throw that has a direction
     * draws exactly the spawn numbers it would without this.
     */
    const val RELEASE: Long = 0x52_45_4C_45_41_53_45

    /** And the nudge a die in trouble gets. */
    const val BIAS: Long = 0x42_49_41_53

    /**
     * And where a die dropped onto the board before a throw is let go from, and
     * how ([waiting]).
     *
     * **A stream of its own is the whole reason this constant exists.** What it
     * seeds is not a roll and is never read (`BoardDrops`), but a purpose it
     * shared with the spawn would make it a roll's business all the same: every
     * die the picker added before a throw would take the numbers the throw was
     * going to be given, and the golden fixture would move under a feature that
     * decides nothing. Separate purpose, separate stream, and the recorded
     * throws are exactly what they were.
     */
    const val WAITING: Long = 0x57_41_49_54

    /** And an extra throw's, which is a seed rather than a stream. */
    private const val EXTRA: Long = 0x45_58_54_52_41

    /** And a throw of the dice a pass could not read, also a seed. */
    private const val AGAIN: Long = 0x41_47_41_49_4E

    /** And a throw of dice a player picked up, also a seed. */
    private const val HAND: Long = 0x48_41_4E_44

    private const val DIE_SHIFT = 32
    private const val EXTRA_SHIFT = 40

    // SplitMix64's finaliser, as published.
    private const val FIRST_MIX = -0x40a7b892e31b1a47L
    private const val SECOND_MIX = -0x6b2fb644ecceee15L
    private const val FIRST_SHIFT = 30
    private const val SECOND_SHIFT = 27
    private const val LAST_SHIFT = 31
}
