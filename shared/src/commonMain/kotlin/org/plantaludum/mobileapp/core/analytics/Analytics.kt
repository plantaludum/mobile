package org.plantaludum.mobileapp.core.analytics

/**
 * The only way to send usage statistics. It starts disabled, and [ConsentController] alone
 * calls [setEnabled], [identify] and [reset]: the rest of the app calls [screen] and [capture]
 * without asking whether the user agreed. No call throws.
 */
interface Analytics {
    /** [name] is a fixed identifier of the screen, the same in every language. */
    fun screen(name: String)

    fun capture(event: AnalyticsEvent)

    /** Ties what follows, and what this device sent anonymously, to the account [subject]. */
    fun identify(subject: String)

    /** Forgets the account and the device identifier. What follows gets a new identifier. */
    fun reset()

    fun setEnabled(enabled: Boolean)
}

/** Bound when the build carries no key: nothing leaves the device, whatever the consent. */
object NoOpAnalytics : Analytics {
    override fun screen(name: String) = Unit
    override fun capture(event: AnalyticsEvent) = Unit
    override fun identify(subject: String) = Unit
    override fun reset() = Unit
    override fun setEnabled(enabled: Boolean) = Unit
}

/** A blank [key] means that the build must send nothing, so the SDK is not even set up. */
internal fun analyticsFor(key: String, withKey: (String) -> Analytics): Analytics =
    if (key.isBlank()) NoOpAnalytics else withKey(key)
