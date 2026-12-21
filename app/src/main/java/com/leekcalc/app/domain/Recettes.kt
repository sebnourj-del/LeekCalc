package com.leekcalc.app.domain

/**
 * Les douze recettes du monde 2, de la plus en amont à la plus en aval.
 * [vitesseNiv1] est la production d'UNE usine au niveau 1, en unités par seconde.
 * Relevées avec le multiplicateur « (x3) » du jeu ; modifiables dans « Réglages avancés ».
 * Jus : 34,13 /s au niveau 9 ÷ 2^8 = 0,13333.
 */
enum class Recette(
    val nom: String,
    val nomCourt: String,
    val prix: Double,
    val vitesseNiv1: Double,
) {
    JUS("Jus de Poireau", "Jus", 60.0, 0.13333),
    PROTEINE("Protéine de Poireau", "Protéine", 2e3, 0.013),
    PAIN("Pain de Poireau", "Pain", 12e3, 0.0037),
    STEAK("Steak de Poireau", "Steak", 220e3, 0.00014),
    BURGER("Burger de Poireau", "Burger", 5e6, 0.0000074),
    KIT("Kit Burger", "Kit Burger", 200e6, 0.000000056),
    BURGER_ROYAL("Burger Royal de Poireau", "Burger Royal", 8.5e9, 7.5e-9),
    EXTRAIT("Extrait de Poireau Épicé", "Extrait Épicé", 220e9, 6.3e-11),
    NUCLEAIRE("Burger Nucléaire", "Burger Nucléaire", 15e12, 9.3e-12),
    PAIN_ROYAL("Pain Royal", "Pain Royal", 40e12, 5.7e-12),
    EXPERIMENTAL("Poireau Expérimental", "Poireau Expérimental", 35e15, 7.7e-15),
    QUANTIQUE("Burger Quantique", "Burger Quantique", 40e18, 6.4e-17),
}

/** Ce qu'une recette consomme et rend en plus de son produit, pour UNE unité produite. */
data class Formule(
    val poireaux: Double = 0.0,
    val ingredients: Map<Recette, Double> = emptyMap(),
    val poireauxRendus: Double = 0.0,
    val rend: Map<Recette, Double> = emptyMap(),
)

private const val K = 1e3
private const val M = 1e6
private const val B = 1e9
private const val A = 1e12

private val FORMULES: Map<Recette, Formule> = run {
    mapOf(
        Recette.JUS to Formule(poireaux = 15.0),
        Recette.PROTEINE to Formule(60.0, mapOf(Recette.JUS to 12.0)),
        Recette.PAIN to Formule(600.0, mapOf(Recette.JUS to 8.0)),
        Recette.STEAK to Formule(1.2 * K, mapOf(Recette.PROTEINE to 20.0, Recette.JUS to 60.0)),
        Recette.BURGER to Formule(
            7.5 * K, mapOf(Recette.STEAK to 12.0, Recette.PAIN to 24.0),
            rend = mapOf(Recette.JUS to 1.5 * K),
        ),
        Recette.KIT to Formule(
            0.0, mapOf(Recette.BURGER to 20.0, Recette.PROTEINE to 200.0, Recette.JUS to 2 * K),
        ),
        Recette.BURGER_ROYAL to Formule(
            0.0, mapOf(Recette.KIT to 25.0, Recette.BURGER to 100.0, Recette.STEAK to 500.0),
            rend = mapOf(Recette.PROTEINE to 60 * K),
        ),
        Recette.EXTRAIT to Formule(
            0.0, mapOf(Recette.BURGER_ROYAL to 30.0, Recette.STEAK to 10 * K, Recette.JUS to 2 * M),
            poireauxRendus = 600 * M,
            rend = mapOf(Recette.PROTEINE to 830 * K),
        ),
        Recette.NUCLEAIRE to Formule(
            1.7 * B,
            mapOf(
                Recette.EXTRAIT to 35.0, Recette.BURGER_ROYAL to 120.0,
                Recette.KIT to 600.0, Recette.BURGER to 12 * K,
            ),
            rend = mapOf(Recette.PAIN to 11 * M, Recette.JUS to 170 * M),
        ),
        Recette.PAIN_ROYAL to Formule(
            15 * B,
            mapOf(Recette.EXTRAIT to 40.0, Recette.BURGER_ROYAL to 200.0, Recette.PAIN to 1 * M),
            rend = mapOf(Recette.KIT to 12 * K),
        ),
        Recette.EXPERIMENTAL to Formule(
            0.0,
            mapOf(
                Recette.NUCLEAIRE to 160.0, Recette.PAIN_ROYAL to 500.0,
                Recette.BURGER_ROYAL to 40 * K, Recette.BURGER to 20 * M, Recette.PROTEINE to 2 * B,
            ),
            poireauxRendus = 8 * A,
            rend = mapOf(Recette.EXTRAIT to 5 * K),
        ),
        Recette.QUANTIQUE to Formule(
            100 * A,
            mapOf(
                Recette.EXPERIMENTAL to 150.0, Recette.PAIN_ROYAL to 1 * K,
                Recette.NUCLEAIRE to 5 * K, Recette.EXTRAIT to 100 * K,
            ),
        ),
    )
}

val Recette.formule: Formule get() = FORMULES.getValue(this)
