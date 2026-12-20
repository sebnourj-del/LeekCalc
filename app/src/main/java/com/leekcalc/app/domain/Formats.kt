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

/** Texte d'un champ de saisie : jamais de notation scientifique. */
fun formaterSaisie(x: Double): String =
    if (!x.isFinite()) "0"
    else BigDecimal(x.toString()).stripTrailingZeros().toPlainString().replace('.', ',')

/** Accepte la virgule et le point. Renvoie `null` si le texte n'est pas un nombre positif simple. */
fun lireSaisie(texte: String): Double? {
    val propre = texte.filterNot { it.isWhitespace() }.replace(',', '.')
    if (!Regex("""\d{1,15}(\.\d{0,20})?|\.\d{1,20}""").matches(propre)) return null
    return propre.toDoubleOrNull()
}

/** Boutons − et + des champs : le pas suit l'ordre de grandeur de la vitesse. */
fun ajusterVitesse(x: Double, sens: Int): Double {
    val pas = when {
        x < 10 -> "0.1"
        x < 100 -> "1"
        x < 1_000 -> "10"
        else -> "100"
    }
    return (BigDecimal(x.toString()) + BigDecimal(pas) * BigDecimal(sens))
        .setScale(6, RoundingMode.HALF_UP).toDouble().coerceAtLeast(0.0)
}
