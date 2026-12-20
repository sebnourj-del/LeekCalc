package com.leekcalc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EcranAutorisation(
    superpositionAccordee: Boolean,
    notificationsAccordees: Boolean,
    onSuperposition: () -> Unit,
    onNotifications: () -> Unit,
    onContinuer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text("Bienvenue dans Leek Calc", style = MaterialTheme.typography.headlineMedium)
        Text(
            "La bulle s'affiche par-dessus Leek Factory Tycoon. Elle ne lit pas l'écran du jeu : " +
                "elle calcule seulement avec ce que tu saisis, et tout reste sur ton téléphone.",
        )
        Carte {
            Text("1. Afficher par-dessus les autres applications", fontWeight = FontWeight.Bold)
            Text(
                if (superpositionAccordee) "C'est autorisé."
                else "Sans cette autorisation, Android empêche la bulle d'apparaître. " +
                    "Dans la liste, choisis Leek Calc puis active l'option.",
            )
            if (!superpositionAccordee) {
                Button(onSuperposition, Modifier.fillMaxWidth()) { Text("Ouvrir les réglages") }
            }
        }
        Carte {
            Text("2. Notifications", fontWeight = FontWeight.Bold)
            Text(
                if (notificationsAccordees) "C'est autorisé."
                else "Android affiche une notification tant que la bulle est active. " +
                    "Elle contient le bouton Arrêter.",
            )
            if (!notificationsAccordees) {
                OutlinedButton(onNotifications, Modifier.fillMaxWidth()) { Text("Autoriser les notifications") }
            }
        }
        if (superpositionAccordee) {
            Button(onContinuer, Modifier.fillMaxWidth()) { Text("Continuer") }
        } else {
            TextButton(onContinuer, Modifier.fillMaxWidth()) { Text("Plus tard, utiliser sans la bulle") }
        }
    }
}
