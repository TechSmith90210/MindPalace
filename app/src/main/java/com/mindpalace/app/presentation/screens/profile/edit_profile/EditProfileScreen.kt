package com.mindpalace.app.presentation.screens.profile.edit_profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.domain.auth.SHORTEST_NAME
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.FadeIn
import com.mindpalace.app.presentation.components.HillEdge
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.Missing
import com.mindpalace.app.presentation.components.PlaceholderBar
import com.mindpalace.app.presentation.components.PlainPage
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.loading
import com.mindpalace.app.presentation.components.rememberArrival
import com.mindpalace.app.presentation.screens.profile.PICTURE
import com.mindpalace.app.presentation.screens.profile.Picture
import com.mindpalace.app.presentation.screens.profile.ProfileAction
import com.mindpalace.app.presentation.screens.profile.ProfileState
import com.mindpalace.app.presentation.screens.profile.ProfileViewModel
import com.mindpalace.app.presentation.theme.ground
import java.util.UUID


@Composable
fun EditProfileScreen(
    profileViewModel: ProfileViewModel = hiltViewModel(),
    onBackClick: () -> Unit
) {
    val state by profileViewModel.state.collectAsState()
    val action by profileViewModel.action.collectAsState()
    val messages = LocalMessages.current
    val shown = state as? ProfileState.Success

    // Null until the user changes it.
    var picture by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf<String?>(null) }
    var about by rememberSaveable { mutableStateOf<String?>(null) }
    var nameTooShort by rememberSaveable { mutableStateOf(false) }

    // A failed save leaves the form as typed.
    LaunchedEffect(action) {
        when (val current = action) {
            ProfileAction.Updated -> {
                messages.show("Profile saved")
                profileViewModel.actionHandled()
                onBackClick()
            }

            is ProfileAction.Failed -> {
                messages.show(current.message, problem = true)
                profileViewModel.actionHandled()
            }

            else -> Unit
        }
    }
    LaunchedEffect(Unit) { profileViewModel.fetchCurrentUser() }

    val stored = shown?.profile
    val changed = stored != null && (
            (picture ?: stored.avatarId) != stored.avatarId ||
                    (name ?: stored.displayName).trim() != stored.displayName ||
                    (about ?: stored.bio.orEmpty()).trim() != stored.bio.orEmpty()
            )

    fun save() {
        if (stored == null) return
        val newName = (name ?: stored.displayName).trim()
        nameTooShort = newName.length < SHORTEST_NAME
        if (nameTooShort) return
        profileViewModel.updateProfile(
            avatarId = picture ?: stored.avatarId,
            displayName = newName,
            bio = (about ?: stored.bio.orEmpty()).trim()
        )
    }

    val arrival = rememberArrival(profileViewModel.hasOpened) { profileViewModel.hasOpened = true }
    PlainPage(
        "Edit profile",
        onBackClick,
        bottom = {
            if (shown != null) Save(changed, action != ProfileAction.Idle, ::save)
        }
    ) {
        if (state == ProfileState.Failed) {
            ErrorState(
                missing = Missing.EditProfile,
                onRetry = profileViewModel::fetchCurrentUser,
                modifier = Modifier.padding(top = 80.dp)
            )
            return@PlainPage
        }
        FadeIn(shown, placeholders = { FormPlaceholder(arrival) }) { current ->
            val profile = current.profile
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OnBanner(Modifier.arriving(0, arrival)) {
                    AvatarImage(
                        picture ?: profile.avatarId, PICTURE, description = "Your picture"
                    )
                }
                NewPicture(Modifier.arriving(1, arrival)) {
                    picture = UUID.randomUUID().toString()
                }
                Field(
                    "Name",
                    name ?: profile.displayName,
                    onChange = {
                        name = it
                        if (it.trim().length >= SHORTEST_NAME) nameTooShort = false
                    },
                    problem = "Use at least $SHORTEST_NAME characters"
                        .takeIf { nameTooShort },
                    modifier = Modifier.arriving(2, arrival)
                )
                Field(
                    "About you",
                    about ?: profile.bio.orEmpty(),
                    onChange = { about = it },
                    hint = "A few words, for people who read your blogs",
                    lines = 4,
                    modifier = Modifier.arriving(3, arrival)
                )
                current.email?.let {
                    Text(
                        "Signed in as $it. Only you can see this.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .arriving(4, arrival)
                            .padding(horizontal = 32.dp, vertical = 20.dp)
                    )
                }
            }
        }
    }
}

/** A small piece of the ground of Profile, with the picture half on it. */
@Composable
private fun OnBanner(modifier: Modifier, picture: @Composable () -> Unit) {
    val ground = MaterialTheme.colorScheme.ground
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ground.color),
            contentAlignment = Alignment.BottomCenter
        ) {
            HillEdge(
                ground.hill, ground.hill,
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            )
        }
        Picture(Modifier.padding(top = 32.dp), picture)
    }
}

@Composable
private fun Save(changed: Boolean, saving: Boolean, onSave: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(
        onSave,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .heightIn(min = 54.dp),
        enabled = changed && !saving,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.secondary,
            contentColor = colors.onSecondary,
            disabledContainerColor = colors.surfaceContainerHigh,
            disabledContentColor = colors.onSurfaceVariant
        )
    ) {
        Text(
            when {
                saving -> "Saving…"
                changed -> "Save changes"
                else -> "Nothing changed yet"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun NewPicture(modifier: Modifier, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.secondary
    Row(
        modifier
            .padding(top = 4.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.refresh_line), null, Modifier.size(18.dp), tint = color)
        Text(
            "Another picture",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    lines: Int = 1,
    problem: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = lines == 1,
            minLines = lines,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.onSurface, fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(colors.secondary),
            keyboardOptions = KeyboardOptions(
                capitalization = if (lines == 1) KeyboardCapitalization.None
                else KeyboardCapitalization.Sentences
            ),
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .background(colors.surfaceContainerHigh, RoundedCornerShape(16.dp))
                .semantics {
                    contentDescription = label
                    if (problem != null) error(problem)
                },
            decorationBox = { field ->
                Box(
                    Modifier
                        .heightIn(min = 54.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = if (lines == 1) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            hint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant
                        )
                    }
                    field()
                }
            }
        )
        if (problem != null) {
            Text(
                problem,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.error,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun FormPlaceholder(arrival: () -> Float) = Column(
    Modifier.loading("Loading your profile"),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    OnBanner(Modifier.arriving(0, arrival)) {
        Box(
            Modifier
                .size(PICTURE)
                .background(card, CircleShape)
        )
    }
    PlaceholderBar(
        0.36f, 14.dp,
        Modifier
            .arriving(1, arrival)
            .padding(top = 21.dp, bottom = 17.dp)
    )
    listOf(54.dp, 118.dp).forEachIndexed { position, height ->
        Column(
            Modifier
                .arriving(2 + position, arrival)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 19.dp)
        ) {
            PlaceholderBar(0.2f, 14.dp)
            Box(
                Modifier
                    .padding(top = 11.dp)
                    .fillMaxWidth()
                    .height(height)
                    .background(card, RoundedCornerShape(16.dp))
            )
        }
    }
}
