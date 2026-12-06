package jd.mg.ships.game

import jd.mg.ships.game.MatchEvent.MatchEnded
import jd.mg.ships.game.MatchEvent.ShipPlaced
import jd.mg.ships.game.MatchEvent.ShotFired
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class MatchTimeLimitTest {
    private val recorder = EventRecorder()
    private val clock = FakeClock()
    private val corner = Position(0, 0)

    @Test
    fun `a placement taking 501 ms loses the match even when the ship is valid`() {
        val one = ScriptedBot(listOf(taking(501.milliseconds, FLEET_ONE[0])) + replies(FLEET_ONE.drop(1)))
        val two = ScriptedBot(replies(FLEET_TWO))

        val ended = matchBetween(one, two, recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.TWO, EndReason.TIME_LIMIT), ended)
        assertEquals(listOf<MatchEvent>(ended), recorder.events)
        assertEquals(emptyList(), two.placeShipCalls)
    }

    @Test
    fun `every placement may take exactly 500 ms`() {
        val one = ScriptedBot(FLEET_ONE.map { taking(500.milliseconds, it) }, FORFEITED_SHOTS)

        matchBetween(one, ScriptedBot(replies(FLEET_TWO), FORFEITED_SHOTS), recorder, clock = clock).play()

        assertEquals(FLEET_ONE.map { ShipPlaced(Player.ONE, it) }, recorder.events.take(10))
    }

    @Test
    fun `a shot taking 501 ms loses the match even when the position is valid`() {
        val one = ScriptedBot(replies(FLEET_ONE), listOf(taking(501.milliseconds, corner)))

        val ended = matchBetween(one, ScriptedBot(replies(FLEET_TWO)), recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.TWO, EndReason.TIME_LIMIT), ended)
        assertEquals(listOf<MatchEvent>(ended), recorder.events.drop(20))
    }

    @Test
    fun `a shot may take exactly 500 ms`() {
        val one = ScriptedBot(replies(FLEET_ONE), listOf(taking(500.milliseconds, corner)))
        val two = ScriptedBot(replies(FLEET_TWO), FORFEITED_SHOTS)

        val ended = matchBetween(one, two, recorder, clock = clock).play()

        assertEquals(ShotFired(Player.ONE, Shot(corner, ShotResult.MISS)), recorder.events[20])
        assertEquals(MatchEnded(Player.ONE, EndReason.INVALID_MOVES), ended)
    }

    @Test
    fun `time spent in onShotResult does not count against the limit`() {
        val one = ScriptedBot(replies(FLEET_ONE), replies(listOf(corner))) { clock.advanceBy(600.milliseconds) }
        val two = ScriptedBot(replies(FLEET_TWO), FORFEITED_SHOTS)

        val ended = matchBetween(one, two, recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.ONE, EndReason.INVALID_MOVES), ended)
    }

    @Test
    fun `an exception from onShotResult loses the match after the shot is recorded`() {
        val one = ScriptedBot(replies(FLEET_ONE), replies(listOf(corner))) { throw IllegalStateException("bot bug") }
        val two = ScriptedBot(replies(FLEET_TWO))

        val ended = matchBetween(one, two, recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.TWO, EndReason.BOT_FAILURE), ended)
        assertEquals(
            listOf(ShotFired(Player.ONE, Shot(corner, ShotResult.MISS)), ended),
            recorder.events.drop(20),
        )
        assertEquals(emptyList(), two.offeredPositions)
    }

    @Test
    fun `an error from onShotResult loses the match`() {
        val one = ScriptedBot(replies(FLEET_ONE), replies(listOf(corner))) { throw NotImplementedError("bot bug") }

        val ended = matchBetween(one, ScriptedBot(replies(FLEET_TWO)), recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.TWO, EndReason.BOT_FAILURE), ended)
    }

    @Test
    fun `an exception from onShotResult after the last ship sinks does not undo the win`() {
        val lastShipCell = cellsOf(FLEET_TWO).last()
        val one = ScriptedBot(replies(FLEET_ONE), replies(cellsOf(FLEET_TWO))) { shot ->
            if (shot.position == lastShipCell) throw IllegalStateException("bot bug")
        }
        val two = ScriptedBot(replies(FLEET_TWO), replies(waterAround(FLEET_ONE).take(29)))

        val ended = matchBetween(one, two, recorder, clock = clock).play()

        assertEquals(MatchEnded(Player.ONE, EndReason.ALL_SHIPS_SUNK), ended)
        assertEquals(ended, recorder.events.last())
    }

    private fun <T> taking(duration: Duration, answer: T): Reply<T> = {
        clock.advanceBy(duration)
        answer
    }
}
