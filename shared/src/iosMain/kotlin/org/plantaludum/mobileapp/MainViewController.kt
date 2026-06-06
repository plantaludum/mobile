package org.plantaludum.mobileapp

import androidx.compose.ui.window.ComposeUIViewController
import org.plantaludum.mobileapp.app.App
import org.plantaludum.mobileapp.di.initKoin

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin()
    }
) { App() }