package com.mindpalace.app.presentation.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.monthAndYear
import com.mindpalace.app.core.shortDay
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.BarButton
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.FadeIn
import com.mindpalace.app.presentation.components.GroundPage
import com.mindpalace.app.presentation.components.ListCard
import com.mindpalace.app.presentation.components.ListHeading
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.Missing
import com.mindpalace.app.presentation.components.PlaceholderBar
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.loading
import com.mindpalace.app.presentation.components.rememberArrival

@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel = hiltViewModel(),
    onClickUserBlog: (String) -> Unit,
    onCreateBlog: () -> Unit,
    onClickEditProfile: () -> Unit,
    onClickSettings: () -> Unit,
    userId: String,
    /** Known before the profile is, so that the bar is complete without internet too. */
    isOwn: Boolean,
    onNavigateBack: () -> Unit
) {
    val state by profileViewModel.state.collectAsState()
    val messages = LocalMessages.current

    LaunchedEffect(Unit) { profileViewModel.getUserProfile(userId) }
    LaunchedEffect(Unit) {
        profileViewModel.refreshFailures.collect {
            messages.show("Could not refresh. Check your connection.", problem = true)
        }
    }

    val arrival = rememberArrival(profileViewModel.hasOpened) { profileViewModel.hasOpened = true }
    val shown = state as? ProfileState.Success

    GroundPage(
        bar = { color ->
            if (!isOwn) {
                BarButton(R.drawable.arrow_left_line, "Back", color, onNavigateBack)
            }
            Spacer(Modifier.weight(1f))
            if (isOwn) {
                BarButton(R.drawable.settings_2_line, "Settings", color, onClickSettings)
            }
        },
        ground = { Spacer(Modifier.height(116.dp)) }
    ) {
        if (state == ProfileState.Failed) {
            ErrorState(
                missing = Missing.Profile,
                onRetry = { profileViewModel.getUserProfile(userId) },
                modifier = Modifier.padding(top = 48.dp)
            )
        } else {
            Box(Modifier.overGround()) {
                FadeIn(shown, placeholders = { ProfilePlaceholder(arrival) }) {
                    Profile(it, onClickUserBlog, onCreateBlog, onClickEditProfile, arrival)
                }
            }
        }
    }
}

@Composable
private fun Profile(
    shown: ProfileState.Success,
    onOpenBlog: (String) -> Unit,
    onWriteBlog: () -> Unit,
    onEdit: () -> Unit,
    arrival: () -> Float
) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val colors = MaterialTheme.colorScheme
    Picture(Modifier.arriving(0, arrival)) { AvatarImage(shown.profile.avatarId, PICTURE) }
    Text(
        shown.profile.displayName,
        style = MaterialTheme.typography.headlineLarge,
        color = colors.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .arriving(1, arrival)
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp)
            .semantics { heading() }
    )
    val bio = shown.profile.bio.orEmpty().trim()
    if (bio.isNotEmpty()) {
        Text(
            bio,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .arriving(2, arrival)
                .padding(start = 32.dp, end = 32.dp, top = 2.dp)
        )
    } else if (shown.isMe) {
        Text(
            "Add a few words about you",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.secondary,
            modifier = Modifier
                .arriving(2, arrival)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
    history(shown)?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .arriving(2, arrival)
                .padding(start = 32.dp, end = 32.dp, top = 4.dp)
        )
    }
    ListHeading(
        if (shown.isMe) "Your blogs" else "Blogs",
        Modifier
            .arriving(3, arrival)
            .padding(top = 28.dp, bottom = 4.dp),
        detail = "${shown.blogs.size}".takeIf { shown.blogs.isNotEmpty() }
    )
    shown.blogs.forEachIndexed { position, blog ->
        ListCard(
            blog.title.ifBlank { "No title yet" },
            blogLine(blog),
            onClick = { onOpenBlog(blog.id) },
            modifier = Modifier
                .arriving(4 + position, arrival)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 5.dp),
            titleLines = 2
        )
    }
    if (shown.blogs.isEmpty()) {
        Text(
            if (shown.isMe) "You haven’t written a blog yet. Only you can see it until you publish it."
            else "Nothing published yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .arriving(4, arrival)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        )
        if (shown.isMe) {
            Button(
                onWriteBlog,
                Modifier
                    .arriving(5, arrival)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.secondary, contentColor = colors.onSecondary
                )
            ) {
                Text(
                    "Write a blog",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Starts over the end of the ground, so that the picture is half on it. */
private fun Modifier.overGround() = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val over = OVER_GROUND.roundToPx()
    layout(placeable.width, placeable.height - over) { placeable.place(0, -over) }
}

/** With a ring in the colour of the page. */
@Composable
internal fun Picture(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier
        .background(MaterialTheme.colorScheme.background, CircleShape)
        .padding(6.dp)
) { content() }

internal val PICTURE = 124.dp
private val OVER_GROUND = 92.dp

private fun history(shown: ProfileState.Success): String? {
    val since = shown.joinedAt?.let { monthAndYear(it) } ?: return null
    return when (val count = shown.fragments) {
        null, 0L -> "Here since $since"
        1L -> "1 fragment since $since"
        else -> "$count fragments since $since"
    }
}

private fun blogLine(blog: MindBlog): String {
    if (!blog.published) return "Draft, only you can see it"
    // "Today" and "Yesterday" are in the middle of the line here.
    val day = shortDay(blog.publishDate)?.replaceFirstChar { it.lowercase() }
    return if (day == null) "Published" else "Published $day"
}

@Composable
private fun ProfilePlaceholder(arrival: () -> Float) = Column(
    Modifier.loading("Loading the profile"),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    Picture(Modifier.arriving(0, arrival)) {
        Box(
            Modifier
                .size(PICTURE)
                .background(card, CircleShape)
        )
    }
    Column(
        Modifier.padding(top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PlaceholderBar(0.42f, 24.dp, Modifier.arriving(1, arrival))
        PlaceholderBar(0.6f, 14.dp, Modifier.arriving(2, arrival))
        PlaceholderBar(0.5f, 12.dp, Modifier.arriving(2, arrival))
    }
    repeat(3) {
        Column(
            Modifier
                .arriving(4 + it, arrival)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 5.dp)
                .height(68.dp)
                .background(card, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            PlaceholderBar(if (it % 2 == 0) 0.6f else 0.45f, 14.dp)
            PlaceholderBar(0.35f, 10.dp)
        }
    }
}
