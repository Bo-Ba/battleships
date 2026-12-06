package jd.mg.ships.bot

import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

private const val MAX_SEQUENTIAL_RESTARTS = 1000

internal class FleetLayout(private val random: Random, private val maxAttempts: Int = 1_000_000) {
    fun plan(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement> {
        val blocked = fixed.fold(CellSet.EMPTY) { cells, ship -> cells + Placement(ship).footprint }
        val catalogs = sizes.sortedDescending().map { PlacementCatalog.forSize(it) }
        val placements = drawUniformly(blocked, catalogs) ?: placeSequentially(blocked, catalogs)
        checkNotNull(placements) { "No legal layout of ship sizes $sizes beside $fixed" }
        return placements.map { it.ship }
    }

    private fun drawUniformly(blocked: CellSet, catalogs: List<List<Placement>>): List<Placement>? {
        val picks = IntArray(catalogs.size)
        attempts@ for (attempt in 1..maxAttempts) {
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
        return null
    }

    private fun placeSequentially(blocked: CellSet, catalogs: List<List<Placement>>): List<Placement>? {
        repeat(MAX_SEQUENTIAL_RESTARTS) {
            val placements = tryPlaceSequentially(blocked, catalogs)
            if (placements != null) return placements
        }
        return null
    }

    private fun tryPlaceSequentially(blocked: CellSet, catalogs: List<List<Placement>>): List<Placement>? {
        var taken = blocked
        val placements = ArrayList<Placement>(catalogs.size)
        for (catalog in catalogs) {
            val legal = catalog.filterNot { it.cellSet.intersects(taken) }
            if (legal.isEmpty()) return null
            val placement = legal[random.nextInt(legal.size)]
            placements.add(placement)
            taken += placement.footprint
        }
        return placements
    }
}

private val Placement.footprint: CellSet
    get() = cellSet + halo

private fun Placement.overlaps(blockedLow: Long, blockedHigh: Long): Boolean =
    (cellSet.low and blockedLow) != 0L || (cellSet.high and blockedHigh) != 0L
