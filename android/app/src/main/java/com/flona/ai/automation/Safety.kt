package com.flona.ai.automation

import android.content.Context
import com.flona.ai.voice.VoiceManager
import com.flona.ai.voice.WakeWordService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The pending sensitive action waiting for the user's confirmation. */
object Confirmations {
    private val _pending = MutableStateFlow<Command.Confirm?>(null)
    val pending: StateFlow<Command.Confirm?> = _pending.asStateFlow()

    fun request(cmd: Command.Confirm) { _pending.value = cmd }
    fun clear() { _pending.value = null }
}

/** Global kill switch for voice, wake word, and screen automation. */
object EmergencyStop {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    fun trigger(context: Context) {
        _active.value = true
        Confirmations.clear()
        VoiceManager.stop()
        WakeWordService.stop(context)
    }

    fun reset() { _active.value = false }
}
