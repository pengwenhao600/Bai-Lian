package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors

private data class ContributorInfo(
    val name: String,
    val githubUrl: String,
    val isMaintainer: Boolean,
    val avatarBg: Color
)

private val ProjectContributors = listOf(
    ContributorInfo(
        name = "Wxjxpp",
        githubUrl = "https://github.com/Wxjxpp",
        isMaintainer = true,
        avatarBg = Color(0xFF1E56A0)
    ),
    ContributorInfo(
        name = "pengwenhao600",
        githubUrl = "https://github.com/pengwenhao600",
        isMaintainer = false,
        avatarBg = Color(0xFF3A7872)
    )
)

private const val BLOG_URL = "https://www.wxjxpp.online"
private const val BLOG_DISPLAY = "www.wxjxpp.online"

/**
 * Reads the application display label and version dynamically from PackageManager
 * so version bumps require zero hardcoded edits in UI code.
 */
@Composable
fun AboutSettingsPage(
    filledBg: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    val appMeta = remember(context) {
        val pm = context.packageManager
        val pkgName = context.packageName
        val label = runCatching {
            pm.getApplicationLabel(context.applicationInfo).toString()
        }.getOrDefault(strings.appName)
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgName, 0)
            }
        }.getOrNull()
        val versionName = pkgInfo?.versionName.orEmpty().ifBlank { "—" }
        val versionCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L
        val iconBitmap = runCatching {
            pm.getApplicationIcon(pkgName).toBitmap(128, 128).asImageBitmap()
        }.getOrNull()
        Triple(label, "$versionName ($versionCode)", iconBitmap)
    }
    val (appName, versionLabel, iconBitmap) = appMeta

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AstroBox-inspired Hero Card
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = extended.cardSubtleSurface,
            border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = appName,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(primarySoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = "${strings.aboutHeroPrefix} $appName",
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Section label
        Text(
            text = strings.appDetailsSection,
            style = MaterialTheme.typography.labelLarge,
            color = extended.inkSecondary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )

        // Grouped App Details Card: Version + Blog + Contributors
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = extended.cardSurface,
            border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
            shadowElevation = if (extended.isDark) 0.dp else 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Version row (dynamically read from PackageManager)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_version_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsLeadingIcon(
                        icon = Icons.Rounded.Info,
                        tint = extended.inkPrimary,
                        tintBg = extended.cardSubtleSurface,
                        filledBg = filledBg
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.currentVersionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = extended.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.inkSecondary
                        )
                    }
                }

                HorizontalDivider(color = extended.hairlineDivider)

                // Dedicated Blog row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { openExternalUrl(context, BLOG_URL) }
                        .padding(vertical = 4.dp)
                        .testTag("about_blog_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsLeadingIcon(
                        icon = Icons.Rounded.Public,
                        tint = primary,
                        tintBg = primarySoft,
                        filledBg = filledBg
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.personalBlogTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = extended.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = BLOG_DISPLAY,
                            style = MaterialTheme.typography.bodyMedium,
                            color = primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(extended.cardSubtleSurface)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = BLOG_DISPLAY,
                            tint = extended.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                HorizontalDivider(color = extended.hairlineDivider)

                // Contributors header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsLeadingIcon(
                        icon = Icons.Rounded.Groups,
                        tint = extended.inkPrimary,
                        tintBg = extended.cardSubtleSurface,
                        filledBg = filledBg
                    )
                    Text(
                        text = strings.contributorsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Contributor rows with official GitHub SVG mark button
                ProjectContributors.forEach { contributor ->
                    val roleText = if (contributor.isMaintainer) {
                        strings.projectMaintainerRole
                    } else {
                        strings.softwareDevRole
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (extended.isMonochrome) primary else contributor.avatarBg
                                )
                        ) {
                            Text(
                                text = contributor.name.first().uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = contributor.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = extended.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = roleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.inkSecondary
                            )
                        }
                        IconButton(
                            onClick = { openExternalUrl(context, contributor.githubUrl) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(extended.cardSubtleSurface)
                                .testTag("about_github_${contributor.name.lowercase()}")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_github_mark),
                                contentDescription = "GitHub ${contributor.name}",
                                tint = extended.inkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
