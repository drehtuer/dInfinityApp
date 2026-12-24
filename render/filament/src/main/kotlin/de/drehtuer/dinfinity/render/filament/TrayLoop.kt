package de.drehtuer.dinfinity.render.filament

import de.drehtuer.dinfinity.core.model.TableLook
import de.drehtuer.dinfinity.core.model.TableView
import de.drehtuer.dinfinity.render.headless.Renderer
import de.drehtuer.dinfinity.render.headless.WatchedRoll
import de.drehtuer.dinfinity.simulation.api.BoardRequest
import de.drehtuer.dinfinity.simulation.api.BoardTrack
import de.drehtuer.dinfinity.simulation.api.DebugWatch
import de.drehtuer.dinfinity.simulation.api.Impacts
import de.drehtuer.dinfinity.simulation.api.RollPace
import de.drehtuer.dinfinity.simulation.api.ShakeSample
import de.drehtuer.dinfinity.simulation.api.SimulationOutcome
import de.drehtuer.dinfinity.simulation.api.TableGeometry
import de.drehtuer.dinfinity.simulation.api.ThrowSpec

/**
 * What happens on the tray, frame by frame: which stage is being drawn to,
 * which roll is being watched, and how much time each frame is worth.
 *
 * Everything here is a decision and none of it is Android, so it is tested on
 * a JVM. [TrayDriver] is the thread and the surface it runs on, and is the
 * only part that needs a device (`docs/architecture.adoc`, decision 40).
 *
 * Three rules are worth naming because they are easy to get subtly wrong and
 * impossible to notice afterwards:
 *
 * - **A surface coming or going never touches the roll.** A new stage is given
 *   the scene it missed by [TrayRenderer]; the simulation is not asked for
 *   anything and certainly not restarted.
 * - **The first frame of a roll is worth no time at all.** There is no frame
 *   before it to measure against, and measuring from zero would hand the clock
 *   however long the device has been awake — spending the whole catch-up
 *   budget on frame one and starting the roll a fifth of a second in.
 * - **A frame the player is only watching is worth less than it took.** This
 *   is where real time becomes simulated time, so this is where the roll is
 *   paced out over enough wall clock to be watched
 *   ([RollPace]) — and where it is not, while a hand is still throwing the
 *   dice. It changes no step, no order and no face; it changes when the steps
 *   are asked for (`openspec/specs/roll-physics/design.adoc`, "The simulation clock").
 *
 * Not thread-safe: one thread owns a roll, and [TrayDriver] is the thread that
 * does (`docs/architecture.adoc`, "Threading").
 *
 * The function-count suppression is [TrayDriver]'s, for the same reason: seven
 * of these are one per thing a screen can say to a tray, and folding two of
 * them together would hide which is which rather than shorten anything.
 */
@Suppress("TooManyFunctions")
class TrayLoop(
    /**
     * What plays the roll's impacts, if anything does.
     *
     * A watcher like the renderer and with the same promise: it is handed what
     * happened and returns nothing, so hearing a roll cannot change it. On a
     * watched tray the clock is the frame callback, so each frame's impacts are
     * played as they happen (`openspec/specs/impact-feedback/design.adoc`, "Haptics and
     * sound").
     */
    private val impacts: Impacts = Impacts.NONE,
    /**
     * What watches the roll's diagnostics, if anything does — the debug overlay
     * (`openspec/specs/debug-tooling/design.adoc`, "Debug tooling").
     *
     * The third watcher, after the renderer and the player of impacts, and it
     * makes the same promise as both: handed a snapshot, asked for nothing back.
     * [DebugWatch.watching] is asked before a snapshot is built, so a tray with
     * the developer toggle off — which is every install — walks no dice and
     * allocates nothing per frame for it.
     */
    private val debug: DebugWatch = DebugWatch.NONE,
    /**
     * How far the camera leans over the table — the player's **Table view**
     * setting (`openspec/specs/tray-rendering/design.adoc`, "Rendering (normal mode)").
     *
     * Handed to the renderer this loop makes and never changed afterwards, for
     * the reason the debug overlay is handed over here: it is read when the
     * screen opens, and a camera that moved under a roll in progress is not a
     * setting taking effect (`docs/architecture.adoc`, decision 16).
     */
    tableView: TableView = TableView.Angled,
) : AutoCloseable {
    private val renderer = TrayRenderer(tableView)

    private var stage: Stage? = null
    private var roll: WatchedRoll? = null
    private var settling: ((SimulationOutcome, List<ShakeSample>) -> Unit)? = null

    /** Who wants to know as the dice are counted, and what they were last told. */
    private var counting: ((Map<Int, Int>) -> Unit)? = null

    /** And who wants to know when a roll gave up, with the dice that never settled. */
    private var stalling: ((List<Int>) -> Unit)? = null
    private var lastCounted: Map<Int, Int> = emptyMap()
    private var lastFrameNanos: Long? = null
    private var owed = false

    /**
     * When the last frame was, for the frame-rate readout — and null when the
     * frame before this one asked for no successor.
     *
     * Its own clock rather than [lastFrameNanos]: that one is reset whenever a
     * roll or a drop starts, because the first frame of anything is worth no
     * simulated time, while the time between two frames on screen is a frame
     * time whatever began in between (`docs/architecture.adoc`, decision 72).
     */
    private var timedNanos: Long? = null

    /**
     * How many of the roll's impacts have been handed on already.
     *
     * The roll keeps the whole list and this keeps the place in it, rather than
     * the roll handing out a batch and forgetting it: a watcher that could empty
     * the roll's record would be a watcher changing it.
     */
    private var played = 0

    /**
     * True while another frame is worth asking for.
     *
     * **A roll always wants one, with or without somewhere to draw.** The frame
     * callback is what steps the simulation, so a roll that stops being asked is
     * a roll that stops — and one that stops half way is never read, never
     * reported and never over. The screen sits on "Rolling…" for good and the
     * dice are frozen where the last frame left them, which is what losing the
     * surface mid-throw used to do: the app backgrounded, the screen blanked, or
     * the view resized, and the throw was stranded.
     *
     * Drawing is the part that needs a surface, and [TrayRenderer] already has
     * nothing to say without one. The physics does not, and must not wait for a
     * player to be looking (`openspec/specs/roll-physics/design.adoc`).
     *
     * A still picture is the other half, and it does need somewhere to draw: an
     * empty table is worth one frame, but Filament may decline the one it is
     * offered, so the asking goes on until a frame actually lands.
     *
     * And a die the player has just added is falling onto the board, which is
     * neither: it is a recorded drop being played back, with no world under it
     * any more. It wants frames while the recording plays and none before or
     * after, and it wants them only when there is somewhere to draw — nobody is
     * owed a drop they cannot see (`openspec/specs/roll-screen/design.adoc`, "The dice
     * waiting to be thrown").
     */
    val wantsFrames: Boolean get() = roll != null || (stage != null && (owed || renderer.falling))

    /** True while a roll is in progress, watched or not. */
    val rolling: Boolean get() = roll != null

    /**
     * Draw onto this from now on. Any stage already here is closed first.
     *
     * Called again with a new stage when the view is resized or the phone is
     * turned: Filament fixes its swap chain and viewport when a stage is made,
     * so a new size means a new stage. The roll does not notice.
     */
    fun stage(stage: Stage) {
        surfaceLost()
        this.stage = stage
        renderer.stage(stage)
        // A new surface has never been drawn to. Whatever is being shown — a table
        // with nothing on it, or a roll that has already come to rest — owes it a
        // frame, because neither of those will produce one on its own.
        owed = true
        // A board's drop is played only while there is somewhere to draw it, so a
        // drop that was waiting for this surface picks up where it stopped rather
        // than skipping the time nobody could see. A roll is not paused by a lost
        // surface, and keeps its clock.
        if (roll == null) lastFrameNanos = null
    }

    /**
     * There is a table, and nothing has been thrown onto it yet.
     *
     * Told when the screen opens, before any roll, so that what a player sees on
     * arrival is a table waiting rather than a black rectangle
     * (`openspec/changes/`, Step 4.1). Remembered, so a surface that arrives
     * afterwards gets it too.
     */
    fun table(geometry: TableGeometry, look: TableLook) {
        renderer.table(geometry, look)
        // Which table's impacts these will be. A package names one of five sound
        // sets rather than shipping audio (`openspec/specs/tables/design.adoc`).
        impacts.on(look.sound)
        owed = true
    }

    /**
     * Asks for the dice that are waiting to be thrown to be put on the table,
     * with the ones the player has just added dropped into it — and returns the
     * board to let fall, which the caller works out off this thread and hands
     * back to [boardSettled].
     *
     * Null while a roll is in the air: the board is what a player arranges
     * *between* throws, and a formula edited while the dice are still moving is
     * for the throw after this one. Null too when there is nothing to drop —
     * no dice is the empty table, which is owed a frame like any still picture.
     */
    fun waiting(spec: ThrowSpec): BoardRequest? {
        if (roll != null) return null
        val request = renderer.waiting(spec)
        owed = true
        return request
    }

    /**
     * Board [number]'s drop has been worked out. Played from now on if it is
     * still the one wanted; dropped if the player has moved on, or if a throw has
     * started since — a late board never paints over a roll.
     *
     * When nothing was playing, the frame it starts on is worth no time at all:
     * the clock's last frame was the end of some earlier drop, and measuring from
     * it would hand the new one however long the board had been standing.
     */
    fun boardSettled(number: Int, track: BoardTrack) {
        if (roll != null) return
        val wasPlaying = renderer.falling
        if (!renderer.settled(number, track)) return
        if (!wasPlaying) lastFrameNanos = null
        owed = true
    }

    /**
     * The player is looking somewhere else, or closer.
     *
     * Only the camera moves, and nothing about the roll does. Owed a frame like
     * any other still picture: between throws nothing else would produce one, so
     * a pinch would otherwise not appear until something else happened to draw.
     */
    fun look(view: TrayView) {
        renderer.look(view)
        owed = true
    }

    /**
     * The surface is gone. The roll, if there is one, carries on unwatched.
     *
     * Also how a surface is let go of on the way to a new one, and on the way
     * out: there is only one way to stop drawing to a surface, and this is it.
     */
    fun surfaceLost() {
        renderer.stage(null)
        stage?.close()
        stage = null
    }

    /**
     * Throws the dice.
     *
     * [start] is handed the renderer to watch with and returns the roll it
     * opened, so the physics world is created on whichever thread is going to
     * step it. A roll already in progress is ended first — a second throw
     * replaces the first rather than landing on top of it.
     *
     * [onSettled] is called once, on this thread, with what the dice came to and
     * the shake that drove it — and only for a roll that actually finished. A
     * roll abandoned because the player left the screen reports nothing, because
     * nothing landed, and the samples it had collected go with it.
     */
    fun roll(
        start: (Renderer) -> WatchedRoll,
        onCounted: (Map<Int, Int>) -> Unit = {},
        onStalled: (List<Int>) -> Unit = {},
        onSettled: (SimulationOutcome, List<ShakeSample>) -> Unit = { _, _ -> },
    ) {
        endRoll()
        roll = start(renderer)
        settling = onSettled
        counting = onCounted
        stalling = onStalled
        lastFrameNanos = null
        played = 0
        drivenUntil = null
    }

    /** The last step a hand drove the roll in the air, or null when none has. */
    private var drivenUntil: Int? = null

    /** One more moment of the shake, if there is a roll for it to drive. */
    fun shake(sample: ShakeSample) {
        roll?.shake(sample)
    }

    /**
     * Takes whatever is on the tray off it.
     *
     * The table stays. What is cleared is the throw, and what is left is the
     * empty table it was thrown onto — which has to be drawn, because nothing
     * else is going to.
     */
    fun clear() {
        endRoll()
        renderer.end()
        owed = true
    }

    /**
     * One displayed frame, at [nanos] on the frame clock's own timeline.
     *
     * Returns whether another frame is worth asking for. A roll that has
     * finished is left on screen exactly as it finished: the dice have stopped
     * and nothing may touch them, so there is nothing left to draw
     * (`.claude/CLAUDE.md`).
     *
     * How much of the frame the roll is given is [RollPace]'s answer, not the
     * clock's: all of it while a hand is driving the throw, a fraction of it
     * while the player is watching one land.
     */
    fun frame(nanos: Long): Boolean {
        val more = draw(nanos)
        if (debug.watching) time(nanos, more)
        return more
    }

    /**
     * Hands the overlay how long this frame came after the last, if the last
     * one asked for it.
     *
     * Only two frames in a row make a frame time. A frame that returned false
     * stopped the callback, and the next one comes whenever something next
     * happens on the tray — a pause, not a slow frame, and a readout that
     * counted it would report a phone sitting still as a phone stuttering.
     */
    private fun time(nanos: Long, more: Boolean) {
        val previous = timedNanos
        if (previous != null) debug.framed(nanos - previous)
        timedNanos = if (more) nanos else null
    }

    /** [frame], less the timing of it. */
    private fun draw(nanos: Long): Boolean {
        val live = roll
        if (live == null) {
            // A die the player added is on its way down. It is not a roll and there
            // is nothing to step: the recorded drop is asked where its dice are at
            // this moment and drawn there, and the moment is the only thing that
            // moved.
            if (stage != null && renderer.falling) {
                renderer.fall(secondsSince(nanos))
                owed = true
            }
            // Nothing is moving, but something may not have been drawn yet: the
            // table before the first throw, or a landed roll on a surface that has
            // just arrived. One frame settles it — and only a frame that actually
            // landed does, because a still picture has nothing coming after it to
            // cover for a skip.
            if (owed && renderer.redraw()) owed = false
            return wantsFrames
        }

        // **Here is the whole of the pacing, and here is why it is here.** This is
        // the one place in the app where real time becomes simulated time, so it
        // is the only place that can spend less of the first than it is given.
        // Power-saving mode has no frames and never passes through this line, so
        // it cannot be paced by accident — which is a stronger promise than a flag
        // somebody has to remember to clear (`PowerSavingTray`). The clock itself
        // stays [secondsSince]'s, which the falling board on the other branch of
        // this frame uses too.
        // A big roll's tail is quickened as its dice are read ([RollPace.paceFor]).
        val stillMoving = live.unsettled.size
        // The last step a hand was driving the roll, so the pace can ease down
        // from real speed when it lets go rather than drop in one frame
        // ([RollPace.eased]).
        if (live.driven) drivenUntil = live.stepsTaken
        live.advance(
            RollPace.secondsFor(
                secondsSince(nanos),
                live.driven,
                live.stepsTaken,
                stillMoving = stillMoving,
                dice = stillMoving + live.countedSoFar.size,
                stepsSinceHand = drivenUntil?.let { live.stepsTaken - it },
            ),
        )
        hear(live)
        watch(live)
        count(live)

        // A roll draws every frame of its own accord, so nothing is owed while one
        // is running.
        owed = false

        if (!live.running) {
            // Read before closing: a roll that has been given up holds nothing —
            // neither what the dice came to nor the shake that got them there.
            val reached = live.outcome
            val drove = live.drivenBy
            val report = settling
            // A roll that ran too long with its dice still going. There is no
            // outcome and there is not going to be one, so what is passed on is
            // which dice never settled — the player is offered them back rather than
            // handed a number nobody rolled.
            val stuck = if (live.stalled) live.unsettled else emptyList()
            val giveUp = stalling
            endRoll()
            // The last frame of a roll is the picture that stays on screen, and the
            // one frame with nothing after it to cover for a skip. Owed until it
            // lands, like any other still picture.
            owed = true
            reached?.let { report?.invoke(it, drove) }
            if (stuck.isNotEmpty()) giveUp?.invoke(stuck)
        }
        return wantsFrames
    }

    override fun close() {
        endRoll()
        // The picture ends here rather than with the roll: a landed roll stays on
        // screen for as long as there is a screen, and only giving the tray up
        // takes it away.
        renderer.end()
        surfaceLost()
    }

    /**
     * Plays whatever the dice have hit since the last frame.
     *
     * Zero seconds, because a frame's worth of impacts *is* now: at most four
     * steps of them, and the player thins them down to one tick anyway. The
     * other clock — the whole roll over about a second — is power-saving mode,
     * where there are no frames to pace anything
     * (`openspec/specs/power-saving/design.adoc`, "Power-saving mode").
     */

    private fun hear(live: WatchedRoll) {
        val heard = live.impacts
        if (heard.size <= played) return
        // Copied rather than handed as a view: the roll's list goes on growing,
        // and a window onto it would change under whoever was playing it.
        impacts.play(heard.subList(played, heard.size).toList(), NOW)
        played = heard.size
    }

    /**
     * Passes on the faces read so far, when they have changed.
     *
     * Only when: this runs every frame, and a roll whose dice are all still in
     * the air would otherwise post the same empty map a hundred and twenty times
     * a second at the thread the screen is drawn on.
     */
    private fun count(live: WatchedRoll) {
        val read = live.countedSoFar
        if (read == lastCounted) return
        lastCounted = read
        counting?.invoke(read)
    }

    /**
     * Shows the overlay what the roll is doing, if anything is looking.
     *
     * The question comes first and the snapshot second: building one means
     * walking every die, and a tray with nobody debugging it should not do that
     * sixty times a second to hand the result to something that drops it.
     */
    private fun watch(live: WatchedRoll) {
        if (debug.watching) debug.saw(live.diagnostics)
    }

    /**
     * How much time this frame is worth, and remembers it for the next one.
     *
     * **The first frame of anything is worth no time at all.** There is no frame
     * before it to measure against, and measuring from zero would hand the clock
     * however long the device has been awake. A clock that jumped backwards — a
     * different clock source, or a counter that wrapped — is worth no time
     * either, rather than a negative amount that the frame clock would refuse
     * outright.
     */
    private fun secondsSince(nanos: Long): Double {
        val previous = lastFrameNanos
        lastFrameNanos = nanos
        if (previous == null) return 0.0
        return (nanos - previous).coerceAtLeast(0) / NANOS_PER_SECOND
    }

    private fun endRoll() {
        roll?.close()
        roll = null
        settling = null
        counting = null
        stalling = null
        lastCounted = emptyMap()
        lastFrameNanos = null
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000.0

        /** Impacts on a watched tray have already happened; there is nothing to spread. */
        const val NOW = 0.0
    }
}
