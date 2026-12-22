package com.ludomaster.pro.domain

import java.security.SecureRandom
import kotlin.random.Random

object LudoEngine {

    private val secureRng = SecureRandom()

    fun getSixProbability(consecutiveMisses: Int): Double {
        val misses = consecutiveMisses.coerceAtLeast(0)
        return when {
            misses == 0 -> 1.0 / 6.0
            misses == 1 -> 0.20
            misses == 2 -> 0.25
            misses == 3 -> 1.0 / 3.0
            misses == 4 -> 0.50
            else -> 0.60
        }
    }

    fun rollProgressiveDie(consecutiveMisses: Int, progressiveEnabled: Boolean): Int {
        if (!progressiveEnabled) {
            return secureRng.nextInt(6) + 1
        }
        val sixProb = getSixProbability(consecutiveMisses)
        val r = secureRng.nextDouble().coerceIn(0.0, 0.999999999)
        if (r < sixProb) return 6
        val nonSixSpan = 1.0 - sixProb
        val bucket = (((r - sixProb) / nonSixSpan) * 5.0).toInt()
        return (bucket + 1).coerceIn(1, 5)
    }

    fun isLuckyDiceActive(state: GameState, settings: GameSettings): Boolean = when (state.diceMode) {
        DiceMode.STANDARD_RANDOM -> false
        DiceMode.LUCKY_DICE -> true
        null -> settings.progressiveLuckyDice
    }

    fun buildDefaultPlayers(
        playerCount: Int,
        mode: GameMode,
        profile: UserProfile? = null,
        seatProfiles: Map<PlayerColor, SeatProfile>? = null
    ): List<PlayerConfig> {
        val activeColors = when (playerCount) {
            2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
            else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        }
        val aiOpponentMode = mode == GameMode.VS_COMPUTER ||
            mode == GameMode.DUO_AI ||
            mode == GameMode.LUCKY_7 ||
            mode == GameMode.TOURNAMENT

        val customProfileName = profile?.name?.trim()
            ?.take(MAX_PLAYER_NAME_LENGTH)
            ?.takeIf { it.isNotEmpty() && it != "Champion" && it != "Player 1" }

        return activeColors.mapIndexed { index, color ->
            val isBot = aiOpponentMode && index > 0
            val savedSeat = seatProfiles?.get(color)
            val useSavedSeat = savedSeat != null && (savedSeat.isCustom || (!isBot && index == 0))
            val pName = when {
                useSavedSeat && savedSeat != null -> sanitizePlayerName(savedSeat.name, "Player ${index + 1}")
                index == 0 && !isBot && customProfileName != null -> customProfileName
                else -> "Player ${index + 1}"
            }
            val resolvedAvatarId = when {
                useSavedSeat && savedSeat != null -> savedSeat.avatarId
                index == 0 && !isBot && profile != null -> profile.avatarId
                isBot -> 9 // Mecha Bot avatar by default for CPU unless customized
                else -> defaultSeatAvatarId(color)
            }
            val resolvedCustomPath = when {
                useSavedSeat && savedSeat != null -> savedSeat.customAvatarPath
                index == 0 && !isBot && profile != null -> profile.customAvatarPath
                else -> null
            }
            PlayerConfig(
                color = color,
                name = pName,
                isComputer = isBot,
                avatarId = resolvedAvatarId,
                customAvatarPath = resolvedCustomPath,
                playerId = savedSeat?.playerId ?: "player_${color.name.lowercase()}"
            )
        }
    }

    fun getPartnerColor(color: PlayerColor): PlayerColor = when (color) {
        PlayerColor.RED -> PlayerColor.YELLOW
        PlayerColor.YELLOW -> PlayerColor.RED
        PlayerColor.GREEN -> PlayerColor.BLUE
        PlayerColor.BLUE -> PlayerColor.GREEN
    }

    fun getTeamId(color: PlayerColor): Int =
        if (color == PlayerColor.RED || color == PlayerColor.YELLOW) 1 else 2

    fun getTeamColors(teamId: Int): Pair<PlayerColor, PlayerColor> =
        if (teamId == 1) PlayerColor.RED to PlayerColor.YELLOW
        else PlayerColor.GREEN to PlayerColor.BLUE

    fun isSameTeam(state: GameState, a: PlayerColor, b: PlayerColor): Boolean {
        if (a == b) return true
        if (state.mode != GameMode.TEAM_2V2) return false
        return getTeamId(a) == getTeamId(b)
    }

    fun hasFinishedAllOwnTokens(state: GameState, color: PlayerColor): Boolean =
        state.tokens.getValue(color).all { it.progress == 56 }

    fun formatOrdinal(rank: Int): String {
        val n = rank.coerceAtLeast(1)
        val mod100 = n % 100
        if (mod100 in 11..13) return "${n}th"
        return when (n % 10) {
            1 -> "${n}st"
            2 -> "${n}nd"
            3 -> "${n}rd"
            else -> "${n}th"
        }
    }

    fun getHumanFinishRank(state: GameState, color: PlayerColor): Int? {
        val player = state.players.firstOrNull { it.color == color } ?: return null
        if (player.isComputer) return null
        val idx = state.humanFinishedOrder.indexOf(color)
        return if (idx >= 0) idx + 1 else null
    }

    fun getTeamTokensHomeCount(state: GameState, teamId: Int): Int {
        val (c1, c2) = getTeamColors(teamId)
        return state.tokens.getValue(c1).count { it.progress == 56 } +
            state.tokens.getValue(c2).count { it.progress == 56 }
    }

    fun getControllableColors(state: GameState, activeColor: PlayerColor): List<PlayerColor> {
        if (state.mode != GameMode.TEAM_2V2) return listOf(activeColor)
        val partner = getPartnerColor(activeColor)
        val controlMode = state.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER
        if (controlMode == TeamControlMode.FULL_CONTROL) {
            return listOf(activeColor, partner)
        }
        return if (hasFinishedAllOwnTokens(state, activeColor)) {
            listOf(partner)
        } else {
            listOf(activeColor)
        }
    }

    fun buildDefaultTeamPlayers(
        profile: UserProfile? = null,
        seatProfiles: Map<PlayerColor, SeatProfile>? = null
    ): List<PlayerConfig> {
        val customProfileName = profile?.name?.trim()
            ?.take(MAX_PLAYER_NAME_LENGTH)
            ?.takeIf { it.isNotEmpty() && it != "Champion" && it != "Player 1" }

        fun buildSeat(color: PlayerColor, fallbackName: String, fallbackAvatar: Int): PlayerConfig {
            val saved = seatProfiles?.get(color)
            val resolvedName = when {
                saved != null && saved.isCustom -> sanitizePlayerName(saved.name, fallbackName)
                color == PlayerColor.RED && customProfileName != null -> customProfileName
                else -> fallbackName
            }
            val resolvedAvatar = when {
                saved != null && (saved.isCustom || color == PlayerColor.RED) -> saved.avatarId
                color == PlayerColor.RED && profile != null -> profile.avatarId
                else -> fallbackAvatar
            }
            val resolvedPhoto = when {
                saved != null && (saved.isCustom || color == PlayerColor.RED) -> saved.customAvatarPath
                color == PlayerColor.RED && profile != null -> profile.customAvatarPath
                else -> null
            }
            return PlayerConfig(
                color = color,
                name = resolvedName,
                isComputer = false,
                avatarId = resolvedAvatar,
                customAvatarPath = resolvedPhoto,
                playerId = saved?.playerId ?: "player_${color.name.lowercase()}"
            )
        }

        return listOf(
            buildSeat(PlayerColor.RED, "Player 1", 0),
            buildSeat(PlayerColor.GREEN, "Opponent 1", 2),
            buildSeat(PlayerColor.YELLOW, "Partner 1", 4),
            buildSeat(PlayerColor.BLUE, "Opponent 2", 6)
        )
    }

    fun createInitialState(
        players: List<PlayerConfig>,
        mode: GameMode,
        difficulty: AiDifficulty,
        tournamentStage: String? = null,
        teamControlMode: TeamControlMode? = null,
        diceMode: DiceMode? = null
    ): GameState {
        val tokens = PlayerColor.entries.associateWith { color ->
            (0..3).map { slot ->
                TokenState(id = "${color.name}_$slot", color = color, slotIndex = slot, progress = -1)
            }
        }
        val stats = PlayerColor.entries.associateWith { PlayerStats() }
        val zeroMap = PlayerColor.entries.associateWith { 0 }

        val cleanedPlayers = players.map { p ->
            p.copy(name = sanitizePlayerName(p.name, defaultSeatName(p.color)))
        }

        val randomizedPlayers = if (mode == GameMode.TEAM_2V2) {
            val clockwise = listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
                .mapNotNull { c -> cleanedPlayers.firstOrNull { it.color == c } }
                .ifEmpty { cleanedPlayers }
            val startOffset = if (clockwise.isNotEmpty()) secureRng.nextInt(clockwise.size) else 0
            clockwise.drop(startOffset) + clockwise.take(startOffset)
        } else {
            cleanedPlayers.toMutableList().also { list ->
                for (i in list.size - 1 downTo 1) {
                    val j = secureRng.nextInt(i + 1)
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
        }

        return GameState(
            matchId = "match_${System.currentTimeMillis()}_${secureRng.nextInt(100000)}",
            mode = mode,
            difficulty = difficulty,
            players = randomizedPlayers,
            tokens = tokens,
            stats = stats,
            missCounters = zeroMap,
            lucky7Meter = zeroMap,
            tournamentStage = tournamentStage,
            teamControlMode = if (mode == GameMode.TEAM_2V2) (teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) else null,
            diceMode = diceMode,
            winningTeam = null,
            currentTurnIndex = 0,
            lastEventMessage = "${randomizedPlayers.first().name} rolls first",
            humanFinishedOrder = emptyList(),
            tokenStationZones = deriveTokenStationZones(tokens)
        )
    }

    fun deriveTokenStationZones(tokens: Map<PlayerColor, List<TokenState>>): Map<String, PlayerColor?> {
        val map = mutableMapOf<String, PlayerColor?>()
        for (color in PlayerColor.entries) {
            tokens[color]?.forEach { tok ->
                map[tok.id] = LudoBoardGeometry.getTokenStationZone(tok.color, tok.progress)
            }
        }
        return map
    }

    fun detectStationZoneStep(
        tokenColor: PlayerColor,
        oldProgress: Int,
        newProgress: Int,
        previousZone: PlayerColor?
    ): Pair<Int?, PlayerColor?> {
        if (oldProgress < 0) {
            // Deploying from yard places token on its own start cell (own zone), never an opponent zone
            return null to null
        }
        var runningZone = previousZone ?: LudoBoardGeometry.getTokenStationZone(tokenColor, oldProgress)
        var entryStep: Int? = null
        var enteredZone: PlayerColor? = null
        for (step in (oldProgress + 1)..newProgress) {
            val stepZone = LudoBoardGeometry.getTokenStationZone(tokenColor, step)
            if (stepZone != runningZone) {
                if (stepZone != null && stepZone != tokenColor && enteredZone == null) {
                    entryStep = step
                    enteredZone = stepZone
                }
                runningZone = stepZone
            }
        }
        return entryStep to enteredZone
    }

    fun createTournamentBracket(profile: UserProfile, difficulty: AiDifficulty): TournamentBracket {
        val ts = System.currentTimeMillis()
        val pName = sanitizePlayerName(profile.name, "Player 1")
        return TournamentBracket(
            id = "tour_$ts",
            difficulty = difficulty,
            semi1 = TournamentMatchInfo(
                matchId = "semi1_$ts",
                stage = "SEMI_1",
                playerA = TournamentParticipant(pName, false, profile.avatarId, profile.customAvatarPath, "player_red"),
                playerB = TournamentParticipant("Bot Sapphire", true, 9, null, "bot_sapphire")
            ),
            semi2 = TournamentMatchInfo(
                matchId = "semi2_$ts",
                stage = "SEMI_2",
                playerA = TournamentParticipant("Bot Emerald", true, 10, null, "bot_emerald"),
                playerB = TournamentParticipant("Bot Royal", true, 11, null, "bot_royal")
            )
        )
    }

    fun getValidTokenIds(state: GameState, color: PlayerColor, diceValue: Int): List<String> {
        val controllable = getControllableColors(state, color)
        val valid = mutableListOf<String>()
        for (c in controllable) {
            for (token in state.tokens.getValue(c)) {
                val legal = when {
                    token.progress == 56 -> false
                    token.progress == -1 -> diceValue == 6
                    else -> token.progress + diceValue <= 56
                }
                if (legal) valid.add(token.id)
            }
        }
        return valid
    }

    private fun nextActiveIndex(
        state: GameState,
        fromIndex: Int,
        finishedOrder: List<PlayerColor>,
        humanFinishedOrder: List<PlayerColor> = state.humanFinishedOrder
    ): Int {
        val count = state.players.size
        if (state.mode == GameMode.TEAM_2V2) {
            return (fromIndex + 1) % count
        }
        for (offset in 1..count) {
            val candidateIdx = (fromIndex + offset) % count
            val candidate = state.players[candidateIdx]
            val isCompletedHuman = !candidate.isComputer && (
                candidate.color in humanFinishedOrder ||
                    hasFinishedAllOwnTokens(state, candidate.color)
                )
            if (candidate.color !in finishedOrder && !isCompletedHuman) return candidateIdx
        }
        return fromIndex
    }

    private fun findTokenAcrossColors(
        tokens: Map<PlayerColor, List<TokenState>>,
        tokenId: String
    ): TokenState? {
        for (c in PlayerColor.entries) {
            val found = tokens[c]?.firstOrNull { it.id == tokenId }
            if (found != null) return found
        }
        return null
    }

    fun scoreTokenMove(
        state: GameState,
        color: PlayerColor,
        token: TokenState,
        dice: Int
    ): Double {
        val tokenColor = token.color
        val oldProg = token.progress
        val newProg = if (oldProg == -1) 0 else oldProg + dice
        var score = 0.0

        if (newProg == 56) score += 135.0
        if (oldProg <= 50 && newProg in 51..55) score += 82.0

        val newTrack = LudoBoardGeometry.getGlobalTrackIndex(tokenColor, newProg)
        if (newTrack != null && newTrack !in LudoBoardGeometry.SAFE_TRACK_INDICES) {
            val hitsOpp = state.players.any { opp ->
                !isSameTeam(state, tokenColor, opp.color) && state.tokens.getValue(opp.color).any {
                    LudoBoardGeometry.getGlobalTrackIndex(opp.color, it.progress) == newTrack
                }
            }
            if (hitsOpp) score += 105.0
        }

        if (oldProg == -1) score += 62.0
        if (newTrack != null && newTrack in LudoBoardGeometry.SAFE_TRACK_INDICES) score += 45.0

        val oldTrack = LudoBoardGeometry.getGlobalTrackIndex(tokenColor, oldProg)
        if (oldTrack != null && oldTrack in LudoBoardGeometry.SAFE_TRACK_INDICES) {
            score -= 12.0
        }

        if (newTrack != null && newTrack !in LudoBoardGeometry.SAFE_TRACK_INDICES) {
            for (opp in state.players) {
                if (isSameTeam(state, tokenColor, opp.color)) continue
                for (ot in state.tokens.getValue(opp.color)) {
                    val oppTrack = LudoBoardGeometry.getGlobalTrackIndex(opp.color, ot.progress) ?: continue
                    val dist = (newTrack - oppTrack + 52) % 52
                    if (dist in 1..6) {
                        score -= 26.0
                    }
                }
            }
        }

        score += newProg * 0.45
        return score
    }

    fun computeSmartRecommendation(
        state: GameState,
        color: PlayerColor,
        dice: Int,
        validIds: List<String>
    ): String? {
        if (validIds.isEmpty()) return null
        if (validIds.size == 1) return validIds.first()
        var bestId = validIds.first()
        var bestScore = Double.NEGATIVE_INFINITY
        for (id in validIds) {
            val tok = findTokenAcrossColors(state.tokens, id) ?: continue
            val sc = scoreTokenMove(state, color, tok, dice)
            if (sc > bestScore) {
                bestScore = sc
                bestId = id
            }
        }
        return bestId
    }

    fun applyDiceRoll(state: GameState, rolledValue: Int, settings: GameSettings): Pair<GameState, Boolean> {
        val activePlayer = state.players[state.currentTurnIndex]
        val color = activePlayer.color
        val newSixes = if (rolledValue == 6) state.consecutiveSixes + 1 else 0

        val updatedMisses = state.missCounters.toMutableMap().apply {
            val prev = this[color] ?: 0
            put(color, if (rolledValue == 6) 0 else prev + 1)
        }

        val currentStats = state.stats.getValue(color)
        val updatedStats = state.stats.toMutableMap().apply {
            put(color, currentStats.copy(sixesRolled = currentStats.sixesRolled + if (rolledValue == 6) 1 else 0))
        }

        if (settings.threeSixesForfeit && newSixes >= 3) {
            val nextIdx = nextActiveIndex(state, state.currentTurnIndex, state.finishedOrder)
            return state.copy(
                stats = updatedStats,
                missCounters = updatedMisses,
                recommendedTokenId = null,
                diceValue = rolledValue,
                consecutiveSixes = 0,
                validTokenIds = emptyList(),
                turnPhase = TurnPhase.WAITING_ROLL,
                currentTurnIndex = nextIdx,
                turnCount = state.turnCount + 1,
                lastEventMessage = "${activePlayer.name} rolled three 6s — turn passed",
                updatedAt = System.currentTimeMillis()
            ) to true
        }

        val validIds = getValidTokenIds(state, color, rolledValue)
        if (validIds.isEmpty()) {
            val nextIdx = nextActiveIndex(state, state.currentTurnIndex, state.finishedOrder)
            return state.copy(
                stats = updatedStats,
                missCounters = updatedMisses,
                recommendedTokenId = null,
                diceValue = rolledValue,
                consecutiveSixes = 0,
                validTokenIds = emptyList(),
                turnPhase = TurnPhase.WAITING_ROLL,
                currentTurnIndex = nextIdx,
                turnCount = state.turnCount + 1,
                lastEventMessage = "${activePlayer.name} rolled $rolledValue — no legal moves",
                updatedAt = System.currentTimeMillis()
            ) to true
        }

        val recommended = if (!activePlayer.isComputer && settings.smartMoveAssistant) {
            computeSmartRecommendation(state, color, rolledValue, validIds)
        } else {
            null
        }

        return state.copy(
            stats = updatedStats,
            missCounters = updatedMisses,
            recommendedTokenId = recommended,
            diceValue = rolledValue,
            consecutiveSixes = newSixes,
            validTokenIds = validIds,
            turnPhase = TurnPhase.WAITING_MOVE,
            lastEventMessage = "${activePlayer.name} rolled $rolledValue",
            updatedAt = System.currentTimeMillis()
        ) to false
    }

    fun executeMove(state: GameState, tokenId: String): MoveOutcome {
        val activePlayer = state.players[state.currentTurnIndex]
        val moverColor = activePlayer.color
        val dice = state.diceValue ?: 0
        val controllableColors = getControllableColors(state, moverColor)

        val mutableTokens = state.tokens.mapValues { (_, list) -> list.toMutableList() }.toMutableMap()
        var target: TokenState? = null
        var targetList: MutableList<TokenState>? = null
        var idx = -1
        for (c in controllableColors) {
            val list = mutableTokens.getValue(c)
            val foundIdx = list.indexOfFirst { it.id == tokenId }
            if (foundIdx >= 0) {
                target = list[foundIdx]
                targetList = list
                idx = foundIdx
                break
            }
        }
        require(target != null && targetList != null && idx >= 0) {
            "Token $tokenId not found or not controllable by $moverColor"
        }
        val isLegalMove = target.progress != 56 &&
            if (target.progress == -1) dice == 6 else (dice > 0 && target.progress + dice <= 56)
        require(isLegalMove) {
            "Token $tokenId is not a legal move for $moverColor with roll $dice"
        }

        val tokenColor = target.color
        val movingPartnerToken = tokenColor != moverColor
        val deployed = target.progress == -1
        val oldProgress = target.progress
        val newProgress = if (deployed) 0 else oldProgress + dice
        val prevZone = LudoBoardGeometry.getTokenStationZone(tokenColor, oldProgress)
        val (_, enteredOpponentStationZone) = detectStationZoneStep(
            tokenColor = tokenColor,
            oldProgress = oldProgress,
            newProgress = newProgress,
            previousZone = prevZone
        )
        targetList[idx] = target.copy(progress = newProgress)

        val reachedHome = oldProgress < 56 && newProgress == 56
        var capturedId: String? = null

        val landingTrack = LudoBoardGeometry.getGlobalTrackIndex(tokenColor, newProgress)
        val landedOnSafeSquare = landingTrack != null && landingTrack in LudoBoardGeometry.SAFE_TRACK_INDICES
        if (landingTrack != null && !landedOnSafeSquare) {
            for (opp in state.players) {
                if (isSameTeam(state, tokenColor, opp.color)) continue
                val oppList = mutableTokens.getValue(opp.color)
                val oppIdx = oppList.indexOfFirst {
                    LudoBoardGeometry.getGlobalTrackIndex(opp.color, it.progress) == landingTrack
                }
                if (oppIdx >= 0) {
                    capturedId = oppList[oppIdx].id
                    oppList[oppIdx] = oppList[oppIdx].copy(progress = -1)
                    break
                }
            }
        }

        val updatedStationZones = deriveTokenStationZones(mutableTokens)

        // Lucky 7 Offline mode bonus meter
        val prevMeter = state.lucky7Meter[moverColor] ?: 0
        var nextMeter = prevMeter
        var lucky7Triggered = false
        var coinsDelta = 0
        if (state.mode == GameMode.LUCKY_7) {
            val gain = (if (capturedId != null) 2 else 0) +
                (if (landedOnSafeSquare && !deployed) 2 else 0) +
                (if (dice == 6) 2 else 1)
            nextMeter = prevMeter + gain
            if (nextMeter >= 7) {
                lucky7Triggered = true
                nextMeter -= 7
                if (!activePlayer.isComputer) coinsDelta = 25
            }
        }
        val updatedLucky7Meter = state.lucky7Meter.toMutableMap().apply { put(moverColor, nextMeter) }

        val homeCount = targetList.count { it.progress == 56 }
        val tokenOwner = state.players.firstOrNull { it.color == tokenColor }
        val isHumanOwner = tokenOwner != null && !tokenOwner.isComputer

        val finishedOrder = state.finishedOrder.toMutableList()
        val tokenOwnerJustFinished = homeCount == 4 && tokenColor !in finishedOrder
        if (tokenOwnerJustFinished) finishedOrder.add(tokenColor)

        // Human-only completion ranking (strictly ignores computer players)
        val humanFinishedOrder = state.humanFinishedOrder.filter { c ->
            val p = state.players.firstOrNull { it.color == c }
            p != null && !p.isComputer
        }.toMutableList()
        var humanPlayerJustFinished: HumanCompletionEvent? = null
        if (isHumanOwner && homeCount == 4 && tokenColor !in humanFinishedOrder && tokenOwner != null) {
            humanFinishedOrder.add(tokenColor)
            val humanRank = humanFinishedOrder.size
            humanPlayerJustFinished = HumanCompletionEvent(
                color = tokenColor,
                rank = humanRank,
                name = tokenOwner.name,
                avatarId = tokenOwner.avatarId,
                customAvatarPath = tokenOwner.customAvatarPath
            )
        }

        val updatedStats = state.stats.toMutableMap()
        val ownerPrev = updatedStats.getValue(tokenColor)
        val recordedHumanRank = if (isHumanOwner) humanFinishedOrder.indexOf(tokenColor) + 1 else 0
        updatedStats[tokenColor] = ownerPrev.copy(
            tokensHome = homeCount,
            finishOrder = when {
                isHumanOwner && recordedHumanRank > 0 -> recordedHumanRank
                tokenOwnerJustFinished -> finishedOrder.size
                else -> ownerPrev.finishOrder
            }
        )
        if (capturedId != null) {
            val moverPrev = updatedStats.getValue(moverColor)
            updatedStats[moverColor] = moverPrev.copy(captures = moverPrev.captures + 1)
        }

        val humanPlayers = state.players.filter { !it.isComputer }
        val allHumansFinished = humanPlayers.isNotEmpty() &&
            humanPlayers.all { it.color in humanFinishedOrder }
        val computerJustFinished = tokenOwnerJustFinished && (tokenOwner?.isComputer == true)

        var matchFinished = false
        var winner: PlayerColor? = null
        var winningTeam: Int? = null
        if (state.mode == GameMode.TEAM_2V2) {
            val teamId = getTeamId(tokenColor)
            val (tColorA, tColorB) = getTeamColors(teamId)
            val teamAllHome =
                mutableTokens.getValue(tColorA).all { it.progress == 56 } &&
                    mutableTokens.getValue(tColorB).all { it.progress == 56 }
            if (teamAllHome) {
                matchFinished = true
                winningTeam = teamId
                winner = moverColor
            }
        } else if (computerJustFinished) {
            // Preserve exact existing computer finishing & match-ending behavior
            matchFinished = true
            winner = finishedOrder.firstOrNull() ?: tokenColor
        } else if (humanPlayers.isNotEmpty()) {
            // Match ends for human players once ALL participating human players complete all 4 tokens
            matchFinished = allHumansFinished
            winner = if (matchFinished) (humanFinishedOrder.firstOrNull() ?: finishedOrder.firstOrNull()) else null
        } else {
            matchFinished = finishedOrder.isNotEmpty()
            winner = finishedOrder.firstOrNull()
        }

        val unlockedPartnerThisMove =
            !matchFinished &&
                state.mode == GameMode.TEAM_2V2 &&
                tokenOwnerJustFinished &&
                tokenColor == moverColor &&
                ((state.teamControlMode ?: TeamControlMode.UNLOCK_PARTNER) == TeamControlMode.UNLOCK_PARTNER ||
                    !activePlayer.isComputer)

        val activePlayerCompletedNonTeam =
            state.mode != GameMode.TEAM_2V2 &&
                !activePlayer.isComputer &&
                (moverColor in humanFinishedOrder || mutableTokens.getValue(moverColor).all { it.progress == 56 })

        val extraTurn = !matchFinished &&
            !unlockedPartnerThisMove &&
            !activePlayerCompletedNonTeam &&
            !(state.mode != GameMode.TEAM_2V2 && tokenOwnerJustFinished) &&
            (dice == 6 || capturedId != null || reachedHome || lucky7Triggered)

        val nextTurnIdx = when {
            matchFinished -> state.currentTurnIndex
            extraTurn -> state.currentTurnIndex
            else -> nextActiveIndex(
                state.copy(tokens = mutableTokens),
                state.currentTurnIndex,
                finishedOrder,
                humanFinishedOrder
            )
        }

        val partnerTag = if (movingPartnerToken) " (Partner ${tokenColor.displayName})" else ""
        val winnerCfg = state.players.firstOrNull { it.color == winner } ?: activePlayer
        val msg = when {
            unlockedPartnerThisMove -> "${activePlayer.name} finished all 4 tokens — Partner Control Unlocked!"
            humanPlayerJustFinished != null && !matchFinished ->
                "${humanPlayerJustFinished.name} finished ${formatOrdinal(humanPlayerJustFinished.rank)}!"
            matchFinished && state.mode == GameMode.TEAM_2V2 && winningTeam != null ->
                "Team $winningTeam (${if (winningTeam == 1) "Crimson & Gold" else "Emerald & Sapphire"}) wins!"
            matchFinished -> "${winnerCfg.name} wins the match"
            lucky7Triggered -> "${activePlayer.name} hit Lucky 7 — bonus roll"
            capturedId != null -> "${activePlayer.name} captured an opponent — bonus roll"
            reachedHome -> "${activePlayer.name} reached Home$partnerTag — bonus roll"
            deployed -> "${activePlayer.name} deployed a token$partnerTag"
            dice == 6 && extraTurn -> "${activePlayer.name} rolled 6 — bonus roll"
            else -> "${activePlayer.name} moved$partnerTag $dice spaces"
        }

        val nextState = state.copy(
            tokens = mutableTokens,
            stats = updatedStats,
            lucky7Meter = updatedLucky7Meter,
            lucky7BonusCoinsEarned = state.lucky7BonusCoinsEarned + coinsDelta,
            recommendedTokenId = null,
            currentTurnIndex = nextTurnIdx,
            turnPhase = if (matchFinished) TurnPhase.GAME_OVER else TurnPhase.WAITING_ROLL,
            diceValue = null,
            consecutiveSixes = if (extraTurn && dice == 6) state.consecutiveSixes else 0,
            validTokenIds = emptyList(),
            turnCount = if (extraTurn) state.turnCount else state.turnCount + 1,
            lastEventMessage = msg,
            winnerColor = winner,
            winningTeam = winningTeam,
            finishedOrder = finishedOrder,
            humanFinishedOrder = humanFinishedOrder,
            tokenStationZones = updatedStationZones,
            updatedAt = System.currentTimeMillis()
        )

        return MoveOutcome(
            nextState = nextState,
            deployed = deployed,
            capturedTokenId = capturedId,
            landedOnSafeSquare = landedOnSafeSquare,
            reachedHome = reachedHome,
            extraTurn = extraTurn,
            matchFinished = matchFinished,
            lucky7Triggered = lucky7Triggered,
            enteredOpponentStationZone = enteredOpponentStationZone,
            humanPlayerJustFinished = humanPlayerJustFinished
        )
    }

    fun pickBestAiMove(state: GameState, difficulty: AiDifficulty): String {
        val validIds = state.validTokenIds
        if (validIds.size <= 1) return validIds.first()
        if (difficulty == AiDifficulty.EASY && Random.nextFloat() < 0.55f) {
            return validIds.random()
        }
        if (difficulty == AiDifficulty.MEDIUM && Random.nextFloat() < 0.20f) {
            return validIds.random()
        }

        val color = state.players[state.currentTurnIndex].color
        val dice = state.diceValue ?: 0
        var bestId = validIds.first()
        var bestScore = Double.NEGATIVE_INFINITY

        for (id in validIds) {
            val token = findTokenAcrossColors(state.tokens, id) ?: continue
            val score = scoreTokenMove(state, color, token, dice)
            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }
        return bestId
    }

    fun getRankings(state: GameState): List<PlayerRanking> {
        val humanOrder = state.humanFinishedOrder
        data class RankingDraft(
            val player: PlayerConfig,
            val stats: PlayerStats,
            val progressScore: Int,
            val humanFinishRank: Int?
        )
        return state.players
            .map { player ->
                val stats = state.stats.getValue(player.color)
                val progressScore = state.tokens.getValue(player.color)
                    .sumOf { if (it.progress == -1) 0 else it.progress + 1 }
                val humanIdx = if (!player.isComputer) humanOrder.indexOf(player.color) else -1
                val humanFinishRank = if (humanIdx >= 0) humanIdx + 1 else null
                RankingDraft(player, stats, progressScore, humanFinishRank)
            }
            .sortedWith { a, b ->
                if (state.mode == GameMode.TEAM_2V2 && state.winningTeam != null) {
                    val aWinTeam = if (getTeamId(a.player.color) == state.winningTeam) 1 else 0
                    val bWinTeam = if (getTeamId(b.player.color) == state.winningTeam) 1 else 0
                    if (bWinTeam != aWinTeam) return@sortedWith bWinTeam - aWinTeam
                }
                if (a.player.color == state.winnerColor) return@sortedWith -1
                if (b.player.color == state.winnerColor) return@sortedWith 1
                if (state.mode != GameMode.TEAM_2V2) {
                    val aFin = a.humanFinishRank
                    val bFin = b.humanFinishRank
                    if (aFin != null && bFin != null) return@sortedWith aFin - bFin
                    if (aFin != null) return@sortedWith -1
                    if (bFin != null) return@sortedWith 1
                }
                if (b.stats.tokensHome != a.stats.tokensHome) {
                    return@sortedWith b.stats.tokensHome - a.stats.tokensHome
                }
                b.progressScore - a.progressScore
            }
            .mapIndexed { idx, draft ->
                PlayerRanking(
                    player = draft.player,
                    stats = draft.stats,
                    rank = idx + 1,
                    progressScore = draft.progressScore,
                    humanFinishRank = draft.humanFinishRank
                )
            }
    }

    fun calculateMatchRewards(state: GameState, humanWon: Boolean): Pair<Int, Int> {
        val mult = when (state.difficulty) {
            AiDifficulty.HARD -> 1.5
            AiDifficulty.MEDIUM -> 1.2
            AiDifficulty.EASY -> 1.0
        }
        val bonus = when (state.mode) {
            GameMode.TOURNAMENT -> 120
            GameMode.LUCKY_7 -> 45 + state.lucky7BonusCoinsEarned
            else -> 0
        }
        val baseCoins = if (humanWon) 80 else 25
        val baseXp = if (humanWon) 90 else 35
        return ((baseCoins * mult).toInt() + bonus) to (baseXp * mult).toInt()
    }
}
