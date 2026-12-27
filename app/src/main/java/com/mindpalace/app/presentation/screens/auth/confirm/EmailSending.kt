package com.mindpalace.app.presentation.screens.auth.confirm

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmailState(val sending: Boolean = false, val secondsUntilNext: Int = 0)

/** Sends an email, and then waits a minute before it can be sent again. */
class EmailSending(
    private val scope: CoroutineScope,
    private val send: suspend (email: String) -> Result<Unit>
) {
    private val _state = MutableStateFlow(EmailState())
    val state: StateFlow<EmailState> = _state.asStateFlow()

    /** One value for each attempt. */
    private val _results = Channel<Result<Unit>>(Channel.CONFLATED)
    val results: Flow<Result<Unit>> = _results.receiveAsFlow()

    fun send(email: String) {
        if (_state.value.sending || _state.value.secondsUntilNext > 0) return
        _state.value = EmailState(sending = true)
        scope.launch {
            val result = send.invoke(email)
            _state.value = EmailState(secondsUntilNext = if (result.isSuccess) 60 else 0)
            _results.send(result)
            while (_state.value.secondsUntilNext > 0) {
                delay(1000)
                _state.update { it.copy(secondsUntilNext = it.secondsUntilNext - 1) }
            }
        }
    }
}
