package com.leekcalc.app.domain

import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.pow

/** Ce que le joueur possède pour une recette. */
data class Usine(val niveau: Int, val nombre: Int, val vitesseNiv1: Double)

enum class EtatUsine(val libelle: String) {
    OK("OK"),
    A_AMELIORER("À améliorer"),
    A_CONSTRUIRE("À construire"),
}

/** Une valeur `null` veut dire « pas calculable » et s'affiche avec un tiret. */
data class LignePlan(
    val recette: Recette,
    val usine: Usine,
    val productionNecessaire: Double,
    val niveauAViser: Int?,
    val usinesNecessaires: Double?,
    val poireauxAEnvoyer: Double,
    val poireauxRendus: Double,
    val etat: EtatUsine,
)

data class Plan(
    val chaine: Chaine,
    val lignes: List<LignePlan>,
    /** Sous-produits vendus, en unités par seconde. */
    val surplusVendu: Map<Recette, Double>,
    val gainParMinute: Double?,
    val multiplicateur: Double?,
    val prochaineAction: String,
)

const val NIVEAU_MAX = 500
const val NOMBRE_MAX = 9_999

/** V = v1 × 2^(n − 1) */
fun vitesseUsine(vitesseNiv1: Double, niveau: Int): Double = vitesseNiv1 * 2.0.pow(niveau - 1)

fun cadenceActuelle(usine: Usine): Double =
    vitesseUsine(usine.vitesseNiv1, usine.niveau) * usine.nombre

/** P = L × u / T */
fun productionNecessaire(totalPoireaux: Double, ligne: LigneChaine, chaine: Chaine): Double =
    if (chaine.totalPoireaux > 0) totalPoireaux * ligne.unitesParProduit / chaine.totalPoireaux else 0.0

/** max(1, ceil(log2(P / v1)) + 1) */
fun niveauAViser(production: Double, vitesseNiv1: Double): Int? {
    val rapport = production / vitesseNiv1
    if (!rapport.isFinite() || rapport <= 0.0) return null
    var doublements = ceil(log2(rapport)).toInt()
    // log2 peut dépasser un entier d'un cheveu (2^29 donne 29,000000000000004).
    if (2.0.pow(doublements - 1) >= rapport) doublements--
    return maxOf(1, doublements + 1)
}

/** ceil(P / V) */
fun usinesNecessaires(production: Double, vitesse: Double): Double? {
    val rapport = production / vitesse
    return if (rapport.isFinite() && rapport > 0.0) ceil(rapport) else null
}

fun etatUsine(production: Double, usine: Usine): EtatUsine = when {
    usine.nombre == 0 -> EtatUsine.A_CONSTRUIRE
    cadenceActuelle(usine) >= production -> EtatUsine.OK
    else -> EtatUsine.A_AMELIORER
}

/** Gain par minute si tous les poireaux passent dans la chaîne (sous-produits en trop vendus). */
fun gainParMinute(totalPoireaux: Double, chaine: Chaine): Double? =
    (totalPoireaux * chaine.valeur / chaine.totalPoireaux * 60).takeIf { it.isFinite() && it > 0 }

/** Gain de la chaîne ÷ gain des mêmes poireaux vendus bruts (1 pièce chacun). */
fun multiplicateur(totalPoireaux: Double, chaine: Chaine): Double? =
    gainParMinute(totalPoireaux, chaine)?.let { it / (totalPoireaux * 60) }?.takeIf { it.isFinite() }

/** La chaîne la plus haute dont toutes les usines existent, sinon Steak. */
fun chaineParDefaut(usines: Map<Recette, Usine>): Recette =
    Recette.entries.drop(Recette.STEAK.ordinal).lastOrNull { produit ->
        produit.chaine.lignes.all { (usines[it.recette]?.nombre ?: 0) >= 1 }
    } ?: Recette.STEAK

fun calculerPlan(totalPoireaux: Double, chaine: Chaine, usines: Map<Recette, Usine>): Plan {
    val lignes = chaine.lignes.map { ligne ->
        val usine = usines.getValue(ligne.recette)
        val production = productionNecessaire(totalPoireaux, ligne, chaine)
        LignePlan(
            recette = ligne.recette,
            usine = usine,
            productionNecessaire = production,
            niveauAViser = niveauAViser(production, usine.vitesseNiv1),
            usinesNecessaires = usinesNecessaires(
                production, vitesseUsine(usine.vitesseNiv1, usine.niveau),
            ),
            poireauxAEnvoyer = production * ligne.poireauxDirects,
            poireauxRendus = production * ligne.poireauxRendus,
            etat = etatUsine(production, usine),
        )
    }
    return Plan(
        chaine = chaine,
        lignes = lignes,
        surplusVendu = chaine.surplus.mapValues { (_, q) ->
            if (chaine.totalPoireaux > 0) totalPoireaux * q / chaine.totalPoireaux else 0.0
        },
        gainParMinute = gainParMinute(totalPoireaux, chaine),
        multiplicateur = multiplicateur(totalPoireaux, chaine),
        prochaineAction = prochaineAction(totalPoireaux, lignes),
    )
}

/** L'usine à traiter est la plus en amont : les recettes sont déclarées dans cet ordre. */
private fun prochaineAction(totalPoireaux: Double, lignes: List<LignePlan>): String {
    if (totalPoireaux <= 0.0) return "Renseigne la vitesse de tes champs"
    val bloquante = lignes.filter { it.etat != EtatUsine.OK }.minByOrNull { it.recette.ordinal }
        ?: return "Tout est bon : la chaîne absorbe tous tes poireaux"
    val nom = bloquante.recette.nomCourt
    val cible = bloquante.niveauAViser
    return when {
        cible == null -> "Vérifie la vitesse de l'usine $nom dans les réglages"
        bloquante.etat == EtatUsine.A_CONSTRUIRE -> "Construis l'usine $nom (niveau $cible à viser)"
        else -> {
            val reste = cible - bloquante.usine.niveau
            val article = when {
                nom.first().uppercaseChar() in "AEIOUÉÈÊH" -> "l'"
                bloquante.recette == Recette.PROTEINE -> "la "
                else -> "le "
            }
            "Monte $article$nom au niveau $cible (encore $reste amélioration${if (reste > 1) "s" else ""})"
        }
    }
}
