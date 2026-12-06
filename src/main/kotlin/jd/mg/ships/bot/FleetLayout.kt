package jd.mg.ships.bot

import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

internal class FleetLayout(private val random: Random) {
    fun plan(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement> {
        val blocked = fixed.fold(CellSet.EMPTY) { cells, ship -> cells + Placement(ship).footprint }
        val catalogs = sizes.sortedDescending().map { PlacementCatalog.forSize(it) }
        return drawUniformly(blocked, catalogs).map { it.ship }
    }

    private fun drawUniformly(blocked: CellSet, catalogs: List<List<Placement>>): List<Placement> {
        val picks = IntArray(catalogs.size)
        attempts@ while (true) {
            var blockedLow = blocked.low
            var blockedHigh = blocked.high
            for (index in catalogs.indices) {
                val pick = random.nextInt(catalogs[index].size)
                val placement = catalogs[index][pick]
                if (placement.overlaps(blockedLow, blockedHigh)) continue@attempts
                blockedLow = blockedLow or placement.cellSet.low or placement.halo.low
                blockedHigh = blockedHigh or placement.cellSet.high or placement.halo.high
                picks[index] = pick
            }
            return catalogs.mapIndexed { index, catalog -> catalog[picks[index]] }
        }
    }
}

private val Placement.footprint: CellSet
    get() = cellSet + halo

private fun Placement.overlaps(blockedLow: Long, blockedHigh: Long): Boolean =
    (cellSet.low and blockedLow) != 0L || (cellSet.high and blockedHigh) != 0L
