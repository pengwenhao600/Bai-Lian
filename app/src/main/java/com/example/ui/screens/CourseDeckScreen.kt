package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.CourseOverview
import com.example.data.UnitItem
import com.example.ui.components.HyperOsAmbientBackground
import com.example.ui.components.SolidLiquidPillButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalBailianColors
import com.example.ui.theme.parseAccentColor
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CourseDeckScreen(
    courses: List<CourseOverview>,
    allUnits: List<UnitItem>,
    selectedCourseId: String?,
    savedCount: Int,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onCollectionSelected: (String) -> Unit,
    onOpenCourseSheet: () -> Unit,
    onOpenSavedScreen: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterCollection: (CourseOverview) -> Unit,
    modifier: Modifier = Modifier
) {
    val unitsByCourse = remember(allUnits) {
        allUnits.groupBy { it.courseId }
            .mapValues { (_, list) -> list.sortedBy { it.orderIndex } }
    }
    val initialIndex = remember(courses, selectedCourseId) {
        courses.indexOfFirst { it.entity.id == selectedCourseId }.takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { courses.size.coerceAtLeast(1) }
    )

    LaunchedEffect(selectedCourseId, courses.size) {
        val target = courses.indexOfFirst { it.entity.id == selectedCourseId }
        if (target >= 0 && target != pagerState.currentPage && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState, courses) {
        if (courses.isEmpty()) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                courses.getOrNull(page)?.let { onCollectionSelected(it.entity.id) }
            }
    }

    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val monetPrimary = MaterialTheme.colorScheme.primary
    val safeCurrentIdx = if (courses.isEmpty()) 0 else pagerState.currentPage.coerceIn(0, courses.lastIndex)
    val activeCourse = courses.getOrNull(safeCurrentIdx)
    val activeUnits = activeCourse?.let { unitsByCourse[it.entity.id].orEmpty() }.orEmpty()
    val rawActiveAccent = remember(activeCourse?.entity?.id, activeUnits.firstOrNull()?.accentHex, monetPrimary, extended.isMonochrome) {
        when {
            extended.isMonochrome -> extended.monoAccent
            activeCourse != null -> collectionAccent(activeCourse, activeUnits, fallbackPrimary = monetPrimary)
            else -> monetPrimary
        }
    }
    val animatedActiveAccent by animateColorAsState(
        targetValue = rawActiveAccent,
        animationSpec = tween(durationMillis = 480),
        label = "active_collection_accent"
    )

    val layerBackdrop = rememberLayerBackdrop()

    Box(modifier = modifier.fillMaxSize()) {
        HyperOsAmbientBackground(
            accentColor = animatedActiveAccent,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(layerBackdrop)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with solid Kyant0 liquid-glass spring motion buttons and rounded icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingCircleButton(
                    onClick = onOpenCourseSheet,
                    contentDescription = stringResource(R.string.cd_course_library),
                    testTag = "course_library_button",
                    backdrop = layerBackdrop
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.LibraryBooks,
                        contentDescription = null,
                        tint = extended.inkPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                SolidLiquidPillButton(
                    onClick = onOpenCourseSheet,
                    backdrop = layerBackdrop,
                    surfaceColor = extended.cardSurface,
                    horizontalPadding = 18.dp,
                    testTag = "course_switcher_pill"
                ) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${courses.size} ${strings.coursesUnitSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extended.inkSecondary
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Box {
                    FloatingCircleButton(
                        onClick = onOpenSavedScreen,
                        contentDescription = strings.savedAndNotesTitle,
                        testTag = "saved_notes_button",
                        backdrop = layerBackdrop
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = extended.inkPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (savedCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(animatedActiveAccent)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FloatingCircleButton(
                    onClick = onOpenSettings,
                    contentDescription = strings.settingsTitle,
                    testTag = "settings_button",
                    backdrop = layerBackdrop
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = extended.inkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            if (courses.isEmpty() || activeCourse == null) {
                EmptyDeckPlaceholder(
                    onOpenCourseLibrary = onOpenCourseSheet,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            } else {
                // Direct-tap center collection card opens unit list; flanking cards blur & scroll to center on tap
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    pageSpacing = (-6).dp,
                    beyondViewportPageCount = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .height(412.dp)
                        .testTag("collection_card_pager")
                ) { page ->
                    val course = courses[page]
                    val courseUnits = unitsByCourse[course.entity.id].orEmpty()
                    val accent = remember(course.entity.id, courseUnits.firstOrNull()?.accentHex, monetPrimary, extended.isMonochrome) {
                        if (extended.isMonochrome) extended.monoAccent
                        else collectionAccent(course, courseUnits, fallbackPrimary = monetPrimary)
                    }
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1.5f)
                    val clampedOffset = absOffset.coerceIn(0f, 1f)
                    val rotation = (-pageOffset * 6.5f).coerceIn(-11f, 11f)
                    val scale = lerp(1.0f, 0.74f, clampedOffset)
                    val verticalDrop = lerp(0f, 34f, clampedOffset)
                    val contentAlpha = lerp(1f, 0.42f, clampedOffset)
                    val blurRadiusDp = lerp(0f, 6.5f, clampedOffset)
                    val isCenterPage = page == pagerState.currentPage

                    val pagerScope = rememberCoroutineScope()
                    with(sharedTransitionScope) {
                        CollectionDeckCard(
                            course = course,
                            units = courseUnits,
                            accent = accent,
                            contentAlpha = contentAlpha,
                            isCenter = isCenterPage,
                            onCardClick = {
                                if (isCenterPage) {
                                    onEnterCollection(course)
                                } else {
                                    pagerScope.launch { pagerState.animateScrollToPage(page) }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (absOffset < 0.5f) 3f else 1f)
                                .graphicsLayer {
                                    rotationZ = rotation
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = verticalDrop * density
                                    transformOrigin = TransformOrigin(0.5f, 0.65f)
                                }
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusDp > 0.25f) {
                                        Modifier.blur(blurRadiusDp.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 8.dp)
                                .let { base ->
                                    if (isCenterPage) {
                                        base.sharedBounds(
                                            sharedContentState = rememberSharedContentState(
                                                key = "collection_card_${course.entity.id}"
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                                        )
                                    } else {
                                        base
                                    }
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedContent(
                    targetState = activeCourse,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "collection_title_transition"
                ) { item ->
                    Text(
                        text = item.entity.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val dotScrollState = rememberScrollState()
                val pagerScope = rememberCoroutineScope()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .horizontalScroll(dotScrollState)
                        .padding(horizontal = 20.dp)
                ) {
                    courses.forEachIndexed { index, item ->
                        val isCurrent = index == pagerState.currentPage
                        val itemAccent = if (extended.isMonochrome) extended.monoAccent
                        else collectionAccent(item, unitsByCourse[item.entity.id].orEmpty(), fallbackPrimary = monetPrimary)
                        val dotColor = if (isCurrent) itemAccent else extended.inkTertiary.copy(alpha = 0.30f)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    pagerScope.launch { pagerState.animateScrollToPage(index) }
                                }
                                .padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (isCurrent) 24.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.75f))
        }
    }
}

internal fun collectionAccent(
    course: CourseOverview,
    units: List<UnitItem>,
    fallbackPrimary: Color = ActionBlue
): Color {
    return when {
        course.entity.id == "pep-primary-english" -> Color(0xFF3A7872)
        course.entity.id == "renai-junior-english" -> fallbackPrimary
        course.entity.id == "word-sentence-builder" -> Color(0xFF9C5D49)
        course.entity.language.equals("RU", ignoreCase = true) -> Color(0xFF66538A)
        course.entity.language.equals("HK", ignoreCase = true) -> Color(0xFF9B6D38)
        units.isNotEmpty() -> parseAccentColor(units.first().accentHex)
        else -> fallbackPrimary
    }
}

@Composable
private fun CollectionDeckCard(
    course: CourseOverview,
    units: List<UnitItem>,
    accent: Color,
    contentAlpha: Float,
    isCenter: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalUnits = course.totalUnits
    val completedUnits = course.completedUnits
    val progress = if (totalUnits > 0) completedUnits.toFloat() / totalUnits.toFloat() else 0f
    val totalQuizzes = remember(units) { units.sumOf { it.quizzes.size } }
    val previewSentence = units.firstOrNull { it.sentences.isNotEmpty() }?.sentences?.firstOrNull()?.en.orEmpty()
    val langCode = course.entity.language.ifBlank { "EN" }.uppercase()
    val langLabel = when (langCode) {
        "EN" -> "英语"
        "RU" -> "俄语"
        "HK" -> "粤语"
        "JA", "JP" -> "日语"
        "KO", "KR" -> "韩语"
        "FR" -> "法语"
        "DE" -> "德语"
        "ES" -> "西语"
        else -> langCode
    }

    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val cardShape = RoundedCornerShape(38.dp)

    Surface(
        shape = cardShape,
        color = extended.cardSurface,
        border = if (extended.isDark) androidx.compose.foundation.BorderStroke(1.dp, extended.cardBorder) else null,
        modifier = modifier
            .shadow(
                elevation = if (extended.isDark) 0.dp else if (isCenter) 22.dp else 8.dp,
                shape = cardShape,
                ambientColor = Color(0x280F172A),
                spotColor = Color(0x2E0F172A)
            )
            .clip(cardShape)
            .clickable(onClick = onCardClick)
            .let {
                if (isCenter) it.testTag("collection_center_card") else it
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = if (extended.isDark) 0.22f else 0.14f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 26.dp, vertical = 24.dp)
                    .alpha(contentAlpha),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = if (extended.isDark) 0.24f else 0.15f))
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = langLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (completedUnits >= totalUnits && totalUnits > 0) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.completedBadge,
                            tint = extended.success,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.78f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = course.entity.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = extended.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (previewSentence.isNotBlank()) {
                        Text(
                            text = "“$previewSentence”",
                            fontFamily = EditorialSerifFamily,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            color = extended.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$totalUnits ${strings.unitsCountLabel}  $totalQuizzes ${strings.questionsCountLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.inkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$completedUnits/$totalUnits",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (progress >= 1f) extended.success else accent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (progress >= 1f) extended.success else accent,
                        trackColor = extended.hairlineDivider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDeckPlaceholder(
    onOpenCourseLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    Surface(
        shape = RoundedCornerShape(38.dp),
        color = extended.cardSurface,
        border = if (extended.isDark) androidx.compose.foundation.BorderStroke(1.dp, extended.cardBorder) else null,
        shadowElevation = if (extended.isDark) 0.dp else 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = strings.noCourses,
                style = MaterialTheme.typography.titleLarge,
                color = extended.inkPrimary
            )
            Surface(
                onClick = onOpenCourseLibrary,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("empty_library_button")
            ) {
                Text(
                    text = strings.courseLibrary,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 13.dp)
                )
            }
        }
    }
}
