package org.plantaludum.mobileapp.core.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ScrollToTopEffectUiTest {

    @Test
    fun aScrollInterruptedByTheUserDoesNotStopTheNextOne() = runComposeUiTest {
        val requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        var scrolls = 0
        setContent {
            ScrollToTopEffect(requests) {
                scrolls++
                if (scrolls == 1) throw CancellationException("The user dragged the list")
            }
        }
        waitForIdle()

        repeat(2) {
            requests.tryEmit(Unit)
            waitForIdle()
        }

        assertEquals(2, scrolls)
    }
}
