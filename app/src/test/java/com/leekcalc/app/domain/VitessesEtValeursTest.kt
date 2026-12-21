package com.leekcalc.app.domain

import com.leekcalc.app.data.EtatJeu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VitessesEtValeursTest {
    private val raffineur9 = Usine(niveau = 9, nombre = 1, vitesseNiv1 = 0.13333, vitesseAffichee = 34.13)

    @Test fun `vitesse saisie au niveau 9 donne la moitie au niveau 8`() {
        assertEquals(17.065, vitesseAuNiveau(raffineur9, 8), 1e-9)
        assertEquals("17,07", formaterDebit(vitesseAuNiveau(raffineur9, 8)))
        assertEquals(34.13, cadenceActuelle(raffineur9), 1e-12)
    }

    @Test fun `un niveau de plus quand il faut deux fois la vitesse saisie`() {
        assertEquals(9, niveauAViser(34.13, raffineur9))
        assertEquals(10, niveauAViser(2 * 34.13, raffineur9))
        assertEquals(11, niveauAViser(4 * 34.13, raffineur9))
        assertEquals("jamais sous le niveau actuel", 9, niveauAViser(1.0, raffineur9))
    }

    @Test fun `sans vitesse saisie l'ancien calcul est garde`() {
        val u = Usine(9, 1, 0.13333)
        assertEquals(vitesseUsine(0.13333, 8), vitesseAuNiveau(u, 8), 0.0)
        assertEquals(niveauAViser(50.0, 0.13333), niveauAViser(50.0, u))
    }

    @Test fun `jus par defaut 0,13333`() {
        assertEquals(0.13333, Recette.JUS.vitesseNiv1, 0.0)
        assertEquals(34.13, vitesseUsine(Recette.JUS.vitesseNiv1, 9), 0.01)
    }

    @Test fun `multiplicateur de vitesse 3,75 donne des vitesses x 1,25`() {
        val normal = EtatJeu().usines
        val rapide = EtatJeu(multiplicateurVitesse = 3.75).usines
        Recette.entries.forEach {
            assertEquals(it.nom, normal.getValue(it).vitesseNiv1 * 1.25, rapide.getValue(it).vitesseNiv1, it.vitesseNiv1 * 1e-12)
        }
        assertEquals(normal, EtatJeu(multiplicateurVitesse = 3.0).usines)
    }

    @Test fun `le multiplicateur de vitesse ne touche pas une vitesse saisie`() {
        val e = EtatJeu(multiplicateurVitesse = 6.0).avecVitesseAffichee(Recette.JUS, 34.13)
        assertEquals(34.13 / 16 * 1, cadenceActuelle(e.usines.getValue(Recette.JUS)) / 16, 1e-12)
        assertEquals(34.13, e.usines.getValue(Recette.JUS).vitesseAffichee!! * 1, 0.0)
    }

    @Test fun `la vitesse saisie suit les changements de niveau et peut etre effacee`() {
        val e = EtatJeu().avecVitesseAffichee(Recette.JUS, 34.13) // saisie au niveau 5
        val monte = e.copy(niveaux = e.niveaux + (Recette.JUS to 6))
        assertEquals(68.26, monte.vitesseAffichee(Recette.JUS)!!, 1e-9)
        assertNull(monte.avecVitesseAffichee(Recette.JUS, null).vitesseAffichee(Recette.JUS))
    }

    @Test fun `prix effectif avec les multiplicateurs en amont`() {
        val defaut = Valeurs()
        assertEquals(2.0, defaut.prixPoireau, 0.0)
        assertEquals(220e3 * 2, defaut.prixEffectif(Recette.STEAK), 0.0)
        val v = Valeurs(
            bonusMonde = 2.0, poireau = 1.5,
            parRecette = mapOf(Recette.JUS to 2.0, Recette.STEAK to 3.0, Recette.BURGER to 10.0),
            raffinage = mapOf(Recette.PROTEINE to 1.1),
        )
        // Steak : Jus, Protéine et Steak sont dans sa chaîne, pas le Burger ni le Pain.
        assertEquals(220e3 * 2 * 1.5 * 2.0 * 1.1 * 3.0, v.prixEffectif(Recette.STEAK), 1e-6)
        assertEquals(60.0 * 2 * 1.5 * 2.0, v.prixEffectif(Recette.JUS), 1e-9)
    }

    @Test fun `gain par minute aux prix effectifs`() {
        val total = 44.58
        val base = gainParMinute(total, Recette.STEAK.chaine, Valeurs(bonusMonde = 1.0))!!
        assertEquals(base * 2, gainParMinute(total, Recette.STEAK.chaine)!!, 1e-6)
        assertEquals(base * 3, gainParMinute(total, Recette.STEAK.chaine, Valeurs(bonusMonde = 1.0, parRecette = mapOf(Recette.JUS to 3.0)))!!, 1e-6)
    }
}
