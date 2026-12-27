package com.mindpalace.app.presentation.screens.onboarding.first

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindpalace.app.R
import com.mindpalace.app.domain.auth.firstName
import com.mindpalace.app.domain.usecase.mind_fragment.KeepFirstFragmentUseCase
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.rememberSpeech
import com.mindpalace.app.presentation.screens.onboarding.ButtonLook
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.PageTitle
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
class FirstFragmentViewModel @Inject constructor(
    private val keepFirstFragment: KeepFirstFragmentUseCase
) : ViewModel() {
    private val _keeping = MutableStateFlow(false)
    val keeping: StateFlow<Boolean> = _keeping.asStateFlow()

    private val _results = Channel<Result<Unit>>(Channel.CONFLATED)
    val results: Flow<Result<Unit>> = _results.receiveAsFlow()

    fun keep(text: String) {
        if (_keeping.value) return
        _keeping.value = true
        viewModelScope.launch {
            val result = keepFirstFragment(text)
            if (result.isFailure) _keeping.value = false
            _results.send(result)
        }
    }
}

private val ideas = listOf("Something good", "A place I miss")

/** The last step before Home, which can be left out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstFragmentScreen(
    name: String,
    onDone: () -> Unit,
    viewModel: FirstFragmentViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val keeping by viewModel.keeping.collectAsState()
    val messages = LocalMessages.current
    val focus = LocalFocusManager.current
    val field = remember { FocusRequester() }

    fun write(new: String) {
        text = TextFieldValue(new, TextRange(new.length))
    }

    val question = firstName(name)?.let { "What’s on your mind, $it?" } ?: "What’s on your mind?"
    val listen = rememberSpeech { words ->
        write(listOf(text.text.trimEnd(), words).filter { it.isNotEmpty() }.joinToString("\n"))
    }

    LaunchedEffect(viewModel) {
        viewModel.results.collect { result ->
            result.fold({ onDone() }) {
                messages.show("Could not keep it on this phone. Try again.", problem = true)
            }
        }
    }

    EntrancePage {
        PageTitle(question, "This is your first fragment.")
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
        ) {
            BasicTextField(
                text, { text = it },
                Modifier
                    .fillMaxWidth()
                    .focusRequester(field)
                    .semantics { contentDescription = "Your first fragment" },
                minLines = 3,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.secondary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                decorationBox = { inner ->
                    Box(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp)) {
                        if (text.text.isEmpty()) {
                            Text(
                                "Write a line or two",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
            IconButton(listen, Modifier.align(Alignment.End).padding(end = 4.dp)) {
                Icon(
                    painterResource(R.drawable.mic_line), "Speak your first fragment",
                    Modifier.size(22.dp), tint = colors.onSurface
                )
            }
        }
        FlowRow(
            Modifier.padding(top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // They would replace what is written.
            if (text.text.isBlank() || ideas.any { it == text.text.trim() }) ideas.forEach { idea ->
                Box(
                    Modifier
                        .clip(CircleShape)
                        .border(1.5.dp, colors.outline, CircleShape)
                        .clickable(role = Role.Button) {
                            write("$idea\n")
                            field.requestFocus()
                        }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        idea,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground
                    )
                }
            }
        }
        EntranceButton(
            "Keep it",
            {
                focus.clearFocus()
                viewModel.keep(text.text)
            },
            enabled = text.text.isNotBlank(), busy = keeping
        )
        EntranceButton(
            "Later",
            {
                focus.clearFocus()
                onDone()
            },
            ButtonLook.Plain, enabled = !keeping
        )
    }
}
