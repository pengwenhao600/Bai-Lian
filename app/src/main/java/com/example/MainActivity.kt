package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.glasmio.rememberGlassRecorder
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.OpenAiTtsResult
import com.example.ai.SmartRecognitionConfig
import com.example.ai.VoiceAudioPlayer
import com.example.feedback.AppFeedbackController
import com.example.feedback.LocalAppFeedback
import com.example.settings.DockStyle
import com.example.settings.ThemeMode
import com.example.tts.EnglishTtsController
import com.example.ui.ActiveRoute
import com.example.ui.BailianViewModel
import com.example.ui.ToastTone
import com.example.ui.components.BottomTab
import com.example.ui.components.CatalogDownloadSheet
import com.example.ui.components.CourseLibrarySheet
import com.example.ui.components.FloatingExpressiveDock
import com.example.ui.components.ImportCourseSheet
import com.example.ui.components.LocalDockStyle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.CourseDeckScreen
import com.example.ui.screens.collectionAccent
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.MineScreen
import com.example.ui.screens.MoZuiScreen
import com.example.ui.screens.SavedAndNotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UnitListScreen
import com.example.ui.theme.BailianTheme
import com.example.ui.theme.LocalBailianColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class TopBannerState(
    val text: String,
    val tone: ToastTone,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime()
)

private fun dockTabIndex(route: ActiveRoute): Int? = when (route) {
    ActiveRoute.DECK -> 0
    ActiveRoute.MOZUI -> 1
    ActiveRoute.MINE -> 2
    else -> null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            BailianAppRoot(activity = this)
        }
    }
}

@Composable
private fun BailianAppRoot(
    activity: ComponentActivity,
    viewModel: BailianViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appSettings = state.appSettings
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appSettings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(isDark) {
        val barStyle = if (isDark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT
            )
        }
        activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }

    val activeStrings = remember(appSettings.appLanguage) {
        stringsFor(appSettings.appLanguage)
    }
    val customMonoColor = remember(appSettings.customMonoColorArgb) {
        Color(appSettings.customMonoColorArgb.toInt())
    }

    CompositionLocalProvider(LocalAppStrings provides activeStrings) {
        BailianTheme(
            themeMode = appSettings.themeMode,
            pureBlackDark = appSettings.pureBlackDark,
            colorSource = appSettings.themeColorSource,
            customMonoColor = customMonoColor
        ) {
            BailianAppContent(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BailianAppContent(
    viewModel: BailianViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    var topBanner by remember { mutableStateOf<TopBannerState?>(null) }
    var showSplash by remember { mutableStateOf(true) }
    var isSplashWiping by remember { mutableStateOf(false) }

    val feedbackController = remember(context) { AppFeedbackController(context) }
    LaunchedEffect(state.appSettings.soundEffectsEnabled, state.appSettings.hapticFeedbackEnabled) {
        feedbackController.soundEnabled = state.appSettings.soundEffectsEnabled
        feedbackController.hapticEnabled = state.appSettings.hapticFeedbackEnabled
    }
    DisposableEffect(feedbackController) {
        onDispose { feedbackController.release() }
    }

    val ttsController = remember(context) { EnglishTtsController(context) }
    val ttsState by ttsController.state.collectAsStateWithLifecycle()
    val voiceAudioPlayer = remember { VoiceAudioPlayer() }
    var activeOpenAiUtteranceId by remember { mutableStateOf<String?>(null) }
    var openAiTtsJob by remember { mutableStateOf<Job?>(null) }

    val effectiveTtsState = remember(ttsState, activeOpenAiUtteranceId) {
        ttsState.copy(activeUtteranceId = activeOpenAiUtteranceId ?: ttsState.activeUtteranceId)
    }

    val ttsUnavailableMsg = context.getString(R.string.toast_tts_unavailable)

    val showTtsSettingsBanner: () -> Unit = remember(context, ttsUnavailableMsg, strings.settingsTitle) {
        {
            topBanner = TopBannerState(
                text = ttsUnavailableMsg,
                tone = ToastTone.ERROR,
                actionLabel = strings.settingsTitle,
                onAction = { EnglishTtsController.openTtsSettings(context) }
            )
        }
    }

    fun stopAllSpeech() {
        openAiTtsJob?.cancel()
        openAiTtsJob = null
        activeOpenAiUtteranceId = null
        voiceAudioPlayer.stop()
        ttsController.stop()
    }

    fun speakText(
        text: String,
        slow: Boolean,
        utteranceId: String,
        configOverride: SmartRecognitionConfig? = null
    ) {
        if (activeOpenAiUtteranceId == utteranceId) {
            stopAllSpeech()
            return
        }
        val cfg = configOverride ?: state.smartConfig
        if (cfg.isTtsConfigured) {
            openAiTtsJob?.cancel()
            voiceAudioPlayer.stop()
            ttsController.stop()
            activeOpenAiUtteranceId = utteranceId
            openAiTtsJob = scope.launch {
                when (val res = viewModel.openAiSpeechClient.synthesizeSpeech(cfg, text, slow, context.cacheDir)) {
                    is OpenAiTtsResult.Success -> {
                        voiceAudioPlayer.playFile(
                            file = res.audioFile,
                            onComplete = {
                                if (activeOpenAiUtteranceId == utteranceId) {
                                    activeOpenAiUtteranceId = null
                                }
                            },
                            onError = {
                                if (activeOpenAiUtteranceId == utteranceId) {
                                    activeOpenAiUtteranceId = null
                                }
                                if (!ttsController.speak(text, slow, utteranceId)) {
                                    showTtsSettingsBanner()
                                }
                            }
                        )
                    }
                    is OpenAiTtsResult.Error -> {
                        if (activeOpenAiUtteranceId == utteranceId) {
                            activeOpenAiUtteranceId = null
                        }
                        topBanner = TopBannerState(text = res.message, tone = ToastTone.ERROR)
                    }
                }
            }
        } else {
            openAiTtsJob?.cancel()
            activeOpenAiUtteranceId = null
            voiceAudioPlayer.stop()
            val ok = ttsController.speak(text, slow, utteranceId)
            if (!ok) showTtsSettingsBanner()
        }
    }

    LaunchedEffect(Unit) {
        delay(800L)
        isSplashWiping = true
    }

    LaunchedEffect(topBanner?.id) {
        val current = topBanner ?: return@LaunchedEffect
        delay(if (current.actionLabel != null) 4200L else 2600L)
        if (topBanner?.id == current.id) {
            topBanner = null
        }
    }

    DisposableEffect(ttsController, voiceAudioPlayer, showTtsSettingsBanner) {
        ttsController.setOnUnavailableListener(showTtsSettingsBanner)
        onDispose {
            ttsController.setOnUnavailableListener(null)
            ttsController.shutdown()
            voiceAudioPlayer.stop()
        }
    }

    LaunchedEffect(state.route) {
        if (state.route != ActiveRoute.DETAIL &&
            state.route != ActiveRoute.MOZUI &&
            state.route != ActiveRoute.SETTINGS
        ) {
            stopAllSpeech()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { toast ->
            topBanner = TopBannerState(
                text = toast.text,
                tone = toast.tone,
                id = toast.id
            )
        }
    }

    val openCourseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = resolveDocumentDisplayName(context, uri)
        viewModel.importLocalUri(uri, displayName)
    }
    val launchCoursePicker = {
        openCourseLauncher.launch(
            arrayOf(
                "application/json",
                "application/zip",
                "application/x-zip-compressed",
                "text/plain",
                "*/*"
            )
        )
    }

    val dockVisible = !state.isLoading && state.route in setOf(
        ActiveRoute.DECK,
        ActiveRoute.MOZUI,
        ActiveRoute.MINE
    )
    // Remember the last dock tab, so that opening Settings (or any non-dock page) from "Mine" does not
    // make the dock believe "Home" became selected while it plays its exit animation.
    var lastDockTab by remember { mutableStateOf(BottomTab.HOME) }
    val selectedDockTab = when (state.route) {
        ActiveRoute.DECK -> BottomTab.HOME
        ActiveRoute.MOZUI -> BottomTab.MOZUI
        ActiveRoute.MINE -> BottomTab.MINE
        else -> lastDockTab
    }
    LaunchedEffect(selectedDockTab) { lastDockTab = selectedDockTab }
    val monetPrimary = MaterialTheme.colorScheme.primary
    val monetBackground = MaterialTheme.colorScheme.background

    val dockStyle = state.appSettings.dockStyle
    val isGlassDock = dockStyle == DockStyle.GLASS
    // Records the whole screen content so the glass capsule can refract what scrolls behind it.
    val glassRecorder = rememberGlassRecorder()
    // "Mine" uses the same flowing background as Home / Speak, tinted by the active course.
    val mineAccent = remember(state.activeCourse, state.activeCourseUnits, monetPrimary) {
        state.activeCourse?.let { collectionAccent(it, state.activeCourseUnits, fallbackPrimary = monetPrimary) }
            ?: monetPrimary
    }

    CompositionLocalProvider(
        LocalAppFeedback provides feedbackController,
        LocalDockStyle provides dockStyle
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(monetBackground)
        ) {
            // Page content. In glass mode it is recorded for the glass dock (the background colour is
            // drawn after the recording modifier so it is part of the recording too).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isGlassDock) glassRecorder.record else Modifier)
                    .background(monetBackground)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = monetPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    SharedTransitionLayout {
                        AnimatedContent(
                            targetState = state.route,
                            transitionSpec = {
                                val fromIdx = dockTabIndex(initialState)
                                val toIdx = dockTabIndex(targetState)
                                when {
                                    // Pure horizontal slide between bottom-dock tabs (no fade-in/fade-out)
                                    fromIdx != null && toIdx != null && fromIdx != toIdx -> {
                                        val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 280)
                                        if (toIdx > fromIdx) {
                                            slideInHorizontally(slideSpec) { it } togetherWith
                                                slideOutHorizontally(slideSpec) { -it }
                                        } else {
                                            slideInHorizontally(slideSpec) { -it } togetherWith
                                                slideOutHorizontally(slideSpec) { it }
                                        }
                                    }
                                    (initialState == ActiveRoute.DECK && targetState == ActiveRoute.UNIT_LIST) ||
                                        (initialState == ActiveRoute.UNIT_LIST && targetState == ActiveRoute.DECK) ||
                                        (initialState == ActiveRoute.UNIT_LIST && targetState == ActiveRoute.DETAIL) ||
                                        (initialState == ActiveRoute.DETAIL && targetState == ActiveRoute.UNIT_LIST) ->
                                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                                    targetState == ActiveRoute.DETAIL || initialState == ActiveRoute.DETAIL ->
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(160))
                                    targetState == ActiveRoute.SAVED || targetState == ActiveRoute.SETTINGS ->
                                        slideInHorizontally(tween(260)) { it } togetherWith
                                            slideOutHorizontally(tween(260)) { -it / 3 }
                                    initialState == ActiveRoute.SAVED || initialState == ActiveRoute.SETTINGS ->
                                        slideInHorizontally(tween(260)) { -it / 3 } togetherWith
                                            slideOutHorizontally(tween(260)) { it }
                                    else ->
                                        fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                                }
                            },
                            label = "root_navigation_transition"
                        ) { targetRoute ->
                            when (targetRoute) {
                                ActiveRoute.DECK -> {
                                    CourseDeckScreen(
                                        courses = state.courses,
                                        allUnits = state.allUnits,
                                        selectedCourseId = state.selectedCourseId,
                                        savedCount = state.bookmarkedUnits.size + state.notedUnits.size,
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onCollectionSelected = viewModel::selectCollectionIdOnly,
                                        onOpenCourseSheet = { viewModel.setCourseSheetVisible(true) },
                                        onOpenSavedScreen = viewModel::openSavedAndNotes,
                                        onOpenSettings = viewModel::openSettings,
                                        onEnterCollection = { course -> viewModel.openUnitList(course.entity.id) }
                                    )
                                }

                                ActiveRoute.MOZUI -> {
                                    MoZuiScreen(
                                        activeCourse = state.activeCourse,
                                        units = state.activeCourseUnits,
                                        ttsState = effectiveTtsState,
                                        smartConfig = state.smartConfig,
                                        speechClient = viewModel.openAiSpeechClient,
                                        onSpeak = { text, slow, id -> speakText(text, slow, id) },
                                        onOpenCourseLibrary = { viewModel.setCourseSheetVisible(true) },
                                        onOpenSettings = viewModel::openSettings,
                                        onShowErrorBanner = { msg ->
                                            topBanner = TopBannerState(text = msg, tone = ToastTone.ERROR)
                                        }
                                    )
                                }

                                ActiveRoute.MINE -> {
                                    MineScreen(
                                        courseCount = state.courses.size,
                                        completedUnitCount = state.allUnits.count { it.isCompleted },
                                        bookmarkedCount = state.bookmarkedUnits.size,
                                        notedCount = state.notedUnits.size,
                                        smartConfig = state.smartConfig,
                                        accentColor = mineAccent,
                                        onOpenCourseLibrary = { viewModel.setCourseSheetVisible(true) },
                                        onOpenSavedNotes = viewModel::openSavedAndNotes,
                                        onOpenSettings = viewModel::openSettings
                                    )
                                }

                                ActiveRoute.SETTINGS -> {
                                    SettingsScreen(
                                        initialConfig = state.smartConfig,
                                        appSettings = state.appSettings,
                                        isRunningManualUpdate = state.isRunningManualCourseUpdate,
                                        isTestingAi = state.isTestingAi,
                                        aiTestFeedback = state.aiTestFeedback,
                                        onBack = viewModel::closeSettings,
                                        onUpdateAppSettings = viewModel::updateAppSettings,
                                        onTriggerManualCourseUpdate = viewModel::triggerManualCourseUpdateNow,
                                        onSaveSmartConfig = viewModel::saveSmartConfig,
                                        onTestAiConnection = viewModel::testAiConnection,
                                        onTestTts = { cfg ->
                                            speakText(
                                                text = "Hello, welcome to Bailian.",
                                                slow = false,
                                                utteranceId = "settings_tts_test",
                                                configOverride = cfg
                                            )
                                        },
                                        onOpenSystemTtsSettings = {
                                            EnglishTtsController.openTtsSettings(context)
                                        },
                                        onOpenCourseLibrary = { viewModel.setCourseSheetVisible(true) }
                                    )
                                }

                                ActiveRoute.UNIT_LIST -> {
                                    val activeCourse = state.activeCourse
                                    if (activeCourse != null) {
                                        UnitListScreen(
                                            course = activeCourse,
                                            units = state.activeCourseUnits,
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this@AnimatedContent,
                                            onBack = viewModel::closeUnitList,
                                            onOpenUnit = { unit -> viewModel.openLessonDetail(unit) },
                                            onLockedUnitClick = { _, prev ->
                                                val prevLabel = prev?.let { "${it.badgeTop}${it.badgeBottom}" } ?: "上一单元"
                                                topBanner = TopBannerState(
                                                    text = "${strings.lockedToastPrefix} $prevLabel ${strings.lockedToastSuffix}",
                                                    tone = ToastTone.ERROR
                                                )
                                            },
                                            justReviewedUnitKey = state.justReviewedUnitKey,
                                            savedScrollPosition = state.unitListScrollPositions[activeCourse.entity.id],
                                            onSaveScrollPosition = { idx, offset ->
                                                viewModel.saveUnitListScrollPosition(activeCourse.entity.id, idx, offset)
                                            },
                                            onConsumeJustReviewed = viewModel::consumeJustReviewedUnit
                                        )
                                    } else {
                                        CourseDeckScreen(
                                            courses = state.courses,
                                            allUnits = state.allUnits,
                                            selectedCourseId = state.selectedCourseId,
                                            savedCount = state.bookmarkedUnits.size + state.notedUnits.size,
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this@AnimatedContent,
                                            onCollectionSelected = viewModel::selectCollectionIdOnly,
                                            onOpenCourseSheet = { viewModel.setCourseSheetVisible(true) },
                                            onOpenSavedScreen = viewModel::openSavedAndNotes,
                                            onOpenSettings = viewModel::openSettings,
                                            onEnterCollection = { course -> viewModel.openUnitList(course.entity.id) }
                                        )
                                    }
                                }

                                ActiveRoute.DETAIL -> {
                                    state.expandedUnit?.let { unit ->
                                        LessonDetailScreen(
                                            unit = unit,
                                            isReviewMode = state.isReviewMode,
                                            ttsState = effectiveTtsState,
                                            aiConfig = state.smartConfig.toAiJudgeConfig(),
                                            aiJudgeClient = viewModel.openAiJudgeClient,
                                            onBack = viewModel::closeLessonDetail,
                                            onToggleBookmark = { viewModel.toggleUnitBookmarked(unit) },
                                            onToggleComplete = { viewModel.toggleUnitCompleted(unit) },
                                            onMarkCompleted = { viewModel.markUnitCompleted(unit) },
                                            onMarkReviewed = { viewModel.markUnitReviewed(unit) },
                                            onSaveNote = { note -> viewModel.saveNote(unit, note) },
                                            onSpeak = { text, slow, id -> speakText(text, slow, id) },
                                            onRecordQuizScore = { score, total ->
                                                viewModel.recordQuizResult(unit, score, total)
                                            },
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this@AnimatedContent
                                        )
                                    }
                                }

                                ActiveRoute.SAVED -> {
                                    SavedAndNotesScreen(
                                        bookmarkedUnits = state.bookmarkedUnits,
                                        notedUnits = state.notedUnits,
                                        onBack = viewModel::closeSavedAndNotes,
                                        onOpenUnit = { unit -> viewModel.openLessonDetail(unit) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = dockVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(160)
                ) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(50f)
            ) {
                FloatingExpressiveDock(
                    selectedTab = selectedDockTab,
                    onSelectTab = viewModel::selectBottomTab,
                    dockStyle = dockStyle,
                    glassBackdrop = if (isGlassDock) glassRecorder.backdrop else null,
                    accentColor = monetPrimary
                )
            }

            if (state.showCatalogSheet) {
                CatalogDownloadSheet(
                    entries = state.catalogEntries,
                    installedCourseIds = state.courses.map { it.entity.id }.toSet(),
                    selectedPaths = state.selectedCatalogPaths,
                    isLoading = state.isLoadingCatalog,
                    isDownloading = state.isDownloadingCatalog,
                    progressText = state.downloadProgressText,
                    errorMessage = state.catalogError,
                    onToggleSelect = viewModel::toggleCatalogSelection,
                    onToggleSelectAll = viewModel::toggleSelectAllCatalog,
                    onRefresh = viewModel::refreshCatalogEntries,
                    onDownloadSelected = viewModel::downloadSelectedCatalogCourses,
                    onDismiss = viewModel::closeCatalogSheet
                )
            }

            if (state.showCourseSheet) {
                CourseLibrarySheet(
                    courses = state.courses,
                    activeCourseId = state.activeCourse?.entity?.id,
                    onSelectCourse = { id -> viewModel.selectCourse(id, openUnits = false) },
                    onDeleteCourse = viewModel::deleteCourse,
                    onRestoreBundled = viewModel::restoreBundledCourse,
                    onOpenImport = {
                        viewModel.setCourseSheetVisible(false)
                        viewModel.setImportSheetVisible(true)
                    },
                    onDismiss = { viewModel.setCourseSheetVisible(false) }
                )
            }

            if (state.showImportSheet) {
                ImportCourseSheet(
                    localImportError = state.localImportError,
                    onDownloadOnlineCourses = viewModel::openCatalogSheet,
                    onPickLocalFile = launchCoursePicker,
                    onDismiss = { viewModel.setImportSheetVisible(false) }
                )
            }

            if (showSplash) {
                SplashScreen(
                    isWipingOut = isSplashWiping,
                    onWipeFinished = { showSplash = false },
                    modifier = Modifier.zIndex(200f)
                )
            }

            // Top floating color-coded toast banner
            AnimatedVisibility(
                visible = topBanner != null,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(160)),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = tween(180)
                ) + fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(220f)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                val banner = topBanner
                if (banner != null) {
                    val bgColor = when (banner.tone) {
                        ToastTone.SUCCESS -> extended.success
                        ToastTone.ERROR -> extended.error
                        ToastTone.INFO -> if (extended.isDark) Color(0xFF2B3242) else extended.inkPrimary
                    }
                    val icon = when (banner.tone) {
                        ToastTone.SUCCESS -> Icons.Rounded.CheckCircle
                        ToastTone.ERROR -> Icons.Rounded.ErrorOutline
                        ToastTone.INFO -> Icons.Rounded.Info
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = bgColor,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .clickable { topBanner = null }
                            .testTag("top_toast_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = banner.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (banner.actionLabel != null && banner.onAction != null) {
                                Text(
                                    text = banner.actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clickable {
                                            val act = banner.onAction
                                            topBanner = null
                                            act()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveDocumentDisplayName(context: Context, uri: android.net.Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment
}
