package com.cloudwave.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudwave.android.ui.modifier.pressScale
import com.cloudwave.android.ui.theme.CwDimens
import com.cloudwave.android.util.artColorBottom
import com.cloudwave.android.util.artColorTop
import com.cloudwave.android.util.artSpecFor

/** Horizontal chip row, for the home shelf. */
@Composable
fun GenreChips(
    genres: List<String>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = CwDimens.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(genres, key = { it }) { genre ->
            val source = remember { MutableInteractionSource() }
            Text(
                genre,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(interactionSource = source, indication = null) { onOpen(genre) }
                    .pressScale(source)
                    .padding(horizontal = 15.dp, vertical = 9.dp),
            )
        }
    }
}

/**
 * The bigger, colour-seeded tile used where a genre list is the whole point rather
 * than a shelf — the search screen before anything has been typed.
 */
@Composable
fun GenreTile(
    genre: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = artSpecFor(genre)
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(CwDimens.radiusArtCard))
            .background(
                Brush.linearGradient(
                    listOf(artColorTop(spec.hue1), artColorBottom(spec.hue2)),
                ),
            )
            .clickable(interactionSource = source, indication = null, onClick = onOpen)
            .pressScale(source)
            .padding(12.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            genre,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
