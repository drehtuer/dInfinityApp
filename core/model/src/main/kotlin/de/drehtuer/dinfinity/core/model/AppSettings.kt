package de.drehtuer.dinfinity.core.model

/**
 * Everything the player can change in Settings that the rest of the app reads.
 *
 * One value object rather than a preference per reader: a screen observes the
 * whole thing and recomposes once, and adding a setting does not mean adding
 * another stream to plumb through.
 */
data class AppSettings(
    /**
     * The one colour the interface spends: a preset, or a colour from the
     * phone's picker (`docs/architecture.adoc`, "Settings").
     *
     * An [AccentChoice] rather than an [AccentColor], because the list of
     * presets is a convenience and the accent is whatever the player handed the
     * app. What is painted is this colour after [AccentRamp.clamp]; this is what
     * they chose.
     */
    val accentColor: AccentChoice = AccentColor.Default,
    /**
     * Light, dark, or whatever the phone is doing
     * (`design/dInfinity.dc.html`, option 1q).
     */
    val appearance: Appearance = Appearance.System,
    /**
     * Which way division rounds unless a throw says otherwise
     * (`openspec/specs/dice-notation/design.adoc`, "Division rounding").
     *
     * Down by default, which is what most game rules say. The result sheet can
     * re-round the throw in front of you, and that override is not remembered.
     */
    val rounding: Rounding = Rounding.Default,
    /**
     * How far the camera leans over the table
     * (`openspec/specs/tray-rendering/design.adoc`, "Rendering (normal mode)").
     *
     * Straight down by default: a leaning shot on a tall phone spends more of
     * the frame on the wooden rim than on the felt. It is read when the roll
     * screen opens rather than watched, for the reason [powerSaving] is
     * (`docs/architecture.adoc`, decision 16).
     */
    val tableView: TableView = TableView.Default,
    /**
     * Roll without drawing the dice (`design/dInfinity.dc.html`, option 1z).
     *
     * Off by default and **only ever changed here**: a roll that silently
     * stopped rendering because the battery dipped would be a surprise in the
     * middle of a game (`docs/architecture.adoc`, decision 16). It is the same
     * simulation either way, so the same seed gives the same faces — what is
     * saved is the drawing.
     */
    val powerSaving: Boolean = false,
    /**
     * Whether the phone ticks when a die hits something
     * (`openspec/specs/impact-feedback/design.adoc`, "Haptics and sound").
     *
     * On by default. Only real impacts fire one — never a die sliding and never
     * a die at rest — and the ticks go out under Android's touch-feedback usage,
     * so a player who has turned haptics off in their phone's own settings gets
     * none from here whatever this says.
     */
    val haptics: Boolean = true,
    /**
     * Whether a die hitting something makes a noise
     * (`openspec/specs/impact-feedback/design.adoc`, "Haptics and sound").
     *
     * On by default. The sound is the table's — one of five presets a package
     * names rather than ships (`openspec/specs/tables/design.adoc`) — with its pitch following how
     * hard the impact was and how big the die is.
     */
    val sound: Boolean = true,
    /**
     * Whether the debugging tools are on
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * **Off, on every install, and nothing about the app changes until it is
     * on.** It is not a feature and it is not half of one: what it turns on is a
     * debug overlay over the tray, a log of the anomalies that are supposed to
     * be impossible, and a way to throw the last roll again from its own spec.
     *
     * It is a *separate surface* rather than a flag that unhides fields on the
     * screens a player uses. The history still has no replay and still never
     * shows a seed with this on — `HistoryEntry` has no seed to show and the
     * exports have no column for one, whatever this says
     * (`docs/architecture.adoc`, decisions 13 and 56; `openspec/specs/statistics/design.adoc`).
     */
    val developerTools: Boolean = false,
    /**
     * Whether the player has been past the first-launch screen
     * (`design/dInfinity.dc.html`, option 9a).
     *
     * Not a setting and not shown in Settings — it lives here because it is the
     * one other thing the app remembers between launches, and a second
     * repository for one boolean would be a second file to keep in step.
     */
    val welcomeSeen: Boolean = false,
    /**
     * The group of saved rolls the app is currently in
     * (`openspec/specs/saved-rolls/design.adoc`, "Saved rolls").
     *
     * A preference in the sense that matters: it outlives the screen that
     * changed it, and it is what the home strip and the default statistics
     * session follow.
     */
    val activeGroupId: String = SavedRollGroup.UNFILED_ID,
    /**
     * The session new rolls are filed under (`openspec/specs/statistics/design.adoc`, per session).
     *
     * A preference in the sense that matters: it outlives the screen that chose
     * it, the roll screen reads it on every throw, and the history reads it to
     * know whether its session headings mean anything.
     */
    val activeSessionId: String = DEFAULT_SESSION_ID,
    /**
     * The set plain notation resolves against first
     * (`openspec/specs/dice-notation/design.adoc`; `openspec/specs/dice-set-format/design.adoc`, design `6a`).
     *
     * `d20` with no set named in front of it means *this* set's d20, falling
     * back to the bundled one for any die it does not define. The bundled set
     * until somebody chooses otherwise — and again if the set they chose is
     * uninstalled, because a default that is not installed is not a default.
     */
    val defaultSetId: String = DiceSet.BUILTIN_ID,
    /**
     * The table every roll happens on, unless something more specific pins one
     * (`openspec/specs/tables/design.adoc`, "Selecting a table").
     *
     * A [TablePin] rather than an id, because table ids are unique only within
     * their package and two packages may both ship a `green-felt`.
     *
     * Null means the bundled package's first look, which is what a new install
     * rolls on. It is not written out as a default the way [defaultSetId] is,
     * because "whatever the bundled set ships first" is a fact about that
     * package rather than a choice somebody made.
     */
    val defaultTable: TablePin? = null,
) {
    companion object {
        /**
         * The session a roll belongs to when nothing else says.
         *
         * The same id the sessions table's first row carries, so the rolls made
         * before there were sessions belong to the first session rather than to
         * nothing. `SessionRepository.DEFAULT_ID` is the other end of it; the
         * model cannot see `data`, so the string is written twice and asserted
         * equal in `RollRecordingTest`.
         */
        const val DEFAULT_SESSION_ID: String = "default"
    }
}
