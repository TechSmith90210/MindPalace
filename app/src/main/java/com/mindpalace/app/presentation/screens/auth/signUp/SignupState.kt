package com.mindpalace.app.presentation.screens.auth.signUp

sealed class SignupState {
    object Idle : SignupState()
    object Loading : SignupState()
    object Success : SignupState()
    object OnBoard : SignupState()
    data class ConfirmEmail(val email: String) : SignupState()
    data class Error(val message: String) : SignupState()
}
