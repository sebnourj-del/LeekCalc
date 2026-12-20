package com.leekcalc.app.data

import com.leekcalc.app.domain.chaine as chaineDe
import com.leekcalc.app.domain.Chaine
import com.leekcalc.app.domain.Recette
import com.leekcalc.app.domain.Usine
import com.leekcalc.app.domain.chaineParDefaut

enum class Onglet(val titre: String) { CHAMPS("Champs"), USINES("Usines"), PLAN("Plan") }

enum class TaillePanneau(val nom: String, val largeurDp: Int, val hauteurDp: Int) {
    PETIT("Petit", 270, 360),
    MOYEN("Moyen", 300, 420),
    GRAND("Grand", 340, 520),
}

/** Tout ce qui est conservé sur le téléphone. */
data class EtatJeu(
    val champs: List<Double> = listOf(4.65, 39.93, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
    val niveaux: Map<Recette, Int> = Recette.entries.associateWith {
        if (it == Recette.JUS || it == Recette.PROTEINE) 5 else 1
    },
    val nombres: Map<Recette, Int> = Recette.entries.associateWith {
        if (it == Recette.JUS || it == Recette.PROTEINE || it == Recette.STEAK) 1 else 0
    },
    val vitesses: Map<Recette, Double> = Recette.entries.associateWith { it.vitesseNiv1 },
    /** `null` tant que le joueur n'a pas choisi : la chaîne est alors présélectionnée. */
    val chaineChoisie: Recette? = null,
    val onglet: Onglet = Onglet.CHAMPS,
    val opaciteBulle: Float = 0.8f,
    val taillePanneau: TaillePanneau = TaillePanneau.MOYEN,
    val bulleAGauche: Boolean = true,
    /** Hauteur de la bulle : 0 en haut de l'écran, 1 en bas. */
    val bulleHauteur: Float = 0.3f,
    val accueilVu: Boolean = false,
) {
    val totalPoireaux: Double get() = champs.sum()

    val usines: Map<Recette, Usine>
        get() = Recette.entries.associateWith {
            Usine(niveaux.getValue(it), nombres.getValue(it), vitesses.getValue(it))
        }

    /** Produit final de la chaîne affichée dans l'onglet Plan. */
    val produitChaine: Recette get() = chaineChoisie ?: chaineParDefaut(usines)

    val chaine: Chaine get() = produitChaine.chaineDe
}
