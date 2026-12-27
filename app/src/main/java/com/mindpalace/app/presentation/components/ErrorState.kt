package com.mindpalace.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindpalace.app.R
import kotlinx.coroutines.delay

/** What a page could not load. Each has its own words and [OfflinePicture] without internet. */
enum class Missing(val what: String, val offline: String, val offlineText: String) {
    Home(
        "your fragments", "Your palace is offline",
        "Your fragments are here again as soon as you’re connected. You can still write."
    ),
    Search(
        "your fragments and blogs", "You can’t search offline",
        "Connect to the internet to look through your fragments and blogs."
    ),
    Blogs(
        "the blogs", "No blogs while you’re offline",
        "The shelves fill up again as soon as you’re connected."
    ),
    Profile(
        "the profile", "This profile is offline",
        "The picture and the blogs are here again as soon as you’re connected."
    ),
    EditProfile(
        "your profile", "You can’t edit while you’re offline",
        "Your profile opens here as soon as you’re connected."
    ),
    Fragments(
        "your fragments", "Your fragments are offline",
        "They are safe, and here again as soon as you’re connected."
    ),
    Page(
        "this page", "This page is offline",
        "It opens as soon as you’re connected."
    )
}

/**
 * In place of what is [missing]. Without internet it says so, and tries again by itself once the
 * phone is back online. [reason] is for a failure that has nothing to do with the connection, and
 * [note] adds something the user should know.
 */
@Composable
fun ErrorState(
    missing: Missing,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    reason: String? = null,
    note: String? = null,
    onBack: (() -> Unit)? = null
) {
    val online by rememberOnline()
    val retry by rememberUpdatedState(onRetry)
    var wasOffline by remember { mutableStateOf(!online) }
    LaunchedEffect(online) {
        if (!online) {
            wasOffline = true
        } else if (wasOffline) {
            // Long enough to see the lights come on, and for the connection to work.
            delay(RETRY_DELAY_MILLIS)
            wasOffline = false
            retry()
        }
    }

    val offline = !online && reason == null
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = LocalBottomBarSpace.current)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OfflinePicture(missing, lit = online)
        Text(
            when {
                offline -> missing.offline
                reason == null && wasOffline -> "You’re back online"
                else -> "That didn’t load"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 16.dp)
                .semantics { heading() }
        )
        val text = reason ?: when {
            offline -> missing.offlineText
            wasOffline -> "Opening ${missing.what}…"
            else -> "Something went wrong while opening ${missing.what}. Try again in a moment."
        }
        Text(
            listOfNotNull(text, note).joinToString(" "),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 4.dp, bottom = 18.dp)
                .widthIn(max = 290.dp)
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.secondary, contentColor = colors.onSecondary
            )
        ) {
            Icon(painterResource(R.drawable.refresh_line), null, Modifier.size(20.dp))
            Text(
                "Try again",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp)
            )
        }
        if (onBack != null) {
            TextButton(
                onBack,
                Modifier
                    .padding(top = 4.dp)
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onBackground)
            ) {
                Text(
                    "Go back",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private const val RETRY_DELAY_MILLIS = 900L
