
package com.omnix.luarc

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class EngineResult(
    val bestMove: String?,
    val evaluationCp: Int?,
    val depth: Int,
    val principalVariation: List<String>
)

class ChessEngine {

    private var process: Process? = null
    private var writer: OutputStreamWriter? = null
    private var reader: BufferedReader? = null

    private var ready = false

    @Synchronized
    fun start(engineFile: File) {

        stop()

        require(engineFile.exists()) {
            "Stockfish executable not found"
        }

        require(engineFile.canExecute()) {
            "Stockfish executable permission missing"
        }

        process = ProcessBuilder(engineFile.absolutePath)
            .redirectErrorStream(true)
            .start()

        writer = OutputStreamWriter(
            process!!.outputStream
        )

        reader = BufferedReader(
            InputStreamReader(process!!.inputStream)
        )

        send("uci")

        if (!waitFor("uciok", 10000)) {
            stop()
            error("Stockfish UCI initialization failed")
        }

        send("isready")

        if (!waitFor("readyok", 10000)) {
            stop()
            error("Stockfish did not become ready")
        }

        ready = true
    }

    @Synchronized
    fun analyze(
        fen: String,
        depth: Int = 12
    ): EngineResult {

        check(ready) {
            "Engine is not running"
        }

        require(depth in 1..30) {
            "Depth must be between 1 and 30"
        }

        require(ChessScanner().validateFen(fen)) {
            "Invalid FEN position"
        }

        send("ucinewgame")
        send("position fen $fen")
        send("go depth $depth")

        var bestMove: String? = null
        var evaluation: Int? = null
        var currentDepth = 0
        var variation = emptyList<String>()

        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < 60000) {

            val line = reader?.readLine() ?: break

            if (line.startsWith("info ")) {

                val tokens = line.split(Regex("\\s+"))

                val depthIndex = tokens.indexOf("depth")
                if (depthIndex >= 0 &&
                    depthIndex + 1 < tokens.size
                ) {
                    currentDepth =
                        tokens[depthIndex + 1].toIntOrNull()
                            ?: currentDepth
                }

                val scoreIndex = tokens.indexOf("score")

                if (scoreIndex >= 0 &&
                    scoreIndex + 2 < tokens.size
                ) {
                    if (tokens[scoreIndex + 1] == "cp") {
                        evaluation =
                            tokens[scoreIndex + 2].toIntOrNull()
                    }
                }

                val pvIndex = tokens.indexOf("pv")

                if (pvIndex >= 0 &&
                    pvIndex + 1 < tokens.size
                ) {
                    variation = tokens.drop(pvIndex + 1)
                }
            }

            if (line.startsWith("bestmove ")) {
                bestMove = line
                    .split(Regex("\\s+"))
                    .getOrNull(1)
                break
            }
        }

        return EngineResult(
            bestMove = bestMove,
            evaluationCp = evaluation,
            depth = currentDepth,
            principalVariation = variation
        )
    }

    private fun send(command: String) {
        writer?.apply {
            write("$command\n")
            flush()
        }
    }

    private fun waitFor(
        expected: String,
        timeout: Long
    ): Boolean {

        val start = System.currentTimeMillis()

        while (System.currentTimeMillis() - start < timeout) {
            val line = reader?.readLine() ?: return false

            if (line.contains(expected)) return true
        }

        return false
    }

    @Synchronized
    fun stop() {
        try {
            if (process != null) {
                send("quit")
                process?.destroy()
            }
        } catch (_: Exception) {
        }

        process = null
        writer = null
        reader = null
        ready = false
    }
}
