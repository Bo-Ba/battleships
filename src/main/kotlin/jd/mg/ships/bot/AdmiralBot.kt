package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

class AdmiralBot internal constructor(random: Random) : Bot {
    constructor() : this(Random.Default)

    private val fleetPlanner = FleetPlanner(random)
    private val shotStrategy: ShotStrategy = DensityShotStrategy(random)
    private var knowledge = OpponentKnowledge()

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        val nextSize = remainingShipSizes.first()
        return fleetPlanner.plan(ownFleet, remainingShipSizes).first { it.size == nextSize }
    }

    override fun chooseShot(availablePositions: List<Position>): Position =
        shotStrategy.chooseShot(knowledge, availablePositions)

    override fun onShotResult(shot: Shot) {
        knowledge = knowledge.updatedWith(shot)
    }
}
