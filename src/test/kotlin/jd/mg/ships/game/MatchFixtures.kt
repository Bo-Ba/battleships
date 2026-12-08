package jd.mg.ships.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random
import kotlin.test.fail
import kotlin.time.Duration

internal val FLEET_ONE = listOf(
    ShipPlacement(5, Position(9, 3), VERTICAL),
    ShipPlacement(4, Position(0, 6), HORIZONTAL),
    ShipPlacement(4, Position(4, 5), HORIZONTAL),
    ShipPlacement(3, Position(2, 0), HORIZONTAL),
    ShipPlacement(3, Position(5, 2), HORIZONTAL),
    ShipPlacement(3, Position(3, 8), HORIZONTAL),
    ShipPlacement(2, Position(6, 9), HORIZONTAL),
    ShipPlacement(2, Position(3, 3), HORIZONTAL),
    ShipPlacement(2, Position(1, 2), VERTICAL),
    ShipPlacement(2, Position(9, 0), VERTICAL),
)

internal val FLEET_TWO = listOf(
    ShipPlacement(5, Position(0, 5), HORIZONTAL),
    ShipPlacement(4, Position(2, 7), HORIZONTAL),
    ShipPlacement(4, Position(4, 2), HORIZONTAL),
    ShipPlacement(3, Position(0, 7), VERTICAL),
    ShipPlacement(3, Position(0, 3), HORIZONTAL),
    ShipPlacement(3, Position(8, 7), VERTICAL),
    ShipPlacement(2, Position(9, 4), VERTICAL),
    ShipPlacement(2, Position(8, 0), HORIZONTAL),
    ShipPlacement(2, Position(1, 0), VERTICAL),
    ShipPlacement(2, Position(3, 0), HORIZONTAL),
)

internal val ONE_DESTROYER_AT_NINE_ZERO = FLEET_ONE.single { it.position == Position(9, 0) }

internal val TWO_DESTROYER_AT_NINE_FOUR = FLEET_TWO.single { it.position == Position(9, 4) }

internal val OFF_BOARD = Position(-1, -1)

internal val ALL_POSITIONS_ROW_BY_ROW = (0 until 10).flatMap { y -> (0 until 10).map { x -> Position(x, y) } }

internal fun cellsOf(fleet: List<ShipPlacement>): List<Position> =
    fleet.flatMap { ship ->
        List(ship.size) { offset ->
            when (ship.direction) {
                HORIZONTAL -> Position(ship.position.x + offset, ship.position.y)
                VERTICAL -> Position(ship.position.x, ship.position.y + offset)
            }
        }
    }

internal fun waterAround(fleet: List<ShipPlacement>): List<Position> = ALL_POSITIONS_ROW_BY_ROW - cellsOf(fleet).toSet()

internal typealias Reply<T> = () -> T

internal fun <T> replies(values: List<T>): List<Reply<T>> = values.map { value -> { value } }

internal val FORFEIT_BY_INVALID_SHOTS: List<Reply<Position>> = replies(List(3) { OFF_BOARD })

internal data class PlaceShipCall(val ownFleet: List<ShipPlacement>, val remainingShipSizes: List<Int>)

internal class ScriptedBot(
    placements: List<Reply<ShipPlacement>>,
    shots: List<Reply<Position>> = emptyList(),
    private val reactToResult: (Shot) -> Unit = {},
) : Bot {
    private val pendingPlacements = ArrayDeque(placements)
    private val pendingShots = ArrayDeque(shots)
    val placeShipCalls = mutableListOf<PlaceShipCall>()
    val offeredPositions = mutableListOf<List<Position>>()
    val shotResults = mutableListOf<Shot>()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        placeShipCalls += PlaceShipCall(ownFleet.toList(), remainingShipSizes.toList())
        val reply = pendingPlacements.removeFirstOrNull() ?: fail("No scripted placement left")
        return reply()
    }

    override fun chooseShot(availablePositions: List<Position>): Position {
        offeredPositions += availablePositions.toList()
        val reply = pendingShots.removeFirstOrNull() ?: fail("No scripted shot left")
        return reply()
    }

    override fun onShotResult(shot: Shot) {
        shotResults += shot
        reactToResult(shot)
    }
}

internal class EventRecorder : MatchListener {
    val events = mutableListOf<MatchEvent>()

    override fun onEvent(event: MatchEvent) {
        events += event
    }
}

internal class FixedCoin(private val result: Boolean) : Random() {
    override fun nextBits(bitCount: Int): Int = fail("Only the coin toss may use randomness")

    override fun nextBoolean(): Boolean = result
}

internal class FakeClock {
    var nanos = 0L
        private set

    fun advanceBy(duration: Duration) {
        nanos += duration.inWholeNanoseconds
    }
}

internal fun matchBetween(
    playerOne: Bot,
    playerTwo: Bot,
    recorder: EventRecorder,
    coin: Random = FixedCoin(true),
    clock: FakeClock = FakeClock(),
): Match = Match(playerOne, playerTwo, coin, nanoTime = { clock.nanos }, recorder)
