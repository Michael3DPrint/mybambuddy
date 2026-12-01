package io.github.michael3dprint.mybambuddy.ui.help

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.michael3dprint.mybambuddy.domain.help.HelpTab
import io.github.michael3dprint.mybambuddy.domain.help.HelpTopicId
import io.github.michael3dprint.mybambuddy.domain.help.InstallMethod

/**
 * The Setup help index as a page of the back stack (design 61). It starts on [startTab] and remembers the tab and the install method while a
 * page opens above it. [onOpen] opens a topic, [onUseAddress] receives a found server address, and [onClose] closes Help.
 */
@Composable
fun HelpIndexEntry(startTab: String, onOpen: (HelpTopicId) -> Unit, onUseAddress: (String) -> Unit, onClose: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(startTab) }
    var method by rememberSaveable { mutableStateOf(InstallMethod.DOCKER.name) }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        HelpIndexScreen(
            tab = HelpTab.valueOf(tab),
            onTab = { tab = it.name },
            method = InstallMethod.valueOf(method),
            onMethod = { method = it.name },
            onOpen = onOpen,
            onUseAddress = {
                onUseAddress(it)
                onClose()
            },
            onClose = onClose,
        )
    }
}

/** One Setup help page named by [topic] as a page of the back stack; a name that no longer exists closes it (design 61). */
@Composable
fun HelpTopicEntry(topic: String, onBack: () -> Unit) {
    val id = HelpTopicId.values().firstOrNull { it.name == topic }
    if (id == null) {
        LaunchedEffect(topic) { onBack() }
        return
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { HelpTopicScreen(id, onBack = onBack) }
}
