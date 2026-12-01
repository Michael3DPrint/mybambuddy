package io.github.michael3dprint.mybambuddy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import io.github.michael3dprint.mybambuddy.domain.connectivity.OfflineState
import io.github.michael3dprint.mybambuddy.ui.common.OfflineBanner
import io.github.michael3dprint.mybambuddy.ui.navigation.NavReducer

/**
 * The frame around every screen (design 60): the bottom bar on a phone or the rail on a wide screen while a tab is on top, the offline
 * banner, and the status-bar inset rule. [onTab] is called when a tab is chosen.
 */
@Composable
fun AppShell(stack: List<NavKey>, wide: Boolean, offlineState: OfflineState, onTab: (AppTab) -> Unit, content: @Composable () -> Unit) {
    val bars = NavReducer.showsBars(stack)
    val selected = NavReducer.currentTab(stack)
    Scaffold(
        bottomBar = { if (bars && !wide) AppBottomBar(selected, onTab) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(if (bars) innerPadding else PaddingValues())) {
            if (wide && bars) AppNavigationRail(selected, onTab)
            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                OfflineBanner(offlineState)
                // The banner already sits below the status bar; stop the screen's own top bar adding a second gap.
                val insets = if (offlineState.isOffline) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier
                Box(modifier = Modifier.weight(1f).fillMaxSize().then(insets)) { content() }
            }
        }
    }
}
