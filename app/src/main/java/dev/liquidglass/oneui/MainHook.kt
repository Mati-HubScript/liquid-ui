package dev.liquidglass.oneui

import android.content.res.Resources
import android.view.MotionEvent
import android.view.View
import android.view.Window
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.io.File

class MainHook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lp: XC_LoadPackage.LoadPackageParam) {
        val pkg = lp.packageName
        if (pkg != "com.android.settings" && pkg != "com.android.systemui") return
        // Protecciones: interruptor general, archivo de emergencia y corte por bucle de fallos.
        try {
            if (!Prefs.b("enabled", true)) return
            if (File("/data/local/tmp/lg_disable").exists()) return
            if (crashLoop(lp)) { XposedBridge.log("LiquidGlass: modo seguro, hooks omitidos en $pkg"); return }
        } catch (t: Throwable) { return }

        safe("blur") { hookBlur() }
        safe("switch") {
            hookSwitch(android.widget.Switch::class.java)
            XposedHelpers.findClassIfExists("androidx.appcompat.widget.SwitchCompat", lp.classLoader)?.let { hookSwitch(it) }
        }
        if (pkg == "com.android.systemui") safe("heads-up") { hookHeadsUp(lp) }
    }

    // Si el proceso arranca 4 veces en 60 s, se asume bucle de fallos y no se engancha nada.
    private fun crashLoop(lp: XC_LoadPackage.LoadPackageParam): Boolean = try {
        val f = File(lp.appInfo.dataDir, "lg_boots")
        val now = System.currentTimeMillis()
        val old = if (f.exists()) f.readText().split(",").mapNotNull { it.toLongOrNull() } else emptyList()
        val times = (old.filter { now - it < 60_000 } + now).takeLast(6)
        f.writeText(times.joinToString(","))
        times.size >= 4
    } catch (t: Throwable) { false }

    private fun safe(name: String, f: () -> Unit) =
        try { f() } catch (t: Throwable) { XposedBridge.log("LiquidGlass[$name] falló: $t") }

    private fun reduced() = try {
        android.provider.Settings.Global.getFloat(
            android.app.AndroidAppHelper.currentApplication().contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (t: Throwable) { false }

    private fun hookBlur() {
        XposedHelpers.findAndHookMethod(Window::class.java, "setBackgroundBlurRadius",
            Int::class.javaPrimitiveType, object : XC_MethodHook() {
                override fun beforeHookedMethod(p: MethodHookParam) {
                    try {
                        if (!Prefs.b("blurOn", true) || (p.args[0] as Int) <= 0) return
                        val dp = Prefs.f("blur", 14f).coerceIn(0f, 40f)
                        p.args[0] = (dp * Resources.getSystem().displayMetrics.density).toInt()
                    } catch (t: Throwable) {}
                }
            })
    }

    private fun hookSwitch(cls: Class<*>) {
        XposedHelpers.findAndHookMethod(cls, "onTouchEvent", MotionEvent::class.java, object : XC_MethodHook() {
            override fun afterHookedMethod(p: MethodHookParam) {
                try {
                    if (!Prefs.b("sw", true) || reduced()) return
                    val v = p.thisObject as View
                    val spring = SpringInterpolator.fromPrefs()
                    when ((p.args[0] as MotionEvent).actionMasked) {
                        MotionEvent.ACTION_DOWN -> v.animate().scaleX(1.12f).scaleY(1.06f).setDuration(280).setInterpolator(spring).start()
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(450).setInterpolator(spring).start()
                    }
                } catch (t: Throwable) {}
            }
        })
    }

    // Experimental y apagado por defecto: la clase es de SystemUI y puede variar entre versiones.
    private fun hookHeadsUp(lp: XC_LoadPackage.LoadPackageParam) {
        val c = XposedHelpers.findClassIfExists(
            "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow", lp.classLoader)
            ?: return XposedBridge.log("LiquidGlass: clase de heads-up no encontrada")
        XposedBridge.hookAllMethods(c, "setHeadsUp", object : XC_MethodHook() {
            override fun afterHookedMethod(p: MethodHookParam) {
                try {
                    if (p.args.isEmpty() || p.args[0] != true || !Prefs.b("hu", false) || reduced()) return
                    val v = p.thisObject as View
                    v.post {
                        try {
                            if (!v.isAttachedToWindow || v.height == 0) return@post
                            v.pivotX = v.width / 2f; v.pivotY = 0f
                            v.translationY = -v.height * 1.2f; v.scaleX = .35f; v.scaleY = 1.35f; v.alpha = 0f
                            v.animate().translationY(0f).scaleX(1f).scaleY(1f).alpha(1f)
                                .setDuration((650 * Prefs.f("speed", 100f) / 100f).toLong().coerceIn(200, 1500))
                                .setInterpolator(SpringInterpolator(0.55f)).start()
                        } catch (t: Throwable) {}
                    }
                } catch (t: Throwable) {}
            }
        })
    }
}
