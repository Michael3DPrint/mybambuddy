package io.github.michael3dprint.mybambuddy.ui.navigation

import androidx.navigation3.runtime.NavKey
import io.github.michael3dprint.mybambuddy.AppTab

/**
 * Every change to the back stack, as pure functions from a list of keys to the next list (design 59). The stack is `[SetupKey]` on the
 * first run, otherwise it starts with [PrintersKey], another tab sits on it, and pages sit on their tab. Screens never edit the stack
 * themselves, so each navigation rule is a unit test.
 */
object NavReducer {
    /** The stack for app start: Setup when no server address is saved, otherwise the Printers tab. */
    fun start(hasServer: Boolean): List<NavKey> = if (hasServer) listOf(PrintersKey()) else listOf(SetupKey)

    /** The stack after setup is complete. */
    fun afterSetup(): List<NavKey> = listOf(PrintersKey())

    /** The key of [tab], with [openSpoolId] for the Filament tab. */
    fun tabKey(tab: AppTab, openSpoolId: Int? = null): TabKey = when (tab) {
        AppTab.PRINTERS -> PrintersKey()
        AppTab.QUEUE -> QueueKey
        AppTab.FILAMENT -> FilamentKey(openSpoolId)
        AppTab.HISTORY -> HistoryKey
        AppTab.SETTINGS -> SettingsKey
    }

    private fun tabKeys(stack: List<NavKey>): List<NavKey> = stack.takeWhile { it is TabKey }

    /** The root and the new tab, or the root alone for Printers, so another tab always sits on Printers. Setup ignores it. */
    fun openTab(stack: List<NavKey>, tab: AppTab, openSpoolId: Int? = null): List<NavKey> {
        val root = stack.firstOrNull() as? PrintersKey ?: return stack
        return if (tab == AppTab.PRINTERS) listOf(root) else listOf(root, tabKey(tab, openSpoolId))
    }

    /** Opens printer [id]: on a phone its page above the tab keys, on a wide screen the choice held by the root. [tools] opens it on Tools. */
    fun openPrinter(stack: List<NavKey>, id: String, wide: Boolean, tools: Boolean = false): List<NavKey> {
        if (stack.firstOrNull() !is PrintersKey) return stack
        return if (wide) listOf(PrintersKey(selected = id, tools = tools)) else tabKeys(stack) + PrinterKey(id, tools)
    }

    /** Marks the Tools request on the top key as used, so a rotation does not switch the tab again. */
    fun consumeTools(stack: List<NavKey>): List<NavKey> = replaceLast(stack) {
        when (it) {
            is PrinterKey -> it.copy(tools = false)
            is PrintersKey -> it.copy(tools = false)
            else -> it
        }
    }

    /** Clears the spool the Filament tab was asked to open, once it has opened it. */
    fun consumeSpool(stack: List<NavKey>): List<NavKey> = replaceLast(stack) { if (it is FilamentKey) it.copy(openSpoolId = null) else it }

    private fun replaceLast(stack: List<NavKey>, change: (NavKey) -> NavKey): List<NavKey> =
        if (stack.isEmpty()) stack else stack.dropLast(1) + change(stack.last())

    /** Adds [key] on top, unless it is already the top key. */
    fun openOnTop(stack: List<NavKey>, key: NavKey): List<NavKey> = if (stack.lastOrNull() == key) stack else stack + key

    /** Opens Alert settings. */
    fun openAlerts(stack: List<NavKey>): List<NavKey> = openOnTop(stack, AlertsKey)

    /**
     * Opens Help page [topic], whose index tab is [tab]. With the index on top only the page is added; with a page on top it is replaced;
     * otherwise the index and the page are both added, so Back goes page, index, then closes.
     */
    fun openHelpTopic(stack: List<NavKey>, topic: String, tab: String): List<NavKey> = when (stack.lastOrNull()) {
        is HelpIndexKey -> stack + HelpTopicKey(topic)
        is HelpTopicKey -> stack.dropLast(1) + HelpTopicKey(topic)
        else -> stack + HelpIndexKey(tab) + HelpTopicKey(topic)
    }

    /** Opens the Help index on [tab], dropping any Help pages that were open. */
    fun openHelpTab(stack: List<NavKey>, tab: String): List<NavKey> =
        stack.dropLastWhile { it is HelpIndexKey || it is HelpTopicKey } + HelpIndexKey(tab)

    /** Back: removes the top key, and changes nothing when one key is left, so the system closes the app. */
    fun back(stack: List<NavKey>): List<NavKey> = if (stack.size <= 1) stack else stack.dropLast(1)

    /** The stack for a [link] from outside the app. Setup ignores it, because there is no tab to return to. */
    fun applyLink(stack: List<NavKey>, link: DeepLink, wide: Boolean): List<NavKey> = when (link) {
        is DeepLink.Printer -> openPrinter(stack, link.id, wide)
        is DeepLink.Spool -> openTab(stack, AppTab.FILAMENT, link.id)
    }

    /** On a wide screen a printer's page on top becomes the printer chosen beside the list, because the page is a pane there (design 28). */
    fun fitToWidth(stack: List<NavKey>, wide: Boolean): List<NavKey> {
        val top = stack.lastOrNull()
        return if (wide && top is PrinterKey && stack.firstOrNull() is PrintersKey) {
            listOf(PrintersKey(selected = top.printerId, tools = top.tools))
        } else {
            stack
        }
    }

    /** The tab the bar highlights: the last tab key in the stack, or Printers. */
    fun currentTab(stack: List<NavKey>): AppTab = stack.filterIsInstance<TabKey>().lastOrNull()?.tab ?: AppTab.PRINTERS

    /** True when the bottom bar or rail shows: the top key is a tab. */
    fun showsBars(stack: List<NavKey>): Boolean = stack.lastOrNull() is TabKey
}
