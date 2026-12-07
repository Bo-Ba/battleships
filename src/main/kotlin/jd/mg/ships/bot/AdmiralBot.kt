package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

class AdmiralBot internal constructor(random: Random, nanoTime: () -> Long = System::nanoTime) : Bot {
    constructor() : this(Random.Default)

    private val fleetPlanner = FleetPlanner(random, nanoTime = nanoTime)
    private val shotStrategy: ShotStrategy = DensityShotStrategy(random)
    private var plannedShips: List<ShipPlacement> = emptyList()
    private var knowledge = OpponentKnowledge()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        if (plannedShips.size != remainingShipSizes.size) {
            plannedShips = fleetPlanner.plan(ownFleet, remainingShipSizes)
        }
        val nextSize = remainingShipSizes.first()
        val ship = plannedShips.first { it.size == nextSize }
        plannedShips = plannedShips - ship
        return ship
    }

    override fun chooseShot(availablePositions: List<Position>): Position =
        shotStrategy.chooseShot(knowledge, availablePositions)

    override fun onShotResult(shot: Shot) {
        knowledge = knowledge.updatedWith(shot)
    }
}
