package io.github.michael3dprint.mybambuddy.ui.print

import androidx.compose.runtime.staticCompositionLocalOf

/** Opens the print flow. The argument is the printer to print on, or null to let the review ask (design 38). */
val LocalOpenPrintFlow = staticCompositionLocalOf<(String?) -> Unit> { {} }

/** Opens the print review for a previous print (its archive and the printer it ran on, or null to ask), to run it again (design 44). */
val LocalRunAgain = staticCompositionLocalOf<(io.github.michael3dprint.mybambuddy.domain.model.ArchiveRef, String?) -> Unit> { { _, _ -> } }
