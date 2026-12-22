package com.ludomaster.pro.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import com.ludomaster.pro.domain.BuiltInSoundPreset
import com.ludomaster.pro.domain.CategorySoundConfig
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.SoundCategory
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

enum class GameSfx(
    val resName: String,
    val category: SoundCategory?,
    val cooldownMs: Long,
    val stopPrevious: Boolean,
    val priority: Int
) {
    DICE_ROLL("sfx_dice_roll", SoundCategory.DICE_ROLL, cooldownMs = 180L, stopPrevious = true, priority = 2),
    DICE_RESULT("sfx_dice_result", SoundCategory.DICE_RESULT, cooldownMs = 80L, stopPrevious = true, priority = 2),
    BUTTON_CLICK("sfx_button_click", SoundCategory.BUTTON_CLICK, cooldownMs = 55L, stopPrevious = true, priority = 1),
    TOKEN_MOVE("sfx_token_move", SoundCategory.TOKEN_MOVE, cooldownMs = 45L, stopPrevious = false, priority = 1),
    TOKEN_ENTER("sfx_token_enter", null, cooldownMs = 120L, stopPrevious = true, priority = 2),
    TOKEN_CAPTURE("sfx_token_capture", SoundCategory.TOKEN_CAPTURE, cooldownMs = 150L, stopPrevious = true, priority = 3),
    SAFE_ZONE("sfx_safe_zone", SoundCategory.SAFE_ZONE, cooldownMs = 150L, stopPrevious = true, priority = 2),
    STATION_ENTRY("sfx_station_entry", SoundCategory.STATION_ENTRY, cooldownMs = 150L, stopPrevious = true, priority = 2),
    TOKEN_FINISH("sfx_token_finish", null, cooldownMs = 220L, stopPrevious = true, priority = 3),
    TURN_NOTIFY("sfx_turn_notify", SoundCategory.TURN_NOTIFY, cooldownMs = 180L, stopPrevious = true, priority = 2),
    HUMAN_COMPLETE("sfx_human_complete", SoundCategory.HUMAN_COMPLETE, cooldownMs = 600L, stopPrevious = true, priority = 3),
    WIN_CELEBRATION("sfx_win_celebration", SoundCategory.VICTORY, cooldownMs = 700L, stopPrevious = true, priority = 4),
    LOSE_GAME("sfx_lose_game", null, cooldownMs = 700L, stopPrevious = true, priority = 4)
}

enum class MusicTrack(val baseFileName: String) {
    MENU("menu_music"),
    GAMEPLAY("gameplay_music")
}

/**
 * Unified offline audio controller managing SoundPool SFX (built-in library + custom imported files)
 * and MediaPlayer looping background music (built-in library + custom imported music).
 */
class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val customDir = File(appContext.filesDir, "custom_sounds").apply { mkdirs() }

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    // Built-in samples: Pair(GameSfx, BuiltInSoundPreset) -> sampleId
    private val builtInSampleIds = mutableMapOf<Pair<GameSfx, BuiltInSoundPreset>, Int>()
    // Custom imported samples: SoundCategory -> Pair(filePath, sampleId)
    private val customSampleIds = mutableMapOf<SoundCategory, Pair<String, Int>>()

    private val readySampleIds = mutableSetOf<Int>()
    private val activeStreamIds = mutableMapOf<GameSfx, Int>()
    private val lastPlayedAt = mutableMapOf<GameSfx, Long>()

    private var mediaPlayer: MediaPlayer? = null
    private var previewMusicPlayer: MediaPlayer? = null
    private var currentMusicTrack: MusicTrack? = null
    private var isPausedByLifecycle = false

    private var currentSettings: GameSettings = GameSettings()
    private var released = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                readySampleIds.add(sampleId)
            }
        }
        preloadBuiltInLibrary()
    }

    private fun preloadBuiltInLibrary() {
        val resources = appContext.resources
        val pkg = appContext.packageName
        val presets = listOf(BuiltInSoundPreset.CLASSIC, BuiltInSoundPreset.MODERN, BuiltInSoundPreset.PREMIUM)

        for (sfx in GameSfx.entries) {
            for (preset in presets) {
                val resName = "${sfx.resName}${preset.suffix}"
                val resId = resources.getIdentifier(resName, "raw", pkg)
                if (resId != 0) {
                    val sampleId = soundPool.load(appContext, resId, 1)
                    if (sampleId != 0) {
                        builtInSampleIds[sfx to preset] = sampleId
                    }
                }
            }
        }
    }

    fun applySettings(settings: GameSettings) {
        val previous = currentSettings
        currentSettings = settings

        // Sync custom SFX samples from persisted paths
        for (category in SoundCategory.entries) {
            if (category.isMusic) continue
            val cfg = settings.soundStudio[category] ?: continue
            if (cfg.preset == BuiltInSoundPreset.CUSTOM && !cfg.customFilePath.isNullOrBlank()) {
                val loaded = customSampleIds[category]
                if (loaded?.first != cfg.customFilePath) {
                    loadCustomSfxIntoPool(category, cfg.customFilePath)
                }
            }
        }

        if (settings.masterMuted || !settings.sfxEnabled) {
            stopAllSfx()
        } else {
            activeStreamIds.forEach { (sfx, streamId) ->
                val vol = computeEffectiveSfxVolume(sfx)
                soundPool.setVolume(streamId, vol, vol)
            }
        }

        val musicVol = computeEffectiveMusicVolume()
        val prevMusicCfg = previous.soundStudio[SoundCategory.BACKGROUND_MUSIC]
        val nextMusicCfg = settings.soundStudio[SoundCategory.BACKGROUND_MUSIC]
        val musicSourceChanged = prevMusicCfg?.preset != nextMusicCfg?.preset ||
            prevMusicCfg?.customFilePath != nextMusicCfg?.customFilePath

        if (musicVol <= 0.001f) {
            stopMusicInternal(clearTrack = false)
        } else if (musicSourceChanged && currentMusicTrack != null && !isPausedByLifecycle) {
            playMusic(currentMusicTrack!!)
        } else {
            mediaPlayer?.setVolume(musicVol, musicVol)
            if (currentMusicTrack != null && mediaPlayer == null && !isPausedByLifecycle) {
                playMusic(currentMusicTrack!!)
            }
        }
    }

    private fun loadCustomSfxIntoPool(category: SoundCategory, filePath: String) {
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return
        customSampleIds[category]?.let { (_, oldId) ->
            soundPool.unload(oldId)
            readySampleIds.remove(oldId)
        }
        val sampleId = soundPool.load(file.absolutePath, 1)
        if (sampleId != 0) {
            customSampleIds[category] = filePath to sampleId
        }
    }

    /**
     * Imports a user-selected audio file (MP3, WAV, or OGG) into app-private storage
     * so it remains available offline even if the original external file is moved.
     */
    fun importCustomAudio(category: SoundCategory, uri: Uri): Result<Pair<String, String>> {
        if (released) return Result.failure(IllegalStateException("Audio manager released"))
        val resolver = appContext.contentResolver
        val displayName = resolveDisplayName(uri) ?: "custom_audio.wav"
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val mime = resolver.getType(uri)?.lowercase().orEmpty()

        val resolvedExt = when {
            ext in setOf("mp3", "wav", "ogg") -> ext
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("ogg") -> "ogg"
            mime.contains("wav") -> "wav"
            else -> return Result.failure(IllegalArgumentException("Unsupported format. Please select an MP3, WAV, or OGG file."))
        }

        return try {
            // Remove old imported file for this category
            customDir.listFiles { f -> f.name.startsWith("${category.id}_") }?.forEach { it.delete() }

            val destFile = File(customDir, "${category.id}_${System.currentTimeMillis()}.$resolvedExt")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IOException("Unable to open selected audio file"))

            if (!category.isMusic) {
                loadCustomSfxIntoPool(category, destFile.absolutePath)
            }
            Result.success(destFile.absolutePath to displayName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    fun isCustomFileValid(config: CategorySoundConfig?): Boolean {
        if (config == null || config.preset != BuiltInSoundPreset.CUSTOM) return true
        val path = config.customFilePath ?: return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }

    private fun computeEffectiveSfxVolume(sfx: GameSfx): Float {
        if (currentSettings.masterMuted || !currentSettings.sfxEnabled) return 0f
        val catCfg = sfx.category?.let { currentSettings.soundStudio[it] }
        if (catCfg?.muted == true) return 0f
        val catVol = catCfg?.volume ?: 1.0f
        return (currentSettings.masterVolume * currentSettings.sfxVolume * catVol).coerceIn(0f, 1f)
    }

    private fun computeEffectiveMusicVolume(): Float {
        if (currentSettings.masterMuted || !currentSettings.musicEnabled) return 0f
        val musicCfg = currentSettings.soundStudio[SoundCategory.BACKGROUND_MUSIC]
        if (musicCfg?.muted == true) return 0f
        val catVol = musicCfg?.volume ?: 1.0f
        return (currentSettings.masterVolume * currentSettings.musicVolume * catVol).coerceIn(0f, 1f)
    }

    private fun resolveSampleId(sfx: GameSfx): Int? {
        val cfg = sfx.category?.let { currentSettings.soundStudio[it] }
        if (cfg != null && cfg.preset == BuiltInSoundPreset.CUSTOM) {
            val customPair = sfx.category?.let { customSampleIds[it] }
            if (customPair != null && customPair.second in readySampleIds && File(customPair.first).exists()) {
                return customPair.second
            }
            // Graceful fallback to CLASSIC if custom file was deleted or is still loading
            return builtInSampleIds[sfx to BuiltInSoundPreset.CLASSIC]?.takeIf { it in readySampleIds }
        }

        val desiredPreset = cfg?.preset ?: BuiltInSoundPreset.CLASSIC
        return builtInSampleIds[sfx to desiredPreset]?.takeIf { it in readySampleIds }
            ?: builtInSampleIds[sfx to BuiltInSoundPreset.CLASSIC]?.takeIf { it in readySampleIds }
    }

    fun playSfx(sfx: GameSfx) {
        if (released) return
        val effectiveVolume = computeEffectiveSfxVolume(sfx)
        if (effectiveVolume <= 0.001f) return

        val sampleId = resolveSampleId(sfx) ?: return
        val now = SystemClock.elapsedRealtime()
        val last = lastPlayedAt[sfx] ?: 0L
        if (now - last < sfx.cooldownMs) return

        if (sfx == GameSfx.WIN_CELEBRATION || sfx == GameSfx.LOSE_GAME) {
            stopGameplayOverlapForOutcome()
        } else if (sfx.stopPrevious) {
            activeStreamIds[sfx]?.let { soundPool.stop(it) }
        }

        val streamId = soundPool.play(sampleId, effectiveVolume, effectiveVolume, sfx.priority, 0, 1.0f)
        if (streamId != 0) {
            activeStreamIds[sfx] = streamId
            lastPlayedAt[sfx] = now
        }
    }

    fun previewCategory(category: SoundCategory) {
        if (released) return
        stopPreview()

        if (category.isMusic) {
            val cfg = currentSettings.soundStudio[SoundCategory.BACKGROUND_MUSIC]
            val vol = (currentSettings.masterVolume * currentSettings.musicVolume * (cfg?.volume ?: 1f))
                .coerceIn(0.35f, 1f)

            val track = currentMusicTrack ?: MusicTrack.MENU
            val player = createMusicPlayer(track, cfg) ?: return
            player.isLooping = false
            player.setVolume(vol, vol)
            player.setOnCompletionListener {
                it.release()
                if (previewMusicPlayer === it) previewMusicPlayer = null
            }
            previewMusicPlayer = player
            player.start()
            return
        }

        val sfx = GameSfx.entries.firstOrNull { it.category == category } ?: return
        val sampleId = resolveSampleId(sfx) ?: return
        val cfg = currentSettings.soundStudio[category]
        val previewVol = (currentSettings.masterVolume * currentSettings.sfxVolume * (cfg?.volume ?: 1f))
            .coerceIn(0.45f, 1f)

        activeStreamIds[sfx]?.let { soundPool.stop(it) }
        val streamId = soundPool.play(sampleId, previewVol, previewVol, sfx.priority, 0, 1.0f)
        if (streamId != 0) {
            activeStreamIds[sfx] = streamId
        }
    }

    fun stopPreview() {
        try {
            previewMusicPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        } catch (_: IllegalStateException) {
        } finally {
            previewMusicPlayer = null
        }
    }

    private fun stopGameplayOverlapForOutcome() {
        listOf(
            GameSfx.DICE_ROLL,
            GameSfx.DICE_RESULT,
            GameSfx.TOKEN_MOVE,
            GameSfx.TURN_NOTIFY
        ).forEach { sfx ->
            activeStreamIds.remove(sfx)?.let { soundPool.stop(it) }
        }
    }

    fun stopAllSfx() {
        activeStreamIds.values.forEach { soundPool.stop(it) }
        activeStreamIds.clear()
    }

    fun playMenuMusic() = playMusic(MusicTrack.MENU)

    fun playGameplayMusic() = playMusic(MusicTrack.GAMEPLAY)

    private fun playMusic(track: MusicTrack) {
        if (released) return
        currentMusicTrack = track

        val effectiveVol = computeEffectiveMusicVolume()
        if (effectiveVol <= 0.001f) {
            stopMusicInternal(clearTrack = false)
            return
        }

        stopMusicInternal(clearTrack = false)
        val cfg = currentSettings.soundStudio[SoundCategory.BACKGROUND_MUSIC]
        val player = createMusicPlayer(track, cfg) ?: return
        player.isLooping = true
        player.setVolume(effectiveVol, effectiveVol)
        if (!isPausedByLifecycle) {
            player.start()
        }
        mediaPlayer = player
    }

    private fun createMusicPlayer(track: MusicTrack, cfg: CategorySoundConfig?): MediaPlayer? {
        // Custom imported music file
        if (cfg?.preset == BuiltInSoundPreset.CUSTOM && !cfg.customFilePath.isNullOrBlank()) {
            val file = File(cfg.customFilePath)
            if (file.exists() && file.canRead()) {
                try {
                    return MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(file.absolutePath)
                        prepare()
                    }
                } catch (_: Exception) {
                    // Fall back to built-in track if custom file is corrupt/unreadable
                }
            }
        }

        val preset = if (cfg?.preset == BuiltInSoundPreset.CUSTOM) BuiltInSoundPreset.CLASSIC else (cfg?.preset ?: BuiltInSoundPreset.CLASSIC)
        val assetPath = resolveMusicAssetPath(track, preset) ?: resolveMusicAssetPath(track, BuiltInSoundPreset.CLASSIC) ?: return null
        return try {
            val afd = appContext.assets.openFd(assetPath)
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveMusicAssetPath(track: MusicTrack, preset: BuiltInSoundPreset): String? {
        val base = "${track.baseFileName}${preset.suffix}"
        val available = try {
            appContext.assets.list("music")?.toSet().orEmpty()
        } catch (_: IOException) {
            emptySet()
        }
        return listOf("ogg", "mp3", "wav")
            .map { ext -> "$base.$ext" }
            .firstOrNull { it in available }
            ?.let { "music/$it" }
    }

    fun onAppPaused() {
        isPausedByLifecycle = true
        stopPreview()
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: IllegalStateException) {
        }
        soundPool.autoPause()
    }

    fun onAppResumed() {
        isPausedByLifecycle = false
        soundPool.autoResume()
        val vol = computeEffectiveMusicVolume()
        if (vol > 0.001f && currentMusicTrack != null) {
            val player = mediaPlayer
            if (player != null) {
                try {
                    if (!player.isPlaying) {
                        player.setVolume(vol, vol)
                        player.start()
                    }
                } catch (_: IllegalStateException) {
                    playMusic(currentMusicTrack!!)
                }
            } else {
                playMusic(currentMusicTrack!!)
            }
        }
    }

    private fun stopMusicInternal(clearTrack: Boolean) {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        } catch (_: IllegalStateException) {
        } finally {
            mediaPlayer = null
            if (clearTrack) currentMusicTrack = null
        }
    }

    fun release() {
        if (released) return
        released = true
        stopPreview()
        stopAllSfx()
        stopMusicInternal(clearTrack = true)
        soundPool.release()
    }
}
