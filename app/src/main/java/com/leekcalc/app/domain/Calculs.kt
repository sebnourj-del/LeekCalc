package com.leekcalc.app.domain

import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.pow

/**
 * Ce que le joueur possède pour une recette.
 * [vitesseNiv1] : vitesse réelle d'une usine au niveau 1 (multiplicateur de vitesse compris).
 * [vitesseAffichee] : vitesse lue dans la fiche de l'usine au niveau [niveau] ; si elle est connue,
 * elle remplace le calcul fait à partir de [vitesseNiv1].
 */
data class Usine(
    val niveau: Int,
    val nombre: Int,
    val vitesseNiv1: Double,
    val vitesseAffichee: Double? = null,
)

/**
 * Multiplicateurs de valeur. Le prix effectif d'un produit est son prix de base multiplié par
 * le bonus du monde, le multiplicateur du poireau, puis ceux (valeur × raffinage) de ce produit
 * et de toutes les recettes en amont dans sa chaîne.
 */
data class Valeurs(
    val bonusMonde: Double = 2.0,
    val poireau: Double = 1.0,
    val parRecette: Map<Recette, Double> = emptyMap(),
    val raffinage: Map<Recette, Double> = emptyMap(),
) {
    val prixPoireau: Double get() = bonusMonde * poireau

    fun prixEffectif(recette: Recette): Double =
        recette.chaine.lignes.fold(recette.prix * prixPoireau) { prix, ligne ->
            prix * (parRecette[ligne.recette] ?: 1.0) * (raffinage[ligne.recette] ?: 1.0)
        }
}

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
    /** Poireaux rendus et vendus par seconde, quand ils ne sont pas réutilisés. */
    val poireauxVendus: Double,
    val gainParMinute: Double?,
    val multiplicateur: Double?,
    val prochaineAction: String,
)

const val NIVEAU_MAX = 500
const val NOMBRE_MAX = 9_999

/** V = v1 × 2^(n − 1) */
fun vitesseUsine(vitesseNiv1: Double, niveau: Int): Double = vitesseNiv1 * 2.0.pow(niveau - 1)

/** Vitesse d'une usine au niveau [n] : la vitesse affichée × 2^(n − niveau actuel) si elle est connue. */
fun vitesseAuNiveau(usine: Usine, n: Int): Double =
    usine.vitesseAffichee?.let { it * 2.0.pow(n - usine.niveau) } ?: vitesseUsine(usine.vitesseNiv1, n)

fun cadenceActuelle(usine: Usine): Double = vitesseAuNiveau(usine, usine.niveau) * usine.nombre

/** P = L × u / T */
fun productionNecessaire(totalPoireaux: Double, ligne: LigneChaine, chaine: Chaine): Double =
    if (chaine.totalPoireaux > 0) totalPoireaux * ligne.unitesParProduit / chaine.totalPoireaux else 0.0

/** ceil(log2(rapport)), exact sur les puissances de 2. `null` si le rapport n'a pas de sens. */
private fun doublements(rapport: Double): Int? {
    if (!rapport.isFinite() || rapport <= 0.0) return null
    var d = ceil(log2(rapport)).toInt()
    // log2 peut dépasser un entier d'un cheveu (2^29 donne 29,000000000000004).
    if (2.0.pow(d - 1) >= rapport) d--
    return d
}

/** max(1, ceil(log2(P / v1)) + 1) */
fun niveauAViser(production: Double, vitesseNiv1: Double): Int? =
    doublements(production / vitesseNiv1)?.let { maxOf(1, it + 1) }

/**
 * Avec une vitesse affichée : niveau actuel + max(0, ceil(log2(P / vitesse affichée))).
 * Sinon, le calcul à partir de la vitesse niveau 1.
 */
fun niveauAViser(production: Double, usine: Usine): Int? {
    val affichee = usine.vitesseAffichee ?: return niveauAViser(production, usine.vitesseNiv1)
    return doublements(production / affichee)?.let { usine.niveau + maxOf(0, it) }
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

/** Ce que rapporte un produit final, surplus vendu compris, aux prix effectifs. */
fun valeurChaine(chaine: Chaine, valeurs: Valeurs): Double =
    valeurs.prixEffectif(chaine.produit) + chaine.surplus.entries.sumOf { (r, q) -> valeurs.prixEffectif(r) * q } +
        chaine.poireauxVendus * valeurs.prixPoireau

/** Gain par minute si tous les poireaux passent dans la chaîne (sous-produits en trop vendus), hors pourboires. */
fun gainParMinute(totalPoireaux: Double, chaine: Chaine, valeurs: Valeurs = Valeurs()): Double? =
    (totalPoireaux * valeurChaine(chaine, valeurs) / chaine.totalPoireaux * 60).takeIf { it.isFinite() && it > 0 }

/** Gain de la chaîne ÷ gain des mêmes poireaux vendus bruts. */
fun multiplicateur(totalPoireaux: Double, chaine: Chaine, valeurs: Valeurs = Valeurs()): Double? =
    gainParMinute(totalPoireaux, chaine, valeurs)
        ?.let { it / (totalPoireaux * 60 * valeurs.prixPoireau) }?.takeIf { it.isFinite() }

/** La chaîne la plus haute dont toutes les usines existent, sinon Steak. */
fun chaineParDefaut(usines: Map<Recette, Usine>): Recette =
    Recette.entries.drop(Recette.STEAK.ordinal).lastOrNull { produit ->
        produit.chaine.lignes.all { (usines[it.recette]?.nombre ?: 0) >= 1 }
    } ?: Recette.STEAK

fun calculerPlan(
    totalPoireaux: Double,
    chaine: Chaine,
    usines: Map<Recette, Usine>,
    valeurs: Valeurs = Valeurs(),
): Plan {
    val lignes = chaine.lignes.map { ligne ->
        val usine = usines.getValue(ligne.recette)
        val production = productionNecessaire(totalPoireaux, ligne, chaine)
        LignePlan(
            recette = ligne.recette,
            usine = usine,
            productionNecessaire = production,
            niveauAViser = niveauAViser(production, usine),
            usinesNecessaires = usinesNecessaires(production, vitesseAuNiveau(usine, usine.niveau)),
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
        poireauxVendus =
            if (chaine.totalPoireaux > 0) totalPoireaux * chaine.poireauxVendus / chaine.totalPoireaux else 0.0,
        gainParMinute = gainParMinute(totalPoireaux, chaine, valeurs),
        multiplicateur = multiplicateur(totalPoireaux, chaine, valeurs),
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
