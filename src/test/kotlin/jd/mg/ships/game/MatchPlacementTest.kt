package jd.mg.ships.game

import jd.mg.ships.game.MatchEvent.MatchEnded
import jd.mg.ships.game.MatchEvent.ShipPlaced
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

class MatchPlacementTest {
    private val recorder = EventRecorder()
    private val outOfBounds = ShipPlacement(5, Position(6, 0), HORIZONTAL)
    private val unavailableSize = ShipPlacement(6, Position(0, 0), HORIZONTAL)
    private val failing: Reply<ShipPlacement> = { throw IllegalStateException("bot bug") }

    @Test
    fun `player one places its whole fleet first and ships are placed in acceptance order`() {
        // given
        val one = ScriptedBot(replies(FLEET_ONE), FORFEIT_BY_INVALID_SHOTS)
        val two = ScriptedBot(replies(FLEET_TWO), FORFEIT_BY_INVALID_SHOTS)

        // when
        matchBetween(one, two, recorder).play()

        // then
        assertEquals(
            FLEET_ONE.map { ShipPlaced(Player.ONE, it) } + FLEET_TWO.map { ShipPlaced(Player.TWO, it) },
            recorder.events.take(20),
        )
    }

    @Test
    fun `every call gets the accepted ships and the remaining sizes in descending order`() {
        // given
        val smallestFirst = FLEET_ONE.reversed()
        val one = ScriptedBot(replies(smallestFirst), FORFEIT_BY_INVALID_SHOTS)
        val two = ScriptedBot(replies(FLEET_TWO), FORFEIT_BY_INVALID_SHOTS)

        // when
        matchBetween(one, two, recorder).play()

        // then
        assertEquals(
            listOf(
                listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2),
                listOf(5, 4, 4, 3, 3, 3, 2, 2, 2),
                listOf(5, 4, 4, 3, 3, 3, 2, 2),
                listOf(5, 4, 4, 3, 3, 3, 2),
                listOf(5, 4, 4, 3, 3, 3),
                listOf(5, 4, 4, 3, 3),
                listOf(5, 4, 4, 3),
                listOf(5, 4, 4),
                listOf(5, 4),
                listOf(5),
            ),
            one.placeShipCalls.map { it.remainingShipSizes },
        )
        assertEquals((0 until 10).map { smallestFirst.take(it) }, one.placeShipCalls.map { it.ownFleet })
    }

    @Test
    fun `an invalid ship is asked for again and a valid ship resets the count`() {
        // given
        val (carrier, battleship) = FLEET_ONE
        val script = listOf(outOfBounds, outOfBounds, carrier, carrier, unavailableSize, battleship) +
            FLEET_ONE.drop(2)
        val one = ScriptedBot(replies(script), FORFEIT_BY_INVALID_SHOTS)
        val two = ScriptedBot(replies(FLEET_TWO), FORFEIT_BY_INVALID_SHOTS)

        // when
        matchBetween(one, two, recorder).play()

        // then
        assertEquals(14, one.placeShipCalls.size)
        assertEquals(
            FLEET_ONE.map { ShipPlaced(Player.ONE, it) } + FLEET_TWO.map { ShipPlaced(Player.TWO, it) },
            recorder.events.take(20),
        )
    }

    @Test
    fun `three invalid ships in a row from player one lose the match before player two places`() {
        // given
        val one = ScriptedBot(replies(listOf(outOfBounds, unavailableSize, outOfBounds)))
        val two = ScriptedBot(replies(FLEET_TWO))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(listOf<MatchEvent>(ended), recorder.events)
        assertEquals(emptyList(), two.placeShipCalls)
    }

    @Test
    fun `three invalid ships in a row from player two lose the match`() {
        // given
        val carrier = FLEET_TWO.first()
        val overlapping = ShipPlacement(4, Position(0, 5), VERTICAL)
        val one = ScriptedBot(replies(FLEET_ONE))
        val two = ScriptedBot(replies(listOf(carrier, overlapping, overlapping, overlapping)))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.ONE, EndReason.INVALID_MOVES), ended)
        assertEquals(
            FLEET_ONE.map { ShipPlaced(Player.ONE, it) } + ShipPlaced(Player.TWO, carrier) + ended,
            recorder.events,
        )
    }

    @Test
    fun `an exception from placeShip counts as an invalid move`() {
        // given
        val one = ScriptedBot(listOf(failing, { outOfBounds }, failing))
        val two = ScriptedBot(replies(FLEET_TWO))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(3, one.placeShipCalls.size)
    }

    @Test
    fun `an error from placeShip counts as an invalid move`() {
        // given
        val crashing: Reply<ShipPlacement> = { throw NotImplementedError("bot bug") }
        val one = ScriptedBot(listOf(crashing, crashing, crashing))
        val two = ScriptedBot(replies(FLEET_TWO))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(3, one.placeShipCalls.size)
    }

    @Test
    fun `changing the lists a bot receives does not change the engine's view`() {
        // given
        val vandal = ListClearingBot(FLEET_ONE)
        val two = ScriptedBot(replies(FLEET_TWO), FORFEIT_BY_INVALID_SHOTS)

        // when
        matchBetween(vandal, two, recorder).play()

        // then
        assertEquals((0 until 10).map { FLEET_ONE.take(it) }, vandal.calls.map { it.ownFleet })
        assertEquals((0 until 10).map { GameRules.SHIP_SIZES.drop(it) }, vandal.calls.map { it.remainingShipSizes })
        assertEquals(FLEET_ONE.map { ShipPlaced(Player.ONE, it) }, recorder.events.take(10))
    }

    private class ListClearingBot(fleet: List<ShipPlacement>) : Bot {
        private val pendingShips = ArrayDeque(fleet)
        val calls = mutableListOf<PlaceShipCall>()

        override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
            calls += PlaceShipCall(ownFleet.toList(), remainingShipSizes.toList())
            clearIfMutable(ownFleet)
            clearIfMutable(remainingShipSizes)
            return pendingShips.removeFirst()
        }

        override fun chooseShot(availablePositions: List<Position>): Position = OFF_BOARD

        private fun clearIfMutable(list: List<*>) {
            if (list is MutableList<*>) runCatching { list.clear() }
        }
    }
}
