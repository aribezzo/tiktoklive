package com.livecatcher.app.data

/**
 * Rappresenta un creator monitorato.
 * [platform] serve per capire su quale app cercare la notifica di "live".
 */
data class Creator(
    val username: String,
    val platform: Platform = Platform.BOTH
)

enum class Platform(val displayName: String) {
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    BOTH("TikTok + Instagram")
}

/**
 * Rappresenta una registrazione salvata nella libreria.
 */
data class SavedRecording(
    val filePath: String,
    val creatorUsername: String,
    val timestampMillis: Long,
    val durationMillis: Long = 0L,
    val thumbnailPath: String? = null
)
