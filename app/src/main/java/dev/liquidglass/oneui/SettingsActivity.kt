package dev.liquidglass.oneui

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class SettingsActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        var warn = false
        @Suppress("DEPRECATION")
        val prefs = try { getSharedPreferences(Prefs.FILE, MODE_WORLD_READABLE) }
        catch (e: SecurityException) { warn = true; getSharedPreferences(Prefs.FILE, MODE_PRIVATE) }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 110, 48, 48) }
        fun text(t: String, sz: Float = 16f) = TextView(this).apply { text = t; textSize = sz; setPadding(0, 24, 0, 8) }
        fun sw(label: String, key: String, def: Boolean) = Switch(this).apply {
            text = label; isChecked = prefs.getBoolean(key, def); setPadding(0, 16, 0, 16)
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean(key, c).apply() }
        }
        fun bar(label: String, key: String, def: Float, max: Int, unit: String) {
            val t = text("$label: ${prefs.getFloat(key, def).toInt()}$unit")
            val b = SeekBar(this).apply {
                this.max = max; progress = prefs.getFloat(key, def).toInt()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar, p: Int, u: Boolean) {
                        t.text = "$label: $p$unit"; prefs.edit().putFloat(key, p.toFloat()).apply()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar) {}
                    override fun onStopTrackingTouch(sb: SeekBar) {}
                })
            }
            root.addView(t); root.addView(b)
        }
        root.addView(text("Liquid Glass One UI", 24f))
        if (warn) root.addView(text("Activa el módulo en LSPosed/Vector y reabre esta app para que los ajustes se apliquen."))
        root.addView(sw("Módulo activo (apagado de emergencia)", "enabled", true))
        root.addView(sw("Interruptores líquidos", "sw", true))
        root.addView(sw("Notificación en gota (experimental, SystemUI)", "hu", false))
        root.addView(sw("Ajustar desenfoque", "blurOn", true))
        bar("Desenfoque", "blur", 14f, 40, " dp")
        bar("Rebote", "bounce", 45f, 100, " %")
        bar("Velocidad", "speed", 100f, 200, " %")
        root.addView(Button(this).apply {
            text = "Reiniciar SystemUI (root)"; gravity = Gravity.CENTER
            setOnClickListener {
                try { Runtime.getRuntime().exec(arrayOf("su", "-c", "killall com.android.systemui")) }
                catch (e: Exception) { Toast.makeText(context, "Sin acceso root", Toast.LENGTH_SHORT).show() }
            }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
