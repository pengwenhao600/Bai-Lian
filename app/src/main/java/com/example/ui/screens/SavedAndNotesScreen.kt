package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UnitItem
import com.example.ui.components.HyperOsAmbientBackground
import com.example.ui.glasmio.GlassStage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors
import com.example.ui.theme.parseAccentColor

@Composable
fun SavedAndNotesScreen(
    bookmarkedUnits: List<UnitItem>,
    notedUnits: List<UnitItem>,
    onBack: () -> Unit,
    onOpenUnit: (UnitItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val monetPrimary = MaterialTheme.colorScheme.primary

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val displayed = remember(selectedTab, searchQuery, bookmarkedUnits, notedUnits) {
        val base = if (selectedTab == 0) bookmarkedUnits else notedUnits
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.courseTitle.contains(q, ignoreCase = true) ||
                it.userNote.contains(q, ignoreCase = true) ||
                it.summary.contains(q, ignoreCase = true)
        }
    }

    GlassStage(
        modifier = modifier.fillMaxSize(),
        background = {
            HyperOsAmbientBackground(
                accentColor = monetPrimary,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingCircleButton(
                    onClick = onBack,
                    contentDescription = strings.back,
                    testTag = "saved_back_button",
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
                    text = strings.savedAndNotesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.search, color = extended.inkTertiary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = extended.inkTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = monetPrimary,
                    unfocusedBorderColor = extended.cardBorder,
                    focusedContainerColor = extended.cardSurface,
                    unfocusedContainerColor = extended.cardSurface,
                    focusedTextColor = extended.inkPrimary,
                    unfocusedTextColor = extended.inkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("saved_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            val tabs = listOf(
                "${strings.savedTab} (${bookmarkedUnits.size})",
                "${strings.notesTab} (${notedUnits.size})"
            )
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = monetPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = monetPrimary
                    )
                },
                divider = { HorizontalDivider(color = extended.hairlineDivider) },
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) monetPrimary else extended.inkSecondary
                            )
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (displayed.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 36.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.Bookmark else Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = extended.inkTertiary.copy(alpha = 0.6f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> strings.noMatch
                                selectedTab == 0 -> strings.noSavedItems
                                else -> strings.noNotesItems
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayed, key = { "${it.courseId}::${it.id}" }) { unit ->
                            val accent = remember(unit.accentHex, extended.isMonochrome, monetPrimary) {
                                if (extended.isMonochrome) monetPrimary else parseAccentColor(unit.accentHex)
                            }
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = extended.cardSurface,
                                border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
                                shadowElevation = if (extended.isDark) 0.dp else 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { onOpenUnit(unit) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(accent)
                                            .padding(horizontal = 11.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${unit.badgeTop}${unit.badgeBottom}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = unit.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = extended.inkPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (unit.isCompleted) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = strings.completedBadge,
                                                    tint = extended.success,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            if (unit.isBookmarked) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Bookmark,
                                                    contentDescription = strings.savedTab,
                                                    tint = extended.warning,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = unit.courseTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.inkTertiary
                                        )
                                        if (unit.userNote.isNotBlank()) {
                                            Text(
                                                text = unit.userNote,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = extended.inkPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(extended.cardSubtleSurface)
                                                    .padding(12.dp)
                                            )
                                        } else if (unit.summary.isNotBlank()) {
                                            Text(
                                                text = unit.summary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = extended.inkSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
