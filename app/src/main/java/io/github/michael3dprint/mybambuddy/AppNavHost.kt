package io.github.michael3dprint.mybambuddy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import io.github.michael3dprint.mybambuddy.ui.alerts.AlertSettingsScreen
import io.github.michael3dprint.mybambuddy.ui.detail.PrinterDetailPane
import io.github.michael3dprint.mybambuddy.ui.detail.printerTabSources
import io.github.michael3dprint.mybambuddy.ui.filament.FilamentScreen
import io.github.michael3dprint.mybambuddy.ui.help.HelpIndexEntry
import io.github.michael3dprint.mybambuddy.ui.help.HelpTopicEntry
import io.github.michael3dprint.mybambuddy.ui.history.HistoryScreen
import io.github.michael3dprint.mybambuddy.ui.navigation.AlertsKey
import io.github.michael3dprint.mybambuddy.ui.navigation.FilamentKey
import io.github.michael3dprint.mybambuddy.ui.navigation.HelpIndexKey
import io.github.michael3dprint.mybambuddy.ui.navigation.HelpTopicKey
import io.github.michael3dprint.mybambuddy.ui.navigation.HistoryKey
import io.github.michael3dprint.mybambuddy.ui.navigation.NavReducer
import io.github.michael3dprint.mybambuddy.ui.navigation.PrintFlowKey
import io.github.michael3dprint.mybambuddy.ui.navigation.PrinterKey
import io.github.michael3dprint.mybambuddy.ui.navigation.PrintersKey
import io.github.michael3dprint.mybambuddy.ui.navigation.QueueJobKey
import io.github.michael3dprint.mybambuddy.ui.navigation.QueueKey
import io.github.michael3dprint.mybambuddy.ui.navigation.SettingsKey
import io.github.michael3dprint.mybambuddy.ui.navigation.SetupKey
import io.github.michael3dprint.mybambuddy.ui.navigation.setKeys
import io.github.michael3dprint.mybambuddy.ui.print.PrintFlowScreen
import io.github.michael3dprint.mybambuddy.ui.printers.PrintersTab
import io.github.michael3dprint.mybambuddy.ui.queue.QueueJobScreen
import io.github.michael3dprint.mybambuddy.ui.queue.QueueScreen
import io.github.michael3dprint.mybambuddy.ui.settings.SettingsScreen
import io.github.michael3dprint.mybambuddy.ui.setup.SetupGate

/**
 * Shows the screen for the top key of [stack] with `NavDisplay` (design 60). Every change to the stack goes through [NavReducer]. Tabs crossfade and pages slide in from the right (design 63). [wide] is true on a tablet or foldable, where the Printers entry draws the list
 * and the chosen printer's page side by side (design 28).
 */
@Composable
fun AppNavHost(vms: AppViewModels, stack: NavBackStack<NavKey>, wide: Boolean) {
    val entries = remember(vms, wide) { appEntries(vms, stack, wide) }
    NavDisplay(
        backStack = stack,
        onBack = { stack.setKeys(NavReducer.back(stack.toList())) },
        transitionSpec = { crossfade },
        popTransitionSpec = { crossfade },
        predictivePopTransitionSpec = { crossfade },
        entryProvider = entries,
    )
}

private fun appEntries(
    vms: AppViewModels,
    stack: NavBackStack<NavKey>,
    wide: Boolean,
): (NavKey) -> androidx.navigation3.runtime.NavEntry<NavKey> {
    val go = { next: (List<NavKey>) -> List<NavKey> -> stack.setKeys(next(stack.toList())) }
    val refresh = {
        vms.printers.refresh()
        vms.history.loadInitialHistory()
    }
    return entryProvider {
        entry<SetupKey> {
            SetupGate(
                setupViewModel = vms.setup,
                onSetupComplete = {
                    refresh()
                    go { NavReducer.afterSetup() }
                },
            )
        }
        entry<PrintersKey> { key ->
            PrintersTab(
                wide = wide,
                viewModel = vms.printers,
                imageLoader = vms.container.imageLoader,
                selectedPrinterId = key.selected,
                onPrinterClick = { id -> go { NavReducer.openPrinter(it, id, wide) } },
                onOpenTools = { id -> go { NavReducer.openPrinter(it, id, wide, tools = true) } },
                onOpenSettings = { go { NavReducer.openTab(it, AppTab.SETTINGS) } },
                detail = { id ->
                    PrinterPage(vms, id, tools = key.tools && key.selected == id, onToolsOpened = { go(NavReducer::consumeTools) }) {
                        go { listOf(PrintersKey()) }
                    }
                },
            )
        }
        entry<PrinterKey>(metadata = pageTransitions) { key ->
            PrinterPage(vms, key.printerId, key.tools, onToolsOpened = { go(NavReducer::consumeTools) }) { go(NavReducer::back) }
        }
        entry<QueueKey> { QueueScreen(viewModel = vms.queue, title = stringResource(R.string.queue_all_printers)) }
        entry<FilamentKey> { key ->
            FilamentScreen(
                viewModel = vms.filament,
                amsViewModel = vms.ams,
                slotViewModel = vms.slot,
                dryingViewModel = vms.drying,
                nfcViewModel = vms.nfc,
                barcodeViewModel = vms.barcode,
                weighViewModel = vms.weigh,
                slotActions = vms.slotActions,
                openSpoolId = key.openSpoolId,
                onSpoolOpened = { go(NavReducer::consumeSpool) },
            )
        }
        entry<HistoryKey> { HistoryScreen(viewModel = vms.history, statsViewModel = vms.stats, imageLoader = vms.container.imageLoader) }
        entry<SettingsKey> {
            SettingsScreen(viewModel = vms.settings, onOpenAlerts = { go(NavReducer::openAlerts) }, onSettingsSaved = refresh)
        }
        entry<AlertsKey>(metadata = pageTransitions) {
            AlertSettingsScreen(viewModel = vms.alertSettings, onBack = { go(NavReducer::back) })
        }
        entry<HelpIndexKey>(metadata = pageTransitions) { key ->
            HelpIndexEntry(
                startTab = key.tab,
                onOpen = { topic -> go { NavReducer.openHelpTopic(it, topic.name, key.tab) } },
                onUseAddress = vms.settings::onServerUrlChanged,
                onClose = { go(NavReducer::back) },
            )
        }
        entry<HelpTopicKey>(metadata = pageTransitions) { key -> HelpTopicEntry(key.topic, onBack = { go(NavReducer::back) }) }
        entry<PrintFlowKey> { PrintFlowScreen(vms.printFlow, onClose = { go(NavReducer::back) }) }
        entry<QueueJobKey> {
            QueueJobScreen(vms.queueJob) {
                go(NavReducer::back)
                vms.callbacks.queueJobClosed?.invoke()
            }
        }
    }
}

@Composable
private fun PrinterPage(vms: AppViewModels, id: String, tools: Boolean, onToolsOpened: () -> Unit, onBack: () -> Unit) {
    val c = vms.container
    PrinterDetailPane(
        printerId = id,
        printerRepository = c.printers,
        printControlRepository = c.printControl,
        connectivity = c.connectivity,
        pollIntervalMs = vms.pollIntervalMs,
        imageLoader = c.imageLoader,
        cameraClient = c.cameraClient,
        tabSources = c.printerTabSources(vms.slot, vms.slotActions, vms.drying),
        openTools = tools,
        onToolsOpened = onToolsOpened,
        onBack = onBack,
    )
}
