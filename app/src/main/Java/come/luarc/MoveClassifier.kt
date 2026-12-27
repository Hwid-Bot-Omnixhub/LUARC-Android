package com.omnix.luarc

enum class MoveClassification {
    BRILLIANT,
    GREAT,
    BEST,
    EXCELLENT,
    GOOD,
    INACCURACY,
    MISTAKE,
    BLUNDER
}

data class ClassifiedMove(
    val move: String,
    val classification: MoveClassification,
    val centipawnLoss: Int,
    val accuracy: Double
)

object MoveClassifier {

    fun classify(
        move: String,
        moverIsWhite: Boolean,
        evaluationBeforeWhiteCp: Int,
        evaluationAfterWhiteCp: Int
    ): ClassifiedMove {

        // Positive loss means the move worsened the mover's position.
        val loss = if (moverIsWhite) {
            evaluationBeforeWhiteCp - evaluationAfterWhiteCp
        } else {
            evaluationAfterWhiteCp - evaluationBeforeWhiteCp
        }.coerceAtLeast(0)

        val classification = when {
            loss <= 0 -> MoveClassification.BEST
            loss <= 10 -> MoveClassification.EXCELLENT
            loss <= 30 -> MoveClassification.GOOD
            loss <= 60 -> MoveClassification.INACCURACY
            loss <= 120 -> MoveClassification.MISTAKE
            else -> MoveClassification.BLUNDER
        }

        return ClassifiedMove(
            move = move,
            classification = classification,
            centipawnLoss = loss,
            accuracy = calculateAccuracy(loss)
        )
    }

    private fun calculateAccuracy(loss: Int): Double {
        return when {
            loss <= 0 -> 100.0
            loss <= 10 -> 98.0
            loss <= 30 -> 95.0
            loss <= 60 -> 90.0
            loss <= 120 -> 80.0
            loss <= 200 -> 65.0
            loss <= 300 -> 45.0
            else -> 20.0
        }
    }
}
