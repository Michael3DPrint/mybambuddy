package io.github.michael3dprint.mybambuddy.ui.filament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.michael3dprint.mybambuddy.ui.common.ConfirmDialog
import io.github.michael3dprint.mybambuddy.ui.common.Spoken
import io.github.michael3dprint.mybambuddy.ui.theme.Dimens

/** Shows [ScanFoundDialog] for each tag scanned by [scan]; Load calls [onLoad] with the result. */
@Composable
fun ScanFoundHost(scan: SlotNfcScanViewModel, onLoad: (SlotScanResult) -> Unit) {
    var scanned by remember { mutableStateOf<SlotScanResult?>(null) }
    LaunchedEffect(Unit) { scan.found.collect { scanned = it } }
    scanned?.let { found ->
        ScanFoundDialog(
            found,
            onLoad = {
                scanned = null
                onLoad(found)
            },
            onCancel = { scanned = null },
        )
    }
}

/** After a tag scan from the slot sheet: the spool's filament and the slot it would go into. Load leads to the insert pause (design 55). */
@Composable
fun ScanFoundDialog(found: SlotScanResult, onLoad: () -> Unit, onCancel: () -> Unit) {
    ConfirmDialog(title = "Spool found", confirmLabel = "Load", onConfirm = onLoad, onCancel = onCancel) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Space.m)) {
                ColorSwatch(found.spool.colorHex, Modifier.size(32.dp))
                Column {
                    Text(found.spool.title, style = MaterialTheme.typography.titleSmall)
                    Spoken(
                        spoolDetails(found.spool),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spoken(scanTarget(found), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The line naming the slot a scanned spool would go into. */
internal fun scanTarget(found: SlotScanResult): String =
    "Into ${found.target.unit.printerName} · ${found.target.unit.name} · Slot ${found.target.trayId + 1}"
