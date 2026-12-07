package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult.HIT
import jd.mg.ships.tournament.api.ShotResult.MISS
import jd.mg.ships.tournament.api.ShotResult.SUNK

internal data class OpponentKnowledge(
    val misses: CellSet = CellSet.EMPTY,
    val unresolvedHits: CellSet = CellSet.EMPTY,
    val sunkCells: CellSet = CellSet.EMPTY,
    val remainingSizes: List<Int> = GameRules.SHIP_SIZES,
) {
    fun updatedWith(shot: Shot): OpponentKnowledge =
        when (shot.result) {
            MISS -> copy(misses = misses + shot.position.toCell())
            HIT -> copy(unresolvedHits = unresolvedHits + shot.position.toCell())
            SUNK -> updatedWithSunkShip(shot)
        }

    fun isPossible(placement: Placement): Boolean =
        !placement.cellSet.intersects(misses + sunkCells) && !placement.halo.intersects(unresolvedHits + sunkCells)

    private fun updatedWithSunkShip(shot: Shot): OpponentKnowledge {
        val ship = requireNotNull(shot.sunkShip) { "The sunk result at ${shot.position} names no ship" }
        require(ship.size in remainingSizes) { "No ship of size ${ship.size} is left to sink" }
        val shipCells = Placement(ship).cellSet
        return copy(
            unresolvedHits = unresolvedHits - shipCells,
            sunkCells = sunkCells + shipCells,
            remainingSizes = remainingSizes - ship.size,
        )
    }
}
