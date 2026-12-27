
package com.omnix.luarc

data class DetectedSquare(
    val file: Int,
    val rank: Int,
    val piece: Char?,
    val confidence: Float
)

data class ScannedPosition(
    val fen: String,
    val confidence: Float,
    val valid: Boolean
)

class ChessScanner {

    private val validPieces =
        "KQRBNPkqrbnp".toSet()

    fun createFen(
        squares: List<DetectedSquare>,
        whiteToMove: Boolean = true
    ): ScannedPosition? {

        if (squares.size != 64) return null

        if (squares.any {
            it.file !in 0..7 ||
            it.rank !in 0..7 ||
            it.confidence !in 0f..1f
        }) return null

        if (squares.map { it.file to it.rank }.distinct().size != 64) {
            return null
        }

        if (squares.any {
            it.piece != null && it.piece !in validPieces
        }) return null

        val board = Array(8) { CharArray(8) { '1' } }

        for (square in squares) {
            board[7 - square.rank][square.file] =
                square.piece ?: '1'
        }

        val fenBoard = board.joinToString("/") { row ->
            val result = StringBuilder()
            var empty = 0

            for (piece in row) {
                if (piece == '1') {
                    empty++
                } else {
                    if (empty > 0) {
                        result.append(empty)
                        empty = 0
                    }
                    result.append(piece)
                }
            }

            if (empty > 0) result.append(empty)
            result.toString()
        }

        val whiteKings = squares.count { it.piece == 'K' }
        val blackKings = squares.count { it.piece == 'k' }

        if (whiteKings != 1 || blackKings != 1) {
            return null
        }

        val confidence = squares
            .map { it.confidence }
            .average()
            .toFloat()

        val turn = if (whiteToMove) "w" else "b"

        val fen = "$fenBoard $turn - - 0 1"

        return ScannedPosition(
            fen = fen,
            confidence = confidence,
            valid = true
        )
    }

    fun validateFen(fen: String): Boolean {
        val fields = fen.trim().split(Regex("\\s+"))

        if (fields.size != 6) return false

        val ranks = fields[0].split("/")

        if (ranks.size != 8) return false

        for (rank in ranks) {
            var count = 0

            for (character in rank) {
                when {
                    character in '1'..'8' -> {
                        count += character.digitToInt()
                    }

                    character in validPieces -> count++

                    else -> return false
                }
            }

            if (count != 8) return false
        }

        return fields[1] in listOf("w", "b")
    }
}
