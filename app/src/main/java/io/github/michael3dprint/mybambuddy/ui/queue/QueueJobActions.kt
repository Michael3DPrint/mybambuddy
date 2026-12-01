package io.github.michael3dprint.mybambuddy.ui.queue

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.michael3dprint.mybambuddy.domain.model.QueueItem

/** Opens a queue job's page. The second argument is called when the page closes, so the queue can reload. */
val LocalOpenQueueJob = staticCompositionLocalOf<(QueueItem, () -> Unit) -> Unit> { { _, _ -> } }
