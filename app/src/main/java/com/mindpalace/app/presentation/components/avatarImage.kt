package com.mindpalace.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import com.mindpalace.app.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder

@Composable
fun AvatarImage(randomSeed: String) {
    val randomAvatarLink = "https://api.dicebear.com/9.x/notionists/svg?seed=$randomSeed"
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()
    }
    // Shown while loading, offline, or when there is no avatar yet.
    val fallback = painterResource(R.drawable.account_circle_fill)

    AsyncImage(
        model = randomAvatarLink.takeIf { randomSeed.isNotBlank() },
        placeholder = fallback,
        error = fallback,
        fallback = fallback,
        contentDescription = "Random Avatar",
        imageLoader = imageLoader,
        modifier = Modifier
            .size(135.dp)
            .clip(CircleShape)
            .background(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary
            )
    )

}