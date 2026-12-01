package io.github.michael3dprint.mybambuddy.ui.navigation

import androidx.navigation3.runtime.NavKey
import io.github.michael3dprint.mybambuddy.AppTab
import kotlinx.serialization.Serializable

/** A destination that is one of the five tabs; [tab] is what the bottom bar or rail highlights. */
interface TabKey : NavKey {
    /** The tab this key shows. */
    val tab: AppTab
}

/** First-run page where the server address is entered. It is the whole back stack until setup is complete. */
@Serializable
data object SetupKey : NavKey

/**
 * The Printers tab, the root of the back stack after setup. On a wide screen [selected] is the printer shown beside the list, and [tools]
 * asks its page to open on the Tools tab once (design 28).
 */
@Serializable
data class PrintersKey(val selected: String? = null, val tools: Boolean = false) : TabKey {
    override val tab: AppTab get() = AppTab.PRINTERS
}

/** The Queue tab for all printers. */
@Serializable
data object QueueKey : TabKey {
    override val tab: AppTab get() = AppTab.QUEUE
}

/** The Filament tab. [openSpoolId] is a spool to open once, from a notification or a tapped tag. */
@Serializable
data class FilamentKey(val openSpoolId: Int? = null) : TabKey {
    override val tab: AppTab get() = AppTab.FILAMENT
}

/** The History tab. */
@Serializable
data object HistoryKey : TabKey {
    override val tab: AppTab get() = AppTab.HISTORY
}

/** The Settings tab. */
@Serializable
data object SettingsKey : TabKey {
    override val tab: AppTab get() = AppTab.SETTINGS
}

/** One printer's page on a phone. [tools] asks it to open on the Tools tab once, after a tap on the Remote control line. */
@Serializable
data class PrinterKey(val printerId: String, val tools: Boolean = false) : NavKey

/** Alert settings, opened from the Settings tab. */
@Serializable
data object AlertsKey : NavKey

/** The Setup help index on the tab named [tab] (a `HelpTab` name). */
@Serializable
data class HelpIndexKey(val tab: String) : NavKey

/** One Setup help page, named by a `HelpTopicId` name. */
@Serializable
data class HelpTopicKey(val topic: String) : NavKey

/** The print flow. Its state lives in `PrintFlowViewModel`; the key only says the flow is open. */
@Serializable
data object PrintFlowKey : NavKey

/** A queue job's page. Its state lives in `QueueJobViewModel`; the key only says the page is open. */
@Serializable
data object QueueJobKey : NavKey
