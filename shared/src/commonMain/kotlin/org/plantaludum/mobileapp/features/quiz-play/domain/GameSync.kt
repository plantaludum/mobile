package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlinx.coroutines.flow.Flow

/**
 * Moves the finished games between the device and the signed-in account: the games played without
 * an account join it, the games it does not have yet are sent, and its recent games are restored.
 * A guest has nothing to move. A failure is never reported: the next call tries again.
 */
interface GameSync {
    /**
     * Emits each time a call of [sync] sent at least one game to the account, and never for a
     * call that sent none. Nothing is replayed to a late collector.
     */
    val gamesSent: Flow<Unit>

    /** Returns when the work is done or has stopped on a failure. Calls run one after the other. */
    suspend fun sync()

    /**
     * Starts [sync] in the application scope and returns at once, so that a screen never waits
     * for the server and leaving the screen does not cancel the sending.
     */
    fun requestSync()
}
