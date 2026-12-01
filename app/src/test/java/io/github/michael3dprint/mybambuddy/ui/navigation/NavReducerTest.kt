package io.github.michael3dprint.mybambuddy.ui.navigation

import androidx.navigation3.runtime.NavKey
import io.github.michael3dprint.mybambuddy.AppTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavReducerTest {
    private val phone = false
    private val wide = true
    private val home: List<NavKey> = listOf(PrintersKey())

    @Test
    fun `the first run is Setup, then Printers, and Setup ignores tabs and links`() {
        assertEquals(listOf<NavKey>(SetupKey), NavReducer.start(hasServer = false))
        assertEquals(home, NavReducer.start(hasServer = true))
        assertEquals(home, NavReducer.afterSetup())
        val setup = listOf<NavKey>(SetupKey)
        assertEquals(setup, NavReducer.openTab(setup, AppTab.QUEUE))
        assertEquals(setup, NavReducer.applyLink(setup, DeepLink.Printer("1"), phone))
    }

    @Test
    fun `another tab sits on Printers and Printers alone is the root`() {
        val queue = NavReducer.openTab(home, AppTab.QUEUE)
        assertEquals(listOf(PrintersKey(), QueueKey), queue)
        assertEquals(listOf(PrintersKey(), HistoryKey), NavReducer.openTab(queue, AppTab.HISTORY))
        assertEquals(home, NavReducer.openTab(queue, AppTab.PRINTERS))
        assertEquals(AppTab.QUEUE, NavReducer.currentTab(queue))
        assertEquals(AppTab.PRINTERS, NavReducer.currentTab(home))
    }

    @Test
    fun `choosing Printers again keeps the printer chosen on a wide screen`() {
        val chosen = listOf<NavKey>(PrintersKey(selected = "7"), FilamentKey())
        assertEquals(listOf<NavKey>(PrintersKey(selected = "7")), NavReducer.openTab(chosen, AppTab.PRINTERS))
    }

    @Test
    fun `Back from another tab returns to Printers, then the app closes`() {
        var stack = NavReducer.openTab(home, AppTab.FILAMENT)
        stack = NavReducer.back(stack)
        assertEquals(home, stack)
        assertEquals(home, NavReducer.back(stack))
        assertEquals(listOf<NavKey>(SetupKey), NavReducer.back(listOf(SetupKey)))
    }

    @Test
    fun `a printer opens as a page above its tab on a phone and as a choice on a wide screen`() {
        assertEquals(listOf(PrintersKey(), PrinterKey("1")), NavReducer.openPrinter(home, "1", phone))
        assertEquals(listOf<NavKey>(PrintersKey(selected = "1")), NavReducer.openPrinter(home, "1", wide))
        val fromQueue = NavReducer.openTab(home, AppTab.QUEUE)
        assertEquals(listOf(PrintersKey(), QueueKey, PrinterKey("2")), NavReducer.openPrinter(fromQueue, "2", phone))
        assertEquals(listOf(PrintersKey(), PrinterKey("3")), NavReducer.openPrinter(listOf(PrintersKey(), PrinterKey("2")), "3", phone))
    }

    @Test
    fun `Back from a printer page or Alerts returns to the tab it came from`() {
        val detail = NavReducer.openPrinter(NavReducer.openTab(home, AppTab.QUEUE), "1", phone)
        assertEquals(NavReducer.openTab(home, AppTab.QUEUE), NavReducer.back(detail))
        val alerts = NavReducer.openAlerts(NavReducer.openTab(home, AppTab.SETTINGS))
        assertEquals(listOf(PrintersKey(), SettingsKey, AlertsKey), alerts)
        assertEquals(listOf(PrintersKey(), SettingsKey), NavReducer.back(alerts))
        assertEquals(alerts, NavReducer.openAlerts(alerts))
    }

    @Test
    fun `a notification walk takes one Back to the tab and one more to leave`() {
        var stack = NavReducer.applyLink(home, DeepLink.Printer("5"), phone)
        val steps = mutableListOf<Int>()
        while (true) {
            steps += stack.size
            val next = NavReducer.back(stack)
            if (next == stack) break
            stack = next
        }
        assertEquals(listOf(2, 1), steps)
    }

    @Test
    fun `a Tools request is for one printer and is used once`() {
        val phoneTools = NavReducer.openPrinter(home, "1", phone, tools = true)
        assertEquals(PrinterKey("1", tools = true), phoneTools.last())
        assertEquals(PrinterKey("1", tools = false), NavReducer.consumeTools(phoneTools).last())
        val wideTools = NavReducer.openPrinter(home, "1", wide, tools = true)
        assertEquals(PrintersKey("1", tools = true), wideTools.last())
        assertEquals(PrintersKey("1", tools = false), NavReducer.consumeTools(wideTools).last())
        assertEquals(PrinterKey("2"), NavReducer.openPrinter(home, "2", phone).last())
    }

    @Test
    fun `a spool link opens the Filament tab with the spool, which is cleared once opened`() {
        val linked = NavReducer.applyLink(home, DeepLink.Spool(9), phone)
        assertEquals(listOf(PrintersKey(), FilamentKey(9)), linked)
        assertEquals(listOf(PrintersKey(), FilamentKey(null)), NavReducer.consumeSpool(linked))
    }

    @Test
    fun `a printer link keeps the tab under it on a phone and opens Printers on a wide screen`() {
        val onHistory = NavReducer.openTab(home, AppTab.HISTORY)
        assertEquals(listOf(PrintersKey(), HistoryKey, PrinterKey("4")), NavReducer.applyLink(onHistory, DeepLink.Printer("4"), phone))
        assertEquals(listOf<NavKey>(PrintersKey(selected = "4")), NavReducer.applyLink(onHistory, DeepLink.Printer("4"), wide))
    }

    @Test
    fun `a page on top becomes the chosen printer when the screen turns wide`() {
        val page = NavReducer.openPrinter(home, "6", phone, tools = true)
        assertEquals(listOf<NavKey>(PrintersKey(selected = "6", tools = true)), NavReducer.fitToWidth(page, wide))
        assertEquals(page, NavReducer.fitToWidth(page, phone))
        assertEquals(home, NavReducer.fitToWidth(home, wide))
    }

    @Test
    fun `Help opens its index and page in order, and Back goes page, index, then closes`() {
        var stack = NavReducer.openHelpTopic(home, "T_CANNOT_REACH", "FIX")
        assertEquals(listOf(PrintersKey(), HelpIndexKey("FIX"), HelpTopicKey("T_CANNOT_REACH")), stack)
        stack = NavReducer.back(stack)
        assertEquals(HelpIndexKey("FIX"), stack.last())
        assertEquals(home, NavReducer.back(stack))
    }

    @Test
    fun `a Help page chosen from the index is added, and a page opened over a page replaces it`() {
        val index = NavReducer.openHelpTab(home, "GUIDE")
        assertEquals(listOf(PrintersKey(), HelpIndexKey("GUIDE")), index)
        val page = NavReducer.openHelpTopic(index, "A", "GUIDE")
        assertEquals(HelpTopicKey("A"), page.last())
        assertEquals(listOf(PrintersKey(), HelpIndexKey("GUIDE"), HelpTopicKey("B")), NavReducer.openHelpTopic(page, "B", "GUIDE"))
        assertEquals(listOf(PrintersKey(), HelpIndexKey("PHONE")), NavReducer.openHelpTab(page, "PHONE"))
    }

    @Test
    fun `the print flow and a queue job open once and close with Back`() {
        val queue = NavReducer.openTab(home, AppTab.QUEUE)
        val flow = NavReducer.openOnTop(queue, PrintFlowKey)
        assertEquals(flow, NavReducer.openOnTop(flow, PrintFlowKey))
        assertEquals(queue, NavReducer.back(flow))
        assertEquals(queue, NavReducer.back(NavReducer.openOnTop(queue, QueueJobKey)))
    }

    @Test
    fun `the bars show only when a tab is on top`() {
        assertTrue(NavReducer.showsBars(home))
        assertTrue(NavReducer.showsBars(NavReducer.openTab(home, AppTab.QUEUE)))
        assertFalse(NavReducer.showsBars(NavReducer.openPrinter(home, "1", phone)))
        assertFalse(NavReducer.showsBars(listOf(SetupKey)))
        assertFalse(NavReducer.showsBars(emptyList()))
    }

    @Test
    fun `an empty stack never traps or crashes`() {
        assertEquals(emptyList<NavKey>(), NavReducer.back(emptyList()))
        assertEquals(emptyList<NavKey>(), NavReducer.consumeTools(emptyList()))
        assertEquals(AppTab.PRINTERS, NavReducer.currentTab(emptyList()))
    }
}
