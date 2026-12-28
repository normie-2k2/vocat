package com.example.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Keeps a vertically scrollable container completely fixed (no drag or overscroll wobble)
 * whenever its content fits within the viewport, and automatically enables vertical scrolling
 * only when the content overflows (e.g. long text, small viewport, or open soft keyboard).
 */
@Composable
fun Modifier.verticalScrollIfNeeded(
    state: ScrollState = rememberScrollState()
): Modifier {
    val canScroll by remember(state) {
        derivedStateOf { state.maxValue > 0 }
    }
    return this.verticalScroll(state = state, enabled = canScroll)
}

/**
 * Returns a remembered [LazyListState] paired with a boolean indicating whether the list
 * currently overflows its viewport and should allow vertical user scrolling.
 */
@Composable
fun rememberOverflowLazyListState(): Pair<LazyListState, Boolean> {
    val listState = rememberLazyListState()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    return listState to canScroll
}
