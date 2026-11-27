package com.ludomaster.pro.data

import android.content.Context
import com.ludomaster.pro.domain.AiDifficulty
import com.ludomaster.pro.domain.AppLanguage
import com.ludomaster.pro.domain.BuiltInSoundPreset
import com.ludomaster.pro.domain.CategorySoundConfig
import com.ludomaster.pro.domain.DiceMode
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.GameSettings
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.GraphicsQuality
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.PlayerConfig
import com.ludomaster.pro.domain.PlayerStats
import com.ludomaster.pro.domain.SoundCategory
import com.ludomaster.pro.domain.TeamControlMode
import com.ludomaster.pro.domain.TokenState
import com.ludomaster.pro.domain.TournamentBracket
import com.ludomaster.pro.domain.TournamentMatchInfo
import com.ludomaster.pro.domain.TournamentParticipant
import com.ludomaster.pro.domain.TurnPhase
import com.ludomaster.pro.domain.UserProfile
import org.json.JSONArray
import org.json.JSONObject

class LudoPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("ludo_master_pro_prefs", Context.MODE_PRIVATE)

    private fun parseDifficulty(raw: String): AiDifficulty = when (raw) {
        "EASY", "CASUAL" -> AiDifficulty.EASY
        "MEDIUM" -> AiDifficulty.MEDIUM
        else -> AiDifficulty.HARD
    }

    fun loadSettings(): GameSettings {
        val legacySound = prefs.getBoolean("sound_enabled", true)
        val studioMap = mutableMapOf<SoundCategory, CategorySoundConfig>()
        val studioJsonStr = prefs.getString("sound_studio_json", null)
        val studioJson = try {
            if (studioJsonStr != null) JSONObject(studioJsonStr) else null
        } catch (_: Exception) {
            null
        }

        SoundCategory.entries.forEach { cat ->
            val obj = studioJson?.optJSONObject(cat.id)
            if (obj != null) {
                val presetName = obj.optString("preset", BuiltInSoundPreset.CLASSIC.name)
                val preset = runCatching {
                    BuiltInSoundPreset.valueOf(presetName)
                }.getOrDefault(BuiltInSoundPreset.CLASSIC)
                val path = if (obj.isNull("customFilePath")) null else obj.optString("customFilePath", "").ifBlank { null }
                val fileName = if (obj.isNull("customFileName")) null else obj.optString("customFileName", "").ifBlank { null }
                studioMap[cat] = CategorySoundConfig(
                    preset = preset,
                    customFilePath = path,
                    customFileName = fileName,
                    volume = obj.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f),
                    muted = obj.optBoolean("muted", false)
                )
            } else {
                studioMap[cat] = CategorySoundConfig()
            }
        }

        val graphicsQuality = runCatching {
            GraphicsQuality.valueOf(prefs.getString("graphics_quality", GraphicsQuality.HIGH.name) ?: GraphicsQuality.HIGH.name)
        }.getOrDefault(GraphicsQuality.HIGH)

        val language = runCatching {
            AppLanguage.valueOf(prefs.getString("app_language", AppLanguage.EN.name) ?: AppLanguage.EN.name)
        }.getOrDefault(AppLanguage.EN)

        return GameSettings(
            sfxEnabled = prefs.getBoolean("sfx_enabled", legacySound),
            musicEnabled = prefs.getBoolean("music_enabled", true),
            masterVolume = prefs.getFloat("master_volume", 1.0f).coerceIn(0f, 1f),
            masterMuted = prefs.getBoolean("master_muted", false),
            sfxVolume = prefs.getFloat("sfx_volume", 0.85f).coerceIn(0f, 1f),
            musicVolume = prefs.getFloat("music_volume", 0.55f).coerceIn(0f, 1f),
            soundStudio = studioMap,
            studioLightSurface = prefs.getBoolean("studio_light_surface", false),
            vibrationEnabled = prefs.getBoolean("vibration_enabled", true),
            threeSixesForfeit = prefs.getBoolean("three_sixes", true),
            autoMoveSingleOption = prefs.getBoolean("auto_move", false),
            fastAi = prefs.getBoolean("fast_ai", false),
            progressiveLuckyDice = prefs.getBoolean("progressive_lucky_dice", true),
            showDiceProbability = prefs.getBoolean("show_dice_probability", true),
            smartMoveAssistant = prefs.getBoolean("smart_move_assistant", true),
            graphicsQuality = graphicsQuality,
            animationsEnabled = prefs.getBoolean("animations_enabled", true),
            language = language
        )
    }

    fun saveSettings(settings: GameSettings) {
        val studioJson = JSONObject()
        settings.soundStudio.forEach { (cat, cfg) ->
            studioJson.put(cat.id, JSONObject().apply {
                put("preset", cfg.preset.name)
                put("customFilePath", cfg.customFilePath ?: JSONObject.NULL)
                put("customFileName", cfg.customFileName ?: JSONObject.NULL)
                put("volume", cfg.volume.coerceIn(0f, 1f).toDouble())
                put("muted", cfg.muted)
            })
        }

        prefs.edit()
            .putBoolean("sfx_enabled", settings.sfxEnabled)
            .putBoolean("music_enabled", settings.musicEnabled)
            .putFloat("master_volume", settings.masterVolume.coerceIn(0f, 1f))
            .putBoolean("master_muted", settings.masterMuted)
            .putFloat("sfx_volume", settings.sfxVolume.coerceIn(0f, 1f))
            .putFloat("music_volume", settings.musicVolume.coerceIn(0f, 1f))
            .putString("sound_studio_json", studioJson.toString())
            .putBoolean("studio_light_surface", settings.studioLightSurface)
            .putBoolean("vibration_enabled", settings.vibrationEnabled)
            .putBoolean("three_sixes", settings.threeSixesForfeit)
            .putBoolean("auto_move", settings.autoMoveSingleOption)
            .putBoolean("fast_ai", settings.fastAi)
            .putBoolean("progressive_lucky_dice", settings.progressiveLuckyDice)
            .putBoolean("show_dice_probability", settings.showDiceProbability)
            .putBoolean("smart_move_assistant", settings.smartMoveAssistant)
            .putString("graphics_quality", settings.graphicsQuality.name)
            .putBoolean("animations_enabled", settings.animationsEnabled)
            .putString("app_language", settings.language.name)
            .apply()
    }

    fun loadProfile(): UserProfile {
        val rawName = prefs.getString("profile_name", "Player 1")?.trim().orEmpty()
        val resolvedName = if (rawName.isEmpty() || rawName == "Champion") "Player 1" else rawName
        return UserProfile(
            name = resolvedName,
            avatarId = prefs.getInt("profile_avatar", 0),
            coins = prefs.getInt("profile_coins", 500),
            xp = prefs.getInt("profile_xp", 120),
            matchesPlayed = prefs.getInt("profile_matches_played", 0),
            matchesWon = prefs.getInt("profile_matches_won", 0),
            tournamentsWon = prefs.getInt("profile_tournaments_won", 0),
            totalCaptures = prefs.getInt("profile_total_captures", 0)
        )
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString("profile_name", profile.name.take(18).ifBlank { "Player 1" })
            .putInt("profile_avatar", profile.avatarId)
            .putInt("profile_coins", profile.coins.coerceAtLeast(0))
            .putInt("profile_xp", profile.xp.coerceAtLeast(0))
            .putInt("profile_matches_played", profile.matchesPlayed.coerceAtLeast(0))
            .putInt("profile_matches_won", profile.matchesWon.coerceAtLeast(0))
            .putInt("profile_tournaments_won", profile.tournamentsWon.coerceAtLeast(0))
            .putInt("profile_total_captures", profile.totalCaptures.coerceAtLeast(0))
            .apply()
    }

    fun saveTournamentBracket(bracket: TournamentBracket?) {
        if (bracket == null) {
            prefs.edit().remove("tournament_json").apply()
            return
        }
        fun matchToJson(m: TournamentMatchInfo): JSONObject = JSONObject().apply {
            put("matchId", m.matchId)
            put("stage", m.stage)
            put("winnerName", m.winnerName ?: JSONObject.NULL)
            put("playerA", JSONObject().apply {
                put("name", m.playerA.name)
                put("isComputer", m.playerA.isComputer)
                put("avatarId", m.playerA.avatarId)
            })
            put("playerB", JSONObject().apply {
                put("name", m.playerB.name)
                put("isComputer", m.playerB.isComputer)
                put("avatarId", m.playerB.avatarId)
            })
        }
        val root = JSONObject().apply {
            put("id", bracket.id)
            put("difficulty", bracket.difficulty.name)
            put("semi1", matchToJson(bracket.semi1))
            put("semi2", matchToJson(bracket.semi2))
            put("finalMatch", bracket.finalMatch?.let { matchToJson(it) } ?: JSONObject.NULL)
            put("championName", bracket.championName ?: JSONObject.NULL)
            put("rewardClaimed", bracket.rewardClaimed)
        }
        prefs.edit().putString("tournament_json", root.toString()).apply()
    }

    fun loadTournamentBracket(): TournamentBracket? {
        val raw = prefs.getString("tournament_json", null) ?: return null
        return try {
            fun jsonToMatch(obj: JSONObject): TournamentMatchInfo {
                val pA = obj.getJSONObject("playerA")
                val pB = obj.getJSONObject("playerB")
                return TournamentMatchInfo(
                    matchId = obj.getString("matchId"),
                    stage = obj.getString("stage"),
                    playerA = TournamentParticipant(pA.getString("name"), pA.getBoolean("isComputer"), pA.getInt("avatarId")),
                    playerB = TournamentParticipant(pB.getString("name"), pB.getBoolean("isComputer"), pB.getInt("avatarId")),
                    winnerName = if (obj.isNull("winnerName")) null else obj.getString("winnerName")
                )
            }
            val root = JSONObject(raw)
            TournamentBracket(
                id = root.getString("id"),
                difficulty = parseDifficulty(root.getString("difficulty")),
                semi1 = jsonToMatch(root.getJSONObject("semi1")),
                semi2 = jsonToMatch(root.getJSONObject("semi2")),
                finalMatch = if (root.isNull("finalMatch")) null else jsonToMatch(root.getJSONObject("finalMatch")),
                championName = if (root.isNull("championName")) null else root.getString("championName"),
                rewardClaimed = root.optBoolean("rewardClaimed", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveMatch(state: GameState) {
        if (state.turnPhase == TurnPhase.GAME_OVER) {
            clearSavedMatch()
            return
        }
        val root = JSONObject().apply {
            put("matchId", state.matchId)
            put("mode", state.mode.name)
            put("difficulty", state.difficulty.name)
            put("currentTurnIndex", state.currentTurnIndex)
            put("turnPhase", state.turnPhase.name)
            put("diceValue", state.diceValue ?: JSONObject.NULL)
            put("consecutiveSixes", state.consecutiveSixes)
            put("turnCount", state.turnCount)
            put("lastEventMessage", state.lastEventMessage)
            put("recommendedTokenId", state.recommendedTokenId ?: JSONObject.NULL)
            put("lucky7BonusCoinsEarned", state.lucky7BonusCoinsEarned)
            put("tournamentStage", state.tournamentStage ?: JSONObject.NULL)
            put("teamControlMode", state.teamControlMode?.name ?: JSONObject.NULL)
            put("diceMode", state.diceMode?.name ?: JSONObject.NULL)
            put("winningTeam", state.winningTeam ?: JSONObject.NULL)
            put("updatedAt", state.updatedAt)

            put("players", JSONArray().apply {
                state.players.forEach { p ->
                    put(JSONObject().apply {
                        put("color", p.color.name)
                        put("name", p.name)
                        put("isComputer", p.isComputer)
                        put("avatarId", p.avatarId)
                    })
                }
            })

            put("tokens", JSONObject().apply {
                state.tokens.forEach { (color, list) ->
                    put(color.name, JSONArray().apply {
                        list.forEach { t ->
                            put(JSONObject().apply {
                                put("id", t.id)
                                put("slotIndex", t.slotIndex)
                                put("progress", t.progress)
                            })
                        }
                    })
                }
            })

            put("stats", JSONObject().apply {
                state.stats.forEach { (color, s) ->
                    put(color.name, JSONObject().apply {
                        put("captures", s.captures)
                        put("sixesRolled", s.sixesRolled)
                        put("tokensHome", s.tokensHome)
                        put("finishOrder", s.finishOrder ?: JSONObject.NULL)
                    })
                }
            })

            put("missCounters", JSONObject().apply {
                state.missCounters.forEach { (color, cnt) -> put(color.name, cnt) }
            })
            put("lucky7Meter", JSONObject().apply {
                state.lucky7Meter.forEach { (color, cnt) -> put(color.name, cnt) }
            })

            put("validTokenIds", JSONArray(state.validTokenIds))
            put("finishedOrder", JSONArray(state.finishedOrder.map { it.name }))
        }
        prefs.edit().putString("saved_match_json", root.toString()).apply()
    }

    fun loadSavedMatch(): GameState? {
        val raw = prefs.getString("saved_match_json", null) ?: return null
        return try {
            val root = JSONObject(raw)
            val playersArr = root.getJSONArray("players")
            val players = (0 until playersArr.length()).map { i ->
                val obj = playersArr.getJSONObject(i)
                PlayerConfig(
                    color = PlayerColor.valueOf(obj.getString("color")),
                    name = obj.getString("name"),
                    isComputer = obj.getBoolean("isComputer"),
                    avatarId = obj.optInt("avatarId", i)
                )
            }
            val tokensObj = root.getJSONObject("tokens")
            val tokens = PlayerColor.entries.associateWith { color ->
                val arr = tokensObj.getJSONArray(color.name)
                (0 until arr.length()).map { i ->
                    val t = arr.getJSONObject(i)
                    TokenState(
                        id = t.getString("id"),
                        color = color,
                        slotIndex = t.getInt("slotIndex"),
                        progress = t.getInt("progress")
                    )
                }
            }
            val statsObj = root.getJSONObject("stats")
            val stats = PlayerColor.entries.associateWith { color ->
                val s = statsObj.getJSONObject(color.name)
                PlayerStats(
                    captures = s.getInt("captures"),
                    sixesRolled = s.getInt("sixesRolled"),
                    tokensHome = s.getInt("tokensHome"),
                    finishOrder = if (s.isNull("finishOrder")) null else s.getInt("finishOrder")
                )
            }
            val missesObj = root.optJSONObject("missCounters")
            val missCounters = PlayerColor.entries.associateWith { c -> missesObj?.optInt(c.name, 0) ?: 0 }
            val meterObj = root.optJSONObject("lucky7Meter")
            val lucky7Meter = PlayerColor.entries.associateWith { c -> meterObj?.optInt(c.name, 0) ?: 0 }

            val validIdsArr = root.getJSONArray("validTokenIds")
            val validIds = (0 until validIdsArr.length()).map { validIdsArr.getString(it) }
            val finishedArr = root.getJSONArray("finishedOrder")
            val finishedOrder = (0 until finishedArr.length()).map { PlayerColor.valueOf(finishedArr.getString(it)) }

            GameState(
                matchId = root.getString("matchId"),
                mode = GameMode.valueOf(root.getString("mode")),
                difficulty = parseDifficulty(root.getString("difficulty")),
                players = players,
                tokens = tokens,
                stats = stats,
                missCounters = missCounters,
                recommendedTokenId = if (root.isNull("recommendedTokenId")) null else root.optString("recommendedTokenId", "").ifBlank { null },
                lucky7Meter = lucky7Meter,
                lucky7BonusCoinsEarned = root.optInt("lucky7BonusCoinsEarned", 0),
                tournamentStage = if (root.isNull("tournamentStage")) null else root.optString("tournamentStage", "").ifBlank { null },
                teamControlMode = if (root.isNull("teamControlMode")) null else runCatching {
                    TeamControlMode.valueOf(root.getString("teamControlMode"))
                }.getOrNull(),
                diceMode = if (root.isNull("diceMode")) null else runCatching {
                    DiceMode.valueOf(root.getString("diceMode"))
                }.getOrNull(),
                winningTeam = if (root.isNull("winningTeam")) null else root.optInt("winningTeam"),
                currentTurnIndex = root.getInt("currentTurnIndex"),
                turnPhase = TurnPhase.valueOf(root.getString("turnPhase")),
                diceValue = if (root.isNull("diceValue")) null else root.getInt("diceValue"),
                consecutiveSixes = root.getInt("consecutiveSixes"),
                validTokenIds = validIds,
                turnCount = root.getInt("turnCount"),
                lastEventMessage = root.getString("lastEventMessage"),
                finishedOrder = finishedOrder,
                updatedAt = root.getLong("updatedAt")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearSavedMatch() {
        prefs.edit().remove("saved_match_json").apply()
    }
}
