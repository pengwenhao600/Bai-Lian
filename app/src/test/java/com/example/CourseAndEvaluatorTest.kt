package com.example

import com.example.ai.SmartRecognitionConfig
import com.example.data.CourseJsonParser
import com.example.data.ParseCourseResult
import com.example.data.QuizJson
import com.example.feedback.FeedbackCue
import com.example.feedback.FeedbackToneSynth
import com.example.quiz.AnswerEvaluator
import com.example.quiz.EvaluationResult
import com.example.quiz.ReviewPassEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseAndEvaluatorTest {

    @Test
    fun `rejects grammatical inflection mismatch such as names for name`() {
        val quiz = QuizJson(id = "q1", type = "fill", answer = "name")
        val result = AnswerEvaluator.evaluate("names", quiz)
        assertTrue(
            "Expected names to be rejected for answer 'name', got $result",
            result is EvaluationResult.NeedsAiOrWrong
        )
    }

    @Test
    fun `rejects short word and distinct word swaps`() {
        val shortQuiz = QuizJson(id = "q2", type = "fill", answer = "his")
        assertTrue(AnswerEvaluator.evaluate("has", shortQuiz) is EvaluationResult.NeedsAiOrWrong)

        val workQuiz = QuizJson(id = "q3", type = "fill", answer = "work")
        assertTrue(AnswerEvaluator.evaluate("word", workQuiz) is EvaluationResult.NeedsAiOrWrong)

        val yourQuiz = QuizJson(id = "q4", type = "fill", answer = "your")
        assertTrue(AnswerEvaluator.evaluate("yours", yourQuiz) is EvaluationResult.NeedsAiOrWrong)
    }

    @Test
    fun `accepts genuine single word typo and exact match ignoring punctuation`() {
        val helloQuiz = QuizJson(id = "q5", type = "fill", answer = "hello")
        val typoResult = AnswerEvaluator.evaluate("helo", helloQuiz)
        assertTrue(
            "Expected genuine typo 'helo' to be accepted with typos, got $typoResult",
            typoResult is EvaluationResult.AcceptedWithTypos
        )

        val orderQuiz = QuizJson(
            id = "q6",
            type = "order",
            answer = "What's your name?"
        )
        val exactResult = AnswerEvaluator.evaluate("Whats your name", orderQuiz)
        assertTrue(exactResult is EvaluationResult.ExactMatch)
    }

    @Test
    fun `parses words and order quiz type from course json`() {
        val json = """
            {
              "schemaVersion": 1,
              "id": "test-course",
              "title": "Test Course",
              "units": [
                {
                  "id": "u1",
                  "title": "Unit 1",
                  "words": [
                    {
                      "word": "morning",
                      "phonetic": "/ˈmɔːnɪŋ/",
                      "pos": "n.",
                      "meaning": "早晨"
                    }
                  ],
                  "quizzes": [
                    {
                      "type": "ORDER",
                      "prompt": "组词成句",
                      "wordBank": ["Good", "morning"],
                      "answer": "Good morning."
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = CourseJsonParser.parseAndValidate(json)
        assertTrue(result is ParseCourseResult.Success)
        val course = (result as ParseCourseResult.Success).course
        assertEquals(1, course.units.first().words.size)
        assertEquals("u1_w1", course.units.first().words.first().id)
        assertEquals("order", course.units.first().quizzes.first().type)
    }

    @Test
    fun `smart recognition config resolves shared and overridden credentials`() {
        val config = SmartRecognitionConfig(
            baseUrl = "https://api.example.com/v1",
            apiKey = "sk-shared",
            judgeEnabled = true,
            sttEnabled = true,
            ttsEnabled = false,
            sttBaseUrl = "https://stt.custom.local/v1",
            sttApiKey = "sk-stt-only"
        )
        assertTrue(config.isJudgeConfigured)
        assertTrue(config.isSttConfigured)
        assertFalse(config.isTtsConfigured)
        assertEquals(2, config.activeModuleCount)
        assertEquals("https://api.example.com/v1", config.resolvedJudgeBaseUrl())
        assertEquals("sk-shared", config.resolvedJudgeApiKey())
        assertEquals("https://stt.custom.local/v1", config.resolvedSttBaseUrl())
        assertEquals("sk-stt-only", config.resolvedSttApiKey())
    }

    @Test
    fun `review pass evaluator rejects strictly over 40 percent wrong`() {
        assertTrue(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 5, totalQuizzes = 5))
        assertTrue(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 3, totalQuizzes = 5)) // 40% wrong passes
        assertFalse(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 2, totalQuizzes = 5)) // 60% wrong rejected
        assertTrue(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 6, totalQuizzes = 10)) // 40% wrong passes
        assertFalse(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 5, totalQuizzes = 10)) // 50% wrong rejected
        assertTrue(ReviewPassEvaluator.isReviewPassed(firstRoundCorrect = 0, totalQuizzes = 0))
        assertEquals(40, ReviewPassEvaluator.errorRatePercent(firstRoundCorrect = 6, totalQuizzes = 10))
        assertEquals(60, ReviewPassEvaluator.errorRatePercent(firstRoundCorrect = 2, totalQuizzes = 5))
    }

    @Test
    fun `feedback cues synthesize non-empty gentle pcm audio and distinct pitch contours`() {
        assertEquals(
            setOf(
                FeedbackCue.ANSWER_CORRECT,
                FeedbackCue.ANSWER_WRONG,
                FeedbackCue.LESSON_COMPLETE,
                FeedbackCue.REVIEW_PASS,
                FeedbackCue.REVIEW_FAIL
            ),
            FeedbackCue.entries.toSet()
        )
        FeedbackCue.entries.forEach { cue ->
            assertEquals(cue.vibrationTimings.size, cue.vibrationAmplitudes.size)
            assertTrue(cue.vibrationTimings.size >= 4)
            val pcm = FeedbackToneSynth.synthesizePcm(cue)
            assertTrue("Expected non-empty PCM for $cue", pcm.isNotEmpty())
            assertTrue("Expected non-silent PCM for $cue", pcm.any { it != 0.toShort() })
            val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue(
                "Expected gentle non-loud peak for $cue, got $peak",
                peak <= (Short.MAX_VALUE * 0.48).toInt()
            )
        }

        val correctFreqs = FeedbackToneSynth.segmentsFor(FeedbackCue.ANSWER_CORRECT).map { it.frequencyHz }
        val wrongFreqs = FeedbackToneSynth.segmentsFor(FeedbackCue.ANSWER_WRONG).map { it.frequencyHz }
        assertTrue(correctFreqs.last() > correctFreqs.first())
        assertTrue(wrongFreqs.last() < wrongFreqs.first())
        assertTrue(wrongFreqs.max() < correctFreqs.min())
    }

    @Test
    fun `language options always display invariant native names`() {
        assertEquals("简体中文", com.example.settings.AppLanguage.ZH_CN.nativeLabel)
        assertEquals("English", com.example.settings.AppLanguage.EN.nativeLabel)
        assertEquals("简体中文", com.example.ui.i18n.ZhCnStrings.languageChineseNative)
        assertEquals("English", com.example.ui.i18n.ZhCnStrings.languageEnglishNative)
        assertEquals("简体中文", com.example.ui.i18n.EnStrings.languageChineseNative)
        assertEquals("English", com.example.ui.i18n.EnStrings.languageEnglishNative)
    }
}
