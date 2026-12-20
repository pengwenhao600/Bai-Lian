package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CourseSource(val label: String) {
    BUNDLED("内置"),
    LOCAL("本地"),
    URL("在线")
}

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val author: String,
    val language: String,
    val version: String,
    val sourceType: String, // CourseSource.name
    val sourceUrl: String?,
    val importedAt: Long
)

@Entity(
    tableName = "units",
    primaryKeys = ["courseId", "id"],
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
data class UnitEntity(
    val courseId: String,
    val id: String,
    val orderIndex: Int,
    val badgeTop: String,
    val badgeBottom: String,
    val accentHex: String,
    val title: String,
    val summary: String,
    val wordsJson: String = "[]",
    val sentencesJson: String,
    val grammarJson: String,
    val phrasesJson: String,
    val quizzesJson: String,
    val isCompleted: Boolean = false,
    val isReviewed: Boolean = false,
    val isBookmarked: Boolean = false,
    val userNote: String = "",
    val bestQuizScore: Int? = null,
    val totalQuizCount: Int = 0
)

/**
 * Hydrated domain model consumed by Compose screens.
 */
data class UnitItem(
    val courseId: String,
    val courseTitle: String,
    val id: String,
    val orderIndex: Int,
    val badgeTop: String,
    val badgeBottom: String,
    val accentHex: String,
    val title: String,
    val summary: String,
    val words: List<WordJson> = emptyList(),
    val sentences: List<SentenceJson>,
    val grammarPoints: List<GrammarPointJson>,
    val phrases: List<PhraseJson>,
    val quizzes: List<QuizJson>,
    val isCompleted: Boolean,
    val isReviewed: Boolean = false,
    val isBookmarked: Boolean,
    val userNote: String,
    val bestQuizScore: Int?,
    val totalQuizCount: Int
)

data class CourseOverview(
    val entity: CourseEntity,
    val totalUnits: Int,
    val completedUnits: Int,
    val bookmarkedUnits: Int
) {
    val source: CourseSource
        get() = runCatching { CourseSource.valueOf(entity.sourceType) }.getOrDefault(CourseSource.LOCAL)
}

fun UnitEntity.toDomain(courseTitle: String): UnitItem {
    val words = runCatching { CourseJsonParser.wordListAdapter.fromJson(wordsJson) }
        .getOrNull().orEmpty()
    val sentences = runCatching { CourseJsonParser.sentenceListAdapter.fromJson(sentencesJson) }
        .getOrNull().orEmpty()
    val grammar = runCatching { CourseJsonParser.grammarListAdapter.fromJson(grammarJson) }
        .getOrNull().orEmpty()
    val phrases = runCatching { CourseJsonParser.phraseListAdapter.fromJson(phrasesJson) }
        .getOrNull().orEmpty()
    val quizzes = runCatching { CourseJsonParser.quizListAdapter.fromJson(quizzesJson) }
        .getOrNull().orEmpty()
    return UnitItem(
        courseId = courseId,
        courseTitle = courseTitle,
        id = id,
        orderIndex = orderIndex,
        badgeTop = badgeTop,
        badgeBottom = badgeBottom,
        accentHex = accentHex,
        title = title,
        summary = summary,
        words = words,
        sentences = sentences,
        grammarPoints = grammar,
        phrases = phrases,
        quizzes = quizzes,
        isCompleted = isCompleted,
        isReviewed = isReviewed,
        isBookmarked = isBookmarked,
        userNote = userNote,
        bestQuizScore = bestQuizScore,
        totalQuizCount = totalQuizCount
    )
}
