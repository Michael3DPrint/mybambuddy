package io.github.michael3dprint.mybambuddy

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.ui.NavDisplay

/** Animation lengths in milliseconds for screen changes (design 63). */
private const val FADE_MS = 180
private const val SLIDE_MS = 280

/** Share of the width a page moves while the screen below it shifts, so the page looks layered over it. */
private const val UNDER_SHIFT = 4

/** A short crossfade, the default for every screen change and the only one between tabs. */
internal val crossfade: ContentTransform =
    fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS))

/** A page slides in from the right over the screen below, which shifts left a little. */
internal val pageEnter: ContentTransform =
    (slideInHorizontally(tween(SLIDE_MS)) { it } + fadeIn(tween(SLIDE_MS))) togetherWith
        (slideOutHorizontally(tween(SLIDE_MS)) { -it / UNDER_SHIFT } + fadeOut(tween(SLIDE_MS)))

/** Going back reverses [pageEnter]: the page slides out to the right and the screen below returns. */
internal val pageExit: ContentTransform =
    (slideInHorizontally(tween(SLIDE_MS)) { -it / UNDER_SHIFT } + fadeIn(tween(SLIDE_MS))) togetherWith
        (slideOutHorizontally(tween(SLIDE_MS)) { it } + fadeOut(tween(SLIDE_MS)))

/** Entry metadata that gives a page the slide transition for a push, a pop and the back gesture. */
internal val pageTransitions: Map<String, Any> =
    NavDisplay.transitionSpec { pageEnter } +
        NavDisplay.popTransitionSpec { pageExit } +
        NavDisplay.predictivePopTransitionSpec { pageExit }
