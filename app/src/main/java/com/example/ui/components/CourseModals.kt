package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogCourseEntry
import com.example.data.CourseOverview
import com.example.data.CourseSource
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogDownloadSheet(
    entries: List<CatalogCourseEntry>,
    installedCourseIds: Set<String>,
    selectedPaths: Set<String>,
    isLoading: Boolean,
    isDownloading: Boolean,
    progressText: String?,
    errorMessage: String?,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onRefresh: () -> Unit,
    onDownloadSelected: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extended.cardSurface,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.onlineCourses,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading && !isDownloading,
                    modifier = Modifier.testTag("catalog_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.retry,
                        tint = extended.inkSecondary
                    )
                }
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.5.dp)
                    }
                }
                !errorMessage.isNullOrBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ErrorBanner(errorMessage)
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, extended.cardBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.retry, color = extended.inkPrimary)
                        }
                    }
                }
                entries.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noCourses,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.inkSecondary
                        )
                    }
                }
                else -> {
                    val monetPrimary = MaterialTheme.colorScheme.primary
                    val monetPrimarySoft = MaterialTheme.colorScheme.primaryContainer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${entries.size} ${strings.coursesUnitSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.inkSecondary
                        )
                        val allSelected = selectedPaths.size == entries.size
                        Text(
                            text = if (allSelected) strings.deselectAll else strings.selectAll,
                            style = MaterialTheme.typography.labelLarge,
                            color = monetPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isDownloading) { onToggleSelectAll() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("catalog_select_all_button")
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        items(entries, key = { it.path }) { entry ->
                            val isInstalled = entry.courseIdGuess in installedCourseIds
                            val isSelected = entry.path in selectedPaths
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isSelected) monetPrimarySoft.copy(alpha = 0.65f) else extended.cardSubtleSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) monetPrimary else extended.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable(enabled = !isDownloading) { onToggleSelect(entry.path) }
                                    .testTag("catalog_item_${entry.courseIdGuess}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { if (!isDownloading) onToggleSelect(entry.path) },
                                        enabled = !isDownloading,
                                        colors = CheckboxDefaults.colors(checkedColor = monetPrimary)
                                    )
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(monetPrimary.copy(alpha = 0.14f))
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = entry.language,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = monetPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = entry.displayTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = extended.inkPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isInstalled) extended.successSoft else extended.cardSurface)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isInstalled) strings.installedBadge else strings.notInstalledBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isInstalled) extended.success else extended.inkSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isDownloading && !progressText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = monetPrimarySoft.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = monetPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = progressText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = monetPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDownloadSelected,
                        enabled = selectedPaths.isNotEmpty() && !isDownloading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = monetPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("catalog_download_selected_button")
                    ) {
                        Text(
                            text = if (isDownloading) {
                                strings.downloading
                            } else {
                                "${strings.download} (${selectedPaths.size})"
                            },
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseLibrarySheet(
    courses: List<CourseOverview>,
    activeCourseId: String?,
    onSelectCourse: (String) -> Unit,
    onDeleteCourse: (CourseOverview) -> Unit,
    onRestoreBundled: () -> Unit,
    onOpenImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extended.cardSurface,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.courseLibrary,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, extended.cardBorder),
                    modifier = Modifier.testTag("sheet_import_button")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = extended.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.importCourse, color = extended.inkPrimary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (courses.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(strings.noCourses, style = MaterialTheme.typography.bodyMedium, color = extended.inkSecondary)
                    OutlinedButton(
                        onClick = onRestoreBundled,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, extended.cardBorder)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = extended.inkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.restoreBundledCourse, color = extended.inkPrimary)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    items(courses, key = { it.entity.id }) { overview ->
                        val isActive = overview.entity.id == activeCourseId
                        val progress = if (overview.totalUnits > 0) {
                            overview.completedUnits.toFloat() / overview.totalUnits.toFloat()
                        } else {
                            0f
                        }
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else extended.cardSubtleSurface,
                            border = BorderStroke(
                                1.2.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else extended.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable { onSelectCourse(overview.entity.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = overview.entity.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = extended.inkPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            SourceBadge(overview.source)
                                        }
                                        Text(
                                            text = "v${overview.entity.version}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.inkTertiary
                                        )
                                    }
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (overview.source != CourseSource.BUNDLED) {
                                        IconButton(onClick = { onDeleteCourse(overview) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = extended.inkSecondary
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = if (progress >= 1f) extended.success else MaterialTheme.colorScheme.primary,
                                        trackColor = extended.hairlineDivider,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Text(
                                        text = "${overview.completedUnits}/${overview.totalUnits}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extended.inkSecondary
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCourseSheet(
    localImportError: String?,
    onDownloadOnlineCourses: () -> Unit,
    onPickLocalFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extended.cardSurface,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.importCourse,
                style = MaterialTheme.typography.titleLarge,
                color = extended.inkPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = extended.cardSubtleSurface,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onDownloadOnlineCourses)
                    .testTag("import_online_courses_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = strings.onlineCourses,
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = extended.inkTertiary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = extended.cardSubtleSurface,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onPickLocalFile)
                    .testTag("pick_local_json_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = strings.localJsonZip,
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = extended.inkTertiary
                    )
                }
            }

            if (!localImportError.isNullOrBlank()) {
                ErrorBanner(localImportError)
            }
        }
    }
}

@Composable
private fun SourceBadge(source: CourseSource) {
    val extended = LocalBailianColors.current
    val bg = when (source) {
        CourseSource.BUNDLED -> MaterialTheme.colorScheme.primaryContainer
        CourseSource.LOCAL -> extended.successSoft
        CourseSource.URL -> extended.warningSoft
    }
    val fg = when (source) {
        CourseSource.BUNDLED -> MaterialTheme.colorScheme.primary
        CourseSource.LOCAL -> extended.success
        CourseSource.URL -> extended.warning
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = source.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ErrorBanner(message: String) {
    val extended = LocalBailianColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = extended.errorSoft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = extended.error,
            modifier = Modifier.padding(14.dp)
        )
    }
}
