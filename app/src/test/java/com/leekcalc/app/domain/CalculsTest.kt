package com.leekcalc.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round

class CalculsTest {
    private val total = 4.65 + 39.93

    private fun usines(vararg modifs: Pair<Recette, Pair<Int, Int>>): Map<Recette, Usine> {
        val defaut = mapOf(
            Recette.JUS to (5 to 1), Recette.PROTEINE to (5 to 1), Recette.PAIN to (1 to 0),
            Recette.STEAK to (1 to 1), Recette.BURGER to (1 to 0), Recette.KIT to (1 to 0),
        ) + Recette.entries.drop(6).map { it to (1 to 0) } + modifs
        return defaut.mapValues { (r, v) -> Usine(v.first, v.second, r.vitesseNiv1) }
    }

    private fun Plan.ligne(r: Recette) = lignes.first { it.recette == r }

    @Test fun `totaux de poireaux par produit`() {
        assertEquals(6_900.0, Recette.STEAK.chaine.totalPoireaux, 0.0)
        assertEquals(85_080.0, Recette.BURGER.chaine.totalPoireaux, 0.0)
        assertEquals(1_779_600.0, Recette.KIT.chaine.totalPoireaux, 0.0)
    }

    @Test fun `chaines calculees identiques aux tableaux d'origine`() {
        fun lignes(r: Recette) = r.chaine.lignes.map { Triple(it.recette, it.unitesParProduit, it.poireauxDirects) }
        assertEquals(
            listOf(
                Triple(Recette.BURGER, 1.0, 7_500.0), Triple(Recette.STEAK, 12.0, 1_200.0),
                Triple(Recette.PAIN, 24.0, 600.0), Triple(Recette.PROTEINE, 240.0, 60.0),
                Triple(Recette.JUS, 2_292.0, 15.0),
            ),
            lignes(Recette.BURGER),
        )
        assertEquals(50_240.0, Recette.KIT.chaine.lignes.last().unitesParProduit, 1e-9)
        assertEquals(5_000.0, Recette.KIT.chaine.lignes.first { it.recette == Recette.PROTEINE }.unitesParProduit, 1e-9)
    }

    /** Le jeu affiche « x… mieux que le poireau », arrondi à deux chiffres. */
    @Test fun `multiplicateurs identiques a ceux du jeu`() {
        val jeu = listOf(4.0, 8.3, 17.0, 32.0, 59.0, 110.0, 200.0, 390.0, 830.0, 1_600.0, 4_100.0, 26_000.0)
        Recette.entries.zip(jeu).forEach { (recette, attendu) ->
            val m = multiplicateur(total, recette.chaine)!!
            val e = floor(log10(m)) - 1
            assertEquals(recette.nom, attendu, round(m / 10.0.pow(e)) * 10.0.pow(e), 1e-6)
        }
    }

    @Test fun `chaine steak avec les valeurs par defaut`() {
        val plan = calculerPlan(total, Recette.STEAK.chaine, usines())

        val steak = plan.ligne(Recette.STEAK)
        assertEquals(0.006461, steak.productionNecessaire, 0.000001)
        assertEquals(7, steak.niveauAViser)
        assertEquals(47.0, steak.usinesNecessaires!!, 0.0)
        assertEquals(EtatUsine.A_AMELIORER, steak.etat)

        val proteine = plan.ligne(Recette.PROTEINE)
        assertEquals(5, proteine.niveauAViser)
        assertEquals(EtatUsine.OK, proteine.etat)

        val jus = plan.ligne(Recette.JUS)
        assertEquals(1.938, jus.productionNecessaire, 0.001)
        assertEquals(5, jus.niveauAViser)
        assertEquals(EtatUsine.OK, jus.etat)

        assertEquals("Monte le Steak au niveau 7 (encore 6 améliorations)", plan.prochaineAction)
    }

    @Test fun `gains et multiplicateurs`() {
        assertEquals(85_283.0, gainParMinute(total, Recette.STEAK.chaine, Valeurs(bonusMonde = 1.0))!!, 1.0)
        assertEquals("bonus du monde x2 par défaut", 170_566.0, gainParMinute(total, Recette.STEAK.chaine)!!, 2.0)
        assertEquals(31.9, multiplicateur(total, Recette.STEAK.chaine)!!, 0.05)
        assertEquals(58.8, multiplicateur(total, Recette.BURGER.chaine)!!, 0.05)
        assertEquals(112.4, multiplicateur(total, Recette.KIT.chaine)!!, 0.05)
    }

    @Test fun `tous les poireaux sont repartis entre les usines`() {
        for (produit in Recette.entries) {
            val lignes = calculerPlan(total, produit.chaine, usines()).lignes
            val net = lignes.sumOf { it.poireauxAEnvoyer - it.poireauxRendus }
            assertEquals(produit.nom, total, net, total * 1e-9)
        }
    }

    @Test fun `sous-produits non reutilises`() {
        // Burger : 12 steaks et 24 pains demandent 3 792 jus ; les 1 500 rendus ne sont plus déduits.
        val burger = Chaine.de(Recette.BURGER, reutilise = false)
        assertEquals(3_792.0, burger.lignes.last().unitesParProduit, 1e-9)
        assertEquals(85_080.0 + 1_500 * 15, burger.totalPoireaux, 1e-9)
        assertEquals(mapOf(Recette.JUS to 1_500.0), burger.surplus)
        val valeurs = Valeurs(bonusMonde = 1.0)
        assertEquals(5e6 + 1_500 * 60, valeurChaine(burger, valeurs), 1e-6)

        // Poireau Expérimental : 5K extraits et 8a poireaux rendus.
        fun extraits(c: Chaine) = c.lignes.first { it.recette == Recette.EXTRAIT }.unitesParProduit
        val avec = Chaine.de(Recette.EXPERIMENTAL)
        val sans = Chaine.de(Recette.EXPERIMENTAL, reutilise = false)
        assertEquals(20_600.0, extraits(avec), 1e-6)
        assertEquals(25_600.0, extraits(sans), 1e-6)
        assertEquals(0.0, avec.poireauxVendus, 0.0)
        assertEquals(8e12 + 25_600 * 600e6, sans.poireauxVendus, 1.0)

        for (produit in Recette.entries) {
            val chaine = Chaine.de(produit, reutilise = false)
            val plan = calculerPlan(total, chaine, usines())
            assertEquals(produit.nom, total, plan.lignes.sumOf { it.poireauxAEnvoyer - it.poireauxRendus }, total * 1e-9)
            assertTrue(produit.nom, chaine.totalPoireaux >= produit.chaine.totalPoireaux)
        }
        assertEquals(Recette.STEAK.chaine.lignes, Chaine.de(Recette.STEAK, reutilise = false).lignes)
    }

    @Test fun `la prochaine action vise l'usine la plus en amont`() {
        assertEquals(
            "Construis l'usine Pain (niveau 3 à viser)",
            calculerPlan(total, Recette.BURGER.chaine, usines()).prochaineAction,
        )
        assertEquals(
            "Monte le Jus au niveau 5 (encore 1 amélioration)",
            calculerPlan(total, Recette.STEAK.chaine, usines(Recette.JUS to (4 to 1))).prochaineAction,
        )
        assertTrue(
            calculerPlan(total, Recette.STEAK.chaine, usines(Recette.STEAK to (7 to 1)))
                .prochaineAction.startsWith("Tout est bon"),
        )
    }

    @Test fun `plusieurs usines comptent dans l'etat`() {
        fun etat(nombre: Int) = calculerPlan(total, Recette.STEAK.chaine, usines(Recette.STEAK to (1 to nombre)))
            .ligne(Recette.STEAK).etat
        assertEquals(EtatUsine.A_CONSTRUIRE, etat(0))
        assertEquals(EtatUsine.A_AMELIORER, etat(46))
        assertEquals(EtatUsine.OK, etat(47))
    }

    @Test fun `niveau a viser exact sur les puissances de deux`() {
        for (n in 0..200) assertEquals(n + 1, niveauAViser(2.0.pow(n), 1.0))
        assertEquals(1, niveauAViser(0.01, 1.0))
        assertEquals(2, niveauAViser(1.0001, 1.0))
    }

    @Test fun `chaine preselectionnee`() {
        assertEquals(Recette.STEAK, chaineParDefaut(usines()))
        val burger = arrayOf(Recette.PAIN to (1 to 1), Recette.BURGER to (1 to 1))
        assertEquals(Recette.BURGER, chaineParDefaut(usines(*burger)))
        assertEquals(Recette.KIT, chaineParDefaut(usines(*burger, Recette.KIT to (1 to 2))))
        assertEquals(Recette.STEAK, chaineParDefaut(usines(Recette.KIT to (1 to 1), Recette.JUS to (1 to 0))))
    }

    @Test fun `aucun poireau ne provoque ni NaN ni infini`() {
        val plan = calculerPlan(0.0, Recette.QUANTIQUE.chaine, usines())
        assertNull(plan.gainParMinute)
        assertNull(plan.multiplicateur)
        for (l in plan.lignes) {
            assertNull(l.niveauAViser)
            assertNull(l.usinesNecessaires)
            assertEquals(TIRET, formaterCadence(l.productionNecessaire))
            assertEquals(TIRET, formaterDebit(l.poireauxAEnvoyer))
        }
        assertNull(niveauAViser(1.0, 0.0))
        assertNull(niveauAViser(0.0, 0.0))
        assertNull(usinesNecessaires(1.0, 0.0))
    }

    @Test fun `aucun affichage illisible aux valeurs extremes`() {
        for (l in listOf(1e-6, 1.0, 1e15)) for (niv in listOf(1, NIVEAU_MAX)) for (v1 in listOf(1e-15, 1e6)) {
            val u = Recette.entries.associateWith { Usine(niv, NOMBRE_MAX, v1) }
            for (produit in Recette.entries) {
                val plan = calculerPlan(l, produit.chaine, u)
                val textes = plan.lignes.flatMap {
                    listOf(
                        formaterCadence(it.productionNecessaire), formaterCadence(cadenceActuelle(it.usine)),
                        formaterEntier(it.usinesNecessaires), formaterDebit(it.poireauxAEnvoyer),
                    )
                } + formaterGrandNombre(plan.gainParMinute) + formaterGrandNombre(plan.multiplicateur)
                for (t in textes) {
                    assertFalse(t, t.contains("NaN") || t.contains("Infinity") || Regex("""\dE""").containsMatchIn(t))
                }
            }
        }
    }

    @Test fun `article devant le nom de l'usine`() {
        val tout = Recette.entries.associateWith { Usine(1, 1, it.vitesseNiv1) }
        val extrait = calculerPlan(1e15, Recette.EXTRAIT.chaine, tout).prochaineAction
        assertTrue(extrait, extrait.startsWith("Monte le Jus") || extrait.contains("l'Extrait"))
        val seulExtrait = tout + Recette.entries.filter { it != Recette.EXTRAIT }.associateWith { Usine(NIVEAU_MAX, 1, it.vitesseNiv1) }
        val texte = calculerPlan(1e15, Recette.EXTRAIT.chaine, seulExtrait).prochaineAction
        assertTrue(texte, texte.startsWith("Monte l'Extrait Épicé au niveau "))
        val seulProt = tout + Recette.entries.filter { it != Recette.PROTEINE }.associateWith { Usine(NIVEAU_MAX, 1, it.vitesseNiv1) }
        assertTrue(calculerPlan(1e15, Recette.STEAK.chaine, seulProt).prochaineAction.startsWith("Monte la Protéine"))
    }
}
