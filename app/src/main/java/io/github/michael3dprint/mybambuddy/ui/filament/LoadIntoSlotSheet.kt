package io.github.michael3dprint.mybambuddy.ui.filament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import io.github.michael3dprint.mybambuddy.ui.common.EmptyState
import io.github.michael3dprint.mybambuddy.ui.common.Heading
import io.github.michael3dprint.mybambuddy.ui.common.Spoken
import io.github.michael3dprint.mybambuddy.ui.theme.Dimens

/**
 * "Load <spool> into which slot?" Opened from a spool's detail sheet or after scanning its NFC tag. Confirmation happens next.
 * Each unit is drawn with the shared AmsSlotRow, so the slots look as on the AMS tab (design 33).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoadIntoSlotSheet(pending: PendingLoad, spoolsById: Map<Int, Spool>, onPick: (AmsUnit, AmsTray) -> Unit, onCancel: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onCancel, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(Dimens.Space.l), verticalArrangement = Arrangement.spacedBy(Dimens.Space.m)) {
            Heading("Load ${pending.spool.title}", style = MaterialTheme.typography.titleLarge)
            when {
                pending.loading -> CircularProgressIndicator(Modifier.size(24.dp))
                pending.units.isEmpty() -> EmptyState(
                    Icons.Default.Print,
                    "No AMS found",
                    "None of your printers report an AMS unit.",
                    fillScreen = false,
                )
                else -> pending.units.forEach { unit ->
                    Spoken(unit.printerName, style = MaterialTheme.typography.titleSmall)
                    AmsSlotRow(unit, spoolsById, onSlot = { tray -> onPick(unit, tray) })
                }
            }
            Spacer(Modifier.height(Dimens.Space.l))
        }
    }
}
