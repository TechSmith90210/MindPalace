package com.mindpalace.app.presentation.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.BuildConfig
import com.mindpalace.app.R
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.HillEdge
import com.mindpalace.app.presentation.components.ListHeading
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.PalaceDialog
import com.mindpalace.app.presentation.components.PlaceholderBar
import com.mindpalace.app.presentation.components.PlainPage
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.loading
import com.mindpalace.app.presentation.components.rememberArrival
import com.mindpalace.app.presentation.components.rememberOnline
import com.mindpalace.app.presentation.screens.profile.ProfileAction
import com.mindpalace.app.presentation.theme.Look
import com.mindpalace.app.presentation.theme.themeSample
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onEditProfile: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val action by viewModel.action.collectAsState()
    val account by viewModel.account.collectAsState()
    val messages = LocalMessages.current
    val context = LocalContext.current
    var look by remember { mutableStateOf(Look.chosen(context)) }
    var askSignOut by remember { mutableStateOf(false) }

    // Again after editing the profile, and when the phone is back online.
    val online by rememberOnline()
    LaunchedEffect(online) {
        // The connection does not work at once.
        if (online && account == Account.Failed) delay(900)
        viewModel.load()
    }
    LaunchedEffect(action) {
        when (val current = action) {
            ProfileAction.SignedOut -> onSignedOut()
            is ProfileAction.Failed -> {
                messages.show(current.message, problem = true)
                viewModel.actionHandled()
            }

            else -> Unit
        }
    }

    val arrival = rememberArrival(viewModel.hasOpened) { viewModel.hasOpened = true }
    PlainPage("Settings", onNavigateBack) {
        AccountCard(account, onEditProfile, Modifier.arriving(0, arrival))

        ListHeading(
            "Appearance",
            Modifier
                .arriving(1, arrival)
                .padding(top = 24.dp)
        )
        Looks(look, Modifier.arriving(2, arrival)) {
            look = it
            it.use(context)
        }

        ListHeading(
            "Who can see what you write",
            Modifier
                .arriving(3, arrival)
                .padding(top = 24.dp)
        )
        Card(Modifier.arriving(4, arrival)) {
            Fact(R.drawable.eye_close_line, "Fragments", "Only you")
            HorizontalDivider(
                Modifier.padding(start = 52.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
            Fact(R.drawable.eye_line, "Blogs", "Only you, until you publish them")
        }

        val signingOut = action == ProfileAction.Working
        Card(
            Modifier
                .arriving(5, arrival)
                .padding(top = 28.dp)
        ) {
            Row(
                Modifier
                    .clickable(enabled = !signingOut, role = Role.Button) { askSignOut = true }
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val color = MaterialTheme.colorScheme.error
                Icon(painterResource(R.drawable.logout_box_r_line), null, Modifier.size(22.dp), color)
                Text(
                    if (signingOut) "Signing out…" else "Sign out",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
        Text(
            "MindPalace ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .arriving(6, arrival)
                .fillMaxWidth()
                .padding(vertical = 24.dp)
        )
    }

    if (askSignOut) {
        PalaceDialog(
            title = "Sign out?",
            text = "Your fragments stay in your account for when you come back.",
            confirm = "Hold to sign out",
            onConfirm = {
                askSignOut = false
                viewModel.signOut()
            },
            dismiss = "Stay",
            onDismiss = { askSignOut = false },
            hold = true
        )
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(
        modifier
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        content = content
    )

/** Who is signed in. It opens the profile to edit, also when it could not be loaded here. */
@Composable
private fun AccountCard(account: Account, onEdit: () -> Unit, modifier: Modifier) = Card(modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .clickable(role = Role.Button, onClickLabel = "Edit profile", onClick = onEdit)
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val known = account as? Account.Known
        AvatarImage(known?.profile?.avatarId.orEmpty(), 60.dp)
        Column(Modifier.weight(1f)) {
            if (account == Account.Loading) {
                Column(
                    Modifier.loading("Loading your profile"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlaceholderBar(0.55f, 16.dp)
                    PlaceholderBar(0.8f, 12.dp)
                }
            } else {
                Text(
                    known?.profile?.displayName ?: "Your profile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (known == null) "Could not be loaded" else known.email ?: "Edit profile",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            painterResource(R.drawable.arrow_right_s_line), null, Modifier.size(22.dp),
            tint = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun Fact(icon: Int, what: String, who: String) = Row(
    Modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
        .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val colors = MaterialTheme.colorScheme
    Icon(painterResource(icon), null, Modifier.size(22.dp), tint = colors.onSurface)
    Column {
        Text(
            what,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
        Text(
            who,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun Looks(chosen: Look, modifier: Modifier, onChoose: (Look) -> Unit) = Card(modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(8.dp)
            .selectableGroup()
    ) {
        Look.entries.forEach { look ->
            val selected = look == chosen
            val ring by animateColorAsState(
                if (selected) colors.secondary else colors.secondary.copy(alpha = 0f), label = "ring"
            )
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected, role = Role.RadioButton) { onChoose(look) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Sample(
                    look,
                    Modifier
                        .border(2.dp, ring, RoundedCornerShape(16.dp))
                        .padding(5.dp)
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Text(
                    look.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
            }
        }
    }
}

/** A small page as it looks then. Auto is half of each. */
@Composable
private fun Sample(look: Look, modifier: Modifier) = Box(modifier) {
    if (look != Look.Dark) SamplePage(dark = false)
    if (look != Look.Light) {
        SamplePage(
            dark = true,
            if (look == Look.Dark) Modifier else Modifier.drawWithContent {
                clipRect(left = size.width / 2) { this@drawWithContent.drawContent() }
            }
        )
    }
}

@Composable
private fun SamplePage(dark: Boolean, modifier: Modifier = Modifier) {
    val (page, ground) = themeSample(dark)
    Column(
        modifier
            .fillMaxSize()
            .background(page)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(ground.color),
            contentAlignment = Alignment.BottomCenter
        ) {
            HillEdge(
                ground.hill, page,
                Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            )
        }
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val line = ground.shelf.copy(alpha = if (dark) 0.9f else 0.25f)
            repeat(2) { PlaceholderBar(1f, 14.dp, color = line) }
        }
    }
}
