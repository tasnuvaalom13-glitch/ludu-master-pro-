package com.ludomaster.pro.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ludomaster.pro.audio.GameSfx
import com.ludomaster.pro.audio.SoundManager
import com.ludomaster.pro.data.AvatarImageStorage
import com.ludomaster.pro.data.LudoPreferences
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.BuiltInSoundPreset
import com.ludomaster.pro.domain.CategorySoundConfig
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.HumanCompletionEvent
import com.ludomaster.pro.domain.LudoBoardGeometry
import com.ludomaster.pro.domain.LudoEngine
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.SeatProfile
import com.ludomaster.pro.domain.SoundCategory
import com.ludomaster.pro.domain.TeamControlMode
import com.ludomaster.pro.domain.TokenState
import com.ludomaster.pro.domain.TournamentBracket
import com.ludomaster.pro.domain.TournamentMatchInfo
import com.ludomaster.pro.domain.TurnPhase
import com.ludomaster.pro.domain.UserProfile
import com.ludomaster.pro.domain.defaultSeatAvatarId
import com.ludomaster.pro.domain.defaultSeatName
import com.ludomaster.pro.domain.limitDraftPlayerName
import com.ludomaster.pro.domain.sanitizePlayerName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

data class TokenFinishCelebration(
    val tokenId: String,
    val color: PlayerColor,
    val slotIndex: Int,
    val ownerName: String,
    val moverName: String,
    val ownerAvatarId: Int = 0,
    val ownerCustomAvatarPath: String? = null,
    val isPartnerToken: Boolean,
    val ownerHomeCount: Int,
    val teamHomeCount: Int,
    val teamId: Int,
    val mode: GameMode
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = LudoPreferences(application)
    private val soundManager = SoundManager(application)

    private val _settings = MutableStateFlow(prefs.loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _profile = MutableStateFlow(prefs.loadProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _seatProfiles = MutableStateFlow(prefs.loadSeatProfiles(_profile.value))
    val seatProfiles: StateFlow<Map<PlayerColor, SeatProfile>> = _seatProfiles.asStateFlow()

    private val _savedMatch = MutableStateFlow(prefs.loadSavedMatch())
    val savedMatch: StateFlow<GameState?> = _savedMatch.asStateFlow()

    private val _tournamentBracket = MutableStateFlow(
        prefs.loadTournamentBracket() ?: LudoEngine.createTournamentBracket(_profile.value, AiDifficulty.MEDIUM)
    )
    val tournamentBracket: StateFlow<TournamentBracket> = _tournamentBracket.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.VS_COMPUTER)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(AiDifficulty.MEDIUM)
    val selectedDifficulty: StateFlow<AiDifficulty> = _selectedDifficulty.asStateFlow()

    private val _selectedDiceMode = MutableStateFlow(
        if (_settings.value.progressiveLuckyDice) DiceMode.LUCKY_DICE else DiceMode.STANDARD_RANDOM
    )
    val selectedDiceMode: StateFlow<DiceMode> = _selectedDiceMode.asStateFlow()

    private val _playerCount = MutableStateFlow(4)
    val playerCount: StateFlow<Int> = _playerCount.asStateFlow()

    private val _setupPlayers = MutableStateFlow(
        LudoEngine.buildDefaultPlayers(4, GameMode.VS_COMPUTER, _profile.value, _seatProfiles.value)
    )
    val setupPlayers: StateFlow<List<PlayerConfig>> = _setupPlayers.asStateFlow()

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    private val _animatingTokenId = MutableStateFlow<String?>(null)
    val animatingTokenId: StateFlow<String?> = _animatingTokenId.asStateFlow()

    private val _hopProgressOverride = MutableStateFlow<Map<String, Int>>(emptyMap())
    val hopProgressOverride: StateFlow<Map<String, Int>> = _hopProgressOverride.asStateFlow()

    private val _capturingTokenId = MutableStateFlow<String?>(null)
    val capturingTokenId: StateFlow<String?> = _capturingTokenId.asStateFlow()

    private val _arrivalTokenId = MutableStateFlow<String?>(null)
    val arrivalTokenId: StateFlow<String?> = _arrivalTokenId.asStateFlow()

    private val _landingTokenId = MutableStateFlow<String?>(null)
    val landingTokenId: StateFlow<String?> = _landingTokenId.asStateFlow()

    private val _finishCelebration = MutableStateFlow<TokenFinishCelebration?>(null)
    val finishCelebration: StateFlow<TokenFinishCelebration?> = _finishCelebration.asStateFlow()

    private val _humanCompletionBanner = MutableStateFlow<HumanCompletionEvent?>(null)
    val humanCompletionBanner: StateFlow<HumanCompletionEvent?> = _humanCompletionBanner.asStateFlow()

    private val _showVictoryScreen = MutableStateFlow(false)
    val showVictoryScreen: StateFlow<Boolean> = _showVictoryScreen.asStateFlow()

    private val _lastRewards = MutableStateFlow(0 to 0)
    val lastRewards: StateFlow<Pair<Int, Int>> = _lastRewards.asStateFlow()

    private val celebratedFinishTokens = mutableSetOf<String>()
    private val celebratedHumanFinishColors = mutableSetOf<PlayerColor>()
    private var celebratedMatchWinId: String? = null

    private var aiJob: Job? = null
    private var moveJob: Job? = null

    init {
        syncAudioSettings(_settings.value)
    }

    private fun syncAudioSettings(s: GameSettings) {
        soundManager.applySettings(s)
    }

    private fun vibrateMs(ms: Long) {
        if (!_settings.value.vibrationEnabled) return
        val app = getApplication<Application>()
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    fun updateSettings(next: GameSettings) {
        _settings.value = next
        prefs.saveSettings(next)
        syncAudioSettings(next)
        _selectedDiceMode.value = if (next.progressiveLuckyDice) DiceMode.LUCKY_DICE else DiceMode.STANDARD_RANDOM
    }

    fun selectDiceMode(diceMode: DiceMode) {
        playButtonClick()
        _selectedDiceMode.value = diceMode
    }

    fun resetAllSettings() {
        val fresh = GameSettings()
        updateSettings(fresh)
    }

    fun updateProfile(
        name: String,
        avatarId: Int,
        customAvatarPath: String? = _profile.value.customAvatarPath
    ) {
        updateSeatProfile(
            color = PlayerColor.RED,
            name = name,
            avatarId = avatarId,
            customAvatarPath = customAvatarPath,
            isCustom = true
        )
    }

    fun updateSeatProfile(
        color: PlayerColor,
        name: String,
        avatarId: Int,
        customAvatarPath: String?,
        isCustom: Boolean = true
    ) {
        val prevSeat = _seatProfiles.value[color]
        val sanitized = sanitizePlayerName(name, defaultSeatName(color))
        val validCustomPath = if (AvatarImageStorage.isValidAvatarFile(customAvatarPath)) customAvatarPath else null
        val updatedSeat = SeatProfile(
            color = color,
            playerId = prevSeat?.playerId ?: "player_${color.name.lowercase()}",
            name = sanitized,
            avatarId = avatarId,
            customAvatarPath = validCustomPath,
            isCustom = isCustom
        )
        val nextMap = _seatProfiles.value.toMutableMap().apply {
            put(color, updatedSeat)
        }
        _seatProfiles.value = nextMap
        prefs.saveSeatProfiles(nextMap)

        if (prevSeat?.customAvatarPath != null && prevSeat.customAvatarPath != validCustomPath) {
            deleteCustomAvatarIfUnreferenced(prevSeat.customAvatarPath)
        }

        if (color == PlayerColor.RED) {
            val updatedPrimary = _profile.value.copy(
                name = sanitized,
                avatarId = avatarId,
                customAvatarPath = validCustomPath
            )
            _profile.value = updatedPrimary
            prefs.saveProfile(updatedPrimary)

            // Sync Player A info on unstarted Semifinal 1 bracket so cup shows latest Player 1 name/avatar
            val b = _tournamentBracket.value
            if (b.semi1.winnerName == null && b.semi1.winnerSide == null) {
                val syncedB = b.copy(
                    semi1 = b.semi1.copy(
                        playerA = b.semi1.playerA.copy(
                            name = sanitized,
                            avatarId = avatarId,
                            customAvatarPath = validCustomPath
                        )
                    )
                )
                _tournamentBracket.value = syncedB
                prefs.saveTournamentBracket(syncedB)
            }
        }

        _setupPlayers.value = _setupPlayers.value.map { p ->
            if (p.color == color) {
                p.copy(
                    name = sanitized,
                    avatarId = avatarId,
                    customAvatarPath = validCustomPath
                )
            } else {
                p
            }
        }
    }

    fun restoreDefaultSeatProfile(color: PlayerColor) {
        val prevSeat = _seatProfiles.value[color]
        val defSeat = SeatProfile(
            color = color,
            playerId = prevSeat?.playerId ?: "player_${color.name.lowercase()}",
            name = defaultSeatName(color),
            avatarId = defaultSeatAvatarId(color),
            customAvatarPath = null,
            isCustom = false
        )
        val nextMap = _seatProfiles.value.toMutableMap().apply {
            put(color, defSeat)
        }
        _seatProfiles.value = nextMap
        prefs.saveSeatProfiles(nextMap)
        if (prevSeat?.customAvatarPath != null) {
            deleteCustomAvatarIfUnreferenced(prevSeat.customAvatarPath)
        }
        if (color == PlayerColor.RED) {
            val updatedPrimary = _profile.value.copy(
                name = defSeat.name,
                avatarId = defSeat.avatarId,
                customAvatarPath = null
            )
            _profile.value = updatedPrimary
            prefs.saveProfile(updatedPrimary)
        }
        _setupPlayers.value = LudoEngine.buildDefaultPlayers(
            _playerCount.value,
            _selectedMode.value,
            _profile.value,
            nextMap
        )
    }

    suspend fun importGalleryAvatar(slotKey: String, uri: Uri): Result<String> {
        return AvatarImageStorage.importGalleryAvatar(getApplication(), slotKey, uri)
    }

    fun deleteTempAvatarFile(path: String?) {
        if (path == null) return
        deleteCustomAvatarIfUnreferenced(path)
    }

    private fun deleteCustomAvatarIfUnreferenced(path: String) {
        val usedBySeats = _seatProfiles.value.values.any { it.customAvatarPath == path }
        val usedByPrimary = _profile.value.customAvatarPath == path
        val usedBySavedMatch = _savedMatch.value?.players?.any { it.customAvatarPath == path } == true
        val usedByActiveMatch = _gameState.value?.players?.any { it.customAvatarPath == path } == true
        if (!usedBySeats && !usedByPrimary && !usedBySavedMatch && !usedByActiveMatch) {
            AvatarImageStorage.deleteAvatarFile(path)
        }
    }

    fun selectBuiltInSoundPreset(category: SoundCategory, preset: BuiltInSoundPreset) {
        val current = _settings.value
        val existing = current.soundStudio[category] ?: CategorySoundConfig()
        val updatedMap = current.soundStudio.toMutableMap().apply {
            put(category, existing.copy(preset = preset))
        }
        updateSettings(current.copy(soundStudio = updatedMap))
    }

    fun updateCategoryAudio(category: SoundCategory, volume: Float? = null, muted: Boolean? = null) {
        val current = _settings.value
        val existing = current.soundStudio[category] ?: CategorySoundConfig()
        val updatedMap = current.soundStudio.toMutableMap().apply {
            put(
                category,
                existing.copy(
                    volume = volume?.coerceIn(0f, 1f) ?: existing.volume,
                    muted = muted ?: existing.muted
                )
            )
        }
        updateSettings(current.copy(soundStudio = updatedMap))
    }

    fun importCustomSound(category: SoundCategory, uri: Uri): String? {
        val result = soundManager.importCustomAudio(category, uri)
        return result.fold(
            onSuccess = { (filePath, displayName) ->
                val current = _settings.value
                val existing = current.soundStudio[category] ?: CategorySoundConfig()
                val updatedMap = current.soundStudio.toMutableMap().apply {
                    put(
                        category,
                        existing.copy(
                            preset = BuiltInSoundPreset.CUSTOM,
                            customFilePath = filePath,
                            customFileName = displayName,
                            muted = false
                        )
                    )
                }
                updateSettings(current.copy(soundStudio = updatedMap))
                null
            },
            onFailure = { it.message ?: "Unable to import selected audio file" }
        )
    }

    fun resetCategorySound(category: SoundCategory) {
        val current = _settings.value
        val updatedMap = current.soundStudio.toMutableMap().apply {
            put(category, CategorySoundConfig())
        }
        updateSettings(current.copy(soundStudio = updatedMap))
    }

    fun resetAllSoundStudio() {
        val current = _settings.value
        updateSettings(
            current.copy(
                masterVolume = 1.0f,
                masterMuted = false,
                sfxEnabled = true,
                musicEnabled = true,
                sfxVolume = 0.85f,
                musicVolume = 0.55f,
                soundStudio = SoundCategory.entries.associateWith { CategorySoundConfig() }
            )
        )
    }

    fun previewSoundCategory(category: SoundCategory) = soundManager.previewCategory(category)
    fun stopSoundPreview() = soundManager.stopPreview()
    fun isCustomSoundFileValid(config: CategorySoundConfig?): Boolean = soundManager.isCustomFileValid(config)
    fun playButtonClick() = soundManager.playSfx(GameSfx.BUTTON_CLICK)
    fun playMenuMusic() = soundManager.playMenuMusic()
    fun playGameplayMusic() = soundManager.playGameplayMusic()
    fun onAppPaused() = soundManager.onAppPaused()
    fun onAppResumed() = soundManager.onAppResumed()

    fun selectMode(mode: GameMode) {
        playButtonClick()
        _selectedMode.value = mode
        val count = if (mode == GameMode.LOCAL_MULTIPLAYER && _playerCount.value < 3) 3 else _playerCount.value
        _playerCount.value = count
        _setupPlayers.value = LudoEngine.buildDefaultPlayers(count, mode, _profile.value, _seatProfiles.value)
    }

    fun selectDifficulty(difficulty: AiDifficulty) {
        playButtonClick()
        _selectedDifficulty.value = difficulty
    }

    fun selectPlayerCount(count: Int) {
        playButtonClick()
        _playerCount.value = count
        _setupPlayers.value = LudoEngine.buildDefaultPlayers(count, _selectedMode.value, _profile.value, _seatProfiles.value)
    }

    fun updatePlayer(index: Int, name: String? = null, isComputer: Boolean? = null) {
        _setupPlayers.value = _setupPlayers.value.mapIndexed { idx, player ->
            if (idx != index) player
            else player.copy(
                name = name?.let { limitDraftPlayerName(it) } ?: player.name,
                isComputer = isComputer ?: player.isComputer
            )
        }
    }

    private fun resetCelebrationTracking(state: GameState) {
        celebratedFinishTokens.clear()
        for (color in PlayerColor.entries) {
            state.tokens[color]?.forEach { tok ->
                if (tok.progress == 56) celebratedFinishTokens.add(tok.id)
            }
        }
        celebratedHumanFinishColors.clear()
        celebratedHumanFinishColors.addAll(state.humanFinishedOrder)
        for (p in state.players) {
            if (!p.isComputer && LudoEngine.hasFinishedAllOwnTokens(state, p.color)) {
                celebratedHumanFinishColors.add(p.color)
            }
        }
        celebratedMatchWinId = null
        _finishCelebration.value = null
        _humanCompletionBanner.value = null
        _showVictoryScreen.value = state.turnPhase == TurnPhase.GAME_OVER
    }

    private fun launchMatch(state: GameState) {
        moveJob?.cancel()
        _animatingTokenId.value = null
        _hopProgressOverride.value = emptyMap()
        _capturingTokenId.value = null
        _arrivalTokenId.value = null
        _landingTokenId.value = null
        resetCelebrationTracking(state)
        _gameState.value = state
        prefs.saveMatch(state)
        _savedMatch.value = state
        soundManager.playGameplayMusic()
        soundManager.playSfx(GameSfx.TURN_NOTIFY)
        scheduleAiIfNeeded()
    }

    fun startNewMatch() {
        playButtonClick()
        val cleaned = _setupPlayers.value.mapIndexed { idx, p ->
            p.copy(name = sanitizePlayerName(p.name, "Player ${idx + 1}"))
        }
        launchMatch(
            LudoEngine.createInitialState(
                players = cleaned,
                mode = _selectedMode.value,
                difficulty = _selectedDifficulty.value,
                diceMode = _selectedDiceMode.value
            )
        )
    }

    fun startDuoMatch(
        subMode: GameMode,
        p1: PlayerConfig,
        p2: PlayerConfig,
        difficulty: AiDifficulty
    ) {
        playButtonClick()
        val isAi = subMode == GameMode.DUO_AI
        val duoPlayers = listOf(
            p1.copy(
                color = PlayerColor.RED,
                name = sanitizePlayerName(p1.name, "Player 1"),
                isComputer = false
            ),
            p2.copy(
                color = PlayerColor.YELLOW,
                name = sanitizePlayerName(p2.name, "Player 2"),
                isComputer = isAi
            )
        )
        launchMatch(
            LudoEngine.createInitialState(
                players = duoPlayers,
                mode = subMode,
                difficulty = difficulty,
                diceMode = _selectedDiceMode.value
            )
        )
    }

    fun startLucky7Match(count: Int, difficulty: AiDifficulty) {
        playButtonClick()
        val players = LudoEngine.buildDefaultPlayers(count, GameMode.LUCKY_7, _profile.value, _seatProfiles.value)
        launchMatch(
            LudoEngine.createInitialState(
                players = players,
                mode = GameMode.LUCKY_7,
                difficulty = difficulty,
                diceMode = _selectedDiceMode.value
            )
        )
    }

    fun startTeamMatch(
        teamControlMode: TeamControlMode,
        players: List<PlayerConfig>,
        difficulty: AiDifficulty
    ) {
        playButtonClick()
        val cleaned = players.mapIndexed { idx, p ->
            p.copy(name = sanitizePlayerName(p.name, "Player ${idx + 1}"))
        }
        launchMatch(
            LudoEngine.createInitialState(
                players = cleaned,
                mode = GameMode.TEAM_2V2,
                difficulty = difficulty,
                teamControlMode = teamControlMode,
                diceMode = _selectedDiceMode.value
            )
        )
    }

    fun updateTournamentDifficulty(difficulty: AiDifficulty) {
        playButtonClick()
        val next = _tournamentBracket.value.copy(difficulty = difficulty)
        _tournamentBracket.value = next
        prefs.saveTournamentBracket(next)
    }

    fun simulateTournamentSemi2() {
        playButtonClick()
        val b = _tournamentBracket.value
        val pickA = Random.nextBoolean()
        val winner = if (pickA) b.semi2.playerA else b.semi2.playerB
        val semi2 = b.semi2.copy(winnerName = winner.name, winnerSide = if (pickA) "A" else "B")
        val semi1WonByA = b.semi1.winnerSide == "A" ||
            (b.semi1.winnerSide == null && b.semi1.winnerName == b.semi1.playerA.name)
        val finalMatch = if (b.semi1.winnerName != null && semi1WonByA) {
            TournamentMatchInfo("final_${System.currentTimeMillis()}", "FINAL", b.semi1.playerA, winner)
        } else null
        val next = b.copy(semi2 = semi2, finalMatch = finalMatch)
        _tournamentBracket.value = next
        prefs.saveTournamentBracket(next)
    }

    fun startTournamentMatch(stage: String) {
        playButtonClick()
        val b = _tournamentBracket.value
        val matchup = if (stage == "SEMI_1") b.semi1 else b.finalMatch ?: return
        val players = listOf(
            PlayerConfig(
                color = PlayerColor.RED,
                name = sanitizePlayerName(matchup.playerA.name, "Player 1"),
                isComputer = matchup.playerA.isComputer,
                avatarId = matchup.playerA.avatarId,
                customAvatarPath = matchup.playerA.customAvatarPath,
                playerId = matchup.playerA.playerId
            ),
            PlayerConfig(
                color = PlayerColor.YELLOW,
                name = sanitizePlayerName(matchup.playerB.name, "Player 2"),
                isComputer = matchup.playerB.isComputer,
                avatarId = matchup.playerB.avatarId,
                customAvatarPath = matchup.playerB.customAvatarPath,
                playerId = matchup.playerB.playerId
            )
        )
        launchMatch(
            LudoEngine.createInitialState(
                players = players,
                mode = GameMode.TOURNAMENT,
                difficulty = b.difficulty,
                tournamentStage = stage,
                diceMode = _selectedDiceMode.value
            )
        )
    }

    fun resetTournamentBracket() {
        playButtonClick()
        val fresh = LudoEngine.createTournamentBracket(_profile.value, _tournamentBracket.value.difficulty)
        _tournamentBracket.value = fresh
        prefs.saveTournamentBracket(fresh)
    }

    fun resumeSavedMatch() {
        val saved = _savedMatch.value ?: return
        playButtonClick()
        resetCelebrationTracking(saved)
        _gameState.value = saved
        soundManager.playGameplayMusic()
        soundManager.playSfx(GameSfx.TURN_NOTIFY)
        scheduleAiIfNeeded()
    }

    fun discardSavedMatch() {
        playButtonClick()
        prefs.clearSavedMatch()
        _savedMatch.value = null
    }

    fun rollDice() {
        val current = _gameState.value ?: return
        if (current.turnPhase != TurnPhase.WAITING_ROLL || _isRolling.value || _animatingTokenId.value != null) return

        viewModelScope.launch {
            _isRolling.value = true
            soundManager.playSfx(GameSfx.DICE_ROLL)
            val rollDelay = when {
                !_settings.value.animationsEnabled -> 40L
                _settings.value.fastAi -> 200L
                else -> 320L
            }
            delay(rollDelay)
            val active = current.players[current.currentTurnIndex]
            val misses = current.missCounters[active.color] ?: 0
            val luckyActive = LudoEngine.isLuckyDiceActive(current, _settings.value)
            val rolled = LudoEngine.rollProgressiveDie(misses, luckyActive)
            if (rolled == 6) vibrateMs(35L)
            soundManager.playSfx(GameSfx.DICE_RESULT)

            val (nextState, autoAdvanced) = LudoEngine.applyDiceRoll(current, rolled, _settings.value)
            _isRolling.value = false
            commitState(nextState)

            if (autoAdvanced) {
                soundManager.playSfx(GameSfx.TURN_NOTIFY)
                scheduleAiIfNeeded()
            } else {
                val nextActive = nextState.players[nextState.currentTurnIndex]
                if (!nextActive.isComputer &&
                    _settings.value.autoMoveSingleOption &&
                    nextState.validTokenIds.size == 1
                ) {
                    delay(350L)
                    moveToken(nextState.validTokenIds.first())
                } else {
                    scheduleAiIfNeeded()
                }
            }
        }
    }

    fun moveToken(tokenId: String) {
        val current = _gameState.value ?: return
        if (
            current.turnPhase != TurnPhase.WAITING_MOVE ||
            current.diceValue == null ||
            _isRolling.value ||
            _animatingTokenId.value != null ||
            tokenId !in current.validTokenIds
        ) {
            return
        }

        val activePlayer = current.players[current.currentTurnIndex]
        val controllableColors = LudoEngine.getControllableColors(current, activePlayer.color)
        var token: TokenState? = null
        for (c in controllableColors) {
            val found = current.tokens[c]?.firstOrNull { it.id == tokenId }
            if (found != null) {
                token = found
                break
            }
        }
        if (token == null) return

        val diceVal = current.diceValue
        val startProgress = token.progress
        val targetProgress = if (startProgress == -1) 0 else startProgress + diceVal
        val enteredHomePath = startProgress <= 50 && targetProgress >= 51
        val animOn = _settings.value.animationsEnabled
        val stepDelay = when {
            !animOn -> 0L
            _settings.value.fastAi -> 75L
            else -> 110L
        }

        moveJob?.cancel()
        moveJob = viewModelScope.launch {
            _animatingTokenId.value = tokenId

            if (animOn) {
                // Brief selection scale-up beat before moving
                delay(70L)
                if (startProgress == -1) {
                    _hopProgressOverride.value = mapOf(tokenId to 0)
                    soundManager.playSfx(GameSfx.TOKEN_ENTER)
                    delay(165L)
                } else {
                    for (step in (startProgress + 1)..targetProgress) {
                        _hopProgressOverride.value = mapOf(tokenId to step)
                        soundManager.playSfx(GameSfx.TOKEN_MOVE)
                        delay(stepDelay)
                    }
                }
            } else {
                if (startProgress == -1) soundManager.playSfx(GameSfx.TOKEN_ENTER)
                else soundManager.playSfx(GameSfx.TOKEN_MOVE)
            }

            val outcome = LudoEngine.executeMove(current, tokenId)

            if (outcome.enteredOpponentStationZone != null) {
                soundManager.playSfx(GameSfx.STATION_ENTRY)
            }

            if (animOn && outcome.capturedTokenId != null) {
                vibrateMs(55L)
                soundManager.playSfx(GameSfx.TOKEN_CAPTURE)
                _capturingTokenId.value = outcome.capturedTokenId
                delay(260L)
                _capturingTokenId.value = null
            } else if (outcome.capturedTokenId != null) {
                vibrateMs(55L)
                soundManager.playSfx(GameSfx.TOKEN_CAPTURE)
            } else if (outcome.landedOnSafeSquare && !outcome.deployed) {
                soundManager.playSfx(GameSfx.SAFE_ZONE)
            }

            _hopProgressOverride.value = emptyMap()
            _animatingTokenId.value = null

            val isFreshFinish = outcome.reachedHome && tokenId !in celebratedFinishTokens
            val hcEvent = outcome.humanPlayerJustFinished
            val isFreshHumanComplete = hcEvent != null && hcEvent.color !in celebratedHumanFinishColors

            if (isFreshFinish) {
                celebratedFinishTokens.add(tokenId)
                soundManager.playSfx(GameSfx.TOKEN_FINISH)
                if (!outcome.matchFinished && !isFreshHumanComplete) {
                    vibrateMs(55L)
                }
                val ownerCfg = outcome.nextState.players.firstOrNull { it.color == token.color }
                val ownerHomeCount = outcome.nextState.stats[token.color]?.tokensHome ?: 1
                val teamId = LudoEngine.getTeamId(token.color)
                val teamHomeCount = LudoEngine.getTeamTokensHomeCount(outcome.nextState, teamId)
                _finishCelebration.value = TokenFinishCelebration(
                    tokenId = tokenId,
                    color = token.color,
                    slotIndex = token.slotIndex,
                    ownerName = ownerCfg?.name ?: token.color.name,
                    moverName = activePlayer.name,
                    ownerAvatarId = ownerCfg?.avatarId ?: 0,
                    ownerCustomAvatarPath = ownerCfg?.customAvatarPath,
                    isPartnerToken = token.color != activePlayer.color,
                    ownerHomeCount = ownerHomeCount,
                    teamHomeCount = teamHomeCount,
                    teamId = teamId,
                    mode = outcome.nextState.mode
                )
                viewModelScope.launch {
                    delay(if (animOn) 1350L else 950L)
                    if (_finishCelebration.value?.tokenId == tokenId) {
                        _finishCelebration.value = null
                    }
                }
            } else if (animOn) {
                _landingTokenId.value = tokenId
                launch {
                    delay(280L)
                    if (_landingTokenId.value == tokenId) _landingTokenId.value = null
                }
                if (enteredHomePath && !outcome.reachedHome) {
                    _arrivalTokenId.value = tokenId
                    launch {
                        delay(380L)
                        if (_arrivalTokenId.value == tokenId) _arrivalTokenId.value = null
                    }
                }
            }

            if (isFreshHumanComplete && hcEvent != null) {
                celebratedHumanFinishColors.add(hcEvent.color)
                val bannerDelay = if (isFreshFinish && animOn) 320L else 0L
                val soundDelay = if (isFreshFinish && animOn) 340L else 0L
                if (!outcome.matchFinished) {
                    vibrateMs(85L)
                }
                viewModelScope.launch {
                    if (soundDelay > 0L) delay(soundDelay)
                    soundManager.playSfx(GameSfx.HUMAN_COMPLETE)
                }
                viewModelScope.launch {
                    if (bannerDelay > 0L) delay(bannerDelay)
                    _humanCompletionBanner.value = hcEvent
                    delay(if (animOn) 2350L else 1500L)
                    if (_humanCompletionBanner.value?.color == hcEvent.color) {
                        _humanCompletionBanner.value = null
                    }
                }
            }

            if (outcome.matchFinished) {
                if (celebratedMatchWinId != current.matchId) {
                    celebratedMatchWinId = current.matchId
                    vibrateMs(120L)
                    val winnerConfig = outcome.nextState.players.firstOrNull {
                        it.color == outcome.nextState.winnerColor
                    }
                    val humanWon = when {
                        outcome.nextState.mode == GameMode.TEAM_2V2 && outcome.nextState.winningTeam != null -> {
                            outcome.nextState.players.any { p ->
                                LudoEngine.getTeamId(p.color) == outcome.nextState.winningTeam && !p.isComputer
                            }
                        }
                        outcome.nextState.mode in setOf(
                            GameMode.LOCAL_MULTIPLAYER,
                            GameMode.DUO_LOCAL,
                            GameMode.PASS_AND_PLAY
                        ) -> true
                        else -> winnerConfig != null && !winnerConfig.isComputer
                    }
                    handleMatchCompletedRewards(outcome.nextState, humanWon, winnerConfig)
                    viewModelScope.launch {
                        val winAudioDelay = when {
                            isFreshHumanComplete && animOn -> 920L
                            isFreshFinish && animOn -> 460L
                            else -> 0L
                        }
                        if (winAudioDelay > 0L) delay(winAudioDelay)
                        soundManager.playSfx(if (humanWon) GameSfx.WIN_CELEBRATION else GameSfx.LOSE_GAME)
                    }
                }
                commitState(outcome.nextState)
                viewModelScope.launch {
                    val endDelay = if (animOn) {
                        when {
                            isFreshHumanComplete -> 1950L
                            isFreshFinish -> 1350L
                            else -> 850L
                        }
                    } else 220L
                    delay(endDelay)
                    _showVictoryScreen.value = true
                }
            } else {
                if (outcome.nextState.currentTurnIndex != current.currentTurnIndex) {
                    if (isFreshHumanComplete && animOn) {
                        viewModelScope.launch {
                            delay(780L)
                            soundManager.playSfx(GameSfx.TURN_NOTIFY)
                        }
                    } else {
                        soundManager.playSfx(GameSfx.TURN_NOTIFY)
                    }
                }
                commitState(outcome.nextState)
                scheduleAiIfNeeded()
            }
        }
    }

    private fun handleMatchCompletedRewards(
        finalState: GameState,
        humanWon: Boolean,
        winnerConfig: PlayerConfig?
    ) {
        val (baseCoins, xpEarned) = LudoEngine.calculateMatchRewards(finalState, humanWon)
        var wonCup = false
        val winnerName = winnerConfig?.name
        val winnerIsHumanSeat = winnerConfig != null && !winnerConfig.isComputer &&
            winnerConfig.color == PlayerColor.RED

        if (finalState.mode == GameMode.TOURNAMENT && finalState.tournamentStage != null) {
            val b = _tournamentBracket.value
            if (finalState.tournamentStage == "SEMI_1") {
                val semi1Side = if (winnerIsHumanSeat) "A" else "B"
                val semi1Win = winnerName ?: if (semi1Side == "A") b.semi1.playerA.name else b.semi1.playerB.name
                val semi2PickA = b.semi2.winnerSide == "A" || (b.semi2.winnerSide == null && (b.semi2.winnerName?.let { it == b.semi2.playerA.name } ?: Random.nextBoolean()))
                val semi2Win = b.semi2.winnerName ?: if (semi2PickA) b.semi2.playerA.name else b.semi2.playerB.name
                val semi2Side = b.semi2.winnerSide ?: if (semi2PickA) "A" else "B"
                val semi2Participant = if (semi2Side == "A") b.semi2.playerA else b.semi2.playerB
                val finalMatch = if (semi1Side == "A") {
                    TournamentMatchInfo("final_${System.currentTimeMillis()}", "FINAL", b.semi1.playerA, semi2Participant)
                } else null
                val nextB = b.copy(
                    semi1 = b.semi1.copy(winnerName = semi1Win, winnerSide = semi1Side),
                    semi2 = b.semi2.copy(winnerName = semi2Win, winnerSide = semi2Side),
                    finalMatch = finalMatch
                )
                _tournamentBracket.value = nextB
                prefs.saveTournamentBracket(nextB)
            } else if (finalState.tournamentStage == "FINAL") {
                val champSide = if (winnerIsHumanSeat) "A" else "B"
                val champ = winnerName ?: if (champSide == "A") b.finalMatch?.playerA?.name else b.finalMatch?.playerB?.name
                wonCup = champSide == "A"
                val nextB = b.copy(
                    championName = champ,
                    championSide = champSide,
                    rewardClaimed = true
                )
                _tournamentBracket.value = nextB
                prefs.saveTournamentBracket(nextB)
            }
        }

        val totalCoins = baseCoins + if (wonCup) 130 else 0
        val primaryCaptures = finalState.stats[finalState.players.first().color]?.captures ?: 0
        val p = _profile.value
        val updated = p.copy(
            coins = p.coins + totalCoins,
            xp = p.xp + xpEarned,
            matchesPlayed = p.matchesPlayed + 1,
            matchesWon = p.matchesWon + if (humanWon) 1 else 0,
            tournamentsWon = p.tournamentsWon + if (wonCup) 1 else 0,
            totalCaptures = p.totalCaptures + primaryCaptures
        )
        _profile.value = updated
        prefs.saveProfile(updated)
        _lastRewards.value = totalCoins to xpEarned
    }

    fun playAgain() {
        val current = _gameState.value ?: return
        playButtonClick()
        launchMatch(
            LudoEngine.createInitialState(
                players = current.players,
                mode = current.mode,
                difficulty = current.difficulty,
                tournamentStage = current.tournamentStage,
                teamControlMode = current.teamControlMode,
                diceMode = current.diceMode
            )
        )
    }

    private fun commitState(state: GameState) {
        _gameState.value = state
        if (state.turnPhase == TurnPhase.GAME_OVER) {
            prefs.clearSavedMatch()
            _savedMatch.value = null
        } else {
            prefs.saveMatch(state)
            _savedMatch.value = state
        }
    }

    private fun scheduleAiIfNeeded() {
        aiJob?.cancel()
        val current = _gameState.value ?: return
        if (current.turnPhase == TurnPhase.GAME_OVER) return
        val active = current.players[current.currentTurnIndex]
        if (!active.isComputer) return

        val pauseMs = if (_settings.value.fastAi) 280L else 560L
        aiJob = viewModelScope.launch {
            delay(pauseMs)
            val latest = _gameState.value ?: return@launch
            if (latest.turnPhase == TurnPhase.WAITING_ROLL) {
                rollDice()
            } else if (latest.turnPhase == TurnPhase.WAITING_MOVE && latest.validTokenIds.isNotEmpty()) {
                val chosen = LudoEngine.pickBestAiMove(latest, latest.difficulty)
                moveToken(chosen)
            }
        }
    }

    override fun onCleared() {
        aiJob?.cancel()
        moveJob?.cancel()
        soundManager.release()
        super.onCleared()
    }
}
