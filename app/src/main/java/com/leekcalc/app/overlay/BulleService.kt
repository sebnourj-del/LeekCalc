package com.leekcalc.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.leekcalc.app.R
import com.leekcalc.app.data.Depot
import com.leekcalc.app.data.EtatJeu
import com.leekcalc.app.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Service de premier plan qui affiche la bulle. Il sert aussi de « propriétaire » à Compose. */
class BulleService : LifecycleService(), ViewModelStoreOwner, SavedStateRegistryOwner {
    private val controleurEtat = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = controleurEtat.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    private lateinit var depot: Depot
    private lateinit var bulle: FenetreBulle
    private lateinit var panneau: FenetrePanneau
    private var etat: EtatJeu? = null

    override fun onCreate() {
        controleurEtat.performRestore(null)
        super.onCreate()
        depot = Depot(this)
        val contexte = contexteFlottant()
        val gestionnaire = contexte.getSystemService(WindowManager::class.java)
        bulle = FenetreBulle(
            contexte, gestionnaire,
            onOuvrir = ::deplier,
            onFermer = ::stopSelf,
            onPosition = { aGauche, hauteur ->
                modifierEtat { it.copy(bulleAGauche = aGauche, bulleHauteur = hauteur) }
            },
        )
        panneau = FenetrePanneau(this, contexte, gestionnaire, depot, ::modifierEtat, ::replier)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (!passerAuPremierPlan() || intent?.action == ACTION_ARRETER || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!_active.value) {
            _active.value = true
            lifecycleScope.launch { depot.etat.collect(::appliquer) }
        }
        return START_STICKY
    }

    private fun appliquer(nouveau: EtatJeu) {
        val ancien = etat
        etat = nouveau
        bulle.regler(nouveau.opaciteBulle, nouveau.bulleAGauche, nouveau.bulleHauteur)
        if (ancien == null) afficherSansPlanter(bulle::afficher)
        else if (ancien.taillePanneau != nouveau.taillePanneau) panneau.redimensionner(nouveau.taillePanneau)
    }

    private fun deplier() = afficherSansPlanter {
        panneau.ouvrir(etat?.taillePanneau ?: return@afficherSansPlanter)
        bulle.masquer()
    }

    private fun replier() = afficherSansPlanter {
        panneau.fermer()
        bulle.afficher()
    }

    /** L'autorisation peut être retirée pendant que la bulle tourne. */
    private fun afficherSansPlanter(action: () -> Unit) {
        try {
            action()
        } catch (e: WindowManager.BadTokenException) {
            Log.w("LeekCalc", "Affichage par-dessus les applis refusé", e)
            stopSelf()
        }
    }

    private fun modifierEtat(f: (EtatJeu) -> EtatJeu) {
        lifecycleScope.launch { depot.modifier(f) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        bulle.replacer()
        etat?.let { panneau.redimensionner(it.taillePanneau) }
    }

    override fun onDestroy() {
        panneau.fermer()
        bulle.masquer()
        viewModelStore.clear()
        _active.value = false
        super.onDestroy()
    }

    private fun passerAuPremierPlan(): Boolean {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        return try {
            ServiceCompat.startForeground(this, ID_NOTIFICATION, notification(), type)
            true
        } catch (e: IllegalStateException) {
            // Android peut refuser quand il relance lui-même le service en arrière-plan.
            Log.w("LeekCalc", "Démarrage au premier plan refusé", e)
            false
        }
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL, "Bulle active", NotificationManager.IMPORTANCE_LOW),
        )
        val ouvrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val arreter = PendingIntent.getService(
            this, 1, Intent(this, BulleService::class.java).setAction(ACTION_ARRETER),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Leek Calc est actif")
            .setContentIntent(ouvrir)
            .setOngoing(true)
            .addAction(0, "Arrêter", arreter)
            .build()
    }

    companion object {
        private const val CANAL = "bulle"
        private const val ID_NOTIFICATION = 1
        internal const val ACTION_ARRETER = "com.leekcalc.app.ARRETER"

        private val _active = MutableStateFlow(false)
        val active: StateFlow<Boolean> = _active.asStateFlow()

        fun lancer(contexte: Context) =
            ContextCompat.startForegroundService(contexte, Intent(contexte, BulleService::class.java))

        fun arreter(contexte: Context) {
            contexte.stopService(Intent(contexte, BulleService::class.java))
        }
    }
}
