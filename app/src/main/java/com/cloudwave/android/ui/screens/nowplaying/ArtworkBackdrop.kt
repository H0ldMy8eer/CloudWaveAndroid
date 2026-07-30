package com.cloudwave.android.ui.screens.nowplaying

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.cloudwave.android.ui.theme.CwBackground
import kotlinx.coroutines.android.awaitFrame
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Now Playing background: three radial blobs in the artwork's colours,
 * drifting on a ~30s cycle. Track changes cross-fade over 700ms because each
 * colour is animated, not swapped.
 *
 * The phase is stored in a raw float state read only inside [drawBehind], so the
 * per-frame tick invalidates draw — nothing recomposes at 60Hz.
 */
@Composable
fun ArtworkBackdrop(colors: BackdropColors, modifier: Modifier = Modifier) {
    val primary by animateColorAsState(colors.primary, tween(700), label = "bgPrimary")
    val secondary by animateColorAsState(colors.secondary, tween(700), label = "bgSecondary")
    val glow by animateColorAsState(colors.glow, tween(700), label = "bgGlow")

    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val periodMs = 30_000f
        val start = System.nanoTime()
        while (true) {
            awaitFrame()
            val elapsed = (System.nanoTime() - start) / 1_000_000f
            phase.floatValue = (elapsed % periodMs) / periodMs
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxSize()
            .background(CwBackground)
            .drawBehind {
                val t = phase.floatValue * 2f * Math.PI.toFloat()
                val w = size.width
                val h = size.height

                fun blob(color: Color, cx: Float, cy: Float, r: Float) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(color, Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r,
                        ),
                    )
                }

                blob(
                    primary.copy(alpha = 0.75f),
                    cx = w * (0.30f + 0.10f * sin(t)),
                    cy = h * (0.22f + 0.06f * cos(t * 1.3f)),
                    r = w * 0.95f,
                )
                blob(
                    secondary.copy(alpha = 0.8f),
                    cx = w * (0.75f + 0.08f * cos(t * 0.8f)),
                    cy = h * (0.65f + 0.07f * sin(t * 1.1f)),
                    r = w * 1.1f,
                )
                blob(
                    glow.copy(alpha = 0.22f),
                    cx = w * (0.55f + 0.12f * sin(t * 0.6f)),
                    cy = h * (0.40f + 0.09f * cos(t)),
                    r = w * 0.7f,
                )
                // Settle everything toward black at the bottom so controls sit on
                // a stable, legible surface.
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to CwBackground.copy(alpha = 0.25f),
                        1f to CwBackground.copy(alpha = 0.82f),
                    ),
                )
            },
    )
}
