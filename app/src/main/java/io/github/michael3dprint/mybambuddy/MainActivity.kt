package io.github.michael3dprint.mybambuddy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import io.github.michael3dprint.mybambuddy.data.prefs.ThemeMode
import io.github.michael3dprint.mybambuddy.domain.nfc.DetectedTag
import io.github.michael3dprint.mybambuddy.domain.policy.PollInterval
import io.github.michael3dprint.mybambuddy.domain.policy.ScreenWidthPolicy
import io.github.michael3dprint.mybambuddy.ui.alerts.AlertSettingsViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.AmsFilamentViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.AmsViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.BarcodeIntakeViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.DryingViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.FilamentViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.NfcTagViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SlotActions
import io.github.michael3dprint.mybambuddy.ui.filament.SlotAssignmentViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SlotNfcScanViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SlotWeightSyncViewModel
import io.github.michael3dprint.mybambuddy.ui.filament.SpoolWeighViewModel
import io.github.michael3dprint.mybambuddy.ui.history.HistoryViewModel
import io.github.michael3dprint.mybambuddy.ui.history.StatsViewModel
import io.github.michael3dprint.mybambuddy.ui.navigation.DeepLink
import io.github.michael3dprint.mybambuddy.ui.navigation.DeepLinks
import io.github.michael3dprint.mybambuddy.ui.navigation.NavCallbacks
import io.github.michael3dprint.mybambuddy.ui.navigation.NavReducer
import io.github.michael3dprint.mybambuddy.ui.navigation.ProvideNavigationActions
import io.github.michael3dprint.mybambuddy.ui.navigation.setKeys
import io.github.michael3dprint.mybambuddy.ui.print.PrintFlowViewModel
import io.github.michael3dprint.mybambuddy.ui.printers.PrintersViewModel
import io.github.michael3dprint.mybambuddy.ui.queue.QueueJobViewModel
import io.github.michael3dprint.mybambuddy.ui.queue.QueueViewModel
import io.github.michael3dprint.mybambuddy.ui.settings.SettingsViewModel
import io.github.michael3dprint.mybambuddy.ui.setup.SetupViewModel
import io.github.michael3dprint.mybambuddy.ui.theme.MyBambuddyTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    /** Set when a notification was tapped: the printer to open (validated, numeric only). */
    private var requestedLink by mutableStateOf<DeepLink?>(null)

    /** Set when a tag was tapped outside the app: shown in the scan dialog, read only. */
    private var tappedTag by mutableStateOf<DetectedTag?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        requestedLink = linkFrom(intent)
        tappedTag = (application as PrintDeckApp).container.nfcGateway.tagFrom(intent)
    }

    private fun linkFrom(intent: android.content.Intent?): DeepLink? =
        intent?.let { DeepLinks.parse(it.getIntExtra(DeepLinks.EXTRA_PRINTER_ID, -1), it.getIntExtra(DeepLinks.EXTRA_SPOOL_ID, -1)) }

    override fun onStart() {
        super.onStart()
        (application as PrintDeckApp).container.connectivity.beginGrace()
    }

    override fun onResume() {
        super.onResume()
        (application as PrintDeckApp).container.nfcGateway.attach(this)
    }

    override fun onPause() {
        (application as PrintDeckApp).container.nfcGateway.detach()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedLink = linkFrom(intent)
        // Only on a fresh start: after a rotation the same intent would otherwise reopen the dialog.
        if (savedInstanceState == null) tappedTag = (application as PrintDeckApp).container.nfcGateway.tagFrom(intent)

        val container = (application as PrintDeckApp).container
        val settingsRepository = container.settings
        val printerRepository = container.printers
        val printControlRepository = container.printControl
        val historyRepository = container.history
        val spoolRepository = container.spools
        val catalogRepository = container.catalog
        val amsRepository = container.ams
        val cameraClient = container.cameraClient
        val imageLoader = container.imageLoader

        val pollIntervalMs: suspend () -> Long = { PollInterval.toMillis(settingsRepository.pollingIntervalSeconds.first()) }

        val setupViewModel: SetupViewModel by viewModels {
            SetupViewModel.Factory(settingsRepository)
        }

        val printersViewModel: PrintersViewModel by viewModels {
            PrintersViewModel.Factory(printerRepository, pollIntervalMs, container.maintenance, container.connectivity)
        }

        val filamentViewModel: FilamentViewModel by viewModels {
            FilamentViewModel.Factory(spoolRepository, catalogRepository)
        }

        val nfcGateway = container.nfcGateway
        val nfcViewModel: NfcTagViewModel by viewModels {
            NfcTagViewModel.Factory(nfcGateway, spoolRepository)
        }

        val feedViewModel: AmsFilamentViewModel by viewModels { AmsFilamentViewModel.Factory(container.printControl) }
        val scanViewModel: SlotNfcScanViewModel by viewModels { SlotNfcScanViewModel.Factory(container.nfcGateway, spoolRepository) }
        val syncViewModel: SlotWeightSyncViewModel by viewModels { SlotWeightSyncViewModel.Factory(spoolRepository) }
        val slotActions = SlotActions(feedViewModel, scanViewModel, syncViewModel)

        val weighViewModel: SpoolWeighViewModel by viewModels {
            SpoolWeighViewModel.Factory(spoolRepository, container.connectivity)
        }

        val barcodeViewModel: BarcodeIntakeViewModel by viewModels {
            BarcodeIntakeViewModel.Factory(container.barcodeScanner, container.barcodeResolver)
        }

        val printFlowViewModel: PrintFlowViewModel by viewModels {
            container.printFlowFactory
        }

        val queueViewModel: QueueViewModel by viewModels {
            QueueViewModel.Factory(container.queue, container.connectivity, container.readiness)
        }

        val alertSettingsViewModel: AlertSettingsViewModel by viewModels {
            AlertSettingsViewModel.Factory(container.alertSettingsStore)
        }

        val slotViewModel: SlotAssignmentViewModel by viewModels {
            SlotAssignmentViewModel.Factory(amsRepository)
        }

        val dryingViewModel: DryingViewModel by viewModels {
            DryingViewModel.Factory(amsRepository)
        }

        val amsViewModel: AmsViewModel by viewModels {
            AmsViewModel.Factory(amsRepository, spoolRepository)
        }

        val historyViewModel: HistoryViewModel by viewModels {
            HistoryViewModel.Factory(historyRepository)
        }

        val statsViewModel: StatsViewModel by viewModels {
            StatsViewModel.Factory(container.stats)
        }

        val settingsViewModel: SettingsViewModel by viewModels {
            SettingsViewModel.Factory(settingsRepository)
        }

        val queueJobViewModel: QueueJobViewModel by viewModels { container.queueJobFactory }

        val vms = AppViewModels(
            container = container,
            pollIntervalMs = pollIntervalMs,
            setup = setupViewModel,
            printers = printersViewModel,
            filament = filamentViewModel,
            nfc = nfcViewModel,
            slotActions = slotActions,
            weigh = weighViewModel,
            barcode = barcodeViewModel,
            queue = queueViewModel,
            alertSettings = alertSettingsViewModel,
            slot = slotViewModel,
            drying = dryingViewModel,
            ams = amsViewModel,
            history = historyViewModel,
            stats = statsViewModel,
            settings = settingsViewModel,
            printFlow = printFlowViewModel,
            queueJob = queueJobViewModel,
            callbacks = NavCallbacks(),
        )

        setContent {
            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val dynamicColor by settingsRepository.dynamicColor.collectAsStateWithLifecycle(initialValue = false)

            // null until DataStore has emitted, so we never pick the start screen from a placeholder value.
            val serverUrl by produceState<String?>(initialValue = null) {
                settingsRepository.serverUrl.collect { value = it }
            }

            val offlineState by container.connectivity.state.collectAsStateWithLifecycle()

            MyBambuddyTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                val loadedUrl = serverUrl
                if (loadedUrl == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    return@MyBambuddyTheme
                }
                // The API key is optional (only needed when Bambuddy auth is on), so only the URL counts.
                val stack = rememberNavBackStack(*NavReducer.start(hasServer = loadedUrl.isNotBlank()).toTypedArray())
                val wide = ScreenWidthPolicy.isWide(LocalConfiguration.current.screenWidthDp)
                LaunchedEffect(wide) { stack.setKeys(NavReducer.fitToWidth(stack.toList(), wide)) }
                LaunchedEffect(requestedLink) {
                    requestedLink?.let { stack.setKeys(NavReducer.applyLink(stack.toList(), it, wide)) }
                    requestedLink = null
                }
                LaunchedEffect(tappedTag) {
                    tappedTag?.let {
                        stack.setKeys(NavReducer.openTab(stack.toList(), AppTab.FILAMENT))
                        nfcViewModel.openFromTag(it)
                    }
                    tappedTag = null
                }
                ProvideNavigationActions(stack, printFlowViewModel, queueJobViewModel, vms.callbacks, container::previousPrintsFactory) {
                    AppShell(
                        stack = stack,
                        wide = wide,
                        offlineState = offlineState,
                        onTab = { stack.setKeys(NavReducer.openTab(stack.toList(), it)) },
                    ) { AppNavHost(vms, stack, wide) }
                }
            }
        }
    }
}
