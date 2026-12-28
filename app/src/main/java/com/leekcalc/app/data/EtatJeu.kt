package com.leekcalc.app.data

import com.leekcalc.app.domain.Chaine
import com.leekcalc.app.domain.Recette
import com.leekcalc.app.domain.Usine
import com.leekcalc.app.domain.Valeurs
import kotlin.math.pow
import com.leekcalc.app.domain.chaineParDefaut

enum class Onglet(val titre: String) { CHAMPS("Champs"), USINES("Usines"), PLAN("Plan") }

enum class TaillePanneau(val nom: String, val largeurDp: Int, val hauteurDp: Int) {
    PETIT("Petit", 270, 360),
    MOYEN("Moyen", 300, 420),
    GRAND("Grand", 340, 520),
}

const val MULTIPLICATEUR_VITESSE_REFERENCE = 3.0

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
    /** Vitesse lue dans la fiche de l'usine, avec le niveau qu'elle avait à ce moment-là. */
    val vitessesAffichees: Map<Recette, Double> = emptyMap(),
    val niveauxAffichage: Map<Recette, Int> = emptyMap(),
    /** Le « (x3) » du jeu ; les vitesses niveau 1 par défaut ont été relevées avec x3. */
    val multiplicateurVitesse: Double = MULTIPLICATEUR_VITESSE_REFERENCE,
    val bonusMonde: Double = 2.0,
    val multPoireau: Double = 1.0,
    val multValeur: Map<Recette, Double> = Recette.entries.associateWith { 1.0 },
    val raffinage: Map<Recette, Double> = Recette.entries.associateWith { 1.0 },
    /** `null` tant que le joueur n'a pas choisi : la chaîne est alors présélectionnée. */
    val chaineChoisie: Recette? = null,
    /** Renvoyer les sous-produits dans la chaîne ; sinon ils sont comptés comme vendus. */
    val reutiliserSousProduits: Boolean = true,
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
            Usine(
                niveaux.getValue(it),
                nombres.getValue(it),
                vitesses.getValue(it) * multiplicateurVitesse / MULTIPLICATEUR_VITESSE_REFERENCE,
                vitesseAffichee(it),
            )
        }

    val valeurs: Valeurs get() = Valeurs(bonusMonde, multPoireau, multValeur, raffinage)

    /** Vitesse affichée ramenée au niveau actuel : elle double à chaque niveau gagné depuis la saisie. */
    fun vitesseAffichee(recette: Recette): Double? {
        val v = vitessesAffichees[recette] ?: return null
        val niveauSaisie = niveauxAffichage[recette] ?: niveaux.getValue(recette)
        return v * 2.0.pow(niveaux.getValue(recette) - niveauSaisie)
    }

    /** Enregistre la vitesse lue dans le jeu au niveau actuel ; `null` l'efface. */
    fun avecVitesseAffichee(recette: Recette, vitesse: Double?): EtatJeu =
        if (vitesse == null) copy(
            vitessesAffichees = vitessesAffichees - recette,
            niveauxAffichage = niveauxAffichage - recette,
        ) else copy(
            vitessesAffichees = vitessesAffichees + (recette to vitesse),
            niveauxAffichage = niveauxAffichage + (recette to niveaux.getValue(recette)),
        )

    /** Produit final de la chaîne affichée dans l'onglet Plan. */
    val produitChaine: Recette get() = chaineChoisie ?: chaineParDefaut(usines)

    val chaine: Chaine get() = Chaine.de(produitChaine, reutiliserSousProduits)
}
