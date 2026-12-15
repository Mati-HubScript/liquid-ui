package dev.liquidglass.oneui

import android.animation.ValueAnimator
import android.content.res.Resources
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.animation.LinearInterpolator
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage {
    private val scope = setOf("com.android.systemui", "com.sec.android.app.launcher", "com.android.settings")

    override fun handleLoadPackage(lp: XC_LoadPackage.LoadPackageParam) {
        if (lp.packageName !in scope) return
        safe("animators") { hookAnimators() }
        safe("blur") { hookBlur() }
        safe("switch") {
            hookSwitch(android.widget.Switch::class.java)
            XposedHelpers.findClassIfExists("androidx.appcompat.widget.SwitchCompat", lp.classLoader)?.let { hookSwitch(it) }
        }
        if (lp.packageName == "com.android.systemui") safe("heads-up") { hookHeadsUp(lp) }
    }

    private fun safe(name: String, f: () -> Unit) =
        try { f() } catch (t: Throwable) { XposedBridge.log("LiquidGlass[$name] falló: $t") }

    // Sustituye las curvas de animación por un resorte (ignora animaciones lineales e infinitas).
    private fun hookAnimators() {
        XposedHelpers.findAndHookMethod(ValueAnimator::class.java, "start", object : XC_MethodHook() {
            override fun beforeHookedMethod(p: MethodHookParam) {
                if (!Prefs.b("anim", true)) return
                val a = p.thisObject as ValueAnimator
                if (a.repeatCount != 0 || a.duration <= 0) return
                val i = a.interpolator
                if (i is SpringInterpolator || i is LinearInterpolator) return
                a.interpolator = SpringInterpolator.fromPrefs()
                a.duration = (a.duration * (Prefs.f("speed", 100f) / 100f)).toLong().coerceAtLeast(1)
            }
        })
    }

    // Ajusta el radio de desenfoque de ventanas con fondo borroso.
    private fun hookBlur() {
        XposedHelpers.findAndHookMethod(Window::class.java, "setBackgroundBlurRadius",
            Int::class.javaPrimitiveType, object : XC_MethodHook() {
                override fun beforeHookedMethod(p: MethodHookParam) {
                    if (!Prefs.b("blurOn", true) || (p.args[0] as Int) <= 0) return
                    p.args[0] = (Prefs.f("blur", 14f) * Resources.getSystem().displayMetrics.density).toInt()
                }
            })
    }

    // Al tocar un interruptor, crece y rebota como el cristal líquido.
    private fun hookSwitch(cls: Class<*>) {
        XposedHelpers.findAndHookMethod(cls, "onTouchEvent", MotionEvent::class.java, object : XC_MethodHook() {
            override fun afterHookedMethod(p: MethodHookParam) {
                if (!Prefs.b("sw", true)) return
                val v = p.thisObject as View
                val spring = SpringInterpolator.fromPrefs()
                when ((p.args[0] as MotionEvent).actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.animate().scaleX(1.14f).scaleY(1.07f).setDuration(280).setInterpolator(spring).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(480).setInterpolator(spring).start()
                }
            }
        })
    }

    // Notificación emergente: cae desde arriba como una gota.
    private fun hookHeadsUp(lp: XC_LoadPackage.LoadPackageParam) {
        val c = XposedHelpers.findClassIfExists(
            "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow", lp.classLoader)
            ?: return XposedBridge.log("LiquidGlass: clase de heads-up no encontrada, revisa el nombre en tu versión")
        XposedBridge.hookAllMethods(c, "setHeadsUp", object : XC_MethodHook() {
            override fun afterHookedMethod(p: MethodHookParam) {
                if (p.args.isEmpty() || p.args[0] != true || !Prefs.b("hu", true)) return
                val v = p.thisObject as View
                v.post {
                    v.pivotX = v.width / 2f; v.pivotY = 0f
                    v.translationY = -v.height * 1.2f; v.scaleX = .35f; v.scaleY = 1.35f; v.alpha = 0f
                    v.animate().translationY(0f).scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration((650 * Prefs.f("speed", 100f) / 100f).toLong())
                        .setInterpolator(SpringInterpolator(0.55f)).start()
                }
            }
        })
    }
}
