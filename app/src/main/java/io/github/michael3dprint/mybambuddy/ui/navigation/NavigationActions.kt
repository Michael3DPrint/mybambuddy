package io.github.michael3dprint.mybambuddy.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.michael3dprint.mybambuddy.domain.help.HelpTabs
import io.github.michael3dprint.mybambuddy.ui.help.LocalOpenHelp
import io.github.michael3dprint.mybambuddy.ui.help.LocalOpenHelpTab
import io.github.michael3dprint.mybambuddy.ui.print.LocalOpenPrintFlow
import io.github.michael3dprint.mybambuddy.ui.print.LocalRunAgain
import io.github.michael3dprint.mybambuddy.ui.print.PrintFlowViewModel
import io.github.michael3dprint.mybambuddy.ui.queue.LocalOpenQueueJob
import io.github.michael3dprint.mybambuddy.ui.queue.LocalPreviousPrintsFactory
import io.github.michael3dprint.mybambuddy.ui.queue.QueueJobViewModel

/** What the app has to do after a page closes that the back stack cannot carry: the function a queue job's opener passed in (design 61). */
class NavCallbacks {
    /** Runs when the queue job page closes, so the queue can reload; set when the page opens. */
    var queueJobClosed: (() -> Unit)? = null
}

/**
 * Supplies the functions screens use to open other pages (`LocalOpenHelp`, `LocalOpenPrintFlow`, `LocalRunAgain`, `LocalOpenQueueJob` and
 * their kin) and makes each one push a key through [NavReducer], so no screen touches the back stack (design 61). The print flow and the
 * queue job are prepared in their view models before their key is pushed.
 */
@Composable
fun ProvideNavigationActions(
    stack: NavBackStack<NavKey>,
    printFlow: PrintFlowViewModel,
    queueJob: QueueJobViewModel,
    callbacks: NavCallbacks,
    previousPrintsFactory: (Int?) -> androidx.lifecycle.ViewModelProvider.Factory,
    content: @Composable () -> Unit,
) {
    val go = { next: (List<NavKey>) -> List<NavKey> -> stack.setKeys(next(stack.toList())) }
    CompositionLocalProvider(
        LocalOpenPrintFlow provides { printerId ->
            printFlow.begin(printerId)
            go { NavReducer.openOnTop(it, PrintFlowKey) }
        },
        LocalRunAgain provides { ref, printerId ->
            printFlow.begin(printerId, ref)
            go { NavReducer.openOnTop(it, PrintFlowKey) }
        },
        LocalOpenQueueJob provides { item, onClosed ->
            queueJob.open(item)
            callbacks.queueJobClosed = onClosed
            go { NavReducer.openOnTop(it, QueueJobKey) }
        },
        LocalOpenHelp provides { topic -> go { NavReducer.openHelpTopic(it, topic.name, HelpTabs.forTopic(topic).name) } },
        LocalOpenHelpTab provides { tab -> go { NavReducer.openHelpTab(it, tab.name) } },
        LocalPreviousPrintsFactory provides previousPrintsFactory,
    ) { content() }
}

/** Makes this stack hold exactly [next], changing nothing when it already does, so an unchanged screen is not rebuilt. */
fun NavBackStack<NavKey>.setKeys(next: List<NavKey>) {
    if (toList() != next) {
        clear()
        addAll(next)
    }
}
