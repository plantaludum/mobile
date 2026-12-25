package org.plantaludum.mobileapp.integration.harness

import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import coil3.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import org.koin.compose.koinInject
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.tag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_retry
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IntegrationSmokeTest {
    @Test
    fun rendersSharedContent() {
        var disposed = false
        var loaded by mutableStateOf(false)
        var failed by mutableStateOf(false)
        lateinit var job: Job
        lateinit var client: ApiClient
        integrationTest(failingImages = setOf(BROKEN_IMAGE)) {
            job = app.get<CoroutineScope>().coroutineContext.job
            client = app.get()
            setScreen {
                DisposableEffect(Unit) { onDispose { disposed = true } }
                AsyncImage(model = "https://example.invalid/fixture.png", contentDescription = null, onSuccess = { loaded = true })
                AsyncImage(model = BROKEN_IMAGE, contentDescription = null, onError = { failed = true })
                Text(koinInject<DeviceLanguage>().tag())
            }
            waitUntil { loaded && failed }
            onNodeWithText(TestApp.API_LANGUAGE).assertIsDisplayed()
            assertTrue(label(Res.string.feed_retry).isNotBlank())
        }
        assertTrue(disposed)
        assertTrue(job.isCancelled)
        assertFalse(client.httpClient.coroutineContext.job.isActive)
    }
}

private const val BROKEN_IMAGE = "https://example.invalid/broken.png"
