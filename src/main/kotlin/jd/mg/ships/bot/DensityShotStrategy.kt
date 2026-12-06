package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position
import kotlin.random.Random

internal class DensityShotStrategy(private val random: Random) : ShotStrategy {
    override fun chooseShot(knowledge: OpponentKnowledge, availablePositions: List<Position>): Position =
        densestAvailablePosition(counts(knowledge), availablePositions, random)

    fun counts(knowledge: OpponentKnowledge): IntArray {
        val counts = IntArray(CELL_COUNT)
        for (size in knowledge.remainingSizes) {
            for (placement in PlacementCatalog.forSize(size)) {
                if (isCandidate(placement, knowledge)) {
                    for (cell in placement.cells) counts[cell]++
                }
            }
        }
        return counts
    }

    private fun isCandidate(placement: Placement, knowledge: OpponentKnowledge): Boolean =
        knowledge.isPossible(placement) &&
            (isHunting(knowledge) || placement.cellSet.intersects(knowledge.unresolvedHits))

    private fun isHunting(knowledge: OpponentKnowledge): Boolean = knowledge.unresolvedHits.isEmpty()
}
