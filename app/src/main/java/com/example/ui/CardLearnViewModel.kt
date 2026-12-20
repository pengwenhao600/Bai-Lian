package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiJudgeResult
import com.example.ai.AiJudgeSettingsStore
import com.example.ai.OpenAiJudgeClient
import com.example.ai.OpenAiSpeechClient
import com.example.ai.SmartRecognitionConfig
import com.example.ui.components.BottomTab
import com.example.data.AppDatabase
import com.example.data.CatalogCourseEntry
import com.example.data.CatalogListResult
import com.example.data.CourseJson
import com.example.data.CourseOverview
import com.example.data.CourseRepository
import com.example.data.CourseSource
import com.example.data.CourseSubscription
import com.example.data.CourseTemplateAndSeed
import com.example.data.FetchResult
import com.example.data.LocalImportResult
import com.example.data.ParseCourseResult
import com.example.data.UnitItem
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore
import com.example.work.CourseAutoUpdateScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ImportPreviewState {
    data object Idle : ImportPreviewState
    data object Loading : ImportPreviewState
    data class PreviewReady(
        val url: String,
        val rawJson: String,
        val course: CourseJson
    ) : ImportPreviewState
    data class Error(val message: String) : ImportPreviewState
}

enum class ActiveRoute {
    DECK,
    UNIT_LIST,
    DETAIL,
    SAVED,
    MOZUI,
    MINE,
    SETTINGS
}

enum class ToastTone {
    INFO,
    SUCCESS,
    ERROR
}

data class ToastMessage(
    val text: String,
    val tone: ToastTone = ToastTone.INFO,
    val id: Long = System.nanoTime()
)

data class BailianUiState(
    val isLoading: Boolean = true,
    val courses: List<CourseOverview> = emptyList(),
    val allUnits: List<UnitItem> = emptyList(),
    val selectedCourseId: String? = null,
    val selectedUnitIndex: Int = 0,
    val route: ActiveRoute = ActiveRoute.DECK,
    val previousRouteBeforeDetail: ActiveRoute = ActiveRoute.UNIT_LIST,
    val previousRouteBeforeSettings: ActiveRoute = ActiveRoute.DECK,
    val previousRouteBeforeSaved: ActiveRoute = ActiveRoute.DECK,
    val expandedUnitKey: String? = null, // "$courseId::$unitId"
    val isReviewMode: Boolean = false,
    val showCourseSheet: Boolean = false,
    val showImportSheet: Boolean = false,
    val showCatalogSheet: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val catalogEntries: List<CatalogCourseEntry> = emptyList(),
    val catalogError: String? = null,
    val selectedCatalogPaths: Set<String> = emptySet(),
    val isDownloadingCatalog: Boolean = false,
    val downloadProgressText: String? = null,
    val urlInput: String = "",
    val urlImportState: ImportPreviewState = ImportPreviewState.Idle,
    val localImportError: String? = null,
    val smartConfig: SmartRecognitionConfig = SmartRecognitionConfig(),
    val appSettings: AppSettings = AppSettings(),
    val isRunningManualCourseUpdate: Boolean = false,
    val isTestingAi: Boolean = false,
    val aiTestFeedback: Pair<Boolean, String>? = null,
    val justReviewedUnitKey: String? = null,
    val unitListScrollPositions: Map<String, Pair<Int, Int>> = emptyMap()
) {
    val activeCourse: CourseOverview?
        get() = courses.firstOrNull { it.entity.id == selectedCourseId } ?: courses.firstOrNull()

    val activeCourseUnits: List<UnitItem>
        get() {
            val cid = activeCourse?.entity?.id ?: return emptyList()
            return allUnits.filter { it.courseId == cid }.sortedBy { it.orderIndex }
        }

    val expandedUnit: UnitItem?
        get() {
            val key = expandedUnitKey ?: return null
            return allUnits.firstOrNull { "${it.courseId}::${it.id}" == key }
        }

    val bookmarkedUnits: List<UnitItem>
        get() = allUnits.filter { it.isBookmarked }

    val notedUnits: List<UnitItem>
        get() = allUnits.filter { it.userNote.isNotBlank() }

    /** Index of the first uncompleted unit in the active course, or the last index when all completed. */
    val nextRecommendedUnitIndex: Int
        get() {
            val list = activeCourseUnits
            if (list.isEmpty()) return 0
            return list.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 } ?: list.lastIndex
        }
}

/**
 * Returns true if the unit at [index] in [orderedUnits] is unlocked (Unit 1 always unlocked;
 * subsequent units unlock only after the immediately preceding unit is completed).
 */
fun isUnitUnlocked(orderedUnits: List<UnitItem>, index: Int): Boolean {
    if (index <= 0) return true
    return orderedUnits.getOrNull(index - 1)?.isCompleted == true
}

class BailianViewModel(application: Application) : AndroidViewModel(application) {
    private val courseDao = AppDatabase.getInstance(application).courseDao()
    private val repository: CourseRepository = CourseRepository(courseDao, application)
    private val aiStore: AiJudgeSettingsStore = AiJudgeSettingsStore(application)
    private val settingsStore: AppSettingsStore = AppSettingsStore(application)
    val openAiJudgeClient: OpenAiJudgeClient = OpenAiJudgeClient()
    val openAiSpeechClient: OpenAiSpeechClient = OpenAiSpeechClient()

    private val initialAppSettings = settingsStore.load()
    private val _uiState = MutableStateFlow(
        BailianUiState(
            smartConfig = aiStore.loadSmartConfig(),
            appSettings = initialAppSettings
        )
    )
    val uiState: StateFlow<BailianUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<ToastMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<ToastMessage> = _messages.asSharedFlow()

    private var hasInitializedDefaultUnit = false

    init {
        CourseAutoUpdateScheduler.syncSchedule(application, initialAppSettings)
        viewModelScope.launch {
            repository.ensureSeeded()
            // Do NOT auto-download online courses on launch to respect user mobile data.
        }
        viewModelScope.launch {
            combine(repository.coursesOverview, repository.allUnits) { courses, units ->
                courses to units
            }.collect { (courses, units) ->
                _uiState.update { state ->
                    val resolvedCourseId = when {
                        state.selectedCourseId != null &&
                            courses.any { it.entity.id == state.selectedCourseId } -> state.selectedCourseId
                        courses.any { it.entity.id == CourseTemplateAndSeed.BUNDLED_COURSE_ID } ->
                            CourseTemplateAndSeed.BUNDLED_COURSE_ID
                        else -> courses.firstOrNull()?.entity?.id
                    }
                    val activeUnits = if (resolvedCourseId != null) {
                        units.filter { it.courseId == resolvedCourseId }.sortedBy { it.orderIndex }
                    } else {
                        emptyList()
                    }
                    // Default position = first uncompleted unit (the one right after completed units)
                    val resolvedUnitIndex = if (!hasInitializedDefaultUnit && activeUnits.isNotEmpty()) {
                        hasInitializedDefaultUnit = true
                        activeUnits.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 }
                            ?: activeUnits.lastIndex
                    } else {
                        state.selectedUnitIndex.coerceIn(0, (activeUnits.size - 1).coerceAtLeast(0))
                    }
                    state.copy(
                        isLoading = false,
                        courses = courses,
                        allUnits = units,
                        selectedCourseId = resolvedCourseId,
                        selectedUnitIndex = resolvedUnitIndex
                    )
                }
            }
        }
    }

    fun selectUnitIndex(index: Int) {
        _uiState.update { state ->
            val max = (state.activeCourseUnits.size - 1).coerceAtLeast(0)
            state.copy(selectedUnitIndex = index.coerceIn(0, max))
        }
    }

    fun jumpToNextUncompletedUnit() {
        _uiState.update { state ->
            state.copy(selectedUnitIndex = state.nextRecommendedUnitIndex)
        }
    }

    fun selectCourse(courseId: String, openUnits: Boolean = false) {
        _uiState.update { state ->
            val units = state.allUnits.filter { it.courseId == courseId }.sortedBy { it.orderIndex }
            val startIdx = units.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 }
                ?: (units.size - 1).coerceAtLeast(0)
            state.copy(
                selectedCourseId = courseId,
                selectedUnitIndex = startIdx,
                showCourseSheet = false,
                route = if (openUnits) ActiveRoute.UNIT_LIST else ActiveRoute.DECK
            )
        }
    }

    fun selectCollectionIdOnly(courseId: String) {
        _uiState.update { state ->
            if (state.selectedCourseId == courseId) return@update state
            val units = state.allUnits.filter { it.courseId == courseId }.sortedBy { it.orderIndex }
            val startIdx = units.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 }
                ?: (units.size - 1).coerceAtLeast(0)
            state.copy(selectedCourseId = courseId, selectedUnitIndex = startIdx)
        }
    }

    fun openUnitList(courseId: String) {
        selectCourse(courseId, openUnits = true)
    }

    fun closeUnitList() {
        _uiState.update { it.copy(route = ActiveRoute.DECK) }
    }

    /**
     * Opens a unit in Learning mode (hints allowed) when uncompleted, or Hint-Free Review mode
     * when already completed. Locked units are blocked with a friendly toast guiding to previous unit.
     */
    fun openLessonDetail(unit: UnitItem, forceReview: Boolean = false) {
        val unitsInCourse = _uiState.value.allUnits
            .filter { it.courseId == unit.courseId }
            .sortedBy { it.orderIndex }
        val idx = unitsInCourse.indexOfFirst { it.id == unit.id }.coerceAtLeast(0)

        if (!isUnitUnlocked(unitsInCourse, idx)) {
            val prev = unitsInCourse.getOrNull(idx - 1)
            val prevTitle = prev?.let { "${it.badgeTop}${it.badgeBottom}" } ?: "上一单元"
            emitMessage("请先完成 $prevTitle 后再解锁本单元", ToastTone.ERROR)
            return
        }

        val reviewMode = forceReview || unit.isCompleted
        _uiState.update {
            val prevRoute = if (it.route == ActiveRoute.SAVED) ActiveRoute.SAVED else ActiveRoute.UNIT_LIST
            it.copy(
                selectedCourseId = unit.courseId,
                selectedUnitIndex = idx,
                expandedUnitKey = "${unit.courseId}::${unit.id}",
                isReviewMode = reviewMode,
                previousRouteBeforeDetail = prevRoute,
                route = ActiveRoute.DETAIL
            )
        }
    }

    fun closeLessonDetail() {
        _uiState.update { state ->
            val nextIdx = state.nextRecommendedUnitIndex
            state.copy(
                route = state.previousRouteBeforeDetail,
                selectedUnitIndex = nextIdx
            )
        }
    }

    fun selectBottomTab(tab: BottomTab) {
        val target = when (tab) {
            BottomTab.HOME -> ActiveRoute.DECK
            BottomTab.MOZUI -> ActiveRoute.MOZUI
            BottomTab.MINE -> ActiveRoute.MINE
        }
        _uiState.update { it.copy(route = target) }
    }

    fun openSettings() {
        _uiState.update { state ->
            val prev = if (state.route == ActiveRoute.SETTINGS) {
                state.previousRouteBeforeSettings
            } else {
                state.route
            }
            state.copy(
                previousRouteBeforeSettings = prev,
                route = ActiveRoute.SETTINGS,
                aiTestFeedback = null
            )
        }
    }

    fun closeSettings() {
        _uiState.update { state ->
            state.copy(
                route = state.previousRouteBeforeSettings,
                aiTestFeedback = null
            )
        }
    }

    fun openSavedAndNotes() {
        _uiState.update { state ->
            val prev = if (state.route == ActiveRoute.SAVED) {
                state.previousRouteBeforeSaved
            } else {
                state.route
            }
            state.copy(
                previousRouteBeforeSaved = prev,
                route = ActiveRoute.SAVED
            )
        }
    }

    fun closeSavedAndNotes() {
        _uiState.update { it.copy(route = it.previousRouteBeforeSaved) }
    }

    fun navigateBackToDeck() {
        _uiState.update { it.copy(route = ActiveRoute.DECK) }
    }

    fun setCourseSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCourseSheet = visible) }
    }

    fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        val current = _uiState.value.appSettings
        val updated = transform(current)
        if (updated == current) return
        settingsStore.save(updated)
        _uiState.update { it.copy(appSettings = updated) }
        val scheduleChanged = current.autoUpdateCoursesEnabled != updated.autoUpdateCoursesEnabled ||
            current.autoUpdateIntervalHours != updated.autoUpdateIntervalHours ||
            current.autoUpdateNetworkMode != updated.autoUpdateNetworkMode
        if (scheduleChanged) {
            CourseAutoUpdateScheduler.syncSchedule(getApplication(), updated)
        }
    }

    fun triggerManualCourseUpdateNow() {
        if (_uiState.value.isRunningManualCourseUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningManualCourseUpdate = true) }
            val installedCourses = courseDao.getCoursesOnce()
            val installedIds = installedCourses.map { it.id }.toSet()
            var updatedCount = 0

            when (val catalogRes = repository.fetchCatalogEntries(CourseSubscription.CATALOG_URL)) {
                is CatalogListResult.Success -> {
                    val matching = catalogRes.entries.filter { it.courseIdGuess in installedIds }
                    if (matching.isNotEmpty()) {
                        updatedCount += repository.downloadSelectedCatalogCourses(
                            entries = matching,
                            base = CourseSubscription.COURSES_BASE_URL,
                            source = CourseSource.URL
                        )
                    }
                }
                is CatalogListResult.Error -> Unit
            }

            installedCourses
                .filter { it.sourceType == CourseSource.URL.name && !it.sourceUrl.isNullOrBlank() }
                .forEach { entity ->
                    val url = entity.sourceUrl ?: return@forEach
                    when (val fetched = repository.fetchCoursePreviewFromUrl(url)) {
                        is FetchResult.Success -> {
                            repository.importCourseJson(
                                courseJson = fetched.course,
                                source = CourseSource.URL,
                                sourceUrl = url
                            )
                            updatedCount++
                        }
                        is FetchResult.Error -> Unit
                    }
                }

            val now = System.currentTimeMillis()
            settingsStore.updateLastAutoUpdateAt(now)
            _uiState.update {
                it.copy(
                    isRunningManualCourseUpdate = false,
                    appSettings = it.appSettings.copy(lastCourseAutoUpdateAt = now)
                )
            }
            val msg = if (_uiState.value.appSettings.appLanguage == com.example.settings.AppLanguage.EN) {
                if (updatedCount > 0) "Updated $updatedCount course(s)" else "Courses are up to date"
            } else {
                if (updatedCount > 0) "已更新 $updatedCount 套课程" else "课程已是最新"
            }
            emitMessage(msg, if (updatedCount > 0) ToastTone.SUCCESS else ToastTone.INFO)
        }
    }

    fun saveSmartConfig(config: SmartRecognitionConfig) {
        aiStore.saveSmartConfig(config)
        _uiState.update {
            it.copy(
                smartConfig = config,
                aiTestFeedback = null
            )
        }
        val activeCount = config.activeModuleCount
        val isEn = _uiState.value.appSettings.appLanguage == com.example.settings.AppLanguage.EN
        when {
            activeCount > 0 -> emitMessage(
                if (isEn) "Saved ($activeCount enabled)" else "已保存智能识别（$activeCount 项已启用）",
                ToastTone.SUCCESS
            )
            config.judgeEnabled || config.sttEnabled || config.ttsEnabled -> emitMessage(
                if (isEn) "Complete Base URL, API Key & model" else "已保存，请补全 API Key / Base URL 与模型",
                ToastTone.ERROR
            )
            else -> emitMessage(if (isEn) "Settings saved" else "已保存设置", ToastTone.INFO)
        }
    }

    fun testAiConnection(config: SmartRecognitionConfig) {
        if (_uiState.value.isTestingAi) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingAi = true, aiTestFeedback = null) }
            val result = openAiJudgeClient.testConnection(config.toAiJudgeConfig())
            val feedback = when (result) {
                is AiJudgeResult.Verdict -> true to result.reason
                is AiJudgeResult.Error -> false to result.message
            }
            _uiState.update { it.copy(isTestingAi = false, aiTestFeedback = feedback) }
        }
    }

    fun setImportSheetVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                showImportSheet = visible,
                localImportError = if (!visible) null else it.localImportError,
                urlImportState = if (!visible) ImportPreviewState.Idle else it.urlImportState
            )
        }
    }

    fun openCatalogSheet() {
        _uiState.update {
            it.copy(
                showCatalogSheet = true,
                showImportSheet = false,
                showCourseSheet = false
            )
        }
        if (_uiState.value.catalogEntries.isEmpty() && !_uiState.value.isLoadingCatalog) {
            refreshCatalogEntries()
        }
    }

    fun closeCatalogSheet() {
        if (_uiState.value.isDownloadingCatalog) return
        _uiState.update { it.copy(showCatalogSheet = false) }
    }

    fun refreshCatalogEntries() {
        if (_uiState.value.isLoadingCatalog || _uiState.value.isDownloadingCatalog) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, catalogError = null) }
            when (val res = repository.fetchCatalogEntries(CourseSubscription.CATALOG_URL)) {
                is CatalogListResult.Success -> {
                    val existingIds = _uiState.value.courses.map { it.entity.id }.toSet()
                    val defaultSelection = res.entries
                        .filter { it.courseIdGuess !in existingIds }
                        .map { it.path }
                        .toSet()
                    _uiState.update {
                        it.copy(
                            isLoadingCatalog = false,
                            catalogEntries = res.entries,
                            catalogError = null,
                            selectedCatalogPaths = defaultSelection
                        )
                    }
                }
                is CatalogListResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingCatalog = false,
                            catalogError = res.message
                        )
                    }
                }
            }
        }
    }

    fun toggleCatalogSelection(path: String) {
        if (_uiState.value.isDownloadingCatalog) return
        _uiState.update { state ->
            val next = if (path in state.selectedCatalogPaths) {
                state.selectedCatalogPaths - path
            } else {
                state.selectedCatalogPaths + path
            }
            state.copy(selectedCatalogPaths = next)
        }
    }

    fun toggleSelectAllCatalog() {
        if (_uiState.value.isDownloadingCatalog) return
        _uiState.update { state ->
            val allPaths = state.catalogEntries.map { it.path }.toSet()
            val next = if (state.selectedCatalogPaths.size == allPaths.size) emptySet() else allPaths
            state.copy(selectedCatalogPaths = next)
        }
    }

    fun downloadSelectedCatalogCourses() {
        val state = _uiState.value
        if (state.isDownloadingCatalog) return
        val targets = state.catalogEntries.filter { it.path in state.selectedCatalogPaths }
        if (targets.isEmpty()) {
            emitMessage("请至少勾选一门课程后再下载", ToastTone.ERROR)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingCatalog = true,
                    downloadProgressText = "准备下载 0/${targets.size}"
                )
            }
            val count = repository.downloadSelectedCatalogCourses(
                entries = targets,
                base = CourseSubscription.COURSES_BASE_URL
            ) { done, total, title ->
                _uiState.update {
                    it.copy(
                        downloadProgressText = if (done < total) {
                            "正在下载 (${done + 1}/$total)：$title"
                        } else {
                            "下载完成"
                        }
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isDownloadingCatalog = false,
                    downloadProgressText = null,
                    showCatalogSheet = count == 0
                )
            }
            if (count > 0) {
                emitMessage("已下载并导入 $count 套课程", ToastTone.SUCCESS)
            } else {
                emitMessage("下载失败，请检查网络连接后重试", ToastTone.ERROR)
            }
        }
    }

    fun toggleUnitCompleted(unit: UnitItem) {
        viewModelScope.launch {
            val next = !unit.isCompleted
            repository.setUnitCompleted(unit.courseId, unit.id, next)
            emitMessage(if (next) "已完成「${unit.title}」打卡" else "已取消打卡", if (next) ToastTone.SUCCESS else ToastTone.INFO)
        }
    }

    fun markUnitCompleted(unit: UnitItem) {
        if (unit.isCompleted) return
        viewModelScope.launch {
            repository.setUnitCompleted(unit.courseId, unit.id, true)
            emitMessage("打卡成功，已解锁下一单元", ToastTone.SUCCESS)
        }
    }

    fun markUnitReviewed(unit: UnitItem) {
        val key = "${unit.courseId}::${unit.id}"
        viewModelScope.launch {
            repository.setUnitReviewed(unit.courseId, unit.id, true)
        }
        _uiState.update { it.copy(justReviewedUnitKey = key) }
    }

    fun consumeJustReviewedUnit(unitKey: String) {
        _uiState.update { state ->
            if (state.justReviewedUnitKey == unitKey) {
                state.copy(justReviewedUnitKey = null)
            } else {
                state
            }
        }
    }

    fun saveUnitListScrollPosition(courseId: String, firstIndex: Int, firstOffset: Int) {
        _uiState.update { state ->
            state.copy(
                unitListScrollPositions = state.unitListScrollPositions + (courseId to (firstIndex to firstOffset))
            )
        }
    }

    fun toggleUnitBookmarked(unit: UnitItem) {
        viewModelScope.launch {
            val next = !unit.isBookmarked
            repository.setUnitBookmarked(unit.courseId, unit.id, next)
            emitMessage(if (next) "已加入收藏" else "已取消收藏", if (next) ToastTone.SUCCESS else ToastTone.INFO)
        }
    }

    fun saveNote(unit: UnitItem, note: String) {
        viewModelScope.launch {
            repository.saveUnitNote(unit.courseId, unit.id, note)
        }
    }

    fun recordQuizResult(unit: UnitItem, score: Int, total: Int) {
        viewModelScope.launch {
            repository.recordQuizScore(unit.courseId, unit.id, score, total)
        }
    }

    fun importLocalUri(uri: Uri, displayName: String? = null) {
        viewModelScope.launch {
            when (val result = repository.importFromUri(uri, displayName)) {
                is LocalImportResult.Success -> {
                    val targetCourse = result.importedCourses.first()
                    _uiState.update {
                        it.copy(
                            selectedCourseId = targetCourse.id,
                            selectedUnitIndex = 0,
                            showImportSheet = false,
                            localImportError = null,
                            route = ActiveRoute.DECK
                        )
                    }
                    val skipSuffix = if (result.skippedCount > 0) "（跳过 ${result.skippedCount} 个无效文件）" else ""
                    val msg = if (result.fromZip) {
                        if (result.importedCourses.size == 1) {
                            "已从 ZIP 导入「${targetCourse.title}」（${targetCourse.units.size} 个单元）$skipSuffix"
                        } else {
                            "已从 ZIP 导入 ${result.importedCourses.size} 套课程$skipSuffix"
                        }
                    } else {
                        "已导入「${targetCourse.title}」（${targetCourse.units.size} 个单元）"
                    }
                    emitMessage(msg, ToastTone.SUCCESS)
                }
                is LocalImportResult.Error -> {
                    _uiState.update { it.copy(localImportError = result.message) }
                    emitMessage(result.message, ToastTone.ERROR)
                }
            }
        }
    }

    fun importLocalJson(rawJson: String) {
        viewModelScope.launch {
            when (val result = repository.importCourseFromString(rawJson, CourseSource.LOCAL)) {
                is ParseCourseResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedCourseId = result.course.id,
                            selectedUnitIndex = 0,
                            showImportSheet = false,
                            localImportError = null,
                            route = ActiveRoute.DECK
                        )
                    }
                    emitMessage("已导入「${result.course.title}」（${result.course.units.size} 个单元）", ToastTone.SUCCESS)
                }
                is ParseCourseResult.Error -> {
                    _uiState.update { it.copy(localImportError = result.message) }
                    emitMessage(result.message, ToastTone.ERROR)
                }
            }
        }
    }

    fun deleteCourse(course: CourseOverview) {
        viewModelScope.launch {
            repository.deleteCourse(course.entity.id)
            emitMessage("已移除课程「${course.entity.title}」", ToastTone.INFO)
        }
    }

    fun restoreBundledCourse() {
        viewModelScope.launch {
            repository.restoreBundledCourse()
            _uiState.update {
                it.copy(
                    selectedCourseId = CourseTemplateAndSeed.BUNDLED_COURSE_ID,
                    selectedUnitIndex = 0,
                    showCourseSheet = false
                )
            }
            emitMessage("已恢复内置英文主课", ToastTone.SUCCESS)
        }
    }

    fun emitMessage(msg: String, tone: ToastTone = ToastTone.INFO) {
        _messages.tryEmit(ToastMessage(text = msg, tone = tone))
    }
}
