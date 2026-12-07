package jd.mg.ships.bot

import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

private const val MAX_SEQUENTIAL_RESTARTS = 1000

private const val ATTEMPTS_BETWEEN_CLOCK_READS = 1024

internal const val PLAN_TIME_LIMIT_NANOS = 250_000_000L

internal class FleetPlanner(
    private val random: Random,
    private val maxAttempts: Int = 500_000,
    private val nanoTime: () -> Long = System::nanoTime,
) {

    fun plan(placed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement> {
        val startedAt = nanoTime()
        val blocked = placed.fold(CellSet.EMPTY) { cells, ship -> cells + Placement(ship).footprint }
        val candidatesPerShip = sizes.sortedDescending().map { PlacementCatalog.forSize(it) }
        val placements =
            drawUniformly(blocked, candidatesPerShip, startedAt) ?: placeSequentially(blocked, candidatesPerShip)
        checkNotNull(placements) { "No legal layout of ship sizes $sizes beside $placed" }
        return placements.map { it.ship }
    }

    private fun drawUniformly(
        blocked: CellSet,
        candidatesPerShip: List<List<Placement>>,
        startedAt: Long,
    ): List<Placement>? {
        val picks = IntArray(candidatesPerShip.size)
        attempts@ for (attempt in 0 until maxAttempts) {
            if (attempt % ATTEMPTS_BETWEEN_CLOCK_READS == 0 && isOutOfTime(startedAt)) return null
            var blockedLow = blocked.low
            var blockedHigh = blocked.high
            for (index in candidatesPerShip.indices) {
                val pick = random.nextInt(candidatesPerShip[index].size)
                val placement = candidatesPerShip[index][pick]
                if (placement.overlaps(blockedLow, blockedHigh)) continue@attempts
                blockedLow = blockedLow or placement.cellSet.low or placement.halo.low
                blockedHigh = blockedHigh or placement.cellSet.high or placement.halo.high
                picks[index] = pick
            }
            return candidatesPerShip.mapIndexed { index, candidates -> candidates[picks[index]] }
        }
        return null
    }

    private fun isOutOfTime(startedAt: Long): Boolean = nanoTime() - startedAt >= PLAN_TIME_LIMIT_NANOS

    private fun placeSequentially(blocked: CellSet, candidatesPerShip: List<List<Placement>>): List<Placement>? {
        repeat(MAX_SEQUENTIAL_RESTARTS) {
            val placements = tryPlaceSequentially(blocked, candidatesPerShip)
            if (placements != null) return placements
        }
        return null
    }

    private fun tryPlaceSequentially(blocked: CellSet, candidatesPerShip: List<List<Placement>>): List<Placement>? {
        var taken = blocked
        val placements = ArrayList<Placement>(candidatesPerShip.size)
        for (candidates in candidatesPerShip) {
            val legal = candidates.filterNot { it.cellSet.intersects(taken) }
            if (legal.isEmpty()) return null
            val placement = legal[random.nextInt(legal.size)]
            placements.add(placement)
            taken += placement.footprint
        }
        return placements
    }
}

private fun Placement.overlaps(blockedLow: Long, blockedHigh: Long): Boolean =
    (cellSet.low and blockedLow) != 0L || (cellSet.high and blockedHigh) != 0L
