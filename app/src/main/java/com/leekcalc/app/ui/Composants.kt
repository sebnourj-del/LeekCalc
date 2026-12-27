package com.leekcalc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leekcalc.app.domain.formaterSaisie
import com.leekcalc.app.domain.lireSaisie

/**
 * Appelé quand un champ de saisie prend ou perd le focus. La bulle s'en sert pour
 * autoriser le clavier, puis rendre la main au jeu. Sans effet dans l'appli principale.
 */
val LocalSaisieActive = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
fun BoutonRond(symbole: String, description: String, actif: Boolean = true, onClick: () -> Unit) {
    val couleurs = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(couleurs.surfaceVariant)
            .clickable(enabled = actif, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Text(
            symbole,
            style = MaterialTheme.typography.titleLarge,
            color = if (actif) couleurs.primary else couleurs.outline,
        )
    }
}

/** Nombre décimal. Tant que le texte n'est pas valide, la dernière bonne valeur est gardée. */
@Composable
fun ChampNombre(
    valeur: Double,
    description: String,
    modifier: Modifier = Modifier,
    zeroAutorise: Boolean = true,
    avecUnites: Boolean = false,
    onValeur: (Double) -> Unit,
) = ChampSaisie(
    affiche = formaterSaisie(valeur),
    description = description,
    modifier = modifier,
    avecUnites = avecUnites,
    lire = { texte ->
        (if (texte.isBlank()) 0.0 else lireSaisie(texte))?.takeIf { zeroAutorise || it > 0 }?.let(::Lu)
    },
) { it?.let(onValeur) }

/** Nombre décimal facultatif : vider le champ donne `null`. */
@Composable
fun ChampNombreOptionnel(
    valeur: Double?,
    description: String,
    modifier: Modifier = Modifier,
    indication: String = "vide",
    onValeur: (Double?) -> Unit,
) = ChampSaisie(
    affiche = valeur?.let(::formaterSaisie) ?: "",
    description = description,
    modifier = modifier,
    indication = indication,
    avecUnites = true,
    lire = { texte -> if (texte.isBlank()) Lu(null) else lireSaisie(texte)?.takeIf { it > 0 }?.let(::Lu) },
    onLu = onValeur,
)

/** Résultat d'une lecture valide (la valeur peut être `null` pour un champ vide autorisé). */
private class Lu(val valeur: Double?)

@Composable
private fun ChampSaisie(
    affiche: String,
    description: String,
    modifier: Modifier,
    indication: String = "",
    avecUnites: Boolean = false,
    lire: (String) -> Lu?,
    onLu: (Double?) -> Unit,
) {
    val couleurs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val clavier = LocalSoftwareKeyboardController.current
    val fenetreActive = LocalWindowInfo.current.isWindowFocused
    val signalerSaisie = LocalSaisieActive.current
    var focus by remember { mutableStateOf(false) }
    var brouillon by remember { mutableStateOf(TextFieldValue("")) }

    // Sélectionne tout au premier appui, pour retaper la valeur directement.
    LaunchedEffect(focus) {
        if (focus) brouillon = brouillon.copy(selection = TextRange(0, brouillon.text.length))
    }
    // Dans la bulle, la fenêtre ne devient active qu'après l'appui : le clavier s'ouvre alors.
    LaunchedEffect(focus, fenetreActive) {
        if (focus && fenetreActive) clavier?.show()
    }

    val invalide = focus && lire(brouillon.text) == null
    val bordure = when {
        invalide -> couleurs.error
        focus -> couleurs.primary
        else -> couleurs.outline
    }
    BasicTextField(
        value = if (focus) brouillon else TextFieldValue(affiche),
        onValueChange = { nouveau ->
            if (focus) {
                val change = nouveau.text != brouillon.text
                brouillon = nouveau
                if (change) lire(nouveau.text)?.let { onLu(it.valeur) }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = couleurs.onSurface, textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(couleurs.primary),
        // Le clavier numérique n'a pas de lettres : il en faut pour écrire « 1,2a ».
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = if (avecUnites) KeyboardType.Text else KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        decorationBox = { champ ->
            Box(contentAlignment = Alignment.Center) {
                if (!focus && affiche.isEmpty() && indication.isNotEmpty()) {
                    Text(indication, style = MaterialTheme.typography.bodyMedium, color = couleurs.outline)
                }
                champ()
            }
        },
        modifier = modifier
            .onFocusChanged {
                if (it.isFocused != focus) {
                    if (it.isFocused) brouillon = TextFieldValue(affiche)
                    focus = it.isFocused
                    signalerSaisie(it.isFocused)
                }
            }
            .border(1.dp, bordure, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .semantics { contentDescription = description },
    )
}

/** Entier avec boutons − et +. */
@Composable
fun Compteur(
    titre: String,
    valeur: Int,
    description: String,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    onAjuster: (Int) -> Unit,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            titre,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            BoutonRond("−", "Diminuer $description", valeur > min) { onAjuster(-1) }
            Text(
                valeur.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 38.dp),
            )
            BoutonRond("+", "Augmenter $description", valeur < max) { onAjuster(1) }
        }
    }
}

/** Petite carte utilisée dans toutes les listes. */
@Composable
fun Carte(modifier: Modifier = Modifier, contenu: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(10.dp),
    ) { contenu() }
}
