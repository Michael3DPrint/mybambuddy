package io.github.michael3dprint.mybambuddy

import io.github.michael3dprint.mybambuddy.di.AppContainer
import io.github.michael3dprint.mybambuddy.ui.alerts.AlertSettingsViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.AmsViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.BarcodeIntakeViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.DryingViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.FilamentViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.NfcTagViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SlotActions
import io.github.michael3dprint.mybambuddy.ui.filament.SlotAssignmentViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SpoolWeighViewModel
import io.github.michael3dprint.mybambuddy.ui.history.HistoryViewModel
import io.github.michael3dprint.mybambuddy.ui.history.StatsViewModel
import io.github.michael3dprint.mybambuddy.ui.navigation.NavCallbacks
import io.github.michael3dprint.mybambuddy.ui.print.PrintFlowViewModel
import io.github.michael3dprint.mybambuddy.ui.printers.PrintersViewModel
import io.github.michael3dprint.mybambuddy.ui.queue.QueueJobViewModel
import io.github.michael3dprint.mybambuddy.ui.queue.QueueViewModel
import io.github.michael3dprint.mybambuddy.ui.settings.SettingsViewModel
import io.github.michael3dprint.mybambuddy.ui.setup.SetupViewModel

/**
 * The activity-scoped view models, the container and the close callbacks, passed to the navigation host as one value so it takes one
 * parameter instead of twenty. [pollIntervalMs] reads the polling interval from settings (design 60).
 */
class AppViewModels(
    val container: AppContainer,
    val pollIntervalMs: suspend () -> Long,
    val setup: SetupViewModel,
    val printers: PrintersViewModel,
    val filament: FilamentViewModel,
    val nfc: NfcTagViewModel,
    val slotActions: SlotActions,
    val weigh: SpoolWeighViewModel,
    val barcode: BarcodeIntakeViewModel,
    val queue: QueueViewModel,
    val alertSettings: AlertSettingsViewModel,
    val slot: SlotAssignmentViewModel,
    val drying: DryingViewModel,
    val ams: AmsViewModel,
    val history: HistoryViewModel,
    val stats: StatsViewModel,
    val settings: SettingsViewModel,
    val printFlow: PrintFlowViewModel,
    val queueJob: QueueJobViewModel,
    val callbacks: NavCallbacks,
)
