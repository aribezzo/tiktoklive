package com.livecatcher.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.livecatcher.app.LiveCatcherApp
import com.livecatcher.app.MainActivity
import com.livecatcher.app.R
import java.io.File

/**
 * Servizio in foreground che gestisce l'intero ciclo di registrazione:
 * - crea il MediaProjection dal risultato ottenuto in RecordTriggerActivity
 * - configura MediaRecorder per salvare in mp4 nella cartella dell'app
 * - abbassa volume multimediale e luminosità durante la cattura
 * - ripristina tutto al termine
 */
class ScreenRecordService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var previousVolume: Int = 0
    private var previousBrightnessMode: Int = Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    private var previousBrightness: Int = 128

    private var outputFilePath: String? = null

    companion object {
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_CREATOR_NAME = "extra_creator_name"
        const val ACTION_STOP = "com.livecatcher.app.action.STOP_RECORDING"
        private const val NOTIF_ID = 9001
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRecording()
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, android.app.Activity.RESULT_CANCELED)
            ?: return START_NOT_STICKY
        val resultData: Intent = intent.getParcelableExtra(EXTRA_RESULT_DATA) ?: return START_NOT_STICKY
        val creatorName = intent.getStringExtra(EXTRA_CREATOR_NAME) ?: "creator"

        startForeground(NOTIF_ID, buildNotification())
        startRecording(resultCode, resultData, creatorName)

        return START_NOT_STICKY
    }

    private fun startRecording(resultCode: Int, resultData: Intent, creatorName: String) {
        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = projectionManager.getMediaProjection(resultCode, resultData)

        val metrics = DisplayMetrics()
        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)

        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val recordingsDir = (applicationContext as LiveCatcherApp).repository.recordingsDir()
        val timestamp = System.currentTimeMillis()
        val safeName = creatorName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outputFile = File(recordingsDir, "${safeName}_$timestamp.mp4")
        outputFilePath = outputFile.absolutePath

        mediaRecorder = MediaRecorder().apply {
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            setVideoSize(width, height)
            setVideoEncodingBitRate(8_000_000) // ~8 Mbps per qualità HD
            setVideoFrameRate(30)
            setOutputFile(outputFile.absolutePath)
            prepare()
        }

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "LiveCatcherCapture",
            width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            mediaRecorder!!.surface,
            null, null
        )

        mediaRecorder?.start()

        acquireWakeLock()
        lowerVolumeAndBrightness()
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
            "LiveCatcher::RecordingWakeLock"
        ).apply { acquire(6 * 60 * 60 * 1000L) } // max 6 ore di sicurezza
    }

    private fun lowerVolumeAndBrightness() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        previousVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)

        // La luminosità di sistema richiede il permesso WRITE_SETTINGS,
        // concesso manualmente dall'utente in precedenza (Settings.System.canWrite)
        if (Settings.System.canWrite(this)) {
            previousBrightnessMode = Settings.System.getInt(
                contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            )
            previousBrightness = Settings.System.getInt(
                contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128
            )
            Settings.System.putInt(
                contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 1)
        }
    }

    private fun restoreVolumeAndBrightness() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, previousVolume, 0)

        if (Settings.System.canWrite(this)) {
            Settings.System.putInt(
                contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, previousBrightnessMode
            )
            Settings.System.putInt(
                contentResolver, Settings.System.SCREEN_BRIGHTNESS, previousBrightness
            )
        }
    }

    private fun stopRecording() {
        try {
            mediaRecorder?.stop()
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (e: Exception) {
            // stop() può lanciare eccezione se la registrazione è troppo corta; ignoriamo
        }
        mediaRecorder = null

        virtualDisplay?.release()
        virtualDisplay = null

        mediaProjection?.stop()
        mediaProjection = null

        restoreVolumeAndBrightness()

        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, LiveCatcherApp.CHANNEL_RECORDING)
            .setContentTitle(getString(R.string.recording_notification_title))
            .setContentText(getString(R.string.recording_notification_text))
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_media_pause, "Ferma", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecording()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
