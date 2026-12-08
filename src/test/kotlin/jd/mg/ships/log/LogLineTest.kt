package jd.mg.ships.log

import jd.mg.ships.game.Player
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LogLineTest {
    private val time = LocalTime.of(19, 59, 48, 680_000_000)

    @Test
    fun `place-ship line shows size, first cell and a vertical direction`() {
        // given
        val ship = ShipPlacement(5, Position(9, 3), Direction.VERTICAL)

        // when
        val line = LogLine.formatPlaceShip(time, ship)

        // then
        assertEquals("19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical", line)
    }

    @Test
    fun `place-ship line shows a horizontal direction`() {
        // given
        val ship = ShipPlacement(4, Position(0, 6), Direction.HORIZONTAL)

        // when
        val line = LogLine.formatPlaceShip(time, ship)

        // then
        assertEquals("19:59:48.680 place-ship: size=4 pos=(0,6) dir=horizontal", line)
    }

    @Test
    fun `shot line shows a miss`() {
        // given
        val shot = Shot(Position(0, 2), ShotResult.MISS)

        // when
        val line = LogLine.formatShot(time, shot)

        // then
        assertEquals("19:59:48.680 shot: pos=(0,2) result=miss", line)
    }

    @Test
    fun `shot line shows a hit`() {
        // given
        val shot = Shot(Position(7, 2), ShotResult.HIT)

        // when
        val line = LogLine.formatShot(time, shot)

        // then
        assertEquals("19:59:48.680 shot: pos=(7,2) result=hit", line)
    }

    @Test
    fun `shot line shows a sunk ship with its size`() {
        // given
        val shot = Shot(Position(8, 0), ShotResult.SUNK, ShipPlacement(2, Position(8, 0), Direction.HORIZONTAL))

        // when
        val line = LogLine.formatShot(time, shot)

        // then
        assertEquals("19:59:48.680 shot: pos=(8,0) result=sunk ship-size=2", line)
    }

    @Test
    fun `enemy-shot line shows the result of the enemy's shot`() {
        // given
        val shot = Shot(Position(5, 5), ShotResult.HIT)

        // when
        val line = LogLine.formatEnemyShot(time, shot)

        // then
        assertEquals("19:59:48.680 enemy-shot: pos=(5,5) result=hit", line)
    }

    @Test
    fun `enemy-shot line shows a sunk ship with its size`() {
        // given
        val shot = Shot(Position(7, 5), ShotResult.SUNK, ShipPlacement(4, Position(4, 5), Direction.HORIZONTAL))

        // when
        val line = LogLine.formatEnemyShot(time, shot)

        // then
        assertEquals("19:59:48.680 enemy-shot: pos=(7,5) result=sunk ship-size=4", line)
    }

    @Test
    fun `a sunk shot without the sunk ship is rejected`() {
        // given
        val shot = Shot(Position(7, 5), ShotResult.SUNK)

        // when & then
        assertFailsWith<IllegalArgumentException> { LogLine.formatShot(time, shot) }
    }

    @Test
    fun `game-over line shows a loss when player two wins`() {
        // when
        val line = LogLine.formatGameOver(time, Player.TWO, totalShots = 48, enemyTotalShots = 48)

        // then
        assertEquals("19:59:48.680 game-over: result=loss total-shots=48 enemy-total-shots=48", line)
    }

    @Test
    fun `game-over line shows a win when player one wins`() {
        // when
        val line = LogLine.formatGameOver(time, Player.ONE, totalShots = 51, enemyTotalShots = 50)

        // then
        assertEquals("19:59:48.680 game-over: result=win total-shots=51 enemy-total-shots=50", line)
    }

    @Test
    fun `enemy-ship line shows size, first cell and direction`() {
        // given
        val ship = ShipPlacement(3, Position(0, 7), Direction.VERTICAL)

        // when
        val line = LogLine.formatEnemyShip(time, ship)

        // then
        assertEquals("19:59:48.680 enemy-ship: size=3 pos=(0,7) dir=vertical", line)
    }

    @Test
    fun `timestamp is zero padded to two digit hours, minutes, seconds and three digit millis`() {
        // given
        val early = LocalTime.of(9, 5, 3, 7_000_000)
        val shot = Shot(Position(0, 0), ShotResult.MISS)

        // when
        val line = LogLine.formatShot(early, shot)

        // then
        assertEquals("09:05:03.007 shot: pos=(0,0) result=miss", line)
    }
}
