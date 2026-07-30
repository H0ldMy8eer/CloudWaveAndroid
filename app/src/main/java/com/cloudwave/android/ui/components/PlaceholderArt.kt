package com.cloudwave.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.cloudwave.android.util.artColorBottom
import com.cloudwave.android.util.artColorTop
import com.cloudwave.android.util.artHighlight
import com.cloudwave.android.util.artSpecFor

/**
 * Deterministic cover art for tracks and albums with no artwork — the Compose port
 * of the web client's `CoverArt.jsx`. Drawn in the same 100x100 space and scaled,
 * so both clients produce the same picture for the same seed.
 *
 * Pass a stable seed: the track id for a track, `"album|artist"` for an album.
 */
@Composable
fun PlaceholderArt(seed: String, modifier: Modifier = Modifier) {
    val spec = remember(seed) { artSpecFor(seed) }
    val top = remember(spec) { artColorTop(spec.hue1) }
    val bottom = remember(spec) { artColorBottom(spec.hue2) }
    val glow = remember(spec) { artHighlight(spec.hue1) }

    Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(top, bottom)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(size.width * 0.3f, size.height * 0.3f),
                radius = size.maxDimension * 0.9f,
            ),
            radius = size.maxDimension * 0.9f,
            center = Offset(size.width * 0.3f, size.height * 0.3f),
        )
        // The web draws in a 100x100 viewBox; keep the same numbers and scale.
        val u = size.minDimension / 100f
        when (spec.pattern) {
            0 -> drawRings(u)
            1 -> drawWaveBlob(u)
            2 -> drawWavyLines(u)
            3 -> drawTriangles(u)
            else -> drawBars(u)
        }
    }
}

private fun DrawScope.drawRings(u: Float) {
    val c = Offset(50 * u, 50 * u)
    listOf(12f, 20f, 32f).forEach { r ->
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r * u,
            center = c,
            style = Stroke(width = 0.8f * u),
        )
    }
}

private fun DrawScope.drawWaveBlob(u: Float) {
    val path = Path().apply {
        moveTo(20 * u, 70 * u)
        quadraticTo(35 * u, 40 * u, 50 * u, 60 * u)
        quadraticTo(65 * u, 80 * u, 80 * u, 50 * u)
        lineTo(80 * u, 80 * u)
        lineTo(20 * u, 80 * u)
        close()
    }
    drawPath(path, Color.White.copy(alpha = 0.6f))
}

private fun DrawScope.drawWavyLines(u: Float) {
    listOf(15f, 30f, 45f, 60f, 75f).forEachIndexed { i, y ->
        val dip = y - 8f - i * 2f
        val path = Path().apply {
            moveTo(10 * u, y * u)
            quadraticTo(30 * u, dip * u, 50 * u, y * u)
            quadraticTo(70 * u, (y + (y - dip)) * u, 90 * u, y * u)
        }
        drawPath(
            path,
            Color.White.copy(alpha = 0.5f),
            style = Stroke(width = 1.2f * u),
        )
    }
}

private fun DrawScope.drawTriangles(u: Float) {
    val outer = Path().apply {
        moveTo(50 * u, 15 * u)
        lineTo(80 * u, 80 * u)
        lineTo(20 * u, 80 * u)
        close()
    }
    drawPath(outer, Color.White.copy(alpha = 0.55f), style = Stroke(width = 1f * u))
    val inner = Path().apply {
        moveTo(50 * u, 30 * u)
        lineTo(70 * u, 75 * u)
        lineTo(30 * u, 75 * u)
        close()
    }
    drawPath(inner, Color.White.copy(alpha = 0.3f))
}

private fun DrawScope.drawBars(u: Float) {
    data class Bar(val x: Float, val y: Float, val h: Float, val alpha: Float)
    listOf(
        Bar(30f, 30f, 40f, 0.7f),
        Bar(46f, 20f, 50f, 0.9f),
        Bar(62f, 36f, 34f, 0.6f),
    ).forEach { bar ->
        drawRoundRect(
            color = Color.White.copy(alpha = bar.alpha * 0.6f),
            topLeft = Offset(bar.x * u, bar.y * u),
            size = Size(12 * u, bar.h * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2 * u, 2 * u),
        )
    }
}
