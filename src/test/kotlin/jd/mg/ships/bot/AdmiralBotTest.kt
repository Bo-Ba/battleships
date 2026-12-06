package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdmiralBotTest {
    private val allPositions = (0 until CELL_COUNT).map { positionOf(it) }

    @Test
    fun `the bot is created through its constructor without arguments`() {
        val bot: Bot = AdmiralBot::class.java.getConstructor().newInstance()

        assertTrue(bot.chooseShot(allPositions) in allPositions)
    }

    @Test
    fun `the next ship has the first of the remaining sizes`() {
        val ship = AdmiralBot(Random(1)).placeShip(emptyList(), listOf(3, 5, 2))

        assertEquals(3, ship.size)
    }

    @Test
    fun `the next ship keeps clear of the ships the bot already has`() {
        val ownShip = Placement(ShipPlacement(5, Position(2, 4), Direction.HORIZONTAL))
        val remainingSizes = listOf(4, 4, 3, 3, 3, 2, 2, 2, 2)

        repeat(100) { seed ->
            val ship = AdmiralBot(Random(seed)).placeShip(listOf(ownShip.ship), remainingSizes)

            assertFalse(Placement(ship).cellSet.intersects(ownShip.cellSet + ownShip.halo), "seed $seed: $ship")
        }
    }

    @Test
    fun `the only offered position is the shot`() {
        val only = Position(7, 3)

        assertEquals(only, AdmiralBot(Random(1)).chooseShot(listOf(only)))
    }

    @Test
    fun `after a reported hit the bot shoots where most ships through that hit could lie`() {
        val hit = Position(1, 5)

        repeat(20) { seed ->
            val bot = AdmiralBot(Random(seed))
            bot.onShotResult(Shot(hit, ShotResult.HIT))

            val next = bot.chooseShot(allPositions - hit)

            assertTrue(next == Position(1, 4) || next == Position(1, 6), "seed $seed: next shot $next")
        }
    }
}
