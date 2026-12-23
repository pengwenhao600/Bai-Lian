package com.example.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape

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
import com.example.ui.components.HyperOsAmbientBackground
import com.example.ui.components.dockReservedPadding
import com.example.ui.components.dockScrollEndPadding
import com.example.ui.glasmio.GlassStage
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
    accentColor: Color,
    onOpenCourseLibrary: () -> Unit,
    onOpenSavedNotes: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ink = LocalBailianColors.current
    Box(modifier.fillMaxSize()) {
        HyperOsAmbientBackground(accentColor = accentColor, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(bottom = dockReservedPadding(96.dp))
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp + dockScrollEndPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.mineTitle, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = ink.inkPrimary)
            StaggerIn(index = 0) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(accentColor).padding(24.dp)
                ) {
                    Text("百练", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                    Text("$completedUnitCount", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                    Text(strings.statCompleted, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
            }
            StaggerIn(index = 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple(strings.statCourses, courseCount, onOpenCourseLibrary),
                        Triple(strings.statSaved, bookmarkedCount, onOpenSavedNotes),
                        Triple(strings.statNotes, notedCount, onOpenSavedNotes)
                    ).forEach { (label, value, action) ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(ink.cardSurface)
                                .clickable(onClick = action).padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("$value", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ink.inkPrimary)
                            Text(label, fontSize = 12.sp, color = ink.inkSecondary)
                        }
                    }
                }
            }
            StaggerIn(index = 2) {
                GroupCard {
                    MineRow(Icons.Rounded.Settings, strings.settingsTitle, null, accentColor, onOpenSettings, "mine_settings")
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
