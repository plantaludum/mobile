package org.plantaludum.mobileapp.core.di

import coil3.PlatformContext
import com.posthog.kmp.PostHogContext
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.auth.browser.BrowserAuthenticator
import org.plantaludum.mobileapp.core.auth.browser.topViewController
import org.plantaludum.mobileapp.core.database.getDatabaseBuilder
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.domain.DeviceInfo
import org.plantaludum.mobileapp.core.domain.installedAppVersion
import org.plantaludum.mobileapp.core.domain.installedDeviceInfo
import org.plantaludum.mobileapp.core.network.ConnectivityObserver
import org.plantaludum.mobileapp.core.network.IosConnectivityObserver
import org.plantaludum.mobileapp.core.security.SecureStorage

actual val platformModule: Module
    get() = module {
        single<HttpClientEngine> { Darwin.create() }

        single { BrowserAuthenticator(presentingViewController = { topViewController() }) }

        single { SecureStorage() }

        single { getDatabaseBuilder() }

        single<ConnectivityObserver> { IosConnectivityObserver() }

        single<AppVersion> { installedAppVersion() }

        single<DeviceInfo> { installedDeviceInfo() }

        single { PostHogContext() }

        // On Android this type is the Context, which Koin already provides.
        single<PlatformContext> { PlatformContext.INSTANCE }
    }

