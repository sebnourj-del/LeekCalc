package com.leekcalc.app.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import com.leekcalc.app.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Bulle repliée : se déplace au doigt, se colle au bord, se ferme sur la zone « X ». */
internal class FenetreBulle(
    private val contexte: Context,
    private val gestionnaire: WindowManager,
    private val onOuvrir: () -> Unit,
    private val onFermer: () -> Unit,
    private val onPosition: (aGauche: Boolean, hauteur: Float) -> Unit,
) {
    private val taille = contexte.dp(56)
    private val parametres = parametresFenetre(taille, taille)
    private val vue = ImageView(contexte).apply {
        setImageResource(R.drawable.ic_bulle)
        contentDescription = "Ouvrir Leek Calc"
        setOnClickListener { onOuvrir() }
    }
    private val croix = ImageView(contexte).apply {
        setImageResource(R.drawable.ic_fermer)
        contentDescription = "Fermer la bulle"
    }
    private val zoneFermer = FrameLayout(contexte).apply { addView(croix) }

    // isAttachedToWindow ne devient vrai qu'après coup : on retient nous-mêmes ce qui est affiché.
    private var bulleAffichee = false
    private var zoneAffichee = false
    private var animation: ValueAnimator? = null
    private var opacite = 0.8f
    private var aGauche = true
    private var hauteur = 0.3f

    init {
        ecouterLeDoigt()
    }

    fun regler(opacite: Float, aGauche: Boolean, hauteur: Float) {
        this.opacite = opacite
        this.aGauche = aGauche
        this.hauteur = hauteur
        changerOpacite(opacite)
    }

    private fun changerOpacite(valeur: Float) {
        if (parametres.alpha == valeur) return
        parametres.alpha = valeur
        actualiser()
    }

    fun afficher() {
        if (bulleAffichee) return
        placer()
        parametres.alpha = opacite
        gestionnaire.addView(vue, parametres)
        bulleAffichee = true
    }

    fun masquer() {
        animation?.cancel()
        cacherZone()
        if (bulleAffichee) gestionnaire.removeViewImmediate(vue)
        bulleAffichee = false
    }

    /** Après une rotation de l'écran. */
    fun replacer() {
        animation?.cancel()
        placer()
        actualiser()
    }

    private fun placer() {
        val ecran = gestionnaire.tailleEcran()
        parametres.x = if (aGauche) 0 else ecran.x - taille
        parametres.y = ((ecran.y - taille) * hauteur).roundToInt()
    }

    private fun actualiser() {
        if (bulleAffichee) gestionnaire.updateViewLayout(vue, parametres)
    }

    @SuppressLint("ClickableViewAccessibility") // performClick() est bien appelé pour un appui simple.
    private fun ecouterLeDoigt() {
        val seuil = ViewConfiguration.get(contexte).scaledTouchSlop
        var doigtX = 0f
        var doigtY = 0f
        var departX = 0
        var departY = 0
        var deplace = false
        vue.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    animation?.cancel()
                    changerOpacite(1f)
                    doigtX = e.rawX
                    doigtY = e.rawY
                    departX = parametres.x
                    departY = parametres.y
                    deplace = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - doigtX
                    val dy = e.rawY - doigtY
                    if (!deplace && (abs(dx) > seuil || abs(dy) > seuil)) {
                        deplace = true
                        montrerZone()
                    }
                    if (deplace) {
                        val ecran = gestionnaire.tailleEcran()
                        parametres.x = (departX + dx.roundToInt()).coerceIn(0, maxOf(0, ecran.x - taille))
                        parametres.y = (departY + dy.roundToInt()).coerceIn(0, maxOf(0, ecran.y - taille))
                        actualiser()
                        val echelle = if (surZone(e)) 1f else 0.75f
                        croix.scaleX = echelle
                        croix.scaleY = echelle
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val fermer = deplace && surZone(e)
                    cacherZone()
                    changerOpacite(opacite)
                    when {
                        fermer -> onFermer()
                        deplace -> collerAuBord()
                        else -> vue.performClick()
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    cacherZone()
                    changerOpacite(opacite)
                    if (deplace) collerAuBord()
                }
            }
            true
        }
    }

    private fun collerAuBord() {
        val ecran = gestionnaire.tailleEcran()
        aGauche = parametres.x + taille / 2 < ecran.x / 2
        hauteur = (parametres.y.toFloat() / maxOf(1, ecran.y - taille)).coerceIn(0f, 1f)
        onPosition(aGauche, hauteur)
        animation = ValueAnimator.ofInt(parametres.x, if (aGauche) 0 else ecran.x - taille).apply {
            duration = 180
            addUpdateListener {
                parametres.x = it.animatedValue as Int
                actualiser()
            }
            start()
        }
    }

    private fun montrerZone() {
        if (zoneAffichee) return
        val cote = contexte.dp(80)
        val p = parametresFenetre(cote, cote, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        p.y = contexte.dp(40)
        gestionnaire.addView(zoneFermer, p)
        zoneAffichee = true
    }

    private fun cacherZone() {
        if (zoneAffichee) gestionnaire.removeViewImmediate(zoneFermer)
        zoneAffichee = false
    }

    private fun surZone(e: MotionEvent): Boolean {
        if (!zoneAffichee || zoneFermer.width == 0) return false
        val coin = IntArray(2).also { zoneFermer.getLocationOnScreen(it) }
        val centreX = coin[0] + zoneFermer.width / 2
        val centreY = coin[1] + zoneFermer.height / 2
        return hypot(e.rawX - centreX, e.rawY - centreY) < contexte.dp(64)
    }
}
