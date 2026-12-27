package com.mindpalace.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.mindpalace.app.R

/** [description] is null where the name of the person is next to it. */
@Composable
fun AvatarImage(
    randomSeed: String,
    size: Dp = 135.dp,
    background: Color = MaterialTheme.colorScheme.secondary,
    description: String? = null
) {
    val context = LocalContext.current
    val request = remember(context, randomSeed) {
        ImageRequest.Builder(context)
            .data(
                "https://api.dicebear.com/9.x/notionists/svg?seed=$randomSeed"
                    .takeIf { randomSeed.isNotBlank() }
            )
            .decoderFactory(SvgDecoder.Factory())
            .build()
    }
    // Shown while loading, offline, or when there is no avatar yet.
    val fallback = painterResource(R.drawable.account_circle_fill)

    AsyncImage(
        model = request,
        placeholder = fallback,
        error = fallback,
        fallback = fallback,
        contentDescription = description,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
    )
}
