package com.leekcalc.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatsTest {
    @Test fun cadences() {
        assertEquals("2,1 par s", formaterCadence(cadenceActuelle(Usine(5, 1, 0.13))))
        assertEquals("1 toutes les 4,8 s", formaterCadence(cadenceActuelle(Usine(5, 1, 0.013))))
        assertEquals("1 toutes les 2,0 h", formaterCadence(cadenceActuelle(Usine(1, 1, 0.00014))))
        assertEquals("1 toutes les 2,6 min", formaterCadence(44.58 / 6_900))
        assertEquals("1 toutes les 1,6 j", formaterCadence(0.0000074))
        assertEquals("1,0 par s", formaterCadence(1.0))
        for (x in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) assertEquals(TIRET, formaterCadence(x))
    }

    @Test fun `grands nombres`() {
        assertEquals("2,7K", formaterGrandNombre(2_675.0))
        assertEquals("85,3K", formaterGrandNombre(85_283.0))
        assertEquals("1,2M", formaterGrandNombre(1.2e6))
        assertEquals("3,4B", formaterGrandNombre(3.4e9))
        assertEquals("15,0a", formaterGrandNombre(15e12))
        assertEquals("40,0c", formaterGrandNombre(40e18))
        assertEquals("1,0K", formaterGrandNombre(999.96))
        assertEquals("1,0M", formaterGrandNombre(999_960.0))
        assertEquals(TIRET, formaterGrandNombre(null))
        assertEquals(TIRET, formaterGrandNombre(Double.NaN))
    }

    @Test fun `saisie avec virgule ou point`() {
        assertEquals(4.65, lireSaisie("4,65")!!, 0.0)
        assertEquals(4.65, lireSaisie(" 4.65 ")!!, 0.0)
        assertEquals(1234.0, lireSaisie("1 234")!!, 0.0)
        assertEquals(4.0, lireSaisie("4,")!!, 0.0)
        for (t in listOf("", ",", "-3", "1e5", "4,5,6", "NaN", "abc")) assertNull(t, lireSaisie(t))
    }

    @Test fun `saisie avec les unites du jeu`() {
        val attendus = mapOf(
            "2,5K" to 2_500.0, "2.5k" to 2_500.0, "40M" to 40e6, "40 m" to 40e6, "3B" to 3e9,
            "1a" to 1e12, "1,2a" to 1.2e12, "1,2A" to 1.2e12, "3b" to 3e15, "15c" to 15e18,
            "1z" to 1e87, "1aa" to 1e90, "1ab" to 1e93, "1000000000000000" to 1e15,
        )
        for ((texte, valeur) in attendus) assertEquals(texte, valeur, lireSaisie(texte)!!, 0.0)
        for (t in listOf("a", "K", "1abc", "1é", "a1", "1a2", "1KK2", "-1a")) assertNull(t, lireSaisie(t))
    }

    @Test fun `une grande valeur reaffichee se relit a l'identique`() {
        assertEquals("1,2a", formaterSaisie(1.2e12))
        assertEquals("3B", formaterSaisie(3e9))
        assertEquals("3b", formaterSaisie(3e15))
        assertEquals("1234,5", formaterSaisie(1234.5))
        val valeurs = listOf(999_999_999.0, 1e9, 1_234_567_890.125, 999.9e9, 1e12, 1.23456789012e12, 7.7e15, 1e39, 9.99e41, 1e42, 1e44)
        for (x in valeurs) assertEquals(x, lireSaisie(formaterSaisie(x))!!, 0.0)
    }

    @Test fun `jamais de notation scientifique dans les champs`() {
        assertEquals("0,000000056", formaterSaisie(0.000000056))
        assertEquals("0,0000074", formaterSaisie(0.0000074))
        assertEquals("100000000", formaterSaisie(1e8))
        assertEquals("0", formaterSaisie(0.0))
        for (r in Recette.entries) assertEquals(r.vitesseNiv1, lireSaisie(formaterSaisie(r.vitesseNiv1))!!, 0.0)
    }

    @Test fun `boutons moins et plus`() {
        assertEquals(4.75, ajusterVitesse(4.65, 1), 0.0)
        assertEquals(38.93, ajusterVitesse(39.93, -1), 0.0)
        assertEquals(0.0, ajusterVitesse(0.05, -1), 0.0)
        assertEquals(0.1, ajusterVitesse(0.0, 1), 0.0)
        assertEquals(510.0, ajusterVitesse(500.0, 1), 0.0)
        assertEquals(1_300.0, ajusterVitesse(1_200.0, 1), 0.0)
        assertEquals(1.3e12, ajusterVitesse(1.2e12, 1), 0.0)
        assertEquals(1.1e12, ajusterVitesse(1.2e12, -1), 0.0)
    }
}
