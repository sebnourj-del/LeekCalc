package com.leekcalc.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.leekcalc.app.data.Depot
import com.leekcalc.app.data.TaillePanneau
import com.leekcalc.app.ui.BoutonRond
import com.leekcalc.app.ui.ContenuOnglets
import com.leekcalc.app.ui.LeekCalcTheme
import com.leekcalc.app.ui.LocalSaisieActive
import com.leekcalc.app.ui.Modification
import kotlin.math.roundToInt

/** Panneau déplié : les trois onglets dans une carte déplaçable par sa barre de titre. */
internal class FenetrePanneau(
    private val service: BulleService,
    private val contexte: Context,
    private val gestionnaire: WindowManager,
    private val depot: Depot,
    private val modifierEtat: Modification,
    private val onReplier: () -> Unit,
) {
    private val parametres =
        parametresFenetre(0, 0, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
    private var racine: Racine? = null
    private var position: Pair<Int, Int>? = null
    private var hauteurAvantSaisie: Int? = null

    /** Augmente quand il faut retirer le curseur du champ en cours de saisie. */
    private var finsDeSaisie by mutableIntStateOf(0)

    val ouvert: Boolean get() = racine != null

    fun ouvrir(taille: TaillePanneau) {
        if (racine != null) return
        dimensionner(taille)
        val vue = Racine(contexte).apply {
            setViewTreeLifecycleOwner(service)
            setViewTreeViewModelStoreOwner(service)
            setViewTreeSavedStateRegistryOwner(service)
            addView(ComposeView(contexte).apply { setContent { Contenu() } })
        }
        gestionnaire.addView(vue, parametres)
        racine = vue
    }

    fun fermer() {
        val vue = racine ?: return
        saisie(false)
        racine = null
        gestionnaire.removeView(vue) // pas « Immediate » : on peut être dans un appui sur ce panneau
    }

    /** Change la taille, ou garde le panneau dans l'écran après une rotation. */
    fun redimensionner(taille: TaillePanneau) {
        if (racine == null) return
        hauteurAvantSaisie = null
        dimensionner(taille)
        actualiser()
    }

    private fun dimensionner(taille: TaillePanneau) {
        val ecran = gestionnaire.tailleEcran()
        val marge = contexte.dp(8)
        parametres.width = minOf(contexte.dp(taille.largeurDp), ecran.x - 2 * marge)
        parametres.height = minOf(contexte.dp(taille.hauteurDp), ecran.y - contexte.dp(56))
        val (x, y) = position
            ?: ((ecran.x - parametres.width) / 2 to (ecran.y - parametres.height) / 3)
        placer(x, y)
    }

    private fun placer(x: Int, y: Int) {
        val ecran = gestionnaire.tailleEcran()
        parametres.x = x.coerceIn(0, maxOf(0, ecran.x - parametres.width))
        parametres.y = y.coerceIn(0, maxOf(0, ecran.y - parametres.height))
    }

    private fun actualiser() {
        racine?.let { gestionnaire.updateViewLayout(it, parametres) }
    }

    /** Rend la fenêtre capable de recevoir le clavier, puis rend la main au jeu. */
    private fun saisie(active: Boolean) {
        val sansFocus = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (active) {
            parametres.flags = parametres.flags and sansFocus.inv()
            // Le panneau remonte pour ne pas être caché par le clavier.
            if (hauteurAvantSaisie == null) hauteurAvantSaisie = parametres.y
            parametres.y = minOf(parametres.y, contexte.dp(24))
        } else {
            parametres.flags = parametres.flags or sansFocus
            hauteurAvantSaisie?.let { parametres.y = it }
            hauteurAvantSaisie = null
        }
        actualiser()
    }

    private fun terminerSaisie() {
        if (hauteurAvantSaisie != null) finsDeSaisie++
    }

    private var doigtX = 0f
    private var doigtY = 0f
    private var departX = 0
    private var departY = 0

    private fun deplacer(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                doigtX = e.rawX
                doigtY = e.rawY
                departX = parametres.x
                departY = parametres.y
            }
            MotionEvent.ACTION_MOVE -> {
                placer(
                    departX + (e.rawX - doigtX).roundToInt(),
                    departY + (e.rawY - doigtY).roundToInt(),
                )
                position = parametres.x to parametres.y
                // L'utilisateur a choisi la place : ne pas revenir à l'ancienne après la saisie.
                if (hauteurAvantSaisie != null) hauteurAvantSaisie = parametres.y
                actualiser()
            }
        }
        return true
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun Contenu() {
        val etat by depot.etat.collectAsStateWithLifecycle(initialValue = null)
        val focusManager = LocalFocusManager.current
        LaunchedEffect(finsDeSaisie) { if (finsDeSaisie > 0) focusManager.clearFocus() }
        LeekCalcTheme {
            val couleurs = MaterialTheme.colorScheme
            val forme = RoundedCornerShape(18.dp)
            CompositionLocalProvider(
                LocalContentColor provides couleurs.onSurface,
                LocalSaisieActive provides ::saisie,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .clip(forme)
                        .background(couleurs.surface.copy(alpha = 0.93f))
                        .border(1.dp, couleurs.outline.copy(alpha = 0.6f), forme),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(couleurs.surfaceVariant.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            "Leek Calc",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .pointerInteropFilter(onTouchEvent = ::deplacer)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                        BoutonRond("–", "Replier en bulle", onClick = onReplier)
                    }
                    etat?.let { ContenuOnglets(it, Modifier.weight(1f), modifierEtat) }
                }
            }
        }
    }

    @SuppressLint("ViewConstructor")
    private inner class Racine(contexte: Context) : FrameLayout(contexte) {
        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                terminerSaisie()
                return false
            }
            return super.dispatchTouchEvent(e)
        }

        override fun dispatchKeyEvent(e: KeyEvent): Boolean {
            if (e.keyCode == KeyEvent.KEYCODE_BACK) {
                if (e.action == KeyEvent.ACTION_UP) terminerSaisie()
                return true
            }
            return super.dispatchKeyEvent(e)
        }
    }
}
