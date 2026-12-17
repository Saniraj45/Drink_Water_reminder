package com.example.reminder

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.RingtoneMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

object RingtonePlayer {

    const val REMINDER_DISPLAY_SENTENCE =
        "Hey there! \uD83D\uDCA7 Drink some water. Stay hydrated and keep smiling!"
    const val REMINDER_SPOKEN_SENTENCE =
        "Hey there! Drink some water. Stay hydrated and keep smiling!"

    private const val DIR_NAME = "ringtones"
    private const val CHIME_FILE_NAME = "water_drop_chime.wav"
    private const val VOICE_TEMP_FILE_NAME = "voice_temp.wav"
    private const val COMBINED_FILE_NAME = "hydrodrop_reminder_ringtone.wav"

    private val synthesisMutex = Mutex()
    private val playerLock = Any()

    @Volatile
    private var activePlayer: MediaPlayer? = null

    fun getRingtoneDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun getChimeFile(context: Context): File =
        File(getRingtoneDir(context), CHIME_FILE_NAME)

    fun getCombinedRingtoneFile(context: Context): File =
        File(getRingtoneDir(context), COMBINED_FILE_NAME)

    /**
     * Ensures the chime WAV exists (fast pure-Kotlin DSP) and optionally synthesizes the
     * spoken reminder sentence via Android's on-device TextToSpeech engine into a single
     * combined WAV file.
     *
     * Note: Must be called from an Activity/ViewModel/Application context (not a BroadcastReceiver).
     */
    suspend fun ensureRingtoneAssets(
        context: Context,
        includeVoice: Boolean = true,
        spokenText: String = REMINDER_SPOKEN_SENTENCE,
        forceRebuild: Boolean = false,
    ): File = withContext(Dispatchers.IO) {
        synthesisMutex.withLock {
            val appContext = context.applicationContext
            val chimeFile = getChimeFile(appContext)
            if (!chimeFile.exists() || chimeFile.length() < 44) {
                WaterRingtoneGenerator.generateChimeWav(chimeFile)
            }

            if (!includeVoice) {
                return@withLock chimeFile
            }

            val combinedFile = getCombinedRingtoneFile(appContext)
            if (!forceRebuild && combinedFile.exists() && combinedFile.length() > 1000) {
                return@withLock combinedFile
            }

            val voiceTemp = File(getRingtoneDir(appContext), VOICE_TEMP_FILE_NAME)
            val cleanSpeech = spokenText.replace("\uD83D\uDCA7", "").trim().ifBlank { REMINDER_SPOKEN_SENTENCE }
            val synthesized = synthesizeSpeechToWav(appContext, cleanSpeech, voiceTemp)
            if (synthesized && WaterRingtoneGenerator.buildCombinedRingtone(voiceTemp, combinedFile)) {
                voiceTemp.delete()
                combinedFile
            } else {
                voiceTemp.delete()
                chimeFile
            }
        }
    }

    /**
     * Plays the selected ringtone file and suspends until playback completes (max 8 seconds)
     * or returns immediately if the device is in silent/vibrate/DND mode.
     */
    suspend fun playForReminder(
        context: Context,
        mode: RingtoneMode,
    ) {
        if (mode == RingtoneMode.NOTIFICATION_ONLY || mode == RingtoneMode.SILENT_NOTIFICATION) return
        if (!shouldPlaySound(context)) return

        val appContext = context.applicationContext
        val fileToPlay = withContext(Dispatchers.IO) {
            val chimeFile = getChimeFile(appContext)
            if (!chimeFile.exists() || chimeFile.length() < 44) {
                WaterRingtoneGenerator.generateChimeWav(chimeFile)
            }
            when (mode) {
                RingtoneMode.VOICE_AND_CHIME -> {
                    val combined = getCombinedRingtoneFile(appContext)
                    if (combined.exists() && combined.length() > 1000) combined else chimeFile
                }
                RingtoneMode.CHIME_ONLY -> chimeFile
                RingtoneMode.NOTIFICATION_ONLY, RingtoneMode.SILENT_NOTIFICATION -> chimeFile
            }
        }

        playWavAndAwait(fileToPlay)
    }

    suspend fun previewRingtone(
        context: Context,
        mode: RingtoneMode,
        spokenText: String = REMINDER_SPOKEN_SENTENCE,
    ) {
        if (mode == RingtoneMode.NOTIFICATION_ONLY || mode == RingtoneMode.SILENT_NOTIFICATION) return
        val file = ensureRingtoneAssets(
            context = context,
            includeVoice = mode == RingtoneMode.VOICE_AND_CHIME,
            spokenText = spokenText,
        )
        playWavAndAwait(file)
    }

    fun stop() {
        synchronized(playerLock) {
            activePlayer?.let { player ->
                runCatching {
                    if (player.isPlaying) player.stop()
                    player.release()
                }
                activePlayer = null
            }
        }
    }

    private suspend fun playWavAndAwait(file: File) {
        if (!file.exists()) return
        stop()

        val finished = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main) {
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                player.setDataSource(file.absolutePath)
                player.setOnCompletionListener {
                    synchronized(playerLock) {
                        if (activePlayer === it) activePlayer = null
                    }
                    runCatching { it.release() }
                    finished.complete(Unit)
                }
                player.setOnErrorListener { mp, _, _ ->
                    synchronized(playerLock) {
                        if (activePlayer === mp) activePlayer = null
                    }
                    runCatching { mp.release() }
                    finished.complete(Unit)
                    true
                }
                synchronized(playerLock) {
                    activePlayer = player
                }
                player.prepare()
                player.start()
            } catch (_: Exception) {
                synchronized(playerLock) {
                    if (activePlayer === player) activePlayer = null
                }
                runCatching { player.release() }
                finished.complete(Unit)
            }
        }

        withTimeoutOrNull(8_500L) {
            finished.await()
        } ?: stop()
    }

    private fun shouldPlaySound(context: Context): Boolean {
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return false
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (notificationManager != null) {
            val filter = notificationManager.currentInterruptionFilter
            if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
            ) {
                return false
            }
        }
        return true
    }

    private suspend fun synthesizeSpeechToWav(
        context: Context,
        text: String,
        outputFile: File,
    ): Boolean {
        val initResult = CompletableDeferred<Int>()
        var tts: TextToSpeech? = null

        withContext(Dispatchers.Main) {
            tts = TextToSpeech(context) { status ->
                initResult.complete(status)
            }
        }

        val status = withTimeoutOrNull(5_000L) { initResult.await() } ?: TextToSpeech.ERROR
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            withContext(Dispatchers.Main) { runCatching { engine?.shutdown() } }
            return false
        }

        val utteranceDone = CompletableDeferred<Boolean>()
        val utteranceId = "hydrodrop_reminder_voice"

        return try {
            withContext(Dispatchers.Main) {
                val langStatus = engine.setLanguage(Locale.US)
                if (langStatus == TextToSpeech.LANG_MISSING_DATA ||
                    langStatus == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.language = Locale.getDefault()
                }
                engine.setPitch(1.05f)
                engine.setSpeechRate(0.98f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId) utteranceDone.complete(true)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId) utteranceDone.complete(false)
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId) utteranceDone.complete(false)
                    }
                })
                val params = Bundle()
                val res = engine.synthesizeToFile(text, params, outputFile, utteranceId)
                if (res != TextToSpeech.SUCCESS) {
                    utteranceDone.complete(false)
                }
            }

            withTimeoutOrNull(8_000L) { utteranceDone.await() } == true &&
                outputFile.exists() && outputFile.length() > 44
        } finally {
            withContext(Dispatchers.Main) {
                runCatching { engine.shutdown() }
            }
        }
    }
}
