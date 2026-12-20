package com.example.game.data

import android.content.Context
import android.content.SharedPreferences
import com.example.game.model.BikeCatalog
import com.example.game.model.BikeUpgrades
import com.example.game.model.ChallengeCatalog
import com.example.game.model.ControlType
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSaveData
import com.example.game.model.StageCatalog
import com.example.game.model.UpgradeStat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class GameStorageRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _saveData = MutableStateFlow(loadFromPrefs())
  val saveData: StateFlow<PlayerSaveData> = _saveData.asStateFlow()

  private fun loadFromPrefs(): PlayerSaveData {
    val raw = prefs.getString(KEY_SAVE_JSON, null) ?: return PlayerSaveData()
    return try {
      val root = JSONObject(raw)
      val unlockedArr = root.optJSONArray("unlocked") ?: JSONArray().put("trailblazer")
      val unlockedSet = buildSet {
        for (i in 0 until unlockedArr.length()) {
          add(unlockedArr.getString(i))
        }
        if (isEmpty()) add("trailblazer")
      }

      val upgradesObj = root.optJSONObject("upgrades") ?: JSONObject()
      val upgradesMap = buildMap {
        for (bike in BikeCatalog.bikes) {
          val bObj = upgradesObj.optJSONObject(bike.id)
          if (bObj != null) {
            put(
              bike.id,
              BikeUpgrades(
                engineLevel = bObj.optInt("eng", 1).coerceIn(1, BikeUpgrades.MAX_UPGRADE_LEVEL),
                suspensionLevel = bObj.optInt("susp", 1).coerceIn(1, BikeUpgrades.MAX_UPGRADE_LEVEL),
                gripLevel = bObj.optInt("grip", 1).coerceIn(1, BikeUpgrades.MAX_UPGRADE_LEVEL),
                nitroLevel = bObj.optInt("nitro", 1).coerceIn(1, BikeUpgrades.MAX_UPGRADE_LEVEL),
              ),
            )
          } else {
            put(bike.id, BikeUpgrades())
          }
        }
      }

      val unlockedStagesArr = root.optJSONArray("unlockedStages") ?: JSONArray().put("countryside")
      val unlockedStagesSet = buildSet {
        for (i in 0 until unlockedStagesArr.length()) {
          add(unlockedStagesArr.getString(i))
        }
        if (isEmpty()) add("countryside")
      }

      val equippedBike = root.optString("equippedBike", "trailblazer")
      val validEquippedBike = if (equippedBike in unlockedSet) equippedBike else "trailblazer"
      val equippedStage = root.optString("equippedStage", "countryside")
      val validEquippedStage = if (equippedStage in unlockedStagesSet) equippedStage else "countryside"

      val completedChallengesArr = root.optJSONArray("completedChallenges") ?: JSONArray()
      val completedChallengesSet = buildSet {
        for (i in 0 until completedChallengesArr.length()) {
          add(completedChallengesArr.getString(i))
        }
      }

      val ctrlName = root.optString("controlType", ControlType.BUTTONS.name)
      val ctrlType = ControlType.entries.firstOrNull { it.name == ctrlName } ?: ControlType.BUTTONS
      val gfxName = root.optString("graphicsQuality", GraphicsQuality.HIGH.name)
      val gfxQuality = GraphicsQuality.entries.firstOrNull { it.name == gfxName } ?: GraphicsQuality.HIGH

      PlayerSaveData(
        coins = root.optInt("coins", 100).coerceAtLeast(0),
        gems = root.optInt("gems", 50).coerceAtLeast(0),
        playerName = root.optString("playerName", "Player_001").ifBlank { "Player_001" },
        bestDistanceMeters = root.optInt("bestDist", 0).coerceAtLeast(0),
        bestScore = root.optInt("bestScore", 0).coerceAtLeast(0),
        bestCombo = root.optInt("bestCombo", 1).coerceAtLeast(1),
        equippedBikeId = validEquippedBike,
        equippedLiveryId = root.optString("equippedLivery", "apex_orange"),
        equippedStageId = validEquippedStage,
        unlockedBikeIds = unlockedSet,
        unlockedStageIds = unlockedStagesSet,
        bikeUpgrades = upgradesMap,
        isMuted = root.optBoolean("muted", false),
        musicEnabled = root.optBoolean("musicEnabled", true),
        sfxEnabled = root.optBoolean("sfxEnabled", true),
        hapticsEnabled = root.optBoolean("haptics", true),
        controlType = ctrlType,
        graphicsQuality = gfxQuality,
        language = root.optString("language", "English"),
        dailyRewardClaimedDay = root.optInt("dailyRewardDay", 0).coerceAtLeast(0),
        freeGemsClaims = root.optInt("freeGemsClaims", 0).coerceAtLeast(0),
        completedChallengeIds = completedChallengesSet,
      )
    } catch (_: Exception) {
      PlayerSaveData()
    }
  }

  private fun persist(data: PlayerSaveData) {
    _saveData.value = data
    val root = JSONObject().apply {
      put("coins", data.coins)
      put("gems", data.gems)
      put("playerName", data.playerName)
      put("bestDist", data.bestDistanceMeters)
      put("bestScore", data.bestScore)
      put("bestCombo", data.bestCombo)
      put("equippedBike", data.equippedBikeId)
      put("equippedLivery", data.equippedLiveryId)
      put("equippedStage", data.equippedStageId)
      put("muted", data.isMuted)
      put("musicEnabled", data.musicEnabled)
      put("sfxEnabled", data.sfxEnabled)
      put("haptics", data.hapticsEnabled)
      put("controlType", data.controlType.name)
      put("graphicsQuality", data.graphicsQuality.name)
      put("language", data.language)
      put("dailyRewardDay", data.dailyRewardClaimedDay)
      put("freeGemsClaims", data.freeGemsClaims)
      put("unlocked", JSONArray(data.unlockedBikeIds.toList()))
      put("unlockedStages", JSONArray(data.unlockedStageIds.toList()))
      put("completedChallenges", JSONArray(data.completedChallengeIds.toList()))
      val upg = JSONObject()
      for ((bikeId, u) in data.bikeUpgrades) {
        upg.put(
          bikeId,
          JSONObject().apply {
            put("eng", u.engineLevel)
            put("susp", u.suspensionLevel)
            put("grip", u.gripLevel)
            put("nitro", u.nitroLevel)
          },
        )
      }
      put("upgrades", upg)
    }
    prefs.edit().putString(KEY_SAVE_JSON, root.toString()).apply()
  }

  fun recordRunResult(distanceMeters: Int, score: Int, maxCombo: Int, coinsEarned: Int) {
    val cur = _saveData.value
    persist(
      cur.copy(
        coins = cur.coins + coinsEarned.coerceAtLeast(0),
        bestDistanceMeters = maxOf(cur.bestDistanceMeters, distanceMeters),
        bestScore = maxOf(cur.bestScore, score),
        bestCombo = maxOf(cur.bestCombo, maxCombo),
      )
    )
  }

  fun selectBike(bikeId: String) {
    val cur = _saveData.value
    if (bikeId in cur.unlockedBikeIds) {
      persist(cur.copy(equippedBikeId = bikeId))
    }
  }

  fun unlockBike(bikeId: String): Boolean {
    val cur = _saveData.value
    val spec = BikeCatalog.findBike(bikeId)
    if (bikeId in cur.unlockedBikeIds) {
      persist(cur.copy(equippedBikeId = bikeId))
      return true
    }
    if (cur.coins < spec.unlockCost) return false
    val newUpgrades = cur.bikeUpgrades.toMutableMap().apply {
      putIfAbsent(bikeId, BikeUpgrades())
    }
    persist(
      cur.copy(
        coins = cur.coins - spec.unlockCost,
        unlockedBikeIds = cur.unlockedBikeIds + bikeId,
        equippedBikeId = bikeId,
        bikeUpgrades = newUpgrades,
      )
    )
    return true
  }

  fun upgradeStat(bikeId: String, stat: UpgradeStat): Boolean {
    val cur = _saveData.value
    if (bikeId !in cur.unlockedBikeIds) return false
    val currentUpgrades = cur.upgradesFor(bikeId)
    val currentLevel = currentUpgrades.levelFor(stat)
    if (currentLevel >= BikeUpgrades.MAX_UPGRADE_LEVEL) return false
    val cost = BikeCatalog.upgradeCost(currentLevel)
    if (cur.coins < cost) return false

    val updatedMap = cur.bikeUpgrades.toMutableMap()
    updatedMap[bikeId] = currentUpgrades.withIncrement(stat)
    persist(cur.copy(coins = cur.coins - cost, bikeUpgrades = updatedMap))
    return true
  }

  fun selectLivery(liveryId: String) {
    val cur = _saveData.value
    persist(cur.copy(equippedLiveryId = liveryId))
  }

  fun selectOrUnlockStage(stageId: String): Boolean {
    val cur = _saveData.value
    if (stageId in cur.unlockedStageIds) {
      persist(cur.copy(equippedStageId = stageId))
      return true
    }
    val stage = StageCatalog.findStage(stageId)
    if (cur.coins < stage.unlockCost) return false
    persist(
      cur.copy(
        coins = cur.coins - stage.unlockCost,
        unlockedStageIds = cur.unlockedStageIds + stageId,
        equippedStageId = stageId,
      )
    )
    return true
  }

  fun toggleMute(): Boolean {
    val next = !_saveData.value.isMuted
    persist(
      _saveData.value.copy(
        isMuted = next,
        musicEnabled = !next,
        sfxEnabled = !next,
      )
    )
    return next
  }

  fun toggleHaptics(): Boolean {
    val next = !_saveData.value.hapticsEnabled
    persist(_saveData.value.copy(hapticsEnabled = next))
    return next
  }

  fun updateSettings(
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    hapticsEnabled: Boolean,
    controlType: ControlType,
    graphicsQuality: GraphicsQuality,
    language: String,
  ) {
    val cur = _saveData.value
    val anyAudio = musicEnabled || sfxEnabled
    persist(
      cur.copy(
        musicEnabled = musicEnabled,
        sfxEnabled = sfxEnabled,
        isMuted = !anyAudio,
        hapticsEnabled = hapticsEnabled,
        controlType = controlType,
        graphicsQuality = graphicsQuality,
        language = language,
      )
    )
  }

  fun claimDailyReward(coinsBonus: Int, gemsBonus: Int): Boolean {
    val cur = _saveData.value
    if (cur.dailyRewardClaimedDay >= 5) return false
    persist(
      cur.copy(
        coins = cur.coins + coinsBonus.coerceAtLeast(0),
        gems = cur.gems + gemsBonus.coerceAtLeast(0),
        dailyRewardClaimedDay = cur.dailyRewardClaimedDay + 1,
      )
    )
    return true
  }

  fun claimFreeGems(amount: Int = 15): Boolean {
    val cur = _saveData.value
    if (cur.freeGemsClaims >= 3) return false
    persist(
      cur.copy(
        gems = cur.gems + amount,
        freeGemsClaims = cur.freeGemsClaims + 1,
      )
    )
    return true
  }

  fun exchangeGemsForCoins(gemCost: Int, coinGain: Int): Boolean {
    val cur = _saveData.value
    if (cur.gems < gemCost) return false
    persist(
      cur.copy(
        gems = cur.gems - gemCost,
        coins = cur.coins + coinGain,
      )
    )
    return true
  }

  fun updatePlayerName(name: String) {
    val trimmed = name.trim().take(14)
    if (trimmed.isNotEmpty()) {
      persist(_saveData.value.copy(playerName = trimmed))
    }
  }

  fun completeChallenge(challengeId: String): Int {
    val cur = _saveData.value
    if (challengeId in cur.completedChallengeIds) return 0
    val challenge = ChallengeCatalog.findChallenge(challengeId) ?: return 0
    persist(
      cur.copy(
        coins = cur.coins + challenge.rewardCoins,
        completedChallengeIds = cur.completedChallengeIds + challengeId,
      )
    )
    return challenge.rewardCoins
  }

  fun resetAllProgress() {
    prefs.edit().remove(KEY_SAVE_JSON).apply()
    persist(PlayerSaveData())
  }

  companion object {
    private const val PREFS_NAME = "apex_moto_local_storage"
    private const val KEY_SAVE_JSON = "save_v1"
  }
}
