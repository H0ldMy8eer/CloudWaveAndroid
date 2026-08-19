package com.cloudwave.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.cloudwave.android.util.artColorTop
import com.cloudwave.android.util.artSpecFor

/**
 * The user's avatar, falling back to their initial on a colour derived from the
 * username — the same seeded-art trick track covers use, so an account with no
 * picture still reads as *that* account.
 */
@Composable
fun AvatarImage(
    url: String?,
    username: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    Box(
        modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        if (url == null) {
            InitialAvatar(username, size)
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { InitialAvatar(username, size) },
                error = { InitialAvatar(username, size) },
            )
        }
    }
}

@Composable
private fun InitialAvatar(username: String, size: Dp) {
    val seed = username.ifBlank { "?" }
    val background = artColorTop(artSpecFor(seed).hue1)
    Box(
        Modifier
            .fillMaxSize()
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            seed.take(1).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            // Scales with the circle so one composable serves the 32dp nav button
            // and the 96dp profile header.
            fontSize = (size.value * 0.42f).sp,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** Nav-bar sized avatar that opens the profile, mirroring the iOS home header. */
@Composable
fun ProfileAvatarButton(
    url: String?,
    username: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.IconButton(onClick = onClick, modifier = modifier) {
        AvatarImage(url = url, username = username, size = 32.dp)
    }
}
