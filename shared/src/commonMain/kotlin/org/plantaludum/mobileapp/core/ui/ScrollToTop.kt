package org.plantaludum.mobileapp.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/** Runs [scrollToTop] each time [requests] emits while the screen is composed. */
@Composable
fun ScrollToTopEffect(requests: Flow<Unit>, scrollToTop: suspend () -> Unit) {
    val currentScrollToTop by rememberUpdatedState(scrollToTop)
    LaunchedEffect(requests) {
        // A drag of the user cancels the scroll with an exception. collectLatest runs each scroll in
        // a child coroutine, so that the exception does not end the collection of the next requests.
        requests.collectLatest { currentScrollToTop() }
    }
}
