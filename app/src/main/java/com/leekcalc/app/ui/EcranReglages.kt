package com.leekcalc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.data.MULTIPLICATEUR_VITESSE_REFERENCE
import com.leekcalc.app.data.TaillePanneau
import com.leekcalc.app.domain.Recette
import kotlin.math.roundToInt

@Composable
fun EcranReglages(etat: EtatJeu, modifier: Modifier = Modifier, modifierEtat: Modification) {
    val focusManager = LocalFocusManager.current
    var confirmer by remember { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Bulle", style = MaterialTheme.typography.titleLarge)
        var opacite by remember(etat.opaciteBulle) { mutableFloatStateOf(etat.opaciteBulle) }
        Text("Opacité au repos : ${(opacite * 100).roundToInt()} %")
        Slider(
            value = opacite,
            onValueChange = { opacite = it },
            onValueChangeFinished = { modifierEtat { it.copy(opaciteBulle = opacite) } },
            valueRange = 0.3f..1f,
        )
        Text("Taille du panneau")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaillePanneau.entries.forEach { taille ->
                FilterChip(
                    selected = taille == etat.taillePanneau,
                    onClick = { modifierEtat { it.copy(taillePanneau = taille) } },
                    label = { Text(taille.nom) },
                )
            }
        }

        Text("Vitesses au niveau 1", style = MaterialTheme.typography.titleLarge)
        Text(
            "Unités par seconde pour une usine. À corriger si le jeu affiche autre chose.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Recette.entries.forEach { recette ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(recette.nom)
                ChampNombre(
                    etat.vitesses.getValue(recette),
                    "Vitesse niveau 1, ${recette.nom}",
                    Modifier.fillMaxWidth(),
                    zeroAutorise = false,
                ) { v -> modifierEtat { it.copy(vitesses = it.vitesses + (recette to v)) } }
            }
        }
        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                modifierEtat {
                    it.copy(vitesses = EtatJeu().vitesses, multiplicateurVitesse = MULTIPLICATEUR_VITESSE_REFERENCE)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Rétablir les valeurs par défaut") }

        Text("Multiplicateur de vitesse des usines", style = MaterialTheme.typography.titleMedium)
        Text(
            "Le « (x3) » affiché dans la fiche d'une usine. Les vitesses ci-dessus ont été relevées " +
                "avec x3. Sans effet sur une usine dont tu as saisi la vitesse affichée.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChampNombre(
            etat.multiplicateurVitesse,
            "Multiplicateur de vitesse des usines",
            Modifier.fillMaxWidth(),
            zeroAutorise = false,
        ) { v -> modifierEtat { it.copy(multiplicateurVitesse = v) } }

        var valeursOuvertes by remember { mutableStateOf(false) }
        Text("Multiplicateurs de valeur", style = MaterialTheme.typography.titleLarge)
        Text(
            "Prix effectif = prix de base × bonus du monde × poireau × (valeur × raffinage) du produit " +
                "et de chaque recette en amont. Sert au gain par minute.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { valeursOuvertes = !valeursOuvertes }, modifier = Modifier.fillMaxWidth()) {
            Text(if (valeursOuvertes) "Masquer les détails" else "Détails")
        }
        if (valeursOuvertes) {
            LigneMultiplicateur("Bonus du monde", etat.bonusMonde) { v -> modifierEtat { it.copy(bonusMonde = v) } }
            LigneMultiplicateur("Poireau", etat.multPoireau) { v -> modifierEtat { it.copy(multPoireau = v) } }
            Recette.entries.forEach { recette ->
                Text(recette.nom)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChampNombre(
                        etat.multValeur.getValue(recette),
                        "Valeur, ${recette.nom}",
                        Modifier.weight(1f),
                        zeroAutorise = false,
                    ) { v -> modifierEtat { it.copy(multValeur = it.multValeur + (recette to v)) } }
                    ChampNombre(
                        etat.raffinage.getValue(recette),
                        "Raffinage, ${recette.nom}",
                        Modifier.weight(1f),
                        zeroAutorise = false,
                    ) { v -> modifierEtat { it.copy(raffinage = it.raffinage + (recette to v)) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("valeur", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("raffinage", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    val d = EtatJeu()
                    modifierEtat {
                        it.copy(
                            bonusMonde = d.bonusMonde, multPoireau = d.multPoireau,
                            multValeur = d.multValeur, raffinage = d.raffinage,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Rétablir les multiplicateurs de valeur") }
        }

        Text("Données", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = { confirmer = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Réinitialiser toutes les données")
        }
    }
    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Tout réinitialiser ?") },
            text = { Text("Tes champs, tes usines et tes réglages reprendront leurs valeurs de départ.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    focusManager.clearFocus()
                    modifierEtat { EtatJeu(accueilVu = true) }
                }) { Text("Réinitialiser") }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun LigneMultiplicateur(titre: String, valeur: Double, onValeur: (Double) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titre, Modifier.weight(1f))
        ChampNombre(valeur, titre, Modifier.width(120.dp), zeroAutorise = false, onValeur = onValeur)
    }
}
