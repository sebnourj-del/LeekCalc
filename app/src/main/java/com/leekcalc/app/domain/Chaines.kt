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
 */
class Chaine private constructor(
    val produit: Recette,
    /** De l'usine finale jusqu'au jus. */
    val lignes: List<LigneChaine>,
    /** Poireaux bruts nets pour un produit final (T dans les formules). */
    val totalPoireaux: Double,
    /** Sous-produits en trop, vendus, pour un produit final. */
    val surplus: Map<Recette, Double>,
) {
    val nom: String get() = produit.nomCourt

    /** Ce que rapporte un produit final, surplus vendu compris. */
    val valeur: Double get() = produit.prix + surplus.entries.sumOf { (r, q) -> r.prix * q }

    companion object {
        private val CHAINES = Recette.entries.associateWith(::construire)

        fun de(produit: Recette): Chaine = CHAINES.getValue(produit)

        /** Les recettes ne consomment que des recettes de rang inférieur : on descend dans l'ordre. */
        private fun construire(produit: Recette): Chaine {
            val besoin = mutableMapOf(produit to 1.0)
            val lignes = mutableListOf<LigneChaine>()
            val surplus = mutableMapOf<Recette, Double>()
            var poireaux = 0.0
            for (recette in Recette.entries.filter { it.ordinal <= produit.ordinal }.reversed()) {
                val net = besoin[recette] ?: continue
                if (net <= 0.0) {
                    if (net < 0.0) surplus[recette] = -net
                    continue
                }
                val f = recette.formule
                lignes += LigneChaine(recette, net, f.poireaux, f.poireauxRendus)
                poireaux += net * (f.poireaux - f.poireauxRendus)
                f.ingredients.forEach { (r, q) -> besoin[r] = (besoin[r] ?: 0.0) + net * q }
                f.rend.forEach { (r, q) -> besoin[r] = (besoin[r] ?: 0.0) - net * q }
            }
            return Chaine(produit, lignes, poireaux, surplus)
        }
    }
}

val Recette.chaine: Chaine get() = Chaine.de(this)
