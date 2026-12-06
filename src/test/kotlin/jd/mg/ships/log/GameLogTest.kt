package jd.mg.ships.log

import jd.mg.ships.game.EndReason
import jd.mg.ships.game.MatchEvent.MatchEnded
import jd.mg.ships.game.MatchEvent.ShipPlaced
import jd.mg.ships.game.MatchEvent.ShotFired
import jd.mg.ships.game.Player
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class GameLogTest {
    private val output = StringBuilder()
    private val log = GameLog(SteppingClock(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC), output)

    private val ownShip = ShipPlacement(5, Position(9, 3), Direction.VERTICAL)
    private val firstEnemyShip = ShipPlacement(5, Position(0, 5), Direction.HORIZONTAL)
    private val secondEnemyShip = ShipPlacement(3, Position(0, 7), Direction.VERTICAL)
    private val miss = Shot(Position(0, 2), ShotResult.MISS)
    private val hit = Shot(Position(5, 5), ShotResult.HIT)

    @Test
    fun `player one's ship is written as a place-ship line when it is placed`() {
        log.onEvent(ShipPlaced(Player.ONE, ownShip))

        assertEquals("19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical\n", output.toString())
    }

    @Test
    fun `player two's ship is not written when it is placed`() {
        log.onEvent(ShipPlaced(Player.TWO, firstEnemyShip))

        assertEquals("", output.toString())
    }

    @Test
    fun `player one's shot is a shot line and player two's shot is an enemy-shot line`() {
        log.onEvent(ShotFired(Player.ONE, miss))
        log.onEvent(ShotFired(Player.TWO, hit))

        assertEquals(
            listOf(
                "19:59:48.680 shot: pos=(0,2) result=miss",
                "19:59:48.681 enemy-shot: pos=(5,5) result=hit",
            ),
            lines(),
        )
    }

    @Test
    fun `game-over shows a win with the shots fired by each player`() {
        repeat(3) { log.onEvent(ShotFired(Player.ONE, miss)) }
        repeat(2) { log.onEvent(ShotFired(Player.TWO, hit)) }
        log.onEvent(MatchEnded(Player.ONE, EndReason.ALL_SHIPS_SUNK))

        assertEquals("19:59:48.685 game-over: result=win total-shots=3 enemy-total-shots=2", lines().last())
    }

    @Test
    fun `game-over shows a loss when player two wins`() {
        log.onEvent(ShotFired(Player.ONE, miss))
        log.onEvent(MatchEnded(Player.TWO, EndReason.TIME_LIMIT))

        assertEquals("19:59:48.681 game-over: result=loss total-shots=1 enemy-total-shots=0", lines().last())
    }

    @Test
    fun `enemy ships follow game-over in the order they were placed`() {
        log.onEvent(ShipPlaced(Player.TWO, firstEnemyShip))
        log.onEvent(ShipPlaced(Player.ONE, ownShip))
        log.onEvent(ShipPlaced(Player.TWO, secondEnemyShip))
        log.onEvent(ShotFired(Player.ONE, miss))
        log.onEvent(MatchEnded(Player.TWO, EndReason.ALL_SHIPS_SUNK))

        assertEquals(
            listOf(
                "19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical",
                "19:59:48.681 shot: pos=(0,2) result=miss",
                "19:59:48.682 game-over: result=loss total-shots=1 enemy-total-shots=0",
                "19:59:48.683 enemy-ship: size=5 pos=(0,5) dir=horizontal",
                "19:59:48.684 enemy-ship: size=3 pos=(0,7) dir=vertical",
            ),
            lines(),
        )
    }

    @Test
    fun `a forfeit during placement reports no shots and the enemy ships placed so far`() {
        log.onEvent(ShipPlaced(Player.ONE, ownShip))
        log.onEvent(ShipPlaced(Player.TWO, firstEnemyShip))
        log.onEvent(MatchEnded(Player.TWO, EndReason.INVALID_MOVES))

        assertEquals(
            listOf(
                "19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical",
                "19:59:48.681 game-over: result=loss total-shots=0 enemy-total-shots=0",
                "19:59:48.682 enemy-ship: size=5 pos=(0,5) dir=horizontal",
            ),
            lines(),
        )
    }

    @Test
    fun `timestamps are the local time in the clock's zone`() {
        val warsawClock = Clock.fixed(Instant.parse("2026-11-19T18:59:48.680Z"), ZoneId.of("Europe/Warsaw"))
        val warsawOutput = StringBuilder()

        GameLog(warsawClock, warsawOutput).onEvent(ShotFired(Player.ONE, miss))

        assertEquals("19:59:48.680 shot: pos=(0,2) result=miss\n", warsawOutput.toString())
    }

    @Test
    fun `replaying the sample match reproduces the sample log byte for byte`() {
        SampleLog.events.forEach(log::onEvent)

        assertEquals(SampleLog.text, output.toString())
    }

    private fun lines(): List<String> {
        val text = output.toString()
        check(text.endsWith("\n")) { "Log does not end with a line feed: $text" }
        return text.removeSuffix("\n").split("\n")
    }

    private class SteppingClock(private var next: Instant, private val zone: ZoneId) : Clock() {
        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId): Clock = SteppingClock(next, zone)

        override fun instant(): Instant {
            val current = next
            next = next.plus(Duration.ofMillis(1))
            return current
        }
    }
}
