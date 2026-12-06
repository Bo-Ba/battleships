package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

internal class OpponentKnowledge {
    var misses: CellSet = CellSet.EMPTY
        private set
    var unresolvedHits: CellSet = CellSet.EMPTY
        private set
    var sunkCells: CellSet = CellSet.EMPTY
        private set
    var remainingSizes: List<Int> = FLEET_SHIP_SIZES
        private set

    fun record(shot: Shot) {
        when (shot.result) {
            ShotResult.MISS -> misses += shot.position.toCell()
            ShotResult.HIT -> unresolvedHits += shot.position.toCell()
            ShotResult.SUNK -> recordSunk(shot)
        }
    }

    fun isPossible(placement: Placement): Boolean =
        !placement.cellSet.intersects(misses + sunkCells) && !placement.halo.intersects(unresolvedHits + sunkCells)

    private fun recordSunk(shot: Shot) {
        val ship = requireNotNull(shot.sunkShip) { "The sunk result at ${shot.position} names no ship" }
        require(ship.size in remainingSizes) { "No ship of size ${ship.size} is left to sink" }
        val shipCells = Placement(ship).cellSet
        unresolvedHits -= shipCells
        sunkCells += shipCells
        remainingSizes = remainingSizes - ship.size
    }
}
