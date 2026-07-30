package com.cloudwave.android.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * Named springs approximating iOS `.spring(response:dampingFraction:)`.
 * Mapping: stiffness = (2π / response)² (mass 1), dampingRatio = dampingFraction.
 *
 * One vocabulary for the whole app — never inline ad-hoc spring() specs in screens.
 */
object Motion {

    /** Button/press feedback — iOS response ≈ 0.21. */
    fun <T> snappy(): SpringSpec<T> = spring(dampingRatio = 0.9f, stiffness = 900f)

    /** Sheet presentation (Now Playing rise) — iOS response ≈ 0.36. */
    fun <T> sheet(): SpringSpec<T> = spring(dampingRatio = 0.95f, stiffness = 300f)

    /** Content settling in (mini player, list padding) — iOS response ≈ 0.45. */
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 0.92f, stiffness = 190f)

    /** The one deliberately bouncy spring: artwork play/pause scale. */
    fun <T> bouncy(): SpringSpec<T> = spring(dampingRatio = 0.65f, stiffness = 380f)

    /** For animate*AsState on visibility-like floats where rest must hit exactly. */
    fun snappyFloat(): SpringSpec<Float> =
        spring(dampingRatio = 0.9f, stiffness = 900f, visibilityThreshold = 0.001f)

    fun settleFloat(): SpringSpec<Float> =
        spring(dampingRatio = 0.92f, stiffness = 190f, visibilityThreshold = 0.001f)

    fun bouncyFloat(): SpringSpec<Float> =
        spring(dampingRatio = 0.65f, stiffness = 380f, visibilityThreshold = 0.001f)

    fun <T> sheetLowThreshold(threshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.95f, stiffness = 300f, visibilityThreshold = threshold)

    const val QuickFadeMs = 140
    const val ChromeFadeMs = 180
}
