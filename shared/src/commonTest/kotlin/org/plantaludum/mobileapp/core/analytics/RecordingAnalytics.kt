package org.plantaludum.mobileapp.core.analytics

/** What an [Analytics] was asked to do, in order. */
sealed interface AnalyticsCall {
    data class Screen(val name: String) : AnalyticsCall
    data class Capture(val event: AnalyticsEvent) : AnalyticsCall
    data class Identify(val subject: String) : AnalyticsCall
    data object Reset : AnalyticsCall
    data class SetEnabled(val enabled: Boolean) : AnalyticsCall
}

/**
 * Keeps every call instead of sending it. Like the SDK, it starts disabled; unlike it, it also
 * keeps what is asked while disabled, and [sent] gives what would have left the device.
 */
class RecordingAnalytics : Analytics {
    private val recorded = mutableListOf<Pair<AnalyticsCall, Boolean>>()

    var enabled = false
        private set

    /** Every call, whether the analytics were enabled or not. */
    val calls: List<AnalyticsCall> get() = recorded.map { it.first }

    /** The screen views, events and identifications asked while the analytics were enabled. */
    val sent: List<AnalyticsCall>
        get() = recorded.filter { (call, wasEnabled) ->
            wasEnabled && (call is AnalyticsCall.Screen || call is AnalyticsCall.Capture || call is AnalyticsCall.Identify)
        }.map { it.first }

    val events: List<AnalyticsEvent> get() = sent.filterIsInstance<AnalyticsCall.Capture>().map { it.event }

    val screens: List<String> get() = sent.filterIsInstance<AnalyticsCall.Screen>().map { it.name }

    override fun screen(name: String) = record(AnalyticsCall.Screen(name))
    override fun capture(event: AnalyticsEvent) = record(AnalyticsCall.Capture(event))
    override fun identify(subject: String) = record(AnalyticsCall.Identify(subject))
    override fun reset() = record(AnalyticsCall.Reset)

    override fun setEnabled(enabled: Boolean) {
        record(AnalyticsCall.SetEnabled(enabled))
        this.enabled = enabled
    }

    private fun record(call: AnalyticsCall) {
        recorded += call to enabled
    }
}
