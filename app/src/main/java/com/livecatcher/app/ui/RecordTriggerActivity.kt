package com.livecatcher.app.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.Log
import com.livecatcher.app.service.ScreenRecordService

/**
 * Activity invisibile (tema trasparente, vedi styles) che:
 * 1. Rilancia l'app del creator sulla diretta (tramite il PendingIntent originale della notifica)
 * 2. Chiede all'utente il permesso di sistema per la registrazione schermo
 * 3. Passa il risultato al ScreenRecordService, che fa partire la cattura
 *
 * Il permesso di registrazione schermo va richiesto da Android a ogni nuova sessione:
 * è una protezione di sistema che non è possibile bypassare.
 */
class RecordTriggerActivity : Activity() {

    private lateinit var creatorName: String
    private lateinit var sourcePackage: String
    private var contentIntent: PendingIntent? = null

    companion object {
        const val EXTRA_CREATOR_NAME = "extra_creator_name"
        const val EXTRA_SOURCE_PACKAGE = "extra_source_package"
        const val EXTRA_CONTENT_INTENT = "extra_content_intent"
        private const val REQ_SCREEN_CAPTURE = 4242
        private const val TAG = "RecordTrigger"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        creatorName = intent.getStringExtra(EXTRA_CREATOR_NAME).orEmpty()
        sourcePackage = intent.getStringExtra(EXTRA_SOURCE_PACKAGE).orEmpty()
        contentIntent = intent.getParcelableExtra(EXTRA_CONTENT_INTENT)

        // 1) Apre l'app sulla diretta specifica, se abbiamo il PendingIntent originale
        try {
            contentIntent?.send()
        } catch (e: PendingIntent.CanceledException) {
            Log.w(TAG, "Impossibile aprire l'app automaticamente, l'utente dovrà aprirla manualmente")
        }

        // 2) Chiede il permesso di registrazione schermo
        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(
            projectionManager.createScreenCaptureIntent(),
            REQ_SCREEN_CAPTURE
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQ_SCREEN_CAPTURE && resultCode == RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenRecordService::class.java).apply {
                putExtra(ScreenRecordService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenRecordService.EXTRA_RESULT_DATA, data)
                putExtra(ScreenRecordService.EXTRA_CREATOR_NAME, creatorName)
            }
            startForegroundService(serviceIntent)
        } else {
            Log.w(TAG, "Permesso di registrazione schermo negato dall'utente")
        }

        // L'activity ha finito il suo compito, si chiude subito
        finish()
    }
}
