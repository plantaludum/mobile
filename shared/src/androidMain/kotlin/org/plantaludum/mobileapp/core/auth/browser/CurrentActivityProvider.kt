package org.plantaludum.mobileapp.core.auth.browser

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import java.lang.ref.WeakReference

/**
 * Tracks the foreground [ComponentActivity] so AppAuth can launch the
 * authorization Custom Tab from it. Registered once from the [Application] via
 * [register]; holds the activity weakly to avoid leaks.
 */
class CurrentActivityProvider {

    private var activityRef: WeakReference<ComponentActivity> = WeakReference(null)

    val current: ComponentActivity
        get() = activityRef.get()
            ?: error("No foreground ComponentActivity available for authentication")

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    if (activity is ComponentActivity) {
                        activityRef = WeakReference(activity)
                    }
                }

                override fun onActivityPaused(activity: Activity) {
                    if (activityRef.get() === activity) {
                        activityRef = WeakReference(null)
                    }
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            }
        )
    }
}
