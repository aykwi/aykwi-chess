/* SPDX-License-Identifier: GPL-3.0-or-later
 * aykwi offline installer implementing the KazeXor Stockfish installer interface.
 */
package app.zaxor.patches.chess.stockfish

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourceFile
import java.io.File

object Engines {
    val abis = setOf("arm64-v8a")
    fun abisIn(entries: List<String>): Set<String> = entries.mapNotNull {
        it.removePrefix("lib/").substringBefore('/').takeIf { value -> value in abis }
    }.toSet()
    fun install(chosen: Collection<String>, native: Collection<String>, archive: File?) {
        if (chosen.isEmpty() || chosen.any { it != "arm64-v8a" } || "arm64-v8a" !in native)
            throw PatchException("This aykwi bundle requires the original ARM64 APK")
        val target = resourceFile("lib/arm64-v8a/libstockfish.so")
        target.parentFile.mkdirs()
        val stream = javaClass.classLoader.getResourceAsStream("engine/stockfish-arm64")
            ?: throw PatchException("Embedded Stockfish 19 missing")
        stream.use { input -> target.outputStream().use { input.copyTo(it) } }
    }
}
