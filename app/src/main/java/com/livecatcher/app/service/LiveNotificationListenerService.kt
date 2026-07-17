package com.livecatcher.app.service

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.livecatcher.app.LiveCatcherApp
import com.livecatcher.app.ui.RecordTriggerActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Ascolta le notifiche di sistema e riconosce quelle di TikTok/Instagram
 * che annunciano che un utente è andato in diretta.
 *
 * Non legge nient'altro: solo pacchetto sorgente + testo della notifica,
 * per fare matching con la lista dei creator monitorati.
 */
class LiveNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "LiveListener"
        private const val PKG_TIKTOK = "com.zhiliaoapp.musically"
        private const val PKG_INSTAGRAM = "com.instagram.android"

        // Parole chiave tipiche delle notifiche di "diretta iniziata"
        private val LIVE_KEYWORDS = listOf(
            "è in diretta", "is live", "sta trasmettendo", "started a live",
            "ha iniziato una diretta", "live now"
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg != PKG_TIKTOK && pkg != PKG_INSTAGRAM) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = "$title $text".lowercase()

        val looksLikeLive = LIVE_KEYWORDS.any { combined.contains(it) }
        if (!looksLikeLive) return

        val app = applicationContext as LiveCatcherApp

        val matchedCreator = runBlocking {
            val creators = app.repository.creatorsFlow.first()
            creators.firstOrNull { creator ->
                combined.contains(creator.username.lowercase())
            }
        } ?: return

        Log.i(TAG, "Diretta rilevata per ${matchedCreator.username} su $pkg")

        // Avvia l'activity trigger, che si occupa di:
        // 1) aprire l'app giusta sulla diretta (tramite il contentIntent della notifica)
        // 2) chiedere il permesso di registrazione schermo (se non già concesso in sessione)
        // 3) avviare il ScreenRecordService
        val triggerIntent = Intent(applicationContext, RecordTriggerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(RecordTriggerActivity.EXTRA_CREATOR_NAME, matchedCreator.username)
            putExtra(RecordTriggerActivity.EXTRA_SOURCE_PACKAGE, pkg)
            // il contentIntent originale ci permette di aprire l'app direttamente sulla diretta
            putExtra(RecordTriggerActivity.EXTRA_CONTENT_INTENT, sbn.notification.contentIntent)
        }
        startActivity(triggerIntent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Non serve gestire la rimozione per il nostro caso d'uso
    }
}
