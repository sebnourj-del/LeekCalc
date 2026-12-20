package com.leekcalc.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.leekcalc.app.data.Depot
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.overlay.BulleService
import kotlinx.coroutines.launch

private enum class Ecran { PRINCIPAL, AUTORISATION, REGLAGES }

class MainActivity : ComponentActivity() {
    private val depot by lazy { Depot(this) }
    private var superposition by mutableStateOf(false)
    private var notifications by mutableStateOf(false)

    private val demandeNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verifierAutorisations() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barres = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barres, barres)
        verifierAutorisations()
        setContent {
            LeekCalcTheme {
                val etat by depot.etat.collectAsStateWithLifecycle(initialValue = null)
                val bulleActive by BulleService.active.collectAsStateWithLifecycle()
                etat?.let { Application(it, bulleActive) }
            }
        }
    }

    // Au retour des réglages Android, l'autorisation a pu changer.
    override fun onResume() {
        super.onResume()
        verifierAutorisations()
    }

    private fun verifierAutorisations() {
        superposition = Settings.canDrawOverlays(this)
        notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun modifierEtat(f: (EtatJeu) -> EtatJeu) {
        lifecycleScope.launch { depot.modifier(f) }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Application(etat: EtatJeu, bulleActive: Boolean) {
        var ecran by rememberSaveable {
            mutableStateOf(if (etat.accueilVu) Ecran.PRINCIPAL else Ecran.AUTORISATION)
        }
        fun revenir() {
            if (ecran == Ecran.AUTORISATION) modifierEtat { it.copy(accueilVu = true) }
            ecran = Ecran.PRINCIPAL
        }
        BackHandler(enabled = ecran != Ecran.PRINCIPAL) { revenir() }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (ecran == Ecran.REGLAGES) "Réglages avancés" else "Leek Calc") },
                    actions = {
                        when (ecran) {
                            Ecran.PRINCIPAL -> TextButton(onClick = { ecran = Ecran.REGLAGES }) { Text("Réglages") }
                            Ecran.REGLAGES -> TextButton(onClick = ::revenir) { Text("Fermer") }
                            Ecran.AUTORISATION -> Unit
                        }
                    },
                )
            },
        ) { marges ->
            val zone = Modifier.padding(marges)
            when (ecran) {
                Ecran.AUTORISATION -> EcranAutorisation(
                    superpositionAccordee = superposition,
                    notificationsAccordees = notifications,
                    onSuperposition = ::ouvrirReglagesSuperposition,
                    onNotifications = ::demanderNotifications,
                    onContinuer = ::revenir,
                    modifier = zone,
                )
                Ecran.REGLAGES -> EcranReglages(etat, zone, ::modifierEtat)
                Ecran.PRINCIPAL -> Column(zone.imePadding()) {
                    Button(
                        onClick = {
                            when {
                                bulleActive -> BulleService.arreter(this@MainActivity)
                                superposition -> BulleService.lancer(this@MainActivity)
                                else -> ecran = Ecran.AUTORISATION
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            if (bulleActive) "Arrêter la bulle" else "Lancer la bulle",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    ContenuOnglets(etat, Modifier.weight(1f), ::modifierEtat)
                }
            }
        }
    }

    private fun ouvrirReglagesSuperposition() {
        val page = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri())
        try {
            startActivity(page)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
        }
    }

    private fun demanderNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            demandeNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
