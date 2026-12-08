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
        // when
        val bot: Bot = AdmiralBot::class.java.getConstructor().newInstance()
        val shot = bot.chooseShot(allPositions)

        // then
        assertTrue(shot in allPositions)
    }

    @Test
    fun `the next ship has the first of the remaining sizes`() {
        // given
        val bot = AdmiralBot(Random(1))

        // when
        val ship = bot.placeShip(emptyList(), listOf(3, 5, 2))

        // then
        assertEquals(3, ship.size)
    }

    @Test
    fun `the next ship keeps clear of the ships the bot already has`() {
        // given
        val ownShip = Placement(ShipPlacement(5, Position(2, 4), Direction.HORIZONTAL))
        val remainingSizes = listOf(4, 4, 3, 3, 3, 2, 2, 2, 2)

        repeat(100) { seed ->
            // when
            val ship = AdmiralBot(Random(seed)).placeShip(listOf(ownShip.ship), remainingSizes)

            // then
            assertFalse(Placement(ship).cellSet.intersects(ownShip.cellSet + ownShip.halo), "seed $seed: $ship")
        }
    }

    @Test
    fun `the ten ships the bot places are one drawn layout`() {
        repeat(20) { seed ->
            // given
            val bot = AdmiralBot(Random(seed), STOPPED_CLOCK)

            // when
            val fleet = placeRemaining(bot, emptyList(), GameRules.SHIP_SIZES)

            // then
            val planner = FleetPlanner(Random(seed), nanoTime = STOPPED_CLOCK)
            assertEquals(planner.plan(emptyList(), GameRules.SHIP_SIZES), fleet, "seed $seed")
        }
    }

    @Test
    fun `a bot out of time still places its fleet one ship at a time`() {
        repeat(20) { seed ->
            // given
            val bot = AdmiralBot(Random(seed), clockAdvancingBy(PLAN_TIME_LIMIT_NANOS))

            // when
            val fleet = placeRemaining(bot, emptyList(), GameRules.SHIP_SIZES)

            // then
            val oneByOne = FleetPlanner(Random(seed), maxAttempts = 0).plan(emptyList(), GameRules.SHIP_SIZES)
            assertEquals(oneByOne, fleet, "seed $seed")
        }
    }

    @Test
    fun `a rejected ship is drawn again`() {
        // when
        val drawnAgain = (0 until 20).any { seed ->
            val bot = AdmiralBot(Random(seed))
            bot.placeShip(emptyList(), GameRules.SHIP_SIZES) != bot.placeShip(emptyList(), GameRules.SHIP_SIZES)
        }

        // then
        assertTrue(drawnAgain, "the bot offered the rejected ship again for every seed")
    }

    @Test
    fun `the fleet placed after a rejection is legal`() {
        repeat(20) { seed ->
            // given
            val bot = AdmiralBot(Random(seed))
            val carrier = bot.placeShip(emptyList(), GameRules.SHIP_SIZES)
            val remainingSizes = GameRules.SHIP_SIZES - carrier.size
            val rejected = bot.placeShip(listOf(carrier), remainingSizes)

            // when
            val fleet = placeRemaining(bot, listOf(carrier), remainingSizes)

            // then
            assertEquals(GameRules.SHIP_SIZES, fleet.map { it.size }, "seed $seed")
            assertNoOverlapOrSharedEdge(fleet, "seed $seed after rejecting $rejected")
        }
    }

    @Test
    fun `the only offered position is the shot`() {
        // given
        val only = Position(7, 3)
        val bot = AdmiralBot(Random(1))

        // when
        val shot = bot.chooseShot(listOf(only))

        // then
        assertEquals(only, shot)
    }

    @Test
    fun `after a reported hit the bot shoots where most ships through that hit could lie`() {
        // given
        val hit = Position(1, 5)

        repeat(20) { seed ->
            // given
            val bot = AdmiralBot(Random(seed))
            bot.onShotResult(Shot(hit, ShotResult.HIT))

            // when
            val next = bot.chooseShot(allPositions - hit)

            // then
            assertTrue(next == Position(1, 4) || next == Position(1, 6), "seed $seed: next shot $next")
        }
    }

    private fun placeRemaining(bot: Bot, ownFleet: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement> {
        val fleet = ownFleet.toMutableList()
        val remainingSizes = sizes.toMutableList()
        while (remainingSizes.isNotEmpty()) {
            val ship = bot.placeShip(fleet.toList(), remainingSizes.toList())
            fleet += ship
            remainingSizes.remove(ship.size)
        }
        return fleet
    }

    private fun assertNoOverlapOrSharedEdge(fleet: List<ShipPlacement>, context: String) {
        val placements = fleet.map { Placement(it) }
        for (first in placements.indices) {
            for (second in first + 1 until placements.size) {
                val taken = placements[second].cellSet + placements[second].halo
                val message = "$context: ${fleet[first]} touches ${fleet[second]}"
                assertFalse(placements[first].cellSet.intersects(taken), message)
            }
        }
    }
}
