package org.plantaludum.mobileapp.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.app_name
import plantaludum.shared.generated.resources.logo
import plantaludum.shared.generated.resources.settings_version

/**
 * Side of the logo drawable on screen. The launch screens of Android and iOS draw the flower
 * 176 units wide on a 288 dp canvas. `logo.xml` is 512 units wide for a flower of 420 units, so
 * this size gives the flower the same 176 dp and the logo does not move when the launch screen
 * of the system gives way to this screen.
 */
private val LogoSize = 512.dp * (176f / 420f)

/** Shown from the first frame until the app knows where it opens. */
@Composable
fun LoadingScreen(version: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Centred on the whole screen and not on the safe area, as both systems centre their
        // launch image.
        Image(
            painter = painterResource(Res.drawable.logo),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center).size(LogoSize),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.settings_version, version),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun LoadingScreenLightPreview() {
    PlantaludumTheme(darkTheme = false) { LoadingScreen(version = "1.2.0") }
}

@Preview
@Composable
private fun LoadingScreenDarkPreview() {
    PlantaludumTheme(darkTheme = true) { LoadingScreen(version = "1.2.0") }
}
