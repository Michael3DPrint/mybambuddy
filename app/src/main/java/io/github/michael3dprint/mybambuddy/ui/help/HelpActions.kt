package io.github.michael3dprint.mybambuddy.ui.help

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.michael3dprint.mybambuddy.domain.help.HelpTab
import io.github.michael3dprint.mybambuddy.domain.help.HelpTopicId

/** Opens one Setup help page; the index it returns to opens on the tab that page belongs to (designs 48 and 61). */
val LocalOpenHelp = staticCompositionLocalOf<(HelpTopicId) -> Unit> { {} }

/** Opens the Setup help screen on a given tab. */
val LocalOpenHelpTab = staticCompositionLocalOf<(HelpTab) -> Unit> { {} }
