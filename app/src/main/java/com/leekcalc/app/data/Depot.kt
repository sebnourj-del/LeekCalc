package com.leekcalc.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.leekcalc.app.domain.NIVEAU_MAX
import com.leekcalc.app.domain.NOMBRE_MAX
import com.leekcalc.app.domain.Recette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(
    name = "leek_calc",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** Source unique de l'état, partagée par l'appli et la bulle (même processus). */
class Depot(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.dataStore)

    val etat: Flow<EtatJeu> = store.data.map { it.versEtat() }.distinctUntilChanged()

    /** Lecture et écriture atomiques : deux appuis rapides sur + comptent bien pour deux. */
    suspend fun modifier(transformation: (EtatJeu) -> EtatJeu) {
        store.edit { it.ecrire(transformation(it.versEtat())) }
    }
}

private fun cleChamp(i: Int) = doublePreferencesKey("champ_${i + 1}")
private fun cleNiveau(r: Recette) = intPreferencesKey("niveau_${r.name}")
private fun cleNombre(r: Recette) = intPreferencesKey("nombre_${r.name}")
private fun cleVitesse(r: Recette) = doublePreferencesKey("vitesse_${r.name}")
private fun cleAffichee(r: Recette) = doublePreferencesKey("vitesse_affichee_${r.name}")
private fun cleNiveauAffichage(r: Recette) = intPreferencesKey("niveau_affichage_${r.name}")
private fun cleMultValeur(r: Recette) = doublePreferencesKey("mult_valeur_${r.name}")
private fun cleRaffinage(r: Recette) = doublePreferencesKey("raffinage_${r.name}")
private val CLE_MULT_VITESSE = doublePreferencesKey("mult_vitesse")
private val CLE_BONUS_MONDE = doublePreferencesKey("bonus_monde")
private val CLE_MULT_POIREAU = doublePreferencesKey("mult_poireau")
private val CLE_CHAINE = stringPreferencesKey("chaine")
private val CLE_SOUS_PRODUITS = booleanPreferencesKey("reutiliser_sous_produits")
private val CLE_ONGLET = stringPreferencesKey("onglet")
private val CLE_OPACITE = floatPreferencesKey("opacite_bulle")
private val CLE_TAILLE = stringPreferencesKey("taille_panneau")
private val CLE_GAUCHE = booleanPreferencesKey("bulle_a_gauche")
private val CLE_HAUTEUR = floatPreferencesKey("bulle_hauteur")
private val CLE_ACCUEIL = booleanPreferencesKey("accueil_vu")

private fun Preferences.versEtat(): EtatJeu {
    val d = EtatJeu()
    return EtatJeu(
        champs = d.champs.mapIndexed { i, defaut -> this[cleChamp(i)] ?: defaut },
        niveaux = d.niveaux.mapValues { (r, defaut) -> this[cleNiveau(r)] ?: defaut },
        nombres = d.nombres.mapValues { (r, defaut) -> this[cleNombre(r)] ?: defaut },
        vitesses = d.vitesses.mapValues { (r, defaut) -> this[cleVitesse(r)] ?: defaut },
        vitessesAffichees = Recette.entries.mapNotNull { r -> this[cleAffichee(r)]?.let { r to it } }.toMap(),
        niveauxAffichage = Recette.entries.mapNotNull { r -> this[cleNiveauAffichage(r)]?.let { r to it } }.toMap(),
        multiplicateurVitesse = this[CLE_MULT_VITESSE] ?: d.multiplicateurVitesse,
        bonusMonde = this[CLE_BONUS_MONDE] ?: d.bonusMonde,
        multPoireau = this[CLE_MULT_POIREAU] ?: d.multPoireau,
        multValeur = d.multValeur.mapValues { (r, defaut) -> this[cleMultValeur(r)] ?: defaut },
        raffinage = d.raffinage.mapValues { (r, defaut) -> this[cleRaffinage(r)] ?: defaut },
        chaineChoisie = Recette.entries.find { it.name == this[CLE_CHAINE] },
        reutiliserSousProduits = this[CLE_SOUS_PRODUITS] ?: d.reutiliserSousProduits,
        onglet = Onglet.entries.find { it.name == this[CLE_ONGLET] } ?: d.onglet,
        opaciteBulle = this[CLE_OPACITE] ?: d.opaciteBulle,
        taillePanneau = TaillePanneau.entries.find { it.name == this[CLE_TAILLE] } ?: d.taillePanneau,
        bulleAGauche = this[CLE_GAUCHE] ?: d.bulleAGauche,
        bulleHauteur = this[CLE_HAUTEUR] ?: d.bulleHauteur,
        accueilVu = this[CLE_ACCUEIL] ?: d.accueilVu,
    )
}

private fun MutablePreferences.ecrire(e: EtatJeu) {
    e.champs.forEachIndexed { i, v -> this[cleChamp(i)] = v.coerceAtLeast(0.0) }
    e.niveaux.forEach { (r, v) -> this[cleNiveau(r)] = v.coerceIn(1, NIVEAU_MAX) }
    e.nombres.forEach { (r, v) -> this[cleNombre(r)] = v.coerceIn(0, NOMBRE_MAX) }
    e.vitesses.forEach { (r, v) -> this[cleVitesse(r)] = v }
    Recette.entries.forEach { r ->
        val v = e.vitessesAffichees[r]
        if (v == null) {
            remove(cleAffichee(r)); remove(cleNiveauAffichage(r))
        } else {
            this[cleAffichee(r)] = v
            this[cleNiveauAffichage(r)] = (e.niveauxAffichage[r] ?: e.niveaux.getValue(r)).coerceIn(1, NIVEAU_MAX)
        }
    }
    this[CLE_MULT_VITESSE] = e.multiplicateurVitesse
    this[CLE_BONUS_MONDE] = e.bonusMonde
    this[CLE_MULT_POIREAU] = e.multPoireau
    e.multValeur.forEach { (r, v) -> this[cleMultValeur(r)] = v }
    e.raffinage.forEach { (r, v) -> this[cleRaffinage(r)] = v }
    if (e.chaineChoisie == null) remove(CLE_CHAINE) else this[CLE_CHAINE] = e.chaineChoisie.name
    this[CLE_SOUS_PRODUITS] = e.reutiliserSousProduits
    this[CLE_ONGLET] = e.onglet.name
    this[CLE_OPACITE] = e.opaciteBulle
    this[CLE_TAILLE] = e.taillePanneau.name
    this[CLE_GAUCHE] = e.bulleAGauche
    this[CLE_HAUTEUR] = e.bulleHauteur
    this[CLE_ACCUEIL] = e.accueilVu
}
