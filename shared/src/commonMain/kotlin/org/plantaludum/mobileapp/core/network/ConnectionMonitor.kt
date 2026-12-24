package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.plantaludum.mobileapp.core.auth.service.RenewalOutcome
import org.plantaludum.mobileapp.core.auth.service.SessionRenewal
import kotlin.coroutines.ContinuationInterceptor
import kotlin.time.Duration.Companion.seconds

/**
 * Single owner of the connection state of the app.
 *
 * The device network alone decides [ConnectionStatus.DeviceOffline]. With a network, only a
 * connection check decides between [ConnectionStatus.Online] and
 * [ConnectionStatus.ServiceUnreachable]: a failed API request starts a check and never changes
 * the state by itself. Otherwise one endpoint in error would loop: unreachable, the next check
 * passes, the screens reload, and the same error comes back.
 *
 * A check renews the session when its token has expired, then requests the status route. The
 * renewal comes first so that the requests started by [restored] carry the new token.
 */
class ConnectionMonitor(
    connectivity: ConnectivityObserver,
    apiOutcomes: ApiOutcomes,
    private val statusProbe: StatusProbe,
    private val sessionRenewal: SessionRenewal,
    scope: CoroutineScope,
) : ConnectionRestored {

    // Every coroutine of the monitor runs one at a time, so the fields below need no lock.
    private val scope = scope + (scope.coroutineContext[ContinuationInterceptor] as? CoroutineDispatcher ?: Dispatchers.Default)
        .limitedParallelism(1)

    private val _status = MutableStateFlow(ConnectionStatus.Online)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _restored = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    override val restored: Flow<Unit> = _restored.asSharedFlow()

    private var deviceOnline = true
    private var visible = false
    private var checkRunning = false

    /** Repeated checks already run since the app became service unreachable. */
    private var repeatedChecks = 0
    private var repeatJob: Job? = null

    init {
        this.scope.launch {
            var first = true
            connectivity.isOnline.distinctUntilChanged().collect { online ->
                deviceOnline = online
                when {
                    !online -> set(ConnectionStatus.DeviceOffline)
                    // A network found at the start gives nothing to check: the app starts online.
                    !first -> launchCheck()
                }
                first = false
            }
        }
        this.scope.launch {
            apiOutcomes.outcomes.collect { outcome ->
                when (outcome) {
                    ApiOutcome.Failed -> launchCheck()
                    ApiOutcome.Answered -> if (_status.value == ConnectionStatus.ServiceUnreachable) set(ConnectionStatus.Online)
                }
            }
        }
    }

    /**
     * Tells whether the user sees the app. Repeated checks run only while it is visible, and
     * becoming visible while the service is unreachable checks at once.
     */
    fun setVisible(visible: Boolean) {
        scope.launch {
            if (this@ConnectionMonitor.visible == visible) return@launch
            this@ConnectionMonitor.visible = visible
            if (visible && _status.value == ConnectionStatus.ServiceUnreachable) launchCheck()
            updateRepeatedChecks()
        }
    }

    private fun launchCheck() {
        scope.launch { check() }
    }

    private suspend fun check() {
        // Without a network the answer is known, and the next check waits for the network.
        // A trigger that arrives during a check is dropped: the running check answers it.
        if (!deviceOnline || checkRunning) return
        checkRunning = true
        try {
            val passed = sessionRenewal.renewForConnectionCheck() != RenewalOutcome.Unreachable && statusProbe.answers()
            // The network may have gone during the check, and offline wins.
            if (deviceOnline) set(if (passed) ConnectionStatus.Online else ConnectionStatus.ServiceUnreachable)
        } finally {
            checkRunning = false
        }
    }

    private fun set(status: ConnectionStatus) {
        if (_status.value == status) return
        _status.value = status
        when (status) {
            ConnectionStatus.Online -> _restored.tryEmit(Unit)
            ConnectionStatus.ServiceUnreachable -> repeatedChecks = 0
            ConnectionStatus.DeviceOffline -> Unit
        }
        updateRepeatedChecks()
    }

    private fun updateRepeatedChecks() {
        val wanted = visible && _status.value == ConnectionStatus.ServiceUnreachable
        if (!wanted) {
            repeatJob?.cancel()
            repeatJob = null
        } else if (repeatJob == null) {
            repeatJob = scope.launch {
                while (true) {
                    delay(REPEAT_DELAYS[minOf(repeatedChecks, REPEAT_DELAYS.lastIndex)])
                    repeatedChecks++
                    check()
                }
            }
        }
    }

    private companion object {
        /** Delays between the repeated checks. The last one is kept for every later check. */
        val REPEAT_DELAYS = listOf(5.seconds, 10.seconds, 20.seconds, 30.seconds)
    }
}
