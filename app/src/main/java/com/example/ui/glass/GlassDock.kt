package com.example.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BottomTab
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors
import com.kyant.backdrop.Backdrop

/**
 * The "Glass" bottom bar: the official Kyant0 `LiquidBottomTabs` (ported in this package) with
 * this app's three tabs. [backdrop] must record the page content behind the bar.
 */
@Composable
fun GlassDock(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    backdrop: Backdrop,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tabs = BottomTab.entries
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current

    val selectedState = rememberUpdatedState(selectedTab)
    val onSelectState = rememberUpdatedState(onSelectTab)
    val selectedIndex = remember { { selectedState.value.ordinal } }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        LiquidBottomTabs(
            selectedTabIndex = selectedIndex,
            onTabSelected = { index ->
                // LiquidBottomTabs also reports selections that came from outside (state changes).
                // Only forward real changes, otherwise a route change can bounce back to Home.
                if (index != selectedState.value.ordinal) onSelectState.value(tabs[index])
            },
            backdrop = backdrop,
            tabsCount = tabs.size,
            isLightTheme = !extended.isDark,
            accentColor = accentColor,
            modifier = Modifier
                .widthIn(max = 368.dp)
                .fillMaxWidth()
                .testTag("expressive_glass_dock")
        ) {
            tabs.forEach { tab ->
                val label = when (tab) {
                    BottomTab.HOME -> strings.tabHome
                    BottomTab.MOZUI -> strings.tabMozui
                    BottomTab.MINE -> strings.tabMine
                }
                LiquidBottomTab(
                    onClick = { onSelectState.value(tab) },
                    modifier = Modifier
                        .semantics { contentDescription = label }
                        .testTag(tab.testTag)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = extended.inkPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = label,
                        color = extended.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
