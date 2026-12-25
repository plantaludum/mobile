package org.plantaludum.mobileapp.core.di

import com.posthog.kmp.PostHogContext
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.auth.browser.BrowserAuthenticator
import org.plantaludum.mobileapp.core.auth.browser.CurrentActivityProvider
import org.plantaludum.mobileapp.core.database.getDatabaseBuilder
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.domain.DeviceInfo
import org.plantaludum.mobileapp.core.domain.installedAppVersion
import org.plantaludum.mobileapp.core.domain.installedDeviceInfo
import org.plantaludum.mobileapp.core.network.AndroidConnectivityObserver
import org.plantaludum.mobileapp.core.network.ConnectivityObserver
import org.plantaludum.mobileapp.core.security.SecureStorage

actual val platformModule: Module
    get() = module {
        single<HttpClientEngine> { OkHttp.create() }

        // Eager: must register its lifecycle callbacks before MainActivity resumes.
        single(createdAtStart = true) {
            CurrentActivityProvider().apply { register(androidApplication()) }
        }
        single { BrowserAuthenticator(activityProvider = get()) }

        single { SecureStorage(androidContext()) }

        single { getDatabaseBuilder(androidContext()) }

        single<ConnectivityObserver> { AndroidConnectivityObserver(androidContext()) }

        single<AppVersion> { installedAppVersion(androidContext()) }

        single<DeviceInfo> { installedDeviceInfo() }

        // The SDK stays disabled on Android without the application.
        single { PostHogContext(androidApplication()) }
    }
