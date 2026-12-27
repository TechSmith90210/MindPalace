package com.mindpalace.app.presentation.screens.auth.signUp

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.domain.auth.SignInCancelledException
import com.mindpalace.app.domain.auth.SignUpOutcome
import com.mindpalace.app.domain.auth.destination
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.usecase.auth.GoogleSignInUseCase
import com.mindpalace.app.domain.usecase.auth.SignUpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SignupViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase,
    private val GoogleSignInCase: GoogleSignInUseCase
) : ViewModel() {
    private val _signupState = MutableStateFlow<SignupState>(SignupState.Idle)
    val signupState: StateFlow<SignupState> = _signupState

    fun signUp(email: String, password: String) {
        viewModelScope.launch {
            _signupState.value = SignupState.Loading

            signUpUseCase.execute(email.trim(), password).fold(
                onSuccess = { outcome ->
                    _signupState.value = when (outcome) {
                        is SignUpOutcome.SignedIn -> stateFor(outcome.user)
                        is SignUpOutcome.ConfirmationPending ->
                            SignupState.ConfirmEmail(outcome.email)
                    }
                },
                onFailure = { error ->
                    _signupState.value = SignupState.Error(error.message ?: "Sign up failed.")
                }
            )
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _signupState.value = SignupState.Loading

            GoogleSignInCase.invoke(context).fold(
                onSuccess = { user -> _signupState.value = stateFor(user) },
                onFailure = { error ->
                    _signupState.value = if (error is SignInCancelledException) SignupState.Idle
                    else SignupState.Error(error.message ?: "Google sign-in failed.")
                }
            )
        }
    }

    /** The message was shown, or the page about the email was left. */
    fun handled() {
        _signupState.value = SignupState.Idle
    }

    private fun stateFor(user: User) = when (user.destination()) {
        Destination.HOME -> SignupState.Success
        Destination.ONBOARDING -> SignupState.OnBoard
    }

}
