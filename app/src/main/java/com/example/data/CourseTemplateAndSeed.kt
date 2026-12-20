package com.example.data

import android.content.Context

object CourseTemplateAndSeed {

    const val BUNDLED_COURSE_ID = "english-progressive-core"
    private const val BUNDLED_ASSET_PATH = "courses/english-progressive-core.json"

    /**
     * Loads the canonical progressive 12-unit English course (3 core lessons + 17 quizzes per unit)
     * directly from bundled assets so it stays 100% in sync with courses/english-progressive-core.json.
     */
    fun bundledCourse(context: Context): CourseJson {
        val raw = runCatching {
            context.assets.open(BUNDLED_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
        if (!raw.isNullOrBlank()) {
            val parsed = CourseJsonParser.parseAndValidate(raw)
            if (parsed is ParseCourseResult.Success) {
                return parsed.course
            }
        }
        error("无法读取内置课程资源：$BUNDLED_ASSET_PATH")
    }
}
