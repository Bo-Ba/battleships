package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail

class FleetPlannerTest {
    private val boardRange = 0..9
    private val planTimeBudgetMillis = 50.0
    private val moveTimeLimitMillis = 500.0

    @Test
    fun `a planned fleet has every ship on the board with no overlap and no shared edge`() {
        repeat(200) { seed ->
            // when
            val ships = FleetPlanner(Random(seed)).plan(emptyList(), GameRules.SHIP_SIZES)

            // then
            assertEquals(GameRules.SHIP_SIZES, ships.map { it.size }, "seed $seed")
            assertLegalLayout(ships, "seed $seed")
        }
    }

    @Test
    fun `ships come largest first whatever the order of the requested sizes`() {
        // given
        val shuffledSizes = listOf(2, 3, 5, 2, 4, 3, 2, 4, 3, 2)

        // when
        val ships = FleetPlanner(Random(1)).plan(emptyList(), shuffledSizes)

        // then
        assertEquals(GameRules.SHIP_SIZES, ships.map { it.size })
    }

    @Test
    fun `the same seed gives the same layout`() {
        // when
        val first = FleetPlanner(Random(42), nanoTime = STOPPED_CLOCK).plan(emptyList(), GameRules.SHIP_SIZES)
        val second = FleetPlanner(Random(42), nanoTime = STOPPED_CLOCK).plan(emptyList(), GameRules.SHIP_SIZES)

        // then
        assertEquals(first, second)
    }

    @Test
    fun `ships sit on the outer ring as often as in a uniformly drawn layout`() {
        // given
        val planner = FleetPlanner(Random(2026), nanoTime = STOPPED_CLOCK)

        // when
        val meanRingCells = (1..1000).map { ringCellCount(planner.plan(emptyList(), GameRules.SHIP_SIZES)) }.average()

        // then
        assertTrue(meanRingCells in 13.0..14.0, "mean ship cells on the outer ring: $meanRingCells")
    }

    @Test
    fun `the sequential fallback plans a legal fleet`() {
        repeat(200) { seed ->
            // when
            val ships = FleetPlanner(Random(seed), maxAttempts = 0).plan(emptyList(), GameRules.SHIP_SIZES)

            // then
            assertEquals(GameRules.SHIP_SIZES, ships.map { it.size }, "seed $seed")
            assertLegalLayout(ships, "seed $seed")
        }
    }

    @Test
    fun `a plan that runs out of time places the ships one by one`() {
        // given
        val outOfTime = FleetPlanner(Random(7), nanoTime = clockAdvancingBy(PLAN_TIME_LIMIT_NANOS))

        // when
        val ships = outOfTime.plan(emptyList(), GameRules.SHIP_SIZES)

        // then
        assertEquals(FleetPlanner(Random(7), maxAttempts = 0).plan(emptyList(), GameRules.SHIP_SIZES), ships)
    }

    @Test
    fun `uniform draws keep clear of the fixed ships`() {
        repeat(50) { seed ->
            // given
            val planner = FleetPlanner(Random(seed))

            // when & then
            assertPlansAroundFixedShips(planner, "seed $seed")
        }
    }

    @Test
    fun `the sequential fallback keeps clear of the fixed ships`() {
        repeat(50) { seed ->
            // given
            val planner = FleetPlanner(Random(seed), maxAttempts = 0)

            // when & then
            assertPlansAroundFixedShips(planner, "seed $seed")
        }
    }

    @Test
    fun `an impossible fleet fails instead of hanging`() {
        // given
        val thirtyCarriers = List(30) { 5 }

        // when & then
        assertFailsWith<IllegalStateException> {
            FleetPlanner(Random(1), maxAttempts = 0).plan(emptyList(), thirtyCarriers)
        }
    }

    @Test
    fun `exhausting every attempt and falling back stays within the time budget`() {
        // when
        val firstRunMillis = millisToExhaustEveryAttempt()
        val fastestWarmRunMillis = (1..5).minOf { millisToExhaustEveryAttempt() }

        // then
        assertTrue(firstRunMillis < moveTimeLimitMillis, "the first run took $firstRunMillis ms")
        assertTrue(fastestWarmRunMillis < planTimeBudgetMillis, "the fastest warm run took $fastestWarmRunMillis ms")
    }

    @Test
    fun `the slowest of many seeded plans stays within the time budget`() {
        // when
        val slowestMillis = (0 until 500).maxOf { seed ->
            val start = System.nanoTime()
            FleetPlanner(Random(seed)).plan(emptyList(), GameRules.SHIP_SIZES)
            millisSince(start)
        }

        // then
        assertTrue(slowestMillis < planTimeBudgetMillis, "the slowest plan took $slowestMillis ms")
    }

    private fun millisToExhaustEveryAttempt(): Double {
        val start = System.nanoTime()
        val ships = FleetPlanner(AlwaysZeroRandom).plan(emptyList(), GameRules.SHIP_SIZES)
        val elapsedMillis = millisSince(start)
        assertEquals(GameRules.SHIP_SIZES, ships.map { it.size })
        assertLegalLayout(ships, "always-zero random")
        return elapsedMillis
    }

    private fun millisSince(startNanos: Long): Double = (System.nanoTime() - startNanos) / 1_000_000.0

    private fun assertPlansAroundFixedShips(planner: FleetPlanner, context: String) {
        val fixed = listOf(
            ShipPlacement(5, Position(2, 0), HORIZONTAL),
            ShipPlacement(4, Position(0, 3), VERTICAL),
            ShipPlacement(4, Position(4, 5), HORIZONTAL),
        )
        val remainingSizes = listOf(3, 3, 3, 2, 2, 2, 2)

        val ships = planner.plan(fixed, remainingSizes)

        assertEquals(remainingSizes, ships.map { it.size }, context)
        assertLegalLayout(fixed + ships, context)
    }

    private fun assertLegalLayout(ships: List<ShipPlacement>, context: String) {
        val positions = ships.map { positionsOf(it) }
        positions.flatten().forEach { assertTrue(it.isOnBoard(), "$context: $it is off the board") }
        for (first in ships.indices) {
            for (second in first + 1 until ships.size) {
                if (positions[first].any { a -> positions[second].any { b -> overlapOrShareEdge(a, b) } }) {
                    fail("$context: ${ships[first]} overlaps or shares an edge with ${ships[second]}")
                }
            }
        }
    }

    private fun ringCellCount(ships: List<ShipPlacement>): Int =
        ships.flatMap { positionsOf(it) }.count { it.isOnRing() }

    private fun positionsOf(ship: ShipPlacement): List<Position> =
        (0 until ship.size).map { offset ->
            when (ship.direction) {
                HORIZONTAL -> Position(ship.position.x + offset, ship.position.y)
                VERTICAL -> Position(ship.position.x, ship.position.y + offset)
            }
        }

    private fun overlapOrShareEdge(a: Position, b: Position): Boolean = abs(a.x - b.x) + abs(a.y - b.y) <= 1

    private fun Position.isOnBoard(): Boolean = x in boardRange && y in boardRange

    private fun Position.isOnRing(): Boolean =
        x == boardRange.first || x == boardRange.last || y == boardRange.first || y == boardRange.last

    private object AlwaysZeroRandom : Random() {
        override fun nextBits(bitCount: Int): Int = 0
    }
}
