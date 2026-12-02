package com.gumygam.arcabba.core

/**
 * Official ARC scoring: each test output gets [TRIES] attempts and must match
 * exactly (size and every cell). A puzzle is solved when every test output is solved.
 */
data class TestAttempt(val triesUsed: Int = 0, val solved: Boolean = false) {
    val triesLeft get() = Rules.TRIES - triesUsed
    val failed get() = !solved && triesLeft <= 0
}

sealed interface SubmitResult {
    data object Correct : SubmitResult
    data class Wrong(val triesLeft: Int, val sizeMismatch: Boolean) : SubmitResult
    data object OutOfTries : SubmitResult
}

object Rules {
    const val TRIES = 3

    fun submit(state: TestAttempt, answer: Grid, expected: Grid): Pair<TestAttempt, SubmitResult> {
        check(!state.solved && !state.failed) { "test already finished" }
        val used = state.triesUsed + 1
        return if (answer == expected) {
            TestAttempt(used, solved = true) to SubmitResult.Correct
        } else {
            val next = TestAttempt(used, solved = false)
            val mismatch = answer.rows != expected.rows || answer.cols != expected.cols
            next to if (next.failed) SubmitResult.OutOfTries else SubmitResult.Wrong(next.triesLeft, mismatch)
        }
    }

    /**
     * Stars for a solved puzzle: 3 if every test was right first time,
     * 2 if the worst test took two tries, 1 otherwise. A puzzle retried after
     * a failure is capped at 1 star.
     */
    fun stars(attempts: List<TestAttempt>, retriedAfterFail: Boolean): Int {
        if (attempts.isEmpty() || !attempts.all { it.solved }) return 0
        if (retriedAfterFail) return 1
        return when (attempts.maxOf { it.triesUsed }) {
            1 -> 3
            2 -> 2
            else -> 1
        }
    }
}
