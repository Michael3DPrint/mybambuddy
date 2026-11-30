package io.github.michael3dprint.mybambuddy.ui.filament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import io.github.michael3dprint.mybambuddy.domain.policy.SlotMismatchRule
import io.github.michael3dprint.mybambuddy.domain.policy.SlotMismatchText
import io.github.michael3dprint.mybambuddy.ui.common.Spoken
import io.github.michael3dprint.mybambuddy.ui.theme.Dimens

/** What differs between a slot and its recorded spool, with a hint for each (design 32). Shows nothing when they agree. */
@Composable
internal fun SlotMismatchNote(tray: AmsTray?, spool: Spool?, modifier: Modifier = Modifier) {
    if (tray == null) return
    val lines = SlotMismatchText.lines(tray, spool ?: return, SlotMismatchRule.check(tray, spool))
    if (lines.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Dimens.Space.s)) {
        Icon(
            Icons.Default.SyncProblem,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.tertiary,
        )
        Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(Dimens.Space.xs)) {
            lines.forEachIndexed { index, line ->
                Spoken(
                    line,
                    style = if (index == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                    color = if (index == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The short [note] on a spool card when the printer shows this spool's slot differently (design 49). */
@Composable
internal fun SlotDiffersNote(note: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.Space.xs)) {
        Icon(
            Icons.Default.SyncProblem,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.tertiary,
        )
        Spoken(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}
