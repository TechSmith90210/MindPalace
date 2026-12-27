package com.mindpalace.app.presentation.screens.auth.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.domain.auth.EmailNotConfirmedException
import com.mindpalace.app.domain.auth.SignInCancelledException
import com.mindpalace.app.domain.auth.destination
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.usecase.auth.GoogleSignInUseCase
import com.mindpalace.app.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val googleSignInUseCase: GoogleSignInUseCase
) : ViewModel() {
    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            loginUseCase.execute(email.trim(), password).fold(
                onSuccess = { user -> _loginState.value = stateFor(user) },
                onFailure = { error ->
                    _loginState.value = if (error is EmailNotConfirmedException) {
                        LoginState.ConfirmEmail(email.trim())
                    } else {
                        LoginState.Error(error.message ?: "Sign in failed.")
                    }
                })
        }
    }

    fun loginWithGoogle(context: Context) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            googleSignInUseCase.invoke(context).fold(
                onSuccess = { user -> _loginState.value = stateFor(user) },
                onFailure = { error ->
                    _loginState.value = if (error is SignInCancelledException) LoginState.Idle
                    else LoginState.Error(error.message ?: "Google sign-in failed.")
                }
            )
        }
    }

    /** The message was shown, or the page about the email was left. */
    fun handled() {
        _loginState.value = LoginState.Idle
    }

    private fun stateFor(user: User) = when (user.destination()) {
        Destination.HOME -> LoginState.Success
        Destination.ONBOARDING -> LoginState.OnBoard
    }

}
