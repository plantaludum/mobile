package org.plantaludum.mobileapp.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.analytics.ConsentGateState
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.ConsentScreenRoot

/**
 * Stands in front of the main area: [content] is composed only once an answer to the consent
 * to usage statistics applies. Every way into the main area goes through `Route.Main`, which
 * this wraps, so no entry skips the page.
 *
 * The page is not a destination: nothing is under it on the back stack, so the system back
 * leaves the app, and the page comes back at the next launch.
 */
@Composable
fun ConsentGate(
    consent: ConsentController = koinInject(),
    content: @Composable () -> Unit,
) {
    val gate by consent.gate.collectAsStateWithLifecycle()
    when (gate) {
        // Neither the page nor the main area may be shown, even briefly, before the decision.
        ConsentGateState.Waiting -> Surface(modifier = Modifier.fillMaxSize()) {}
        ConsentGateState.Ask -> ConsentScreenRoot()
        ConsentGateState.Open -> content()
    }
}
