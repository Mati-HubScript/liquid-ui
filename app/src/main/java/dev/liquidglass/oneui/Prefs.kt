package dev.liquidglass.oneui

import de.robv.android.xposed.XSharedPreferences

object Prefs {
    const val PKG = "dev.liquidglass.oneui"
    const val FILE = "lg_prefs"
    private val xp by lazy { XSharedPreferences(PKG, FILE).also { it.makeWorldReadable() } }
    private var last = 0L
    private fun fresh(): XSharedPreferences {
        val n = System.currentTimeMillis()
        if (n - last > 2000) { last = n; if (xp.hasFileChanged()) xp.reload() }
        return xp
    }
    fun b(k: String, d: Boolean) = try { fresh().getBoolean(k, d) } catch (t: Throwable) { d }
    fun f(k: String, d: Float) = try { fresh().getFloat(k, d) } catch (t: Throwable) { d }
}
