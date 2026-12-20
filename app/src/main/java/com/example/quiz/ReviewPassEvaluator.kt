package com.example.quiz

/**
 * Evaluates whether a review session meets the accuracy threshold.
 * Wrong answers strictly exceeding 40% (> 40%) fail the review and reject unit completion.
 */
object ReviewPassEvaluator {
    const val MAX_ERROR_PERCENT = 40

    fun isReviewPassed(firstRoundCorrect: Int, totalQuizzes: Int): Boolean {
        if (totalQuizzes <= 0) return true
        val clampedCorrect = firstRoundCorrect.coerceIn(0, totalQuizzes)
        val wrongCount = totalQuizzes - clampedCorrect
        return wrongCount * 100 <= totalQuizzes * MAX_ERROR_PERCENT
    }

    fun errorRatePercent(firstRoundCorrect: Int, totalQuizzes: Int): Int {
        if (totalQuizzes <= 0) return 0
        val clampedCorrect = firstRoundCorrect.coerceIn(0, totalQuizzes)
        val wrongCount = totalQuizzes - clampedCorrect
        return ((wrongCount * 100f) / totalQuizzes.toFloat()).toInt()
    }
}
