package org.plantaludum.mobileapp.core.ui

import androidx.compose.runtime.Composable

/**
 * Calls [onBack] instead of the default back action (Android back button or gesture, iOS
 * back swipe) while [enabled] is true. Each platform uses the back API that its Compose
 * dependencies already bring, so that no dependency is added for this.
 */
@Composable
expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)
