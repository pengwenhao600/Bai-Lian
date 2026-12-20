package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

sealed class FetchResult {
    data class Success(val rawJson: String, val course: CourseJson) : FetchResult()
    data class Error(val message: String) : FetchResult()
}

sealed class LocalImportResult {
    data class Success(
        val importedCourses: List<CourseJson>,
        val skippedCount: Int,
        val fromZip: Boolean
    ) : LocalImportResult()

    data class Error(val message: String) : LocalImportResult()
}

data class CatalogCourseEntry(
    val path: String,
    val language: String,
    val fileName: String,
    val displayTitle: String,
    val courseIdGuess: String
)

sealed class CatalogListResult {
    data class Success(val entries: List<CatalogCourseEntry>) : CatalogListResult()
    data class Error(val message: String) : CatalogListResult()
}

private const val MAX_ZIP_ARCHIVE_BYTES = 12 * 1024 * 1024 // 12 MB
private const val MAX_ZIP_ENTRY_BYTES = 2 * 1024 * 1024    // 2 MB per JSON
private const val MAX_ZIP_TOTAL_UNCOMPRESSED = 12 * 1024 * 1024 // 12 MB total
private const val MAX_ZIP_JSON_ENTRIES = 50

class CourseRepository(
    private val dao: CourseDao,
    private val appContext: Context
) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val coursesOverview: Flow<List<CourseOverview>> =
        combine(dao.observeCourses(), dao.observeAllUnits()) { courses, units ->
            val grouped = units.groupBy { it.courseId }
            courses.map { course ->
                val list = grouped[course.id].orEmpty()
                CourseOverview(
                    entity = course,
                    totalUnits = list.size,
                    completedUnits = list.count { it.isCompleted },
                    bookmarkedUnits = list.count { it.isBookmarked }
                )
            }
        }

    val allUnits: Flow<List<UnitItem>> =
        combine(dao.observeCourses(), dao.observeAllUnits()) { courses, units ->
            val titleMap = courses.associate { it.id to it.title }
            units.map { it.toDomain(titleMap[it.courseId].orEmpty()) }
        }

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            val bundled = CourseTemplateAndSeed.bundledCourse(appContext)
            val existing = dao.getCourseById(bundled.id)
            if (dao.getCourseCount() == 0 || existing == null || existing.version != bundled.version) {
                importCourseJson(
                    courseJson = bundled,
                    source = CourseSource.BUNDLED,
                    sourceUrl = null
                )
            }
        }
    }

    suspend fun importCourseFromString(
        rawJson: String,
        source: CourseSource,
        sourceUrl: String? = null
    ): ParseCourseResult = withContext(Dispatchers.IO) {
        when (val result = CourseJsonParser.parseAndValidate(rawJson)) {
            is ParseCourseResult.Success -> {
                importCourseJson(result.course, source, sourceUrl)
                result
            }
            is ParseCourseResult.Error -> result
        }
    }

    /**
     * Imports either a single UTF-8 `.json` course file or a `.zip` archive containing
     * one or more `.json` course files. Detects ZIP via magic bytes (`PK\x03\x04`) and
     * reads entries strictly in memory (zero filesystem writes -> immune to Zip Slip).
     */
    suspend fun importFromUri(
        uri: Uri,
        displayName: String? = null
    ): LocalImportResult = withContext(Dispatchers.IO) {
        val bytes = try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedBytes(input, MAX_ZIP_ARCHIVE_BYTES)
            }
        } catch (e: IllegalStateException) {
            return@withContext LocalImportResult.Error(e.message ?: "文件过大，请控制在 12MB 以内。")
        } catch (e: Exception) {
            return@withContext LocalImportResult.Error("读取文件失败：${e.localizedMessage ?: "请重试"}")
        } ?: return@withContext LocalImportResult.Error("无法打开所选文件，请重新选择。")

        if (bytes.isEmpty()) {
            return@withContext LocalImportResult.Error("文件内容为空，请选择有效的 JSON 或 ZIP 课程包。")
        }

        val isZip = isZipMagic(bytes) || (displayName?.lowercase()?.endsWith(".zip") == true)
        if (isZip) {
            importZipBytes(bytes)
        } else {
            val text = bytes.toString(Charsets.UTF_8)
            when (val res = CourseJsonParser.parseAndValidate(text)) {
                is ParseCourseResult.Success -> {
                    importCourseJson(res.course, CourseSource.LOCAL, null)
                    LocalImportResult.Success(listOf(res.course), skippedCount = 0, fromZip = false)
                }
                is ParseCourseResult.Error -> LocalImportResult.Error(res.message)
            }
        }
    }

    private suspend fun importZipBytes(zipBytes: ByteArray): LocalImportResult {
        val imported = mutableListOf<CourseJson>()
        var skipped = 0
        var totalRead = 0
        var seenJsonEntries = 0
        var lastError: String? = null

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                val buffer = ByteArray(8192)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    try {
                        val name = entry.name.replace('\\', '/')
                        // Skip directories, macOS metadata, hidden files, and unsafe paths
                        if (entry.isDirectory ||
                            name.contains("..") ||
                            name.startsWith("/") ||
                            name.contains("__MACOSX/") ||
                            name.substringAfterLast('/').startsWith(".")
                        ) {
                            continue
                        }
                        if (!name.lowercase().endsWith(".json")) {
                            continue
                        }
                        // Skip catalog index.json if user zipped a whole courses/ folder
                        if (name.substringAfterLast('/').equals("index.json", ignoreCase = true)) {
                            continue
                        }

                        seenJsonEntries++
                        if (seenJsonEntries > MAX_ZIP_JSON_ENTRIES) {
                            skipped++
                            continue
                        }

                        val baos = ByteArrayOutputStream()
                        var entryBytes = 0
                        var exceeded = false
                        while (true) {
                            val n = zis.read(buffer)
                            if (n <= 0) break
                            entryBytes += n
                            totalRead += n
                            if (entryBytes > MAX_ZIP_ENTRY_BYTES || totalRead > MAX_ZIP_TOTAL_UNCOMPRESSED) {
                                exceeded = true
                                break
                            }
                            baos.write(buffer, 0, n)
                        }
                        if (exceeded) {
                            skipped++
                            lastError = "ZIP 内存在超大文件，已跳过。"
                            continue
                        }

                        val rawJson = baos.toByteArray().toString(Charsets.UTF_8)
                        when (val parsed = CourseJsonParser.parseAndValidate(rawJson)) {
                            is ParseCourseResult.Success -> {
                                val folderLang = inferLanguageFolder(name)
                                val course = if (folderLang != null) {
                                    parsed.course.copy(language = folderLang)
                                } else {
                                    parsed.course
                                }
                                importCourseJson(course, CourseSource.LOCAL, null)
                                cleanupLegacyMergedIds(course.id)
                                imported.add(course)
                            }
                            is ParseCourseResult.Error -> {
                                skipped++
                                lastError = parsed.message
                            }
                        }
                    } finally {
                        zis.closeEntry()
                    }
                }
            }
        } catch (e: Exception) {
            return LocalImportResult.Error("ZIP 解压失败：请确认是标准 ZIP 压缩包（${e.localizedMessage ?: "格式异常"}）。")
        }

        if (imported.isEmpty()) {
            val detail = when {
                seenJsonEntries == 0 -> "ZIP 包中未找到任何 .json 课程文件。"
                !lastError.isNullOrBlank() -> "ZIP 中没有可导入的有效课程：$lastError"
                else -> "ZIP 中未包含有效课程文件，请对照 JSON 模板检查格式。"
            }
            return LocalImportResult.Error(detail)
        }

        return LocalImportResult.Success(
            importedCourses = imported,
            skippedCount = skipped,
            fromZip = true
        )
    }

    private fun isZipMagic(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && // P
            bytes[1] == 0x4B.toByte() && // K
            (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte())
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                throw IllegalStateException("文件超过 12MB 上限，请拆分后再导入。")
            }
            baos.write(buf, 0, n)
        }
        return baos.toByteArray()
    }

    /**
     * 从课程目录（index.json）同步全部社区课程。
     * index.json 内容是课程文件名数组（字符串列表），每项拼接到 [base] 之后逐个拉取并导入。
     * 返回成功导入的课程数量。
     */
    /**
     * Fetches ONLY the tiny `index.json` (<1 KB) so users can explicitly choose which courses
     * to download without consuming mobile data unexpectedly.
     */
    suspend fun fetchCatalogEntries(
        catalogUrl: String = CourseSubscription.CATALOG_URL
    ): CatalogListResult = withContext(Dispatchers.IO) {
        val rawCatalog = fetchRaw(CourseSubscription.RAW_CATALOG_URL, noCache = true)
            ?.takeIf { parseCatalogList(it).isNotEmpty() }
        val indexRaw = rawCatalog
            ?: fetchRaw(catalogUrl, noCache = true)
            ?: return@withContext CatalogListResult.Error("无法获取在线课程目录，请检查网络")

        val paths = parseCatalogList(indexRaw)
        if (paths.isEmpty()) {
            return@withContext CatalogListResult.Error("在线课程目录为空")
        }
        val entries = paths.mapNotNull { rawPath ->
            val clean = rawPath.trim().replace('\\', '/')
            if (clean.isBlank()) return@mapNotNull null
            val lang = inferLanguageFolder(clean) ?: "EN"
            val file = clean.substringAfterLast('/')
            val stem = file.removeSuffix(".json")
            val (friendlyTitle, idGuess) = KNOWN_COURSE_META[stem] ?: (humanizeStem(stem) to stem)
            CatalogCourseEntry(
                path = clean,
                language = lang,
                fileName = file,
                displayTitle = friendlyTitle,
                courseIdGuess = idGuess
            )
        }
        CatalogListResult.Success(entries)
    }

    /**
     * Downloads only the courses explicitly checked by the user.
     */
    suspend fun downloadSelectedCatalogCourses(
        entries: List<CatalogCourseEntry>,
        base: String = CourseSubscription.COURSES_BASE_URL,
        source: CourseSource = CourseSource.URL,
        onProgress: (done: Int, total: Int, title: String) -> Unit = { _, _, _ -> }
    ): Int = withContext(Dispatchers.IO) {
        var count = 0
        val total = entries.size
        entries.forEachIndexed { idx, entry ->
            onProgress(idx, total, entry.displayTitle)
            val cleanName = entry.path
            val isAbsolute = cleanName.startsWith("http://") || cleanName.startsWith("https://")
            val primaryUrl = if (isAbsolute) cleanName else base + cleanName
            val fallbackUrl = if (isAbsolute) null else CourseSubscription.RAW_COURSES_BASE_URL + cleanName

            val parsedPrimary = fetchRaw(primaryUrl)?.let { CourseJsonParser.parseAndValidate(it) }
            val resolved = when {
                parsedPrimary is ParseCourseResult.Success -> primaryUrl to parsedPrimary.course
                fallbackUrl != null -> {
                    val parsedFallback = fetchRaw(fallbackUrl, noCache = true)
                        ?.let { CourseJsonParser.parseAndValidate(it) }
                    if (parsedFallback is ParseCourseResult.Success) {
                        fallbackUrl to parsedFallback.course
                    } else {
                        null
                    }
                }
                else -> null
            } ?: return@forEachIndexed

            val (resolvedUrl, parsedCourse) = resolved
            val folderLang = inferLanguageFolder(cleanName)
            val course = if (folderLang != null) {
                parsedCourse.copy(language = folderLang)
            } else {
                parsedCourse
            }
            importCourseJson(course, source, resolvedUrl)
            cleanupLegacyMergedIds(course.id)
            count++
        }
        onProgress(total, total, "")
        count
    }

    private fun humanizeStem(stem: String): String {
        return stem.replace('-', ' ').replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun parseCatalogList(raw: String): List<String> = runCatching {
        val listType = com.squareup.moshi.Types.newParameterizedType(
            List::class.java, String::class.java
        )
        val adapter: com.squareup.moshi.JsonAdapter<List<String>> =
            CourseJsonParser.moshi.adapter(listType)
        adapter.fromJson(raw.trim().removePrefix("\uFEFF")) ?: emptyList()
    }.getOrElse { emptyList() }

    private fun inferLanguageFolder(path: String): String? {
        val clean = path.replace('\\', '/').trimStart('/')
        val segments = clean.split('/').filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val parent = segments[segments.size - 2].trim()
        return if (Regex("^[A-Za-z]{2,8}$").matches(parent)) parent.uppercase() else null
    }

    private suspend fun cleanupLegacyMergedIds(importedId: String) {
        val obsolete = when (importedId) {
            "pep-primary-english" -> LEGACY_PEP_IDS
            "renai-junior-english" -> LEGACY_RENAI_IDS
            else -> return
        }
        for (oldId in obsolete) {
            if (dao.getCourseById(oldId) != null) {
                dao.deleteCourseById(oldId)
            }
        }
    }

    private companion object {
        val LEGACY_PEP_IDS = listOf(
            "pep-g1a-2024", "pep-g1b-2024", "pep-g2a-2024", "pep-g2b-2024",
            "pep-g3a-2024", "pep-g3b-2024", "pep-g4a-2024", "pep-g4b-2024",
            "pep-g5a-2024", "pep-g5b-2024", "pep-g6a-2024", "pep-g6b-2024"
        )
        val LEGACY_RENAI_IDS = listOf(
            "renai-g7a-2024", "renai-g7b-2024", "renai-g8a-2024",
            "renai-g8b-2024", "renai-g9a-2024", "renai-g9b-2024"
        )
        val KNOWN_COURSE_META = mapOf(
            "english-progressive-core" to ("百练英语核心进阶" to "english-progressive-core"),
            "word-sentence-builder" to ("选词造句进阶" to "word-sentence-builder"),
            "pep-primary-english" to ("小学英语 PEP（1–6年级）" to "pep-primary-english"),
            "renai-junior-english" to ("初中英语 仁爱版（7–9年级）" to "renai-junior-english")
        )
    }

    private fun fetchRaw(url: String, noCache: Boolean = false): String? = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json, text/plain, */*")
        if (noCache) {
            builder.header("Cache-Control", "no-cache")
        }
        httpClient.newCall(builder.build()).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string().orEmpty() else null
        }
    }.getOrElse { null }

    suspend fun fetchCoursePreviewFromUrl(url: String): FetchResult = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return@withContext FetchResult.Error("请输入以 https:// 或 http:// 开头的 JSON 链接。")
        }
        try {
            val request = Request.Builder()
                .url(trimmed)
                .header("Accept", "application/json, text/plain, */*")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext FetchResult.Error("拉取失败（HTTP ${response.code}），请确认链接可公开访问。")
                }
                val body = response.body?.string().orEmpty()
                when (val parsed = CourseJsonParser.parseAndValidate(body)) {
                    is ParseCourseResult.Success -> FetchResult.Success(body, parsed.course)
                    is ParseCourseResult.Error -> FetchResult.Error(parsed.message)
                }
            }
        } catch (e: Exception) {
            FetchResult.Error("网络请求失败：${e.localizedMessage ?: "请检查网络或链接地址"}")
        }
    }

    suspend fun importCourseJson(
        courseJson: CourseJson,
        source: CourseSource,
        sourceUrl: String?
    ) {
        withContext(Dispatchers.IO) {
            val courseEntity = CourseEntity(
                id = courseJson.id.trim(),
                title = courseJson.title.trim(),
                subtitle = courseJson.subtitle.trim(),
                author = courseJson.author.ifBlank { "社区作者" }.trim(),
                language = courseJson.language.ifBlank { "EN" }.trim().uppercase(),
                version = courseJson.version.ifBlank { "1.0.0" }.trim(),
                sourceType = source.name,
                sourceUrl = sourceUrl,
                importedAt = System.currentTimeMillis()
            )
            val units = courseJson.units.mapIndexed { idx, unit ->
                UnitEntity(
                    courseId = courseEntity.id,
                    id = unit.id,
                    orderIndex = idx,
                    badgeTop = unit.badgeTop,
                    badgeBottom = unit.badgeBottom,
                    accentHex = unit.accentHex,
                    title = unit.title,
                    summary = unit.summary,
                    wordsJson = CourseJsonParser.wordListAdapter.toJson(unit.words),
                    sentencesJson = CourseJsonParser.sentenceListAdapter.toJson(unit.sentences),
                    grammarJson = CourseJsonParser.grammarListAdapter.toJson(unit.grammarPoints),
                    phrasesJson = CourseJsonParser.phraseListAdapter.toJson(unit.phrases),
                    quizzesJson = CourseJsonParser.quizListAdapter.toJson(unit.quizzes),
                    totalQuizCount = unit.quizzes.size
                )
            }
            dao.upsertCoursePreservingProgress(courseEntity, units)
        }
    }

    suspend fun deleteCourse(courseId: String) {
        withContext(Dispatchers.IO) {
            dao.deleteCourseById(courseId)
        }
    }

    suspend fun restoreBundledCourse() {
        withContext(Dispatchers.IO) {
            importCourseJson(
                courseJson = CourseTemplateAndSeed.bundledCourse(appContext),
                source = CourseSource.BUNDLED,
                sourceUrl = null
            )
        }
    }

    suspend fun setUnitCompleted(courseId: String, unitId: String, completed: Boolean) {
        withContext(Dispatchers.IO) {
            dao.updateCompleted(courseId, unitId, completed)
        }
    }

    suspend fun setUnitReviewed(courseId: String, unitId: String, reviewed: Boolean) {
        withContext(Dispatchers.IO) {
            dao.updateReviewed(courseId, unitId, reviewed)
        }
    }

    suspend fun setUnitBookmarked(courseId: String, unitId: String, bookmarked: Boolean) {
        withContext(Dispatchers.IO) {
            dao.updateBookmarked(courseId, unitId, bookmarked)
        }
    }

    suspend fun saveUnitNote(courseId: String, unitId: String, note: String) {
        withContext(Dispatchers.IO) {
            dao.updateNote(courseId, unitId, note)
        }
    }

    suspend fun recordQuizScore(courseId: String, unitId: String, score: Int, total: Int) {
        withContext(Dispatchers.IO) {
            dao.updateQuizScore(courseId, unitId, score, total)
        }
    }
}
