package dev.liquidglass.oneui

import android.view.animation.Interpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp

/** Resorte amortiguado: bounce 0..1 (más rebote = más oscilación). */
class SpringInterpolator(bounce: Float) : Interpolator {
    private val decay = 7f - 3f * bounce
    private val freq = 0.9f + 0.8f * bounce
    override fun getInterpolation(t: Float): Float {
        if (t >= 1f) return 1f
        return (1.0 - exp((-decay * t).toDouble()) * cos(2 * PI * freq * t)).toFloat()
    }
    companion object { fun fromPrefs() = SpringInterpolator(Prefs.f("bounce", 45f) / 100f) }
}
