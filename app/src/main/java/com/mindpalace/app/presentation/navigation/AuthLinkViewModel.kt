package com.mindpalace.app.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.auth.AuthLink
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.domain.auth.authLink
import com.mindpalace.app.domain.auth.destination
import com.mindpalace.app.domain.usecase.auth.OpenAuthLinkUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LinkOutcome {
    data object ChooseNewPassword : LinkOutcome
    data object Confirmed : LinkOutcome
    data class SignedIn(val destination: Destination) : LinkOutcome
    data class Failed(val message: String) : LinkOutcome
}

/** Links from emails that opened the app. */
@HiltViewModel
class AuthLinkViewModel @Inject constructor(
    private val openAuthLink: OpenAuthLinkUseCase
) : ViewModel() {
    private val _waiting = MutableStateFlow<AuthLink?>(null)
    val waiting: StateFlow<AuthLink?> = _waiting.asStateFlow()

    private val _outcomes = Channel<LinkOutcome>(Channel.CONFLATED)
    val outcomes: Flow<LinkOutcome> = _outcomes.receiveAsFlow()

    fun received(address: String?) {
        authLink(address)?.let { _waiting.value = it }
    }

    /** Call once the stored session is loaded, because the link replaces it. */
    fun open() {
        val link = _waiting.value ?: return
        _waiting.value = null
        viewModelScope.launch {
            if (link.onlyConfirms) return@launch _outcomes.send(LinkOutcome.Confirmed)
            _outcomes.send(
                openAuthLink(link).fold(
                    {
                        if (link.resetsPassword) LinkOutcome.ChooseNewPassword
                        else LinkOutcome.SignedIn(it.destination())
                    },
                    { LinkOutcome.Failed(it.message.orEmpty()) }
                )
            )
        }
    }
}
