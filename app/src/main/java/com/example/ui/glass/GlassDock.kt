package com.example.ui.glass

import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.icons.SfSymbol
import androidx.compose.runtime.mutableFloatStateOf

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BottomTab
import com.example.ui.glasmio.GlassBackdrop
import com.example.ui.glasmio.GlasmioScope
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 玻璃主题底栏：Glasmio 原生液态导航栏（可拖动的透镜水滴、折射、弹性形变）。 */
@Composable
fun GlassDock(selectedTab: BottomTab, onSelectTab: (BottomTab) -> Unit, backdrop: GlassBackdrop,
              accentColor: Color, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val items = BottomTab.entries.map {
        when (it) {
            BottomTab.HOME -> GlasmioTabItem(it, strings.tabHome, SfSymbol.HouseFilled)
            BottomTab.MOZUI -> GlasmioTabItem(it, strings.tabMozui, SfSymbol.Microphone)
            BottomTab.MINE -> GlasmioTabItem(it, strings.tabMine, SfSymbol.PersonFilled)
        }
    }
    val compact = remember { mutableFloatStateOf(0f) }
    GlasmioScope(backdrop) {
        Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center) {
            GlasmioNavigationBar(
                items = items, selectedKey = selectedTab, onSelected = onSelectTab,
                onExpand = {}, compactProgress = compact, compactSize = 56.dp,
                modifier = Modifier.testTag("expressive_glass_dock"),
                style = GlasmioNavigationBarStyle.Portrait
            )
        }
    }
}
