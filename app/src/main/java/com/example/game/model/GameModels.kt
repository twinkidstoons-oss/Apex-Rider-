package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class BikeCategory(val label: String) {
  DIRT("DIRT"),
  STREET("STREET"),
  ENDURO("ENDURO"),
  SUPERBIKE("SUPERBIKE"),
}

data class BikeSpec(
  val id: String,
  val name: String,
  val category: BikeCategory,
  val tagline: String,
  val unlockCost: Int,
  val baseTopSpeed: Float,      // world units / sec
  val baseTorque: Float,        // drive acceleration
  val baseSuspension: Float,    // landing absorption & stability
  val baseNitroCapacity: Float, // max nitro seconds / energy
  val flipRate: Float,          // rad / sec in air
  val wheelRadius: Float,
  val wheelbase: Float,
  val chassisHeight: Float,
)

data class BikeUpgrades(
  val engineLevel: Int = 1,
  val suspensionLevel: Int = 1,
  val gripLevel: Int = 1,
  val nitroLevel: Int = 1,
) {
  fun levelFor(stat: UpgradeStat): Int =
    when (stat) {
      UpgradeStat.ENGINE -> engineLevel
      UpgradeStat.SUSPENSION -> suspensionLevel
      UpgradeStat.GRIP -> gripLevel
      UpgradeStat.NITRO -> nitroLevel
    }

  fun withIncrement(stat: UpgradeStat): BikeUpgrades =
    when (stat) {
      UpgradeStat.ENGINE -> copy(engineLevel = (engineLevel + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
      UpgradeStat.SUSPENSION ->
        copy(suspensionLevel = (suspensionLevel + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
      UpgradeStat.GRIP -> copy(gripLevel = (gripLevel + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
      UpgradeStat.NITRO -> copy(nitroLevel = (nitroLevel + 1).coerceAtMost(MAX_UPGRADE_LEVEL))
    }

  companion object {
    const val MAX_UPGRADE_LEVEL = 5
  }
}

enum class UpgradeStat(val label: String, val shortDesc: String) {
  ENGINE("ENGINE", "Top speed & boost pace"),
  SUSPENSION("SUSPENSION", "Softens heavy landings"),
  GRIP("GRIP", "Climb torque & wheelie control"),
  NITRO("TURBO", "Overdrive speed & launch power"),
}

data class BikeLivery(
  val id: String,
  val name: String,
  val primaryColor: Color,
  val accentColor: Color,
  val helmetColor: Color,
)

object BikeCatalog {
  val bikes: List<BikeSpec> =
    listOf(
      BikeSpec(
        id = "trailblazer",
        name = "TRAILBLAZER 250",
        category = BikeCategory.DIRT,
        tagline = "Agile all-rounder built for canyon kickers",
        unlockCost = 0,
        baseTopSpeed = 620f,
        baseTorque = 780f,
        baseSuspension = 1.00f,
        baseNitroCapacity = 100f,
        flipRate = 5.4f,
        wheelRadius = 21f,
        wheelbase = 74f,
        chassisHeight = 32f,
      ),
      BikeSpec(
        id = "valkyrie",
        name = "VALKYRIE S",
        category = BikeCategory.STREET,
        tagline = "Razor-sharp balance for endless wheelies",
        unlockCost = 180,
        baseTopSpeed = 695f,
        baseTorque = 840f,
        baseSuspension = 0.94f,
        baseNitroCapacity = 110f,
        flipRate = 5.8f,
        wheelRadius = 20f,
        wheelbase = 76f,
        chassisHeight = 29f,
      ),
      BikeSpec(
        id = "nomad_x",
        name = "NOMAD X-450",
        category = BikeCategory.ENDURO,
        tagline = "Long-travel forks soak brutal gap drops",
        unlockCost = 400,
        baseTopSpeed = 665f,
        baseTorque = 920f,
        baseSuspension = 1.32f,
        baseNitroCapacity = 125f,
        flipRate = 5.1f,
        wheelRadius = 22.5f,
        wheelbase = 78f,
        chassisHeight = 34f,
      ),
      BikeSpec(
        id = "hyperion",
        name = "HYPERION R1",
        category = BikeCategory.SUPERBIKE,
        tagline = "Apex twin-turbo beast with rapid spin",
        unlockCost = 750,
        baseTopSpeed = 760f,
        baseTorque = 980f,
        baseSuspension = 1.10f,
        baseNitroCapacity = 140f,
        flipRate = 6.5f,
        wheelRadius = 20.5f,
        wheelbase = 79f,
        chassisHeight = 28f,
      ),
    )

  val liveries: List<BikeLivery> =
    listOf(
      BikeLivery(
        id = "apex_orange",
        name = "Apex Blaze",
        primaryColor = Color(0xFFFF6B1A),
        accentColor = Color(0xFF00E5FF),
        helmetColor = Color(0xFFF8FAFC),
      ),
      BikeLivery(
        id = "cyan_volt",
        name = "Cyber Volt",
        primaryColor = Color(0xFF00E5FF),
        accentColor = Color(0xFFFFD600),
        helmetColor = Color(0xFF0F172A),
      ),
      BikeLivery(
        id = "crimson_fury",
        name = "Redline",
        primaryColor = Color(0xFFFF2A5F),
        accentColor = Color(0xFFFFD600),
        helmetColor = Color(0xFFF8FAFC),
      ),
      BikeLivery(
        id = "venom_lime",
        name = "Acid Mint",
        primaryColor = Color(0xFF10E88A),
        accentColor = Color(0xFF00E5FF),
        helmetColor = Color(0xFF1E293B),
      ),
      BikeLivery(
        id = "solar_gold",
        name = "24K Apex",
        primaryColor = Color(0xFFFFD600),
        accentColor = Color(0xFFFF6B1A),
        helmetColor = Color(0xFF0F172A),
      ),
      BikeLivery(
        id = "violet_pulse",
        name = "Ultraviolet",
        primaryColor = Color(0xFFA855F7),
        accentColor = Color(0xFF00E5FF),
        helmetColor = Color(0xFFF8FAFC),
      ),
    )

  fun findBike(id: String): BikeSpec = bikes.firstOrNull { it.id == id } ?: bikes.first()

  fun findLivery(id: String): BikeLivery =
    liveries.firstOrNull { it.id == id } ?: liveries.first()

  fun upgradeCost(currentLevel: Int): Int =
    when (currentLevel) {
      1 -> 60
      2 -> 120
      3 -> 220
      4 -> 360
      else -> 0
    }
}

data class ComputedBikeStats(
  val topSpeed: Float,
  val torque: Float,
  val suspension: Float,
  val nitroCapacity: Float,
  val flipRate: Float,
) {
  companion object {
    fun from(spec: BikeSpec, upgrades: BikeUpgrades): ComputedBikeStats {
      val engMult = 1f + (upgrades.engineLevel - 1) * 0.08f
      val suspMult = 1f + (upgrades.suspensionLevel - 1) * 0.12f
      val gripMult = 1f + (upgrades.gripLevel - 1) * 0.10f
      val nitroMult = 1f + (upgrades.nitroLevel - 1) * 0.15f
      return ComputedBikeStats(
        topSpeed = spec.baseTopSpeed * engMult,
        torque = spec.baseTorque * gripMult,
        suspension = spec.baseSuspension * suspMult,
        nitroCapacity = spec.baseNitroCapacity * nitroMult,
        flipRate = spec.flipRate + (upgrades.gripLevel - 1) * 0.18f,
      )
    }
  }
}

enum class StageTheme {
  COUNTRYSIDE,
  DESERT,
  SNOW,
  SKY_ROAD,
  FOREST_RIDE,
  CITY_HIGHWAY,
  VOLCANO_ZONE,
  MOON_BASE,
}

enum class ControlType(val label: String) {
  BUTTONS("Buttons"),
  TILT("Tilt"),
}

enum class GraphicsQuality(val label: String) {
  LOW("Low"),
  MEDIUM("Medium"),
  HIGH("High"),
}

data class StageSpec(
  val id: String,
  val name: String,
  val subtitle: String,
  val theme: StageTheme,
  val unlockCost: Int,
  val difficultyStars: Int = 3,
  val terrainScale: Float,
  val gripFactor: Float,
  val skyTop: Color,
  val skyMid: Color,
  val skyHorizon: Color,
  val sunColor: Color,
  val hillFarColor: Color,
  val hillMidColor: Color,
  val hillNearColor: Color,
  val groundTopColor: Color,
  val groundSubColor: Color,
  val groundFillTop: Color,
  val groundFillBottom: Color,
  val accentColor: Color,
)

object StageCatalog {
  val stages: List<StageSpec> =
    listOf(
      StageSpec(
        id = "countryside",
        name = "Mountain Trail",
        subtitle = "Pine ridges, fire lookout & compacted alpine gravel",
        theme = StageTheme.COUNTRYSIDE,
        unlockCost = 0,
        difficultyStars = 3,
        terrainScale = 1.0f,
        gripFactor = 1.0f,
        skyTop = Color(0xFF1A334D),
        skyMid = Color(0xFF4F7594),
        skyHorizon = Color(0xFFD6C7AE),
        sunColor = Color(0xFFFFE4B5),
        hillFarColor = Color(0xFF4B6275),
        hillMidColor = Color(0xFF2B4437),
        hillNearColor = Color(0xFF1B3024),
        groundTopColor = Color(0xFF566D42),
        groundSubColor = Color(0xFF5B4432),
        groundFillTop = Color(0xFF3E2D20),
        groundFillBottom = Color(0xFF18110B),
        accentColor = Color(0xFF84A96C),
      ),
      StageSpec(
        id = "desert",
        name = "Desert Rally",
        subtitle = "Red sandstone mesas, canyon dust & dry washes",
        theme = StageTheme.DESERT,
        unlockCost = 150,
        difficultyStars = 4,
        terrainScale = 1.18f,
        gripFactor = 0.94f,
        skyTop = Color(0xFF284D6E),
        skyMid = Color(0xFF7D9DB3),
        skyHorizon = Color(0xFFE7C8A0),
        sunColor = Color(0xFFFFDF9E),
        hillFarColor = Color(0xFFB3866B),
        hillMidColor = Color(0xFF8E553A),
        hillNearColor = Color(0xFF663724),
        groundTopColor = Color(0xFFC2794A),
        groundSubColor = Color(0xFF804224),
        groundFillTop = Color(0xFF5A2C17),
        groundFillBottom = Color(0xFF241008),
        accentColor = Color(0xFFD98A4E),
      ),
      StageSpec(
        id = "snow",
        name = "Snow Valley",
        subtitle = "Frosted alpine pass, granite cliffs & packed ice",
        theme = StageTheme.SNOW,
        unlockCost = 320,
        difficultyStars = 4,
        terrainScale = 1.28f,
        gripFactor = 0.88f,
        skyTop = Color(0xFF2B3F54),
        skyMid = Color(0xFF6C859C),
        skyHorizon = Color(0xFFD3DDE6),
        sunColor = Color(0xFFF1F5F9),
        hillFarColor = Color(0xFF74899E),
        hillMidColor = Color(0xFF4D6277),
        hillNearColor = Color(0xFF2F3F4F),
        groundTopColor = Color(0xFFE2E8F0),
        groundSubColor = Color(0xFF526173),
        groundFillTop = Color(0xFF313B47),
        groundFillBottom = Color(0xFF12171E),
        accentColor = Color(0xFF7DD3FC),
      ),
      StageSpec(
        id = "sky_road",
        name = "Sky Road",
        subtitle = "High-altitude suspension bridges & misty limestone cliffs",
        theme = StageTheme.SKY_ROAD,
        unlockCost = 450,
        difficultyStars = 4,
        terrainScale = 1.15f,
        gripFactor = 0.98f,
        skyTop = Color(0xFF1A3A57),
        skyMid = Color(0xFF5482A4),
        skyHorizon = Color(0xFFD5E1EA),
        sunColor = Color(0xFFFFECC2),
        hillFarColor = Color(0xFF6E899E),
        hillMidColor = Color(0xFF435B63),
        hillNearColor = Color(0xFF2B3E42),
        groundTopColor = Color(0xFF6B775B),
        groundSubColor = Color(0xFF594635),
        groundFillTop = Color(0xFF3D2F24),
        groundFillBottom = Color(0xFF19130F),
        accentColor = Color(0xFF60A5FA),
      ),
      StageSpec(
        id = "forest_ride",
        name = "Forest Ride",
        subtitle = "Misty redwood groves, damp loam & rocky creek beds",
        theme = StageTheme.FOREST_RIDE,
        unlockCost = 600,
        difficultyStars = 3,
        terrainScale = 1.08f,
        gripFactor = 1.02f,
        skyTop = Color(0xFF193536),
        skyMid = Color(0xFF496B67),
        skyHorizon = Color(0xFFBCCBB9),
        sunColor = Color(0xFFF6E7BD),
        hillFarColor = Color(0xFF486158),
        hillMidColor = Color(0xFF274234),
        hillNearColor = Color(0xFF162B20),
        groundTopColor = Color(0xFF4B663D),
        groundSubColor = Color(0xFF4E3524),
        groundFillTop = Color(0xFF362418),
        groundFillBottom = Color(0xFF150E09),
        accentColor = Color(0xFF6EE7B7),
      ),
      StageSpec(
        id = "city_highway",
        name = "City Highway",
        subtitle = "Elevated wet asphalt viaduct, steel guardrails & dusk skyline",
        theme = StageTheme.CITY_HIGHWAY,
        unlockCost = 750,
        difficultyStars = 3,
        terrainScale = 0.96f,
        gripFactor = 1.06f,
        skyTop = Color(0xFF111C30),
        skyMid = Color(0xFF2C4261),
        skyHorizon = Color(0xFF8392A6),
        sunColor = Color(0xFFFDE6B0),
        hillFarColor = Color(0xFF424E61),
        hillMidColor = Color(0xFF2B3544),
        hillNearColor = Color(0xFF1B222D),
        groundTopColor = Color(0xFF3B424E),
        groundSubColor = Color(0xFF64748B),
        groundFillTop = Color(0xFF242A34),
        groundFillBottom = Color(0xFF0E1116),
        accentColor = Color(0xFF93C5FD),
      ),
      StageSpec(
        id = "volcano_zone",
        name = "Volcano Zone",
        subtitle = "Charred basalt slopes, ember haze & glowing magma vents",
        theme = StageTheme.VOLCANO_ZONE,
        unlockCost = 950,
        difficultyStars = 5,
        terrainScale = 1.24f,
        gripFactor = 0.93f,
        skyTop = Color(0xFF1B111C),
        skyMid = Color(0xFF542224),
        skyHorizon = Color(0xFFB35329),
        sunColor = Color(0xFFFBBF24),
        hillFarColor = Color(0xFF4D292A),
        hillMidColor = Color(0xFF331B1C),
        hillNearColor = Color(0xFF1F1112),
        groundTopColor = Color(0xFF57443E),
        groundSubColor = Color(0xFFC2410C),
        groundFillTop = Color(0xFF291A17),
        groundFillBottom = Color(0xFF0F0807),
        accentColor = Color(0xFFFB923C),
      ),
      StageSpec(
        id = "moon_base",
        name = "Moon Base",
        subtitle = "Sunlit lunar regolith, deep craters & orbital outpost",
        theme = StageTheme.MOON_BASE,
        unlockCost = 1200,
        difficultyStars = 5,
        terrainScale = 1.20f,
        gripFactor = 0.90f,
        skyTop = Color(0xFF020408),
        skyMid = Color(0xFF080E1A),
        skyHorizon = Color(0xFF151C2B),
        sunColor = Color(0xFFE2E8F0),
        hillFarColor = Color(0xFF47505E),
        hillMidColor = Color(0xFF343C47),
        hillNearColor = Color(0xFF232830),
        groundTopColor = Color(0xFF94A3B8),
        groundSubColor = Color(0xFF525E70),
        groundFillTop = Color(0xFF333B47),
        groundFillBottom = Color(0xFF12151B),
        accentColor = Color(0xFF38BDF8),
      ),
    )

  fun findStage(id: String): StageSpec = stages.firstOrNull { it.id == id } ?: stages.first()
}

data class ChallengeSpec(
  val id: String,
  val title: String,
  val description: String,
  val stageId: String,
  val targetMeters: Int,
  val rewardCoins: Int,
)

object ChallengeCatalog {
  val challenges: List<ChallengeSpec> =
    listOf(
      ChallengeSpec(
        id = "meadow_dash",
        title = "TRAIL BLAZER",
        description = "Reach 300m on Mountain Trail without wiping out",
        stageId = "countryside",
        targetMeters = 300,
        rewardCoins = 80,
      ),
      ChallengeSpec(
        id = "dune_climber",
        title = "DUNE CLIMBER",
        description = "Conquer 400m across steep Desert Rally dunes",
        stageId = "desert",
        targetMeters = 400,
        rewardCoins = 140,
      ),
      ChallengeSpec(
        id = "frozen_summit",
        title = "FROZEN SUMMIT",
        description = "Master slick Snow Valley ridges to the 500m mark",
        stageId = "snow",
        targetMeters = 500,
        rewardCoins = 220,
      ),
      ChallengeSpec(
        id = "sky_voyager",
        title = "SKY VOYAGER",
        description = "Ride 450m across Sky Road high above the clouds",
        stageId = "sky_road",
        targetMeters = 450,
        rewardCoins = 280,
      ),
      ChallengeSpec(
        id = "magma_runner",
        title = "MAGMA RUNNER",
        description = "Survive 550m through fiery Volcano Zone terrain",
        stageId = "volcano_zone",
        targetMeters = 550,
        rewardCoins = 360,
      ),
      ChallengeSpec(
        id = "lunar_pioneer",
        title = "LUNAR PIONEER",
        description = "Cross 600m of Moon Base craters in one run",
        stageId = "moon_base",
        targetMeters = 600,
        rewardCoins = 450,
      ),
    )

  fun findChallenge(id: String): ChallengeSpec? = challenges.firstOrNull { it.id == id }
}

data class PlayerSaveData(
  val coins: Int = 100,
  val gems: Int = 50,
  val playerName: String = "Player_001",
  val bestDistanceMeters: Int = 0,
  val bestScore: Int = 0,
  val bestCombo: Int = 1,
  val equippedBikeId: String = "trailblazer",
  val equippedLiveryId: String = "apex_orange",
  val equippedStageId: String = "countryside",
  val unlockedBikeIds: Set<String> = setOf("trailblazer"),
  val unlockedStageIds: Set<String> = setOf("countryside"),
  val bikeUpgrades: Map<String, BikeUpgrades> = mapOf("trailblazer" to BikeUpgrades()),
  val isMuted: Boolean = false,
  val musicEnabled: Boolean = true,
  val sfxEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val controlType: ControlType = ControlType.BUTTONS,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val language: String = "English",
  val dailyRewardClaimedDay: Int = 0,
  val freeGemsClaims: Int = 0,
  val completedChallengeIds: Set<String> = emptySet(),
) {
  val playerLevel: Int
    get() = (1 + (bestDistanceMeters / 180) + completedChallengeIds.size + (unlockedBikeIds.size - 1)).coerceAtLeast(1)

  val levelProgressFraction: Float
    get() = ((bestDistanceMeters % 180) / 180f).coerceIn(0.08f, 1f)

  fun upgradesFor(bikeId: String): BikeUpgrades = bikeUpgrades[bikeId] ?: BikeUpgrades()
}
