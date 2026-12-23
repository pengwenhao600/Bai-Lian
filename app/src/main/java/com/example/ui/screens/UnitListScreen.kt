package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CourseOverview
import com.example.data.UnitItem
import com.example.ui.components.HyperOsAmbientBackground
import com.example.ui.glasmio.GlassStage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.isUnitUnlocked
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalBailianColors
import com.example.ui.theme.parseAccentColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun UnitListScreen(
    course: CourseOverview,
    units: List<UnitItem>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onOpenUnit: (UnitItem) -> Unit,
    onLockedUnitClick: (UnitItem, UnitItem?) -> Unit,
    modifier: Modifier = Modifier,
    justReviewedUnitKey: String? = null,
    savedScrollPosition: Pair<Int, Int>? = null,
    onSaveScrollPosition: (Int, Int) -> Unit = { _, _ -> },
    onConsumeJustReviewed: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val monetPrimary = MaterialTheme.colorScheme.primary
    val monetBackground = MaterialTheme.colorScheme.background

    val canonicalUnits = remember(units) { units.sortedBy { it.orderIndex } }
    val unlockedMap = remember(canonicalUnits) {
        canonicalUnits.mapIndexed { idx, item ->
            "${item.courseId}::${item.id}" to isUnitUnlocked(canonicalUnits, idx)
        }.toMap()
    }
    val prevUnitMap = remember(canonicalUnits) {
        canonicalUnits.mapIndexed { idx, item ->
            "${item.courseId}::${item.id}" to canonicalUnits.getOrNull(idx - 1)
        }.toMap()
    }
    val nextRecommendedKey = remember(canonicalUnits) {
        canonicalUnits.firstOrNull { !it.isCompleted }?.let { "${it.courseId}::${it.id}" }
    }

    // Choreography states for a newly passed review unit
    var activeAnimatingKey by remember { mutableStateOf<String?>(null) }
    var showFlowingRainbow by remember { mutableStateOf(false) }
    var sinkMovedToBottom by remember { mutableStateOf(false) }
    var settleToGray by remember { mutableStateOf(false) }
    val sinkBounceScale = remember { Animatable(1f) }

    LaunchedEffect(justReviewedUnitKey) {
        val key = justReviewedUnitKey ?: return@LaunchedEffect
        activeAnimatingKey = key
        showFlowingRainbow = false
        sinkMovedToBottom = false
        settleToGray = false
        sinkBounceScale.snapTo(1f)

        // Stage 1: brief beat for navigation settle -> fade into flowing colorful background
        delay(170L)
        showFlowingRainbow = true
        delay(950L)

        // Stage 2: bouncy scale-up, then drop to bottom while other units shift up (no camera follow!)
        launch {
            sinkBounceScale.animateTo(
                targetValue = 1.075f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(140L)
        sinkMovedToBottom = true

        // Stage 3: settle scale back to 1f & transition card color to gray at bottom
        delay(340L)
        settleToGray = true
        launch {
            sinkBounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        delay(620L)
        onConsumeJustReviewed(key)
        activeAnimatingKey = null
        showFlowingRainbow = false
        sinkMovedToBottom = false
        settleToGray = false
    }

    val displayUnits = remember(canonicalUnits, activeAnimatingKey, sinkMovedToBottom) {
        val unreviewedOrAnimatingTop = mutableListOf<UnitItem>()
        val settledBottom = mutableListOf<UnitItem>()
        for (item in canonicalUnits) {
            val key = "${item.courseId}::${item.id}"
            val putAtBottom = if (key == activeAnimatingKey) sinkMovedToBottom else item.isReviewed
            if (putAtBottom) {
                settledBottom.add(item)
            } else {
                unreviewedOrAnimatingTop.add(item)
            }
        }
        unreviewedOrAnimatingTop + settledBottom
    }

    // Restore saved scroll position so returning from review NEVER triggers camera follow
    val initialIndex = remember(course.entity.id) {
        savedScrollPosition?.first ?: run {
            val recPos = displayUnits.indexOfFirst { "${it.courseId}::${it.id}" == nextRecommendedKey }
            if (recPos > 1) (recPos - 1).coerceAtLeast(0) else 0
        }
    }
    val initialOffset = remember(course.entity.id) {
        savedScrollPosition?.second ?: 0
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex,
        initialFirstVisibleItemScrollOffset = initialOffset
    )

    DisposableEffect(course.entity.id) {
        onDispose {
            onSaveScrollPosition(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val pinnedTitleAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "glasmio_pinned_title_alpha"
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "glasmio_header_divider"
    )

    val accent = remember(course.entity.id, canonicalUnits.firstOrNull()?.accentHex, monetPrimary, extended.isMonochrome) {
        if (extended.isMonochrome) extended.monoAccent
        else collectionAccent(course, canonicalUnits, fallbackPrimary = monetPrimary)
    }
    val progress = if (course.totalUnits > 0) {
        course.completedUnits.toFloat() / course.totalUnits.toFloat()
    } else {
        0f
    }

    with(sharedTransitionScope) {
        GlassStage(
            modifier = modifier
                .fillMaxSize()
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "collection_card_${course.entity.id}"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                ),
            background = {
                HyperOsAmbientBackground(
                    accentColor = accent,
                    modifier = Modifier.fillMaxSize()
                )
            }
        ) { glassBackdrop ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(monetBackground.copy(alpha = if (isScrolled) 0.92f else 0f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        FloatingCircleButton(
                            onClick = onBack,
                            contentDescription = strings.back,
                            testTag = "unit_list_back_button",
                            backdrop = glassBackdrop,
                            surfaceColor = extended.cardSurface
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = extended.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = course.entity.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = extended.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp)
                                .alpha(pinnedTitleAlpha)
                        )

                        Text(
                            text = "${course.completedUnits}/${course.totalUnits}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (progress >= 1f) extended.success else extended.inkSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (progress >= 1f) extended.success else accent,
                        trackColor = extended.hairlineDivider.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                    HorizontalDivider(
                        color = extended.hairlineDivider.copy(alpha = dividerAlpha),
                        thickness = 0.5.dp
                    )
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("unit_list_lazy_column")
                ) {
                    item(key = "course_header_title") {
                        Text(
                            text = course.entity.title,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = extended.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }

                    itemsIndexed(
                        items = displayUnits,
                        key = { _, item -> "${item.courseId}::${item.id}" }
                    ) { index, unit ->
                        val unitKey = "${unit.courseId}::${unit.id}"
                        val unlocked = unlockedMap[unitKey] == true
                        val prevUnit = prevUnitMap[unitKey]
                        val isNextRecommended = unlocked && !unit.isCompleted && unitKey == nextRecommendedKey
                        val isAnimatingCard = unitKey == activeAnimatingKey

                        val cardRainbowAlpha by animateFloatAsState(
                            targetValue = if (isAnimatingCard && showFlowingRainbow && !settleToGray) 1f else 0f,
                            animationSpec = tween(durationMillis = 420),
                            label = "review_rainbow_alpha_$unitKey"
                        )
                        val isSettledGray = when {
                            isAnimatingCard -> settleToGray
                            else -> unit.isReviewed
                        }

                        FlatUnitCard(
                            unit = unit,
                            unlocked = unlocked,
                            isNextRecommended = isNextRecommended,
                            isSettledGray = isSettledGray,
                            rainbowOverlayAlpha = cardRainbowAlpha,
                            bounceScale = if (isAnimatingCard) sinkBounceScale.value else 1f,
                            displayAccentOverride = accent,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onClick = {
                                if (unlocked) {
                                    onSaveScrollPosition(
                                        listState.firstVisibleItemIndex,
                                        listState.firstVisibleItemScrollOffset
                                    )
                                    onOpenUnit(unit)
                                } else {
                                    onLockedUnitClick(unit, prevUnit)
                                }
                            },
                            modifier = Modifier
                                .zIndex(if (isAnimatingCard) 20f else 0f)
                                .animateItem(
                                    fadeInSpec = tween(durationMillis = 220),
                                    fadeOutSpec = tween(durationMillis = 220),
                                    placementSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = 190f
                                    )
                                )
                                .testTag("unit_list_item_$index")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun FlatUnitCard(
    unit: UnitItem,
    unlocked: Boolean,
    isNextRecommended: Boolean,
    isSettledGray: Boolean,
    rainbowOverlayAlpha: Float,
    bounceScale: Float,
    displayAccentOverride: Color,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val monetPrimary = MaterialTheme.colorScheme.primary
    val monetPrimarySoft = MaterialTheme.colorScheme.primaryContainer

    val rawAccent = remember(unit.accentHex, displayAccentOverride, extended.isMonochrome) {
        when {
            extended.isMonochrome -> extended.monoAccent
            unit.accentHex.isNotBlank() -> parseAccentColor(unit.accentHex)
            else -> displayAccentOverride
        }
    }
    val displayAccent = when {
        isSettledGray -> extended.reviewedInk
        unlocked -> rawAccent
        else -> extended.inkTertiary
    }
    val previewSentence = unit.sentences.firstOrNull()?.en.orEmpty()

    val targetCardColor = if (isSettledGray) extended.reviewedSurface else extended.cardSurface
    val animatedCardColor by animateColorAsState(
        targetValue = targetCardColor,
        animationSpec = tween(durationMillis = 480),
        label = "unit_card_bg_${unit.id}"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            rainbowOverlayAlpha > 0.15f -> Color.White.copy(alpha = 0.85f)
            isSettledGray -> extended.reviewedBorder
            isNextRecommended -> displayAccent
            unit.isCompleted -> extended.success.copy(alpha = 0.45f)
            else -> extended.cardBorder
        },
        animationSpec = tween(durationMillis = 360),
        label = "unit_card_border_${unit.id}"
    )
    val borderWidth = when {
        rainbowOverlayAlpha > 0.15f -> 1.8.dp
        isNextRecommended -> 1.6.dp
        else -> 1.dp
    }

    val statsLabel = buildString {
        if (unit.words.isNotEmpty()) append("${unit.words.size} ${strings.wordsUnitLabel}  ")
        if (unit.sentences.isNotEmpty()) append("${unit.sentences.size} ${strings.sentencesUnitLabel}  ")
        append("${unit.quizzes.size} ${strings.quizzesUnitLabel}")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "flowing_card_rainbow")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainbow_flow_phase"
    )

    val isRainbowActive = rainbowOverlayAlpha > 0.25f
    val titleColor = when {
        isRainbowActive -> Color(0xFF141821)
        isSettledGray -> extended.reviewedInk
        else -> extended.inkPrimary
    }
    val subtitleColor = when {
        isRainbowActive -> Color(0xFF283044)
        isSettledGray -> extended.reviewedSubInk
        else -> extended.inkSecondary
    }
    val metaColor = when {
        isRainbowActive -> Color(0xFF394256)
        isSettledGray -> extended.reviewedSubInk
        else -> extended.inkTertiary
    }

    with(sharedTransitionScope) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(30.dp),
            color = animatedCardColor,
            shadowElevation = when {
                extended.isDark -> 0.dp
                bounceScale > 1.01f -> 14.dp
                rainbowOverlayAlpha > 0.1f -> 8.dp
                isSettledGray -> 0.dp
                isNextRecommended -> 5.dp
                else -> 2.dp
            },
            border = BorderStroke(borderWidth, borderColor),
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = bounceScale
                    scaleY = bounceScale
                }
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(
                        key = "unit_card_${unit.courseId}::${unit.id}"
                    ),
                    animatedVisibilityScope = animatedVisibilityScope,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (rainbowOverlayAlpha > 0.005f) {
                            val w = size.width
                            val h = size.height
                            val shift = (flowPhase * w * 1.4f)
                            val flowingColors = listOf(
                                Color(0xFFFFB5C5),
                                Color(0xFFFFD59E),
                                Color(0xFFA7F3D0),
                                Color(0xFF93C5FD),
                                Color(0xFFC4B5FD),
                                Color(0xFFFFB5C5),
                                Color(0xFFFFD59E)
                            )
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = flowingColors,
                                    start = Offset(-w + shift, 0f),
                                    end = Offset(w + shift, h)
                                ),
                                alpha = rainbowOverlayAlpha
                            )
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                        .alpha(if (unlocked) 1f else 0.62f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                when {
                                    isRainbowActive -> Color.White.copy(alpha = 0.72f)
                                    isSettledGray -> extended.reviewedBadgeBg
                                    unit.isCompleted -> extended.successSoft
                                    unlocked -> displayAccent.copy(alpha = if (extended.isDark) 0.24f else 0.14f)
                                    else -> extended.cardSubtleSurface
                                }
                            )
                    ) {
                        when {
                            unit.isCompleted -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = strings.completedBadge,
                                tint = when {
                                    isSettledGray -> extended.reviewedInk
                                    else -> extended.success
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            !unlocked -> Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = extended.inkSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = unit.badgeTop,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = displayAccent,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 12.sp
                                )
                                Text(
                                    text = unit.badgeBottom,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = displayAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = unit.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (unit.isBookmarked) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = if (isSettledGray) extended.reviewedSubInk else extended.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (previewSentence.isNotBlank()) {
                            Text(
                                text = previewSentence,
                                fontFamily = EditorialSerifFamily,
                                fontSize = 14.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = metaColor
                            )
                            if (unit.isCompleted && unit.bestQuizScore != null && unit.totalQuizCount > 0) {
                                Text(
                                    text = "${strings.bestScorePrefix} ${unit.bestQuizScore}/${unit.totalQuizCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSettledGray) extended.reviewedSubInk else extended.success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    when {
                        !unlocked -> Unit
                        unit.isCompleted -> Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        isRainbowActive -> Color.White.copy(alpha = 0.78f)
                                        isSettledGray -> extended.reviewedBadgeBg
                                        else -> extended.cardSubtleSurface
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = strings.reviewChip,
                                    tint = if (isRainbowActive) monetPrimary else displayAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.reviewChip,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRainbowActive) monetPrimary else displayAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        isNextRecommended -> Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(displayAccent)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "开始",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        else -> Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(monetPrimarySoft)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "进入",
                                tint = monetPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
