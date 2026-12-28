package com.leekcalc.app.domain

/**
 * Une usine d'une chaîne, pour fabriquer UN produit final.
 * [poireauxDirects] : poireaux bruts reçus par unité produite ; [poireauxRendus] : poireaux rendus par unité.
 */
data class LigneChaine(
    val recette: Recette,
    val unitesParProduit: Double,
    val poireauxDirects: Double,
    val poireauxRendus: Double,
)

/**
 * Chaîne complète menant à [produit]. Les sous-produits (le jus rendu par les burgers, les protéines
 * rendues par l'extrait…) sont renvoyés dans la chaîne ; ce qui dépasse les besoins est vendu.
 * Si [reutilise] est faux, rien n'est renvoyé : tous les sous-produits sont vendus.
 */
class Chaine private constructor(
    val produit: Recette,
    /** De l'usine finale jusqu'au jus. */
    val lignes: List<LigneChaine>,
    /** Poireaux bruts nets pour un produit final (T dans les formules). */
    val totalPoireaux: Double,
    /** Sous-produits en trop, vendus, pour un produit final. */
    val surplus: Map<Recette, Double>,
    /** Poireaux rendus puis vendus, pour un produit final (0 s'ils sont réutilisés). */
    val poireauxVendus: Double,
    val reutilise: Boolean,
) {
    val nom: String get() = produit.nomCourt

    companion object {
        private val AVEC_REUTILISATION = Recette.entries.associateWith { construire(it, true) }
        private val SANS_REUTILISATION = Recette.entries.associateWith { construire(it, false) }

        fun de(produit: Recette, reutilise: Boolean = true): Chaine =
            (if (reutilise) AVEC_REUTILISATION else SANS_REUTILISATION).getValue(produit)

        /** Les recettes ne consomment que des recettes de rang inférieur : on descend dans l'ordre. */
        private fun construire(produit: Recette, reutilise: Boolean): Chaine {
            val besoin = mutableMapOf(produit to 1.0)
            val lignes = mutableListOf<LigneChaine>()
            val surplus = mutableMapOf<Recette, Double>()
            var poireaux = 0.0
            var poireauxVendus = 0.0
            for (recette in Recette.entries.filter { it.ordinal <= produit.ordinal }.reversed()) {
                val net = besoin[recette] ?: continue
                if (net <= 0.0) {
                    if (net < 0.0) surplus[recette] = -net
                    continue
                }
                val f = recette.formule
                val rendus = if (reutilise) f.poireauxRendus else 0.0
                lignes += LigneChaine(recette, net, f.poireaux, rendus)
                poireaux += net * (f.poireaux - rendus)
                poireauxVendus += net * (f.poireauxRendus - rendus)
                f.ingredients.forEach { (r, q) -> besoin[r] = (besoin[r] ?: 0.0) + net * q }
                f.rend.forEach { (r, q) ->
                    if (reutilise) besoin[r] = (besoin[r] ?: 0.0) - net * q
                    else surplus[r] = (surplus[r] ?: 0.0) + net * q
                }
            }
            return Chaine(produit, lignes, poireaux, surplus, poireauxVendus, reutilise)
        }
    }
}

val Recette.chaine: Chaine get() = Chaine.de(this)
