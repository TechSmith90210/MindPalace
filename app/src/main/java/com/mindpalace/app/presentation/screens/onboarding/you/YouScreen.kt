package com.mindpalace.app.presentation.screens.onboarding.you

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.domain.auth.SHORTEST_NAME
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.screens.onboarding.EntranceButton
import com.mindpalace.app.presentation.screens.onboarding.EntranceField
import com.mindpalace.app.presentation.screens.onboarding.EntrancePage
import com.mindpalace.app.presentation.screens.onboarding.FieldKind
import com.mindpalace.app.presentation.screens.onboarding.PageTitle
import java.util.UUID

/** The picture and name of a new account. Saving them ends onboarding. */
@Composable
fun YouScreen(onSaved: (name: String) -> Unit, viewModel: YouViewModel = hiltViewModel()) {
    var picture by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    // Null until the person types.
    var typed by rememberSaveable { mutableStateOf<String?>(null) }
    var checked by rememberSaveable { mutableStateOf(false) }
    val suggested by viewModel.suggestedName.collectAsState()
    val saving by viewModel.saving.collectAsState()
    val messages = LocalMessages.current
    val focus = LocalFocusManager.current
    val name = typed ?: suggested
    val tooShort = name.trim().length < SHORTEST_NAME

    LaunchedEffect(viewModel) {
        viewModel.results.collect { result ->
            result.fold(onSaved) {
                messages.show(
                    "Could not save. Check your connection and try again.", problem = true
                )
            }
        }
    }
    fun save() {
        checked = true
        if (tooShort) return
        focus.clearFocus()
        viewModel.save(picture, name.trim())
    }

    EntrancePage {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 16.dp)
        ) {
            AvatarImage(picture, 128.dp, description = "Your picture")
            Box(
                Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Show another picture") {
                        picture = UUID.randomUUID().toString()
                    }
            )
            val colors = MaterialTheme.colorScheme
            Icon(
                painterResource(R.drawable.refresh_line), null,
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(42.dp)
                    .border(3.dp, colors.background, CircleShape)
                    .padding(1.dp)
                    .background(colors.primary, CircleShape)
                    .padding(10.dp),
                tint = colors.onPrimary
            )
        }
        PageTitle("What’s your name?", "You can change both later.", centered = true)
        EntranceField(
            name, { typed = it }, "Your name", FieldKind.Name,
            problem = "Use at least $SHORTEST_NAME letters".takeIf { checked && tooShort },
            onDone = ::save
        )
        EntranceButton("Continue", ::save, busy = saving)
    }
}
