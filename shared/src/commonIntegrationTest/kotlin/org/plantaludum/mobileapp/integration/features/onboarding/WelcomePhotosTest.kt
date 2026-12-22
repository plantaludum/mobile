package org.plantaludum.mobileapp.integration.features.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeScreenRoot
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class WelcomePhotosTest {
    @Test
    fun photosLoadWithoutAnAccountThenComeFromTheDeviceWithoutASecondCall() {
        var opening by mutableIntStateOf(0)
        integrationTest(Reply(RANDOM_IMAGES_PATH, PHOTOS_JSON)) {
            setScreen {
                // A new key gives a new ViewModel, as after a relaunch of the app.
                WelcomeScreenRoot(viewModel = koinViewModel(key = "welcome-$opening"))
            }

            awaitText("Jane Doe — CC BY-NC")
            awaitText("Ada Lovelace — CC BY")
            awaitCalls(1)

            // After the recomposition only the new ViewModel draws the grid.
            ui.runOnIdle { opening++ }
            ui.waitForIdle()
            awaitText("Jane Doe — CC BY-NC")
            awaitCalls(1)
        }
    }
}

private const val RANDOM_IMAGES_PATH = "/api/v1/observations/random-images?limit=8"

private const val PHOTOS_JSON = """[
  {"url":"https://example.invalid/welcome-1.jpg","type":"STILL_IMAGE",
   "attributionText":"Jane Doe — CC_BY_NC","licenseType":"CC_BY_NC","allowsReuse":true},
  {"url":"https://example.invalid/welcome-2.jpg","type":"STILL_IMAGE",
   "attributionText":"Ada Lovelace — CC_BY","licenseType":"CC_BY","allowsReuse":true}
]"""
