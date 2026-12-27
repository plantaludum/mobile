package org.plantaludum.mobileapp.app.shell

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private const val URL = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"

/** The icon of the Profile tab for a signed-in user. The images come from a fake engine, never from the network. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class AccountTabIconUiTest {

    private fun iconTest(avatarUrl: String?, check: ComposeUiTest.(requested: List<Any>) -> Unit) = runComposeUiTest {
        val requested = mutableListOf<Any>()
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain -> requested += chain.request.data; null }
            .default(FakeImage())
            .build()
        SingletonImageLoader.setUnsafe { context -> ImageLoader.Builder(context).components { add(engine) }.build() }
        try {
            setContent { PlantaludumTheme { AccountTabIcon(TabAccount(initials = "AM", avatarUrl = avatarUrl)) } }
            check(requested)
        } finally {
            SingletonImageLoader.reset()
        }
    }

    @Test
    fun withoutAnAddressTheInitialsAreShownAndNoImageIsAsked() = iconTest(avatarUrl = null) { requested ->
        waitForIdle()
        onNodeWithText("AM").assertIsDisplayed()
        assertEquals(emptyList(), requested)
    }

    @Test
    fun theImageOfTheAccountReplacesTheInitials() = iconTest(avatarUrl = URL) { requested ->
        waitUntil { onAllNodes(hasText("AM")).fetchSemanticsNodes().isEmpty() }
        assertEquals(listOf<Any>(URL), requested)
    }
}
