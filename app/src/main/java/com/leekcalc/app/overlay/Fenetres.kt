package com.leekcalc.app.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import kotlin.math.roundToInt

/** Contexte adapté à une fenêtre flottante (exigé par Android 11 et plus pour mesurer l'écran). */
internal fun Context.contexteFlottant(): Context {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return this
    val ecran = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
    return createDisplayContext(ecran)
        .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
}

internal fun Context.dp(valeur: Int): Int = (valeur * resources.displayMetrics.density).roundToInt()

internal fun WindowManager.tailleEcran(): Point {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val limites: Rect = currentWindowMetrics.bounds
        return Point(limites.width(), limites.height())
    }
    @Suppress("DEPRECATION")
    return Point().also { defaultDisplay.getRealSize(it) }
}

/** Par défaut la fenêtre ne prend pas le focus : le jeu garde le clavier et les touches autour. */
internal fun parametresFenetre(largeur: Int, hauteur: Int, drapeaux: Int = 0) =
    WindowManager.LayoutParams(
        largeur,
        hauteur,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or drapeaux,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.LEFT }
