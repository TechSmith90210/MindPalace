package com.mindpalace.app.presentation.screens.onboarding.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.domain.usecase.auth.SuggestNameUseCase
import com.mindpalace.app.domain.usecase.user.FinishOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class YouViewModel @Inject constructor(
    suggestName: SuggestNameUseCase,
    private val finishOnboarding: FinishOnboardingUseCase
) : ViewModel() {
    /** The name the account came with, such as from Google. */
    private val _suggestedName = MutableStateFlow("")
    val suggestedName: StateFlow<String> = _suggestedName.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _results = Channel<Result<String>>(Channel.CONFLATED)

    /** The saved name, or why it could not be saved. */
    val results: Flow<Result<String>> = _results.receiveAsFlow()

    init {
        viewModelScope.launch { _suggestedName.value = suggestName() }
    }

    fun save(picture: String, name: String) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            val result = finishOnboarding(picture, name).map { name }
            if (result.isFailure) _saving.value = false
            _results.send(result)
        }
    }
}
