package org.plantaludum.mobileapp.core.analytics

import co.touchlab.kermit.Logger
import com.posthog.kmp.PersonProfiles
import com.posthog.kmp.PostHog
import com.posthog.kmp.PostHogBeforeSend
import com.posthog.kmp.PostHogConfig
import com.posthog.kmp.PostHogContext
import com.posthog.kmp.PostHogEvent
import kotlin.concurrent.Volatile

/**
 * Sends the usage statistics to PostHog. No other common file imports the SDK.
 *
 * The SDK is set up at the first [setEnabled] with true and not before: once set up, even opted
 * out, it downloads its configuration from PostHog at every launch. Without an agreement the app
 * therefore sends no request at all. After a withdrawal the SDK stays, opted out, until the
 * process ends.
 */
class PostHogAnalytics internal constructor(
    private val sdk: PostHogSdk,
    private val logger: Logger = Logger.withTag("Analytics"),
) : Analytics {

    constructor(key: String, host: String, debug: Boolean, environment: String, context: PostHogContext) :
        this(RealPostHogSdk(key, host, debug, environment, context))

    // Written by setEnabled, which only the consent calls; read by the calls of the screens.
    @Volatile
    private var isSetUp = false

    override fun screen(name: String) = onceSetUp("send a screen view") { sdk.screen(name) }

    override fun capture(event: AnalyticsEvent) = onceSetUp("send an event") {
        sdk.capture(event.eventName.value, event.properties)
    }

    override fun identify(subject: String) = onceSetUp("identify the account") { sdk.identify(subject) }

    override fun reset() = onceSetUp("reset the identity") { sdk.reset() }

    override fun setEnabled(enabled: Boolean) {
        if (enabled && !isSetUp) {
            // A set-up that fails is tried again at the next agreement.
            guarded("set up") {
                sdk.setUp()
                isSetUp = true
            }
        }
        onceSetUp("apply the consent") { if (enabled) sdk.optIn() else sdk.optOut() }
    }

    private fun onceSetUp(action: String, call: () -> Unit) {
        if (isSetUp) guarded(action, call)
    }

    // The statistics must never change what the user sees, so a failure of the SDK stops here.
    private fun guarded(action: String, call: () -> Unit) {
        try {
            call()
        } catch (e: Throwable) {
            logger.w(e) { "The analytics could not $action" }
        }
    }
}

/** The calls of the SDK that the app uses, so that a test can make them fail. */
internal interface PostHogSdk {
    fun setUp()
    fun screen(name: String)
    fun capture(event: String, properties: Map<String, Any>)
    fun identify(subject: String)
    fun reset()
    fun optIn()
    fun optOut()
}

private class RealPostHogSdk(
    private val key: String,
    private val host: String,
    private val debug: Boolean,
    private val environment: String,
    private val context: PostHogContext,
) : PostHogSdk {

    // Every option that collects something is written out, so that a new default of the SDK
    // cannot widen the collection at an upgrade. Opted out at first, so that the opt-in is the
    // one call that starts the collection.
    override fun setUp() = PostHog.setup(
        config = PostHogConfig(key) {
            host = this@RealPostHogSdk.host
            debug = this@RealPostHogSdk.debug
            optOut = true
            // The app has one activity and one view controller: it names its screens itself.
            captureScreenViews = false
            // The redirect of the sign-in carries an authorization code in its URL.
            captureDeepLinks = false
            captureApplicationLifecycleEvents = true
            personProfiles = PersonProfiles.IDENTIFIED_ONLY
            autocapture = false
            surveys = false
            preloadFeatureFlags = false
            sendFeatureFlagEvent = false
            capturePushNotificationSubscriptions = false
            capturePushNotificationOpened = false
            // Not a property of each call: the SDK also sends events of its own.
            beforeSend = listOf(PostHogBeforeSend { event -> event.inEnvironment(environment) })
        },
        context = context,
    )

    override fun screen(name: String) = PostHog.screen(name)

    override fun capture(event: String, properties: Map<String, Any>) =
        PostHog.capture(event = event, properties = properties.ifEmpty { null })

    override fun identify(subject: String) = PostHog.identify(subject)

    override fun reset() = PostHog.reset()

    override fun optIn() = PostHog.optIn()

    override fun optOut() = PostHog.optOut()
}

/** The event with the environment of the build, which replaces any value it already had. */
internal fun PostHogEvent.inEnvironment(environment: String): PostHogEvent =
    copy { properties = properties + (PropertyName.ENVIRONMENT to environment) }
