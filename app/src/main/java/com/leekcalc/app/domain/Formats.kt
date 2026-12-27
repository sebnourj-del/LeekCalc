package com.leekcalc.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

const val TIRET = "—"

private fun decimales(x: Double, n: Int): String = String.format(Locale.FRANCE, "%.${n}f", x)

/** K, M, B, puis a, b, … z, aa, ab, … comme dans le jeu. */
private fun suffixe(rang: Int): String = when (rang) {
    0 -> ""
    1 -> "K"
    2 -> "M"
    3 -> "B"
    else -> {
        val i = rang - 4
        if (i < 26) "${'a' + i}" else "${'a' + i / 26 - 1}${'a' + i % 26}"
    }
}

/** 85 283 → « 85,3K » */
fun formaterGrandNombre(x: Double?): String {
    if (x == null || !x.isFinite()) return TIRET
    var valeur = x
    var rang = 0
    // 999,95 s'arrondirait à « 1000,0 » : on passe à l'unité suivante avant.
    while (valeur >= 999.95) {
        valeur /= 1000
        rang++
    }
    return decimales(valeur, 1) + suffixe(rang)
}

fun formaterCadence(x: Double): String {
    if (!x.isFinite() || x <= 0) return TIRET
    if (x >= 1) return "${formaterGrandNombre(x)} par s"
    val t = 1 / x
    return when {
        !t.isFinite() -> TIRET
        t < 60 -> "1 toutes les ${decimales(t, 1)} s"
        t < 3_600 -> "1 toutes les ${decimales(t / 60, 1)} min"
        t < 86_400 -> "1 toutes les ${decimales(t / 3_600, 1)} h"
        else -> "1 toutes les ${formaterGrandNombre(t / 86_400)} j"
    }
}

/** Débit de poireaux, deux décimales tant que le nombre reste petit. */
fun formaterDebit(x: Double): String = when {
    !x.isFinite() || x <= 0 -> TIRET
    x < 0.01 -> "< 0,01"
    x < 1_000 -> decimales(x, 2)
    else -> formaterGrandNombre(x)
}

/** Nombre entier (usines nécessaires). */
fun formaterEntier(x: Double?): String = when {
    x == null || !x.isFinite() -> TIRET
    x < 10_000 -> x.toLong().toString()
    else -> formaterGrandNombre(x)
}

/** Au-delà de « j », les lettres « k » et « m » se confondraient avec K et M à la saisie. */
private const val RANG_SAISIE_MAX = 13

/** Texte d'un champ de saisie : valeur exacte, jamais de notation scientifique. Unité du jeu à partir de B. */
fun formaterSaisie(x: Double): String {
    if (!x.isFinite()) return "0"
    val exact = BigDecimal(x.toString())
    val rang = (exact.precision() - exact.scale() - 1) / 3
    val unite = if (rang in 3..RANG_SAISIE_MAX) rang else 0
    return exact.movePointLeft(3 * unite).stripTrailingZeros().toPlainString().replace('.', ',') + suffixe(unite)
}

/**
 * Rang d'une unité saisie, `null` si elle est inconnue. La casse ne compte que pour B (milliard)
 * et b (après a) ; k et m valent K et M.
 */
private fun rangUnite(unite: String): Int? = when {
    unite.isEmpty() -> 0
    unite.equals("K", ignoreCase = true) -> 1
    unite.equals("M", ignoreCase = true) -> 2
    unite == "B" -> 3
    else -> unite.lowercase(Locale.ROOT)
        .takeIf { u -> u.all { it in 'a'..'z' } }
        ?.fold(0) { n, c -> n * 26 + (c - 'a' + 1) }
        ?.plus(3)
}

private val SAISIE = Regex("""(\d{1,45}(?:\.\d{0,20})?|\.\d{1,20})([A-Za-z]{0,2})""")

/**
 * Accepte la virgule, le point et les unités du jeu (« 2,5K », « 1,2a »).
 * Renvoie `null` si le texte n'est pas un nombre positif simple.
 */
fun lireSaisie(texte: String): Double? {
    val propre = texte.filterNot { it.isWhitespace() }.replace(',', '.')
    val (nombre, unite) = SAISIE.matchEntire(propre)?.destructured ?: return null
    val rang = rangUnite(unite) ?: return null
    return BigDecimal(nombre).movePointRight(3 * rang).toDouble().takeIf { it.isFinite() }
}

/** Boutons − et + des champs : le pas suit l'ordre de grandeur de la vitesse (0,1 au minimum). */
fun ajusterVitesse(x: Double, sens: Int): Double {
    val exact = BigDecimal(x.toString())
    val pas = BigDecimal.ONE.scaleByPowerOfTen((exact.precision() - exact.scale() - 2).coerceAtLeast(-1))
    return (exact + pas * BigDecimal(sens))
        .setScale(6, RoundingMode.HALF_UP).toDouble().coerceAtLeast(0.0)
}
