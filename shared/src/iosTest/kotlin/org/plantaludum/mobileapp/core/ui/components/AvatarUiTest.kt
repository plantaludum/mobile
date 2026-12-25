package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine
import kotlinx.coroutines.CompletableDeferred
import org.plantaludum.mobileapp.core.auth.components.AvatarButton
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val AVATAR = "avatar"
private const val FALLBACK = "fallback"
private const val URL = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"

/** In `iosTest`, for the same reason as the other UI tests. The images come from a fake engine, never from the network. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class AvatarUiTest {

    /** The data of every image request that reached the loader. */
    private val requested = mutableListOf<Any>()

    /** [answer] gives the result of a request, or null for a blank image. */
    private fun imageTest(answer: suspend (Interceptor.Chain) -> ImageResult? = { null }, check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain ->
                requested += chain.request.data
                answer(chain)
            }
            .default(FakeImage())
            .build()
        SingletonImageLoader.setUnsafe { context -> ImageLoader.Builder(context).components { add(engine) }.build() }
        try {
            check()
        } finally {
            SingletonImageLoader.reset()
        }
    }

    private fun ComposeUiTest.setAvatar(url: String?) = setContent {
        PlantaludumTheme {
            Avatar(url = url, modifier = Modifier.size(40.dp).testTag(AVATAR)) { Text("AM", Modifier.testTag(FALLBACK)) }
        }
    }

    private fun ComposeUiTest.fallbackCount() = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.TestTag, FALLBACK)).fetchSemanticsNodes().size

    private fun ComposeUiTest.descriptions() =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)).fetchSemanticsNodes().size

    @Test
    fun withoutAnAddressTheFallbackIsShownAndNoImageIsAsked() = imageTest {
        setAvatar(null)
        waitForIdle()

        onNodeWithTag(FALLBACK).assertIsDisplayed()
        assertEquals(emptyList(), requested)
    }

    @Test
    fun theFallbackIsShownWhileTheImageLoadsAndLeavesOnceItIsLoaded() {
        val arrival = CompletableDeferred<Unit>()
        imageTest(answer = { arrival.await(); null }) {
            setAvatar(URL)
            waitUntil { requested.isNotEmpty() }

            onNodeWithTag(FALLBACK).assertIsDisplayed()
            assertEquals(listOf<Any>(URL), requested)

            arrival.complete(Unit)
            waitUntil { fallbackCount() == 0 }

            onNodeWithTag(AVATAR).assertIsDisplayed()
            // Decorative: the image says nothing to a screen reader.
            assertEquals(0, descriptions())
        }
    }

    @Test
    fun theFallbackStaysAfterALoadThatFailed() {
        val failed = CompletableDeferred<Unit>()
        imageTest(answer = { chain ->
            ErrorResult(image = null, request = chain.request, throwable = IllegalStateException("no network")).also { failed.complete(Unit) }
        }) {
            setAvatar(URL)
            waitUntil { failed.isCompleted }
            waitForIdle()

            onNodeWithTag(FALLBACK).assertIsDisplayed()
            assertEquals(0, descriptions())
        }
    }

    @Test
    fun aNewAddressShowsTheFallbackAgainUntilItsImageIsLoaded() {
        val second = CompletableDeferred<Unit>()
        var url by mutableStateOf(URL)
        imageTest(answer = { chain -> if (chain.request.data != URL) second.await(); null }) {
            setContent {
                PlantaludumTheme { Avatar(url = url, modifier = Modifier.size(40.dp)) { Text("AM", Modifier.testTag(FALLBACK)) } }
            }
            waitUntil { fallbackCount() == 0 }

            url = "$URL-next"
            waitUntil { requested.size == 2 }
            onNodeWithTag(FALLBACK).assertIsDisplayed()

            second.complete(Unit)
            waitUntil { fallbackCount() == 0 }
        }
    }

    // ---- The avatar button of the top bars ----

    private val alex = UserProfile("user-a", "Alex Martin", "alex", null, null, "Alex", "Martin")

    private fun ComposeUiTest.spoken(tag: String): List<String> = onNodeWithTag(tag).fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    @Test
    fun theButtonOfAGuestLoadsNoImageEvenWithAnAddress() = imageTest {
        setContent { PlantaludumTheme { AvatarButton(profile = null, avatarUrl = URL, modifier = Modifier.testTag(AVATAR)) } }
        waitForIdle()

        onNodeWithTag(AVATAR).assertIsDisplayed()
        assertEquals(emptyList(), requested)
    }

    @Test
    fun theButtonOfAnAccountLoadsItsAvatarAndIsStillAnnouncedByWhatItDoes() = imageTest {
        setContent { PlantaludumTheme { AvatarButton(profile = alex, avatarUrl = URL, modifier = Modifier.testTag(AVATAR)) } }
        waitUntil { requested.isNotEmpty() }
        waitForIdle()

        assertEquals(listOf<Any>(URL), requested)
        val spoken = spoken(AVATAR)
        assertEquals(1, spoken.size, "$spoken")
        assertTrue("AM" !in spoken, "$spoken")
    }

    @Test
    fun theButtonOfAnAccountWithoutAnAddressLoadsNoImage() = imageTest {
        setContent { PlantaludumTheme { AvatarButton(profile = alex, modifier = Modifier.testTag(AVATAR)) } }
        waitForIdle()

        onNodeWithTag(AVATAR).assertIsDisplayed()
        assertEquals(emptyList(), requested)
    }
}
