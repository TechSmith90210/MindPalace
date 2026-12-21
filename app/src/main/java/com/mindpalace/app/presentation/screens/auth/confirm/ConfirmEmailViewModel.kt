package com.mindpalace.app.presentation.screens.auth.confirm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.auth.ResendConfirmationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResendState(
    val sending: Boolean = false,
    val secondsUntilResend: Int = 0,
    val message: String? = null
)

@HiltViewModel
class ConfirmEmailViewModel @Inject constructor(
    private val resendConfirmation: ResendConfirmationUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(ResendState())
    val state: StateFlow<ResendState> = _state.asStateFlow()

    fun resend(email: String) {
        if (_state.value.sending || _state.value.secondsUntilResend > 0) return
        _state.value = ResendState(sending = true)
        viewModelScope.launch {
            resendConfirmation(email).fold(
                onSuccess = {
                    _state.value = ResendState(message = "Email sent.", secondsUntilResend = 60)
                    while (_state.value.secondsUntilResend > 0) {
                        delay(1000)
                        _state.update { it.copy(secondsUntilResend = it.secondsUntilResend - 1) }
                    }
                },
                onFailure = { _state.value = ResendState(message = it.message) }
            )
        }
    }
}
