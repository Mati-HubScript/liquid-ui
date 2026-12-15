package dev.liquidglass.oneui

import de.robv.android.xposed.XSharedPreferences

object Prefs {
    const val PKG = "dev.liquidglass.oneui"
    const val FILE = "lg_prefs"
    private val xp by lazy { XSharedPreferences(PKG, FILE).also { it.makeWorldReadable() } }
    private fun fresh() = xp.also { if (it.hasFileChanged()) it.reload() }
    fun b(k: String, d: Boolean) = fresh().getBoolean(k, d)
    fun f(k: String, d: Float) = fresh().getFloat(k, d)
}
