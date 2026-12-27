package com.omnix.luarc

data class PlayerStats(
    val totalMoves: Int,
    val averageAccuracy: Double,
    val averageCentipawnLoss: Double,
    val bestMoves: Int,
    val excellentMoves: Int,
    val goodMoves: Int,
    val inaccuracies: Int,
    val mistakes: Int,
    val blunders: Int
)

class StatsManager {

    private val whiteMoves = mutableListOf<ClassifiedMove>()
    private val blackMoves = mutableListOf<ClassifiedMove>()

    @Synchronized
    fun addMove(move: ClassifiedMove, isWhite: Boolean) {
        val destination = if (isWhite) whiteMoves else blackMoves
        destination.add(move)
    }

    @Synchronized
    fun getWhiteStats(): PlayerStats = calculate(whiteMoves)

    @Synchronized
    fun getBlackStats(): PlayerStats = calculate(blackMoves)

    @Synchronized
    fun getAllMoves(): List<ClassifiedMove> {
        return (whiteMoves + blackMoves).toList()
    }

    @Synchronized
    fun getAccuracyGraph(isWhite: Boolean): List<Double> {
        val moves = if (isWhite) whiteMoves else blackMoves
        return moves.map { it.accuracy }
    }

    @Synchronized
    fun reset() {
        whiteMoves.clear()
        blackMoves.clear()
    }

    private fun calculate(moves: List<ClassifiedMove>): PlayerStats {

        if (moves.isEmpty()) {
            return PlayerStats(
                totalMoves = 0,
                averageAccuracy = 0.0,
                averageCentipawnLoss = 0.0,
                bestMoves = 0,
                excellentMoves = 0,
                goodMoves = 0,
                inaccuracies = 0,
                mistakes = 0,
                blunders = 0
            )
        }

        return PlayerStats(
            totalMoves = moves.size,

            averageAccuracy = moves.map { it.accuracy }.average(),

            averageCentipawnLoss =
                moves.map { it.centipawnLoss.toDouble() }.average(),

            bestMoves = moves.count {
                it.classification == MoveClassification.BEST
            },

            excellentMoves = moves.count {
                it.classification == MoveClassification.EXCELLENT
            },

            goodMoves = moves.count {
                it.classification == MoveClassification.GOOD
            },

            inaccuracies = moves.count {
                it.classification == MoveClassification.INACCURACY
            },

            mistakes = moves.count {
                it.classification == MoveClassification.MISTAKE
            },

            blunders = moves.count {
                it.classification == MoveClassification.BLUNDER
            }
        )
    }
}
