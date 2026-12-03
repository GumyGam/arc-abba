package com.gumygam.arcabba.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class Example(val input: Grid, val output: Grid)

data class Puzzle(
    val id: String,
    val worldId: String,
    val index: Int,
    val difficulty: Double,
    val train: List<Example>,
    val test: List<Example>,
    /** World 0 only: the simple idea this puzzle teaches (shown as a one-line prompt). */
    val family: String? = null,
)

@Serializable
data class WorldInfo(val id: String, val title: String, val subtitle: String, val count: Int)

@Serializable
private data class IndexFile(val version: Int, val worlds: List<WorldInfo>)

@Serializable
private data class RawPuzzle(val id: String, val d: Double, val train: List<List<String>>, val test: List<List<String>>, val f: String? = null)

@Serializable
private data class WorldFile(val world: String, val puzzles: List<RawPuzzle>)

/** Parses the bundled puzzle assets. Pure functions so they run in JVM tests. */
object PuzzleFormat {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseIndex(text: String): List<WorldInfo> = json.decodeFromString<IndexFile>(text).worlds

    fun parseWorld(text: String): List<Puzzle> {
        val file = json.decodeFromString<WorldFile>(text)
        return file.puzzles.mapIndexed { i, p ->
            Puzzle(
                id = p.id,
                worldId = file.world,
                index = i,
                difficulty = p.d,
                train = p.train.map { Example(Grid.decode(it[0]), Grid.decode(it[1])) },
                test = p.test.map { Example(Grid.decode(it[0]), Grid.decode(it[1])) },
                family = p.f,
            )
        }
    }
}
