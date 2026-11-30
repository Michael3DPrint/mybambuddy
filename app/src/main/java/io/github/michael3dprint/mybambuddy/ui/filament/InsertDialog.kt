package io.github.michael3dprint.mybambuddy.ui.filament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.michael3dprint.mybambuddy.ui.common.ConfirmDialog
import io.github.michael3dprint.mybambuddy.ui.common.Spoken
import io.github.michael3dprint.mybambuddy.ui.theme.Dimens

/**
 * The pause before a load (design 55): the user puts the spool into the slot by hand and taps Loaded. Nothing has been sent yet;
 * Loaded leads to the confirmation of [ConfirmLoadDialog].
 */
@Composable
fun InsertDialog(step: PendingInsert, onLoaded: () -> Unit, onCancel: () -> Unit) {
    ConfirmDialog(title = "Put the spool in the slot", confirmLabel = "Loaded", onConfirm = onLoaded, onCancel = onCancel) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Space.m)) {
                ColorSwatch(step.spool.colorHex, Modifier.size(32.dp))
                Column {
                    Text(step.spool.title, style = MaterialTheme.typography.titleSmall)
                    Spoken(
                        spoolDetails(step.spool),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            insertSteps(step).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                insertNote(step),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** What the pause says about sending: nothing yet, and what the tap on Loaded sends. The "may" is because the printer can still refuse (design 09). */
internal fun insertNote(step: PendingInsert): String =
    "Nothing has been sent yet. Loaded sends this spool to Bambuddy, which may set the slot to ${step.assessment.pushSummary}, with the spool's temperatures."

/** The numbered instructions of the pause: where the spool goes, what the slot shows now, and to tap Loaded. */
internal fun insertSteps(step: PendingInsert): List<String> {
    val tray = step.unit.trays.firstOrNull { it.trayId == step.trayId }
    return listOf(
        "1. Put the spool into ${step.unit.printerName} · ${step.unit.name} · Slot ${step.trayId + 1}. ${slotNow(tray)}",
        "2. Feed the filament until the AMS takes it.",
        "3. Tap Loaded.",
    )
}
