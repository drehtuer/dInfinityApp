package de.drehtuer.dinfinity.feature.roll

/**
 * What the tray has on it, in words (`docs/architecture.adoc`, "Accessibility").
 *
 * The tray is a `Surface` the roll thread draws to, and there is nothing in the
 * view hierarchy under it: to a screen reader it is a rectangle the size of the
 * screen with nothing in it at all. The whole of the app's home screen is that
 * rectangle, so the one thing it must not be is silent.
 *
 * It says how many dice and what they came to, and never *which faces* — those
 * are on the result sheet below, die by die, and saying them twice would make
 * every throw two announcements of the same thing.
 *
 * A sealed interface over [RollState] rather than a `when` at the draw site, so
 * that what the tray is said to hold in each state can be asserted on the JVM
 * and so the compiler catches a state nobody gave words to.
 */
internal sealed interface TrayReading {
    /** Nothing to throw: nothing typed, or a formula that cannot be thrown. */
    data object Empty : TrayReading

    /** Dice ready to go, not yet thrown. */
    data class Ready(val dice: Int) : TrayReading

    /** In the air. */
    data class Rolling(val dice: Int) : TrayReading

    /**
     * Down, read, and one throw short: a die exploded and the throw it earned is
     * waiting for a hand.
     */
    data class ShakeAgain(val dice: Int) : TrayReading

    /**
     * Down, and some of them cannot be read: cocked, or on another die. They
     * are lying where they landed, waiting for the shake that throws them again.
     */
    data class ThrowAgain(val dice: Int) : TrayReading

    /**
     * The roll gave up and these dice are still on the table, unread, waiting to
     * be thrown again.
     */
    data class Stalled(val dice: Int) : TrayReading

    /**
     * Landed, and this is the total — and [picked] of the dice a finger has
     * picked up for the next shake to throw (decision 76).
     */
    data class Settled(val total: Long, val picked: Int = 0) : TrayReading

    companion object {
        /**
         * What [state] leaves on the table, with [picked] dice of a landed roll
         * picked up — which only a landed roll can have.
         *
         * `Invalid` and `TooMany` are [Empty] rather than states of their own: no
         * body is ever created for either, so the tray really is empty, and *why*
         * is said where it can be fixed — under the formula, in the field.
         */
        fun of(state: RollState, picked: Int = 0): TrayReading = when (state) {
            RollState.Empty, is RollState.Invalid, is RollState.TooMany -> Empty
            is RollState.Ready -> Ready(state.diceCount)
            is RollState.Rolling -> Rolling(state.diceCount)
            is RollState.ShakeAgain -> ShakeAgain(state.diceCount)
            is RollState.ThrowAgain -> ThrowAgain(state.unread)
            is RollState.Stalled -> Stalled(state.unsettled)
            is RollState.Settled -> Settled(state.result.total, picked)
        }
    }
}
