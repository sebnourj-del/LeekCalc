package com.leekcalc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.data.Onglet
import com.leekcalc.app.domain.EtatUsine
import com.leekcalc.app.domain.LignePlan
import com.leekcalc.app.domain.NIVEAU_MAX
import com.leekcalc.app.domain.NOMBRE_MAX
import com.leekcalc.app.domain.Recette
import com.leekcalc.app.domain.TIRET
import com.leekcalc.app.domain.ajusterVitesse
import com.leekcalc.app.domain.cadenceActuelle
import com.leekcalc.app.domain.calculerPlan
import com.leekcalc.app.domain.formaterCadence
import com.leekcalc.app.domain.formaterDebit
import com.leekcalc.app.domain.formaterEntier
import com.leekcalc.app.domain.formaterGrandNombre

typealias Modification = ((EtatJeu) -> EtatJeu) -> Unit

/** Les trois onglets, identiques dans l'appli et dans la bulle. */
@Composable
fun ContenuOnglets(etat: EtatJeu, modifier: Modifier = Modifier, modifierEtat: Modification) {
    val focusManager = LocalFocusManager.current
    Column(modifier) {
        PrimaryTabRow(selectedTabIndex = etat.onglet.ordinal, containerColor = Color.Transparent) {
            Onglet.entries.forEach { onglet ->
                Tab(
                    selected = onglet == etat.onglet,
                    onClick = {
                        focusManager.clearFocus()
                        modifierEtat { it.copy(onglet = onglet) }
                    },
                    text = { Text(onglet.titre, maxLines = 1) },
                )
            }
        }
        key(etat.onglet) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
            ) {
                when (etat.onglet) {
                    Onglet.CHAMPS -> OngletChamps(etat, modifierEtat)
                    Onglet.USINES -> OngletUsines(etat, modifierEtat)
                    Onglet.PLAN -> OngletPlan(etat, modifierEtat)
                }
            }
        }
    }
}

@Composable
private fun OngletChamps(etat: EtatJeu, modifierEtat: Modification) {
    val focusManager = LocalFocusManager.current
    Text(
        "${if (etat.totalPoireaux > 0) formaterDebit(etat.totalPoireaux) else "0"} poireaux/s",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    etat.champs.forEachIndexed { i, vitesse ->
        fun changer(f: (Double) -> Double) = modifierEtat { e ->
            e.copy(champs = e.champs.mapIndexed { j, v -> if (j == i) f(v) else v })
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "Champ ${i + 1}",
                Modifier.width(62.dp),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                softWrap = false,
            )
            BoutonRond("−", "Diminuer Champ ${i + 1}", vitesse > 0) {
                focusManager.clearFocus()
                changer { ajusterVitesse(it, -1) }
            }
            ChampNombre(
                vitesse,
                "Vitesse du Champ ${i + 1}",
                Modifier.weight(1f),
                avecUnites = true,
            ) { v -> changer { v } }
            BoutonRond("+", "Augmenter Champ ${i + 1}") {
                focusManager.clearFocus()
                changer { ajusterVitesse(it, 1) }
            }
        }
    }
    Text(
        "Tu peux écrire les unités du jeu : 2,5K, 40M, 3B, 1,2a… Attention : B majuscule vient avant a, b minuscule après.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun OngletUsines(etat: EtatJeu, modifierEtat: Modification) {
    Recette.entries.forEach { recette ->
        val usine = etat.usines.getValue(recette)
        Carte {
            Text(recette.nom, fontWeight = FontWeight.Bold)
            Text(
                "Cadence : ${formaterCadence(cadenceActuelle(usine))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Compteur("Niveau", usine.niveau, "le niveau, ${recette.nom}", 1, NIVEAU_MAX) { d ->
                    modifierEtat { e ->
                        val n = (e.niveaux.getValue(recette) + d).coerceIn(1, NIVEAU_MAX)
                        e.copy(niveaux = e.niveaux + (recette to n))
                    }
                }
                Compteur("Usines", usine.nombre, "le nombre, ${recette.nom}", 0, NOMBRE_MAX) { d ->
                    modifierEtat { e ->
                        val n = (e.nombres.getValue(recette) + d).coerceIn(0, NOMBRE_MAX)
                        e.copy(nombres = e.nombres + (recette to n))
                    }
                }
            }
            DetailsUsine(recette, usine.vitesseAffichee, modifierEtat)
        }
    }
}

/** Repliés par défaut, pour ne pas surcharger la bulle. */
@Composable
private fun DetailsUsine(recette: Recette, vitesseAffichee: Double?, modifierEtat: Modification) {
    var ouvert by remember { mutableStateOf(false) }
    TextButton(onClick = { ouvert = !ouvert }) {
        Text(if (ouvert) "Détails ▴" else "Détails ▾", style = MaterialTheme.typography.labelMedium)
    }
    if (ouvert) {
        Text(
            "Vitesse affichée dans le jeu (/s)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChampNombreOptionnel(
            vitesseAffichee,
            "Vitesse affichée dans le jeu, ${recette.nom}",
            Modifier.fillMaxWidth(),
            indication = "vide : calculée",
        ) { v -> modifierEtat { it.avecVitesseAffichee(recette, v) } }
        Text(
            "La valeur de la fiche de l'usine, multiplicateurs compris. Elle remplace le calcul " +
                "et suit tes changements de niveau.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OngletPlan(etat: EtatJeu, modifierEtat: Modification) {
    val plan = remember(etat) { calculerPlan(etat.totalPoireaux, etat.chaine, etat.usines, etat.valeurs) }
    val defilement = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(defilement),
    ) {
        Recette.entries.forEach { produit ->
            FilterChip(
                selected = produit == etat.produitChaine,
                onClick = { modifierEtat { it.copy(chaineChoisie = produit) } },
                label = { Text(produit.nomCourt, maxLines = 1) },
            )
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(etat.reutiliserSousProduits, role = Role.Switch) { actif ->
                modifierEtat { it.copy(reutiliserSousProduits = actif) }
            },
    ) {
        Column(Modifier.weight(1f)) {
            Text("Réutiliser les sous-produits", style = MaterialTheme.typography.bodyMedium)
            if (!etat.reutiliserSousProduits) {
                Text(
                    "Désactivé : ils sont comptés comme vendus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = etat.reutiliserSousProduits, onCheckedChange = null)
    }
    val gain = plan.gainParMinute
    Text(
        if (gain == null) "Gain de base : $TIRET"
        else "Gain de base : ${formaterGrandNombre(gain)} / min " +
            "(× ${formaterGrandNombre(plan.multiplicateur)} le poireau brut)",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "hors pourboires",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        plan.prochaineAction,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
            .padding(10.dp),
    )
    val ventes = plan.surplusVendu.map { (recette, debit) -> recette.nomCourt to debit } +
        listOf("Poireau" to plan.poireauxVendus).filter { it.second > 0 }
    ventes.forEach { (nom, debit) ->
        Text(
            "${if (etat.reutiliserSousProduits) "En trop, vendu" else "Sous-produit vendu"} : " +
                "${formaterCadence(debit)} $nom",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    plan.lignes.forEach { CarteLigne(it) }
}

@Composable
private fun CarteLigne(ligne: LignePlan) {
    Carte {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ligne.recette.nom, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Pastille(ligne.etat)
        }
        Detail("Cadence nécessaire", formaterCadence(ligne.productionNecessaire))
        Detail("Niveau à viser (1 usine)", ligne.niveauAViser?.toString() ?: TIRET)
        Detail("Usines à mon niveau (${ligne.usine.niveau})", formaterEntier(ligne.usinesNecessaires))
        Detail(
            "Poireaux à envoyer",
            formaterDebit(ligne.poireauxAEnvoyer).let { if (it == TIRET) it else "$it /s" },
        )
        if (ligne.poireauxRendus > 0) {
            Detail("Poireaux rendus", "${formaterDebit(ligne.poireauxRendus)} /s")
        }
    }
}

@Composable
private fun Detail(titre: String, valeur: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            titre,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(valeur, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
    }
}

@Composable
private fun Pastille(etat: EtatUsine) {
    val couleur = when (etat) {
        EtatUsine.OK -> VertOk
        EtatUsine.A_AMELIORER -> OrangeAAmeliorer
        EtatUsine.A_CONSTRUIRE -> GrisAConstruire
    }
    Text(
        etat.libelle,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF14201A),
        maxLines = 1,
        modifier = Modifier
            .background(couleur, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
