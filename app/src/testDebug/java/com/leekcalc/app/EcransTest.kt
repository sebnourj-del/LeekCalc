package com.leekcalc.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.data.Onglet
import com.leekcalc.app.data.TaillePanneau
import com.leekcalc.app.domain.Recette
import com.leekcalc.app.ui.ContenuOnglets
import com.leekcalc.app.ui.EcranAutorisation
import com.leekcalc.app.ui.EcranReglages
import com.leekcalc.app.ui.LeekCalcTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Les captures sont écrites dans app/build/captures. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class EcransTest {
    @get:Rule val regle = createAndroidComposeRule<ComponentActivity>()
    private var etat by mutableStateOf(EtatJeu())

    private fun afficher(contenu: @Composable () -> Unit) =
        regle.setContent { LeekCalcTheme { Surface { contenu() } } }

    private fun afficherPanneau(taille: TaillePanneau = TaillePanneau.MOYEN) = afficher {
        ContenuOnglets(etat, Modifier.size(taille.largeurDp.dp, (taille.hauteurDp - 40).dp)) { etat = it(etat) }
    }

    private fun capturer(nom: String) {
        regle.waitForIdle()
        regle.runOnUiThread {
            val vue = regle.activity.window.decorView
            val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
            vue.draw(Canvas(image))
            File("build/captures").apply { mkdirs() }.resolve("$nom.png").outputStream()
                .use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun champs() {
        afficherPanneau()
        regle.onNodeWithText("44,58 poireaux/s").assertIsDisplayed()
        regle.onNodeWithContentDescription("Augmenter Champ 1").performClick()
        regle.onNodeWithText("44,68 poireaux/s").assertIsDisplayed()
        val champ = regle.onNodeWithContentDescription("Vitesse du Champ 1")
        champ.performClick()
        champ.performTextReplacement("10.5")
        regle.waitForIdle()
        assertEquals(10.5, etat.champs[0], 0.0)
        champ.performTextReplacement("10,")
        regle.waitForIdle()
        assertEquals(10.0, etat.champs[0], 0.0)
        champ.performTextReplacement("4,65")
        champ.performImeAction()
        regle.onNodeWithText("44,58 poireaux/s").assertIsDisplayed()
        capturer("champs")
    }

    @Test fun `champ en unites du jeu`() {
        afficherPanneau()
        val champ = regle.onNodeWithContentDescription("Vitesse du Champ 1")
        champ.performClick()
        champ.performTextReplacement("1,2a")
        champ.performImeAction()
        regle.waitForIdle()
        assertEquals(1.2e12, etat.champs[0], 0.0)
        regle.onNodeWithText("1,2a").assertIsDisplayed()
        regle.onNodeWithText("1,2a poireaux/s").assertIsDisplayed()
        regle.onNodeWithContentDescription("Augmenter Champ 1").performClick()
        regle.onNodeWithText("1,3a poireaux/s").assertIsDisplayed()
        capturer("champs_unites")
    }

    @Test fun usines() {
        etat = EtatJeu(onglet = Onglet.USINES)
        afficherPanneau()
        regle.onNodeWithText("Cadence : 2,1 par s").assertIsDisplayed()
        regle.onNodeWithContentDescription("Augmenter le niveau, Jus de Poireau").performClick()
        regle.waitForIdle()
        assertEquals(6, etat.niveaux[Recette.JUS])
        capturer("usines")
    }

    @Test fun `vitesse affichee dans les details`() {
        etat = EtatJeu(onglet = Onglet.USINES)
        afficherPanneau()
        regle.onAllNodesWithText("Détails ▾")[0].performClick()
        val champ = regle.onNodeWithContentDescription("Vitesse affichée dans le jeu, Jus de Poireau")
        champ.performClick()
        champ.performTextReplacement("34,13")
        regle.waitForIdle()
        assertEquals(34.13, etat.vitesseAffichee(Recette.JUS)!!, 0.0)
        regle.onNodeWithText("Cadence : 34,1 par s").assertExists()
        capturer("usines_details")
        champ.performTextReplacement("")
        regle.waitForIdle()
        assertEquals(null, etat.vitesseAffichee(Recette.JUS))
    }

    @Test fun plan() {
        etat = EtatJeu(onglet = Onglet.PLAN)
        afficherPanneau()
        regle.onNodeWithText("Gain de base : 170,6K / min (× 31,9 le poireau brut)").assertIsDisplayed()
        regle.onNodeWithText("Monte le Steak au niveau 7 (encore 6 améliorations)").assertIsDisplayed()
        capturer("plan")
    }

    @Test fun `plan du jus choisi au bouton`() {
        etat = EtatJeu(onglet = Onglet.PLAN)
        afficherPanneau()
        regle.onNodeWithText("Jus").performScrollTo().performClick()
        regle.waitForIdle()
        assertEquals(Recette.JUS, etat.chaineChoisie)
        capturer("plan_jus")
        regle.onNodeWithText("Gain de base : 21,4K / min (× 4,0 le poireau brut)").assertIsDisplayed()
    }

    @Test fun `plan de la chaine quantique`() {
        etat = EtatJeu(onglet = Onglet.PLAN, chaineChoisie = Recette.QUANTIQUE, taillePanneau = TaillePanneau.GRAND)
        afficherPanneau(TaillePanneau.GRAND)
        capturer("plan_quantique")
    }

    @Test fun `sous-produits desactives`() {
        etat = EtatJeu(
            champs = listOf(1.2e12), onglet = Onglet.PLAN,
            chaineChoisie = Recette.EXPERIMENTAL, taillePanneau = TaillePanneau.GRAND,
        )
        afficherPanneau(TaillePanneau.GRAND)
        capturer("sous_produits_actifs")
        regle.onNodeWithText("Réutiliser les sous-produits").performClick()
        regle.waitForIdle()
        assertEquals(false, etat.reutiliserSousProduits)
        regle.onNodeWithText("Désactivé : ils sont comptés comme vendus").assertIsDisplayed()
        capturer("sous_produits_desactives")
        regle.onNodeWithText("Réutiliser les sous-produits").performClick()
        regle.waitForIdle()
        assertEquals(true, etat.reutiliserSousProduits)
    }

    @Test fun `plan en petit panneau`() {
        etat = EtatJeu(onglet = Onglet.PLAN, chaineChoisie = Recette.QUANTIQUE)
        afficherPanneau(TaillePanneau.PETIT)
        capturer("plan_petit")
    }

    @Test fun autorisation() {
        afficher { EcranAutorisation(false, false, {}, {}, {}) }
        capturer("autorisation")
    }

    @Test fun reglages() {
        afficher { EcranReglages(etat) { etat = it(etat) } }
        val champ = regle.onNodeWithContentDescription("Vitesse niveau 1, Kit Burger")
        champ.performClick()
        champ.performTextReplacement("0")
        regle.waitForIdle()
        assertEquals("zéro est refusé", 0.000000056, etat.vitesses.getValue(Recette.KIT), 0.0)
        champ.performTextReplacement("0,00000006")
        regle.waitForIdle()
        assertEquals(0.00000006, etat.vitesses.getValue(Recette.KIT), 0.0)
        regle.onNodeWithText("Rétablir les valeurs par défaut").performScrollTo().performClick()
        regle.waitForIdle()
        assertEquals(EtatJeu().vitesses, etat.vitesses)
        capturer("reglages")
    }
}
