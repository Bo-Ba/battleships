package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position
import kotlin.random.Random

internal class DensityShotStrategy(private val random: Random) : ShotStrategy {

    override fun chooseShot(knowledge: OpponentKnowledge, availablePositions: List<Position>): Position {
        val placementsPerCell = countPlacementsPerCell(knowledge)
        return chooseMostCovered(availablePositions, placementsPerCell)
    }

    fun countPlacementsPerCell(knowledge: OpponentKnowledge): IntArray {
        val placementsPerCell = IntArray(CELL_COUNT)
        for (size in knowledge.remainingSizes) {
            for (placement in PlacementCatalog.forSize(size)) {
                if (isCandidate(placement, knowledge)) {
                    for (cell in placement.cells) placementsPerCell[cell]++
                }
            }
        }
        return placementsPerCell
    }

    private fun isCandidate(placement: Placement, knowledge: OpponentKnowledge): Boolean =
        knowledge.isPossible(placement) &&
            (isHunting(knowledge) || placement.cellSet.intersects(knowledge.unresolvedHits))

    private fun isHunting(knowledge: OpponentKnowledge): Boolean = knowledge.unresolvedHits.isEmpty()

    private fun chooseMostCovered(positions: List<Position>, placementsPerCell: IntArray): Position {
        var highestCoverage = Int.MIN_VALUE
        val mostCovered = mutableListOf<Position>()
        for (position in positions) {
            val coverage = placementsPerCell[position.toCell()]
            if (coverage > highestCoverage) {
                highestCoverage = coverage
                mostCovered.clear()
            }
            if (coverage == highestCoverage) mostCovered.add(position)
        }
        return mostCovered.random(random)
    }
}
