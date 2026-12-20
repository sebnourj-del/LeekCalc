package com.leekcalc.app

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager.LayoutParams
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import com.leekcalc.app.overlay.BulleService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class BulleServiceTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    /** Toutes les fenêtres affichées par le processus. */
    @Suppress("UNCHECKED_CAST")
    private fun fenetres(): List<View> {
        val classe = Class.forName("android.view.WindowManagerGlobal")
        val global = classe.getMethod("getInstance").invoke(null)
        return (classe.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<View>).toList()
    }

    private fun View.drapeaux() = (layoutParams as LayoutParams).flags

    private fun attendre(condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("condition jamais atteinte, fenêtres : ${fenetres()}")
    }

    @Test fun `la bulle s'affiche, s'ouvre, se replie et s'arrete`() {
        ShadowSettings.setCanDrawOverlays(true)
        val controle = Robolectric.buildService(BulleService::class.java, Intent(app, BulleService::class.java))
            .create().startCommand(0, 1)
        val service = controle.get()
        assertTrue(BulleService.active.value)
        assertNotNull(shadowOf(service).lastForegroundNotification)

        attendre { fenetres().size == 1 }
        val bulle = fenetres().single()
        assertTrue(bulle is ImageView)
        assertEquals(LayoutParams.TYPE_APPLICATION_OVERLAY, (bulle.layoutParams as LayoutParams).type)
        // Repliée, la bulle ne prend ni le clavier ni les touches autour d'elle.
        assertTrue(bulle.drapeaux() and LayoutParams.FLAG_NOT_FOCUSABLE != 0)
        assertTrue(bulle.drapeaux() and LayoutParams.FLAG_NOT_TOUCH_MODAL != 0)

        glisser(bulle, 0f, 0f, 600f, 200f)
        attendre { (bulle.layoutParams as LayoutParams).x == 822 - 112 }
        assertEquals("la zone X a disparu", 1, fenetres().size)

        bulle.performClick()
        attendre { fenetres().none { it is ImageView } && fenetres().size == 1 }
        val panneau = fenetres().single()
        assertTrue(panneau.drapeaux() and LayoutParams.FLAG_NOT_FOCUSABLE != 0)
        assertEquals(600, (panneau.layoutParams as LayoutParams).width)
        assertEquals(840, (panneau.layoutParams as LayoutParams).height)
        attendre { panneau.width > 0 }

        // Toucher un champ ouvre la fenêtre au clavier, toucher le jeu le lui rend.
        attendre {
            toucher(panneau, 188f * 2, 160f * 2)
            panneau.drapeaux() and LayoutParams.FLAG_NOT_FOCUSABLE == 0
        }
        capturer(panneau, "panneau")
        envoyer(panneau, MotionEvent.ACTION_OUTSIDE, 0f, 0f)
        attendre { panneau.drapeaux() and LayoutParams.FLAG_NOT_FOCUSABLE != 0 }

        service.onConfigurationChanged(service.resources.configuration)
        controle.destroy()
        attendre { fenetres().isEmpty() }
        assertFalse(BulleService.active.value)
    }

    @Test fun `glisser la bulle sur le X arrete le service`() {
        ShadowSettings.setCanDrawOverlays(true)
        val controle = Robolectric.buildService(BulleService::class.java, Intent(app, BulleService::class.java))
            .create().startCommand(0, 1)
        attendre { fenetres().size == 1 }
        val bulle = fenetres().single()
        envoyer(bulle, MotionEvent.ACTION_DOWN, 0f, 0f)
        envoyer(bulle, MotionEvent.ACTION_MOVE, 100f, 100f)
        attendre { fenetres().size == 2 && fenetres().last().width > 0 }
        val zone = fenetres().last()
        assertTrue(zone.drapeaux() and LayoutParams.FLAG_NOT_TOUCHABLE != 0)
        val coin = IntArray(2).also { zone.getLocationOnScreen(it) }
        val x = coin[0] + zone.width / 2f
        val y = coin[1] + zone.height / 2f
        envoyer(bulle, MotionEvent.ACTION_MOVE, x, y)
        envoyer(bulle, MotionEvent.ACTION_UP, x, y)
        assertTrue(shadowOf(controle.get()).isStoppedBySelf)
        controle.destroy()
        attendre { fenetres().isEmpty() }
    }

    @Test fun `sans autorisation le service s'arrete sans planter`() {
        ShadowSettings.setCanDrawOverlays(false)
        val service = Robolectric.buildService(BulleService::class.java, Intent(app, BulleService::class.java))
            .create().startCommand(0, 1).get()
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertFalse(BulleService.active.value)
        assertTrue(fenetres().isEmpty())
    }

    private fun glisser(vue: View, x0: Float, y0: Float, x1: Float, y1: Float) {
        envoyer(vue, MotionEvent.ACTION_DOWN, x0, y0)
        envoyer(vue, MotionEvent.ACTION_MOVE, x1, y1)
        envoyer(vue, MotionEvent.ACTION_UP, x1, y1)
    }

    private fun toucher(vue: View, x: Float, y: Float) {
        envoyer(vue, MotionEvent.ACTION_DOWN, x, y)
        envoyer(vue, MotionEvent.ACTION_UP, x, y)
    }

    private fun envoyer(vue: View, action: Int, x: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        val e = MotionEvent.obtain(t, t, action, x, y, 0)
        vue.dispatchTouchEvent(e)
        e.recycle()
    }

    private fun capturer(vue: View, nom: String) {
        val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
        vue.draw(Canvas(image))
        File("build/captures").apply { mkdirs() }.resolve("$nom.png").outputStream()
            .use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
