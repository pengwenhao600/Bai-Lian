package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.SmartRecognitionConfig
import com.example.ui.components.dockReservedPadding
import com.example.ui.components.dockScrollEndPadding
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.delay

// Layout grid (all multiples of 4): 16dp screen margin, 20dp between groups, 26dp group corner,
// 32dp icon tile with an 8dp corner (same 1:4 ratio as iOS Settings). Every corner uses the
// continuous (G2) curve from Kyant0/Shapes, which is the same curve iOS uses.
private val ScreenMargin = 16.dp
private val GroupGap = 20.dp
private val GroupCorner = 26.dp
private val TileSize = 32.dp
private val TileCorner = 8.dp
private val RowInset = 16.dp

@Composable
fun MineScreen(
    courseCount: Int,
    completedUnitCount: Int,
    bookmarkedCount: Int,
    notedCount: Int,
    smartConfig: SmartRecognitionConfig,
    onOpenCourseLibrary: () -> Unit,
    onOpenSavedNotes: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = dockReservedPadding(96.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Large title, left aligned, with the settings button on the same baseline.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(start = ScreenMargin + 4.dp, end = ScreenMargin, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.mineTitle,
                fontSize = 34.sp,
                letterSpacing = (-0.4).sp,
                color = extended.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            FloatingCircleButton(
                onClick = onOpenSettings,
                contentDescription = strings.settingsTitle,
                testTag = "mine_settings_button"
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = extended.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ScreenMargin,
                    end = ScreenMargin,
                    top = 12.dp,
                    bottom = 8.dp + dockScrollEndPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(GroupGap)
        ) {
            StaggerIn(index = 0) {
                GroupCard {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        StatCell(
                            icon = Icons.Rounded.CheckCircle,
                            value = completedUnitCount.toString(),
                            label = strings.statCompleted,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalHairline()
                        StatCell(
                            icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                            value = courseCount.toString(),
                            label = strings.statCourses,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Hairline(start = 0.dp)
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        StatCell(
                            icon = Icons.Rounded.Bookmarks,
                            value = bookmarkedCount.toString(),
                            label = strings.statSaved,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalHairline()
                        StatCell(
                            icon = Icons.Rounded.EditNote,
                            value = notedCount.toString(),
                            label = strings.statNotes,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            StaggerIn(index = 1) {
                GroupCard {
                    MineRow(
                        icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                        title = strings.courseLibrary,
                        badge = "$courseCount ${strings.coursesUnitSuffix}",
                        tileColor = extended.inkPrimary,
                        onClick = onOpenCourseLibrary,
                        testTag = "mine_course_library_row"
                    )
                    Hairline()
                    MineRow(
                        icon = Icons.Rounded.Bookmarks,
                        title = strings.savedAndNotesTitle,
                        badge = "${bookmarkedCount + notedCount}",
                        tileColor = extended.inkPrimary,
                        onClick = onOpenSavedNotes,
                        testTag = "mine_saved_notes_row"
                    )
                    Hairline()
                    MineRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.smartRecognitionTitle,
                        badge = if (smartConfig.activeModuleCount > 0) {
                            "${smartConfig.activeModuleCount}${strings.configuredModulesSuffix}"
                        } else {
                            strings.notConfigured
                        },
                        tileColor = extended.inkPrimary,
                        onClick = onOpenSettings,
                        testTag = "mine_smart_recognition_row"
                    )
                }
            }

            StaggerIn(index = 2) {
                GroupCard {
                    MineRow(
                        icon = Icons.Rounded.Settings,
                        title = strings.settingsTitle,
                        badge = null,
                        tileColor = extended.inkSecondary,
                        onClick = onOpenSettings,
                        testTag = "mine_open_settings_row"
                    )
                }
            }
        }
    }
}

/** Fade + soft spring slide-up, one step later for each index. */
@Composable
private fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 260f))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * 24.dp.toPx()
        }
    ) {
        content()
    }
}

/** Inset grouped container, like a section in iOS Settings. */
@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    val extended = LocalBailianColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(GroupCorner))
            .background(extended.cardSurface),
        content = content
    )
}

@Composable
private fun Hairline(start: androidx.compose.ui.unit.Dp = RowInset + TileSize + 12.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = start),
        thickness = 0.5.dp,
        color = LocalBailianColors.current.hairlineDivider
    )
}

@Composable
private fun VerticalHairline() {
    Box(
        Modifier
            .fillMaxHeight()
            .width(0.5.dp)
            .background(LocalBailianColors.current.hairlineDivider)
    )
}

@Composable
private fun StatCell(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val extended = LocalBailianColors.current
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extended.inkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = extended.inkSecondary,
                maxLines = 1
            )
        }
        Text(
            text = value,
            fontSize = 34.sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.Bold,
            color = extended.inkPrimary
        )
    }
}

@Composable
private fun MineRow(
    icon: ImageVector,
    title: String,
    badge: String?,
    tileColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = LocalBailianColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // iOS highlights the whole row while it is pressed.
    val overlay by animateColorAsState(
        targetValue = if (pressed) extended.inkPrimary.copy(alpha = 0.07f) else Color.Transparent,
        animationSpec = tween(120),
        label = "mine_row_press"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .background(overlay)
            .padding(horizontal = RowInset, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(TileSize)
                .clip(RoundedRectangle(TileCorner))
                .background(tileColor)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extended.cardSurface,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = extended.inkPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Text(
                text = badge,
                fontSize = 15.sp,
                color = extended.inkSecondary,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = extended.inkTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}
