package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

internal object ShootingFixtures {
    fun miss(x: Int, y: Int): Shot = Shot(Position(x, y), ShotResult.MISS)

    fun hit(x: Int, y: Int): Shot = Shot(Position(x, y), ShotResult.HIT)

    fun sunk(x: Int, y: Int, ship: ShipPlacement): Shot = Shot(Position(x, y), ShotResult.SUNK, ship)

    fun horizontal(size: Int, x: Int, y: Int): ShipPlacement = ShipPlacement(size, Position(x, y), Direction.HORIZONTAL)

    fun vertical(size: Int, x: Int, y: Int): ShipPlacement = ShipPlacement(size, Position(x, y), Direction.VERTICAL)

    fun knowledgeAfter(vararg shots: Shot): OpponentKnowledge {
        val knowledge = OpponentKnowledge()
        shots.forEach { knowledge.record(it) }
        return knowledge
    }

    fun cellsAt(vararg positions: Position): CellSet = CellSet.of(*positions.map { it.toCell() }.toIntArray())
}
