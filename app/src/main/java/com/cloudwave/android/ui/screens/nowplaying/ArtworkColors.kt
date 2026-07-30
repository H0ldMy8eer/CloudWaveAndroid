package com.cloudwave.android.ui.screens.nowplaying

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import com.cloudwave.android.util.artColorBottom
import com.cloudwave.android.util.artColorTop
import com.cloudwave.android.util.artHighlight
import com.cloudwave.android.util.artSpecFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Three hues that drive the Now Playing backdrop. */
data class BackdropColors(
    val primary: Color,
    val secondary: Color,
    val glow: Color,
)

/**
 * Extracts backdrop colours from cover art with Palette.
 *
 * Details that matter:
 * - `allowHardware(false)` — Palette needs CPU-readable pixels.
 * - A distinct `memoryCacheKey` so Coil never serves this 192px software bitmap
 *   to the full-size artwork request (that would ship a blurry cover).
 * - Everything in `runCatching`: 1×1 covers and odd colour spaces fail in
 *   creative ways, and the seed-based fallback keeps the screen coherent.
 */
class ArtworkColorSource(
    private val context: Context,
    private val imageLoader: ImageLoader,
) {
    private val cache = LruCache<String, BackdropColors>(64)

    fun fallbackFor(seed: String): BackdropColors {
        val spec = artSpecFor(seed)
        return BackdropColors(
            primary = artColorTop(spec.hue1),
            secondary = artColorBottom(spec.hue2),
            glow = artHighlight(spec.hue1),
        )
    }

    suspend fun extract(url: String?, seed: String): BackdropColors {
        if (url == null) return fallbackFor(seed)
        cache.get(url)?.let { return it }

        val colors = withContext(Dispatchers.Default) {
            runCatching {
                val result = imageLoader.execute(
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(Size(192, 192))
                        .allowHardware(false)
                        .memoryCacheKey("palette:$url")
                        .build(),
                )
                val bitmap = (result as? SuccessResult)?.image?.toBitmap()
                    ?: return@runCatching null
                paletteOf(bitmap, seed)
            }.getOrNull()
        } ?: fallbackFor(seed)

        cache.put(url, colors)
        return colors
    }

    private fun paletteOf(bitmap: Bitmap, seed: String): BackdropColors? {
        val palette = Palette.from(bitmap).maximumColorCount(24).generate()
        val fallback = fallbackFor(seed)
        val vibrant = palette.vibrantSwatch ?: palette.lightVibrantSwatch
        val muted = palette.darkMutedSwatch ?: palette.mutedSwatch
        val dominant = palette.dominantSwatch ?: return null

        fun dimmed(rgb: Int, factor: Float): Color {
            val c = Color(rgb)
            return Color(c.red * factor, c.green * factor, c.blue * factor)
        }

        return BackdropColors(
            primary = dimmed((vibrant ?: dominant).rgb, 0.55f),
            secondary = dimmed((muted ?: dominant).rgb, 0.35f),
            glow = vibrant?.let { Color(it.rgb) } ?: fallback.glow,
        )
    }
}
