package com.mindpalace.app.presentation.screens.auth.confirm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.auth.ResendConfirmationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ConfirmEmailViewModel @Inject constructor(
    resendConfirmation: ResendConfirmationUseCase
) : ViewModel() {
    val sending = EmailSending(viewModelScope) { resendConfirmation(it) }
}
