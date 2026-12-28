package com.leekcalc.app

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import com.leekcalc.app.data.Depot
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.data.Onglet
import com.leekcalc.app.domain.Recette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DepotTest {
    @get:Rule val dossier = TemporaryFolder()

    // Stockage Okio : le stockage par fichier de DataStore ne sait pas toujours remplacer un fichier sous Windows.
    private suspend fun avecDepot(fichier: File, bloc: suspend (Depot) -> Unit) {
        val travail = Job()
        bloc(Depot(
            PreferenceDataStoreFactory.create(
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { fichier.toOkioPath() },
                scope = CoroutineScope(Dispatchers.IO + travail),
            ),
        ))
        travail.cancelAndJoin()
    }

    @Test fun `les saisies survivent a un redemarrage`() = runBlocking {
        val fichier = File(dossier.root, "t.preferences_pb")
        lateinit var attendu: EtatJeu
        avecDepot(fichier) { depot ->
            assertEquals(EtatJeu(), depot.etat.first())
            depot.modifier {
                it.copy(
                    champs = it.champs.toMutableList().apply { this[2] = 120.5 },
                    niveaux = it.niveaux + (Recette.KIT to 9),
                    nombres = it.nombres + (Recette.PAIN to 3),
                    vitesses = it.vitesses + (Recette.KIT to 0.00000006),
                    chaineChoisie = Recette.QUANTIQUE, reutiliserSousProduits = false, onglet = Onglet.PLAN,
                    bulleAGauche = false, bulleHauteur = 0.7f, accueilVu = true,
                )
            }
            attendu = depot.etat.first()
        }
        assertEquals(120.5, attendu.champs[2], 0.0)
        assertEquals(false, attendu.reutiliserSousProduits)
        avecDepot(fichier) { assertEquals(attendu, it.etat.first()) }
    }

    @Test fun `des appuis simultanes sont tous comptes`() = runBlocking {
        avecDepot(File(dossier.root, "u.preferences_pb")) { depot ->
            List(50) {
                launch(Dispatchers.Default) {
                    depot.modifier { e -> e.copy(niveaux = e.niveaux + (Recette.STEAK to e.niveaux.getValue(Recette.STEAK) + 1)) }
                }
            }.joinAll()
            assertEquals(51, depot.etat.first().niveaux[Recette.STEAK])
        }
    }
}
