package com.cloudwave.android.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.SubcomposeAsyncImage

/**
 * Cover art with a generated fallback.
 *
 * The fallback fires on *error* as well as on a null URL: the backend can report a
 * non-null `coverUrl` for a track whose cover object is missing, and then answers
 * `/api/covers/{id}` with a 404.
 */
@Composable
fun CoverImage(
    url: String?,
    seed: String,
    modifier: Modifier = Modifier,
) {
    if (url == null) {
        PlaceholderArt(seed, modifier)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = { PlaceholderArt(seed, Modifier.fillMaxSize()) },
        error = { PlaceholderArt(seed, Modifier.fillMaxSize()) },
    )
}
