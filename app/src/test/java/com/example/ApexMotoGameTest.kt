package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.data.GameStorageRepository
import com.example.game.model.BikeCatalog
import com.example.game.model.BikeUpgrades
import com.example.game.model.ComputedBikeStats
import com.example.game.model.UpgradeStat
import com.example.game.physics.CollectibleType
import com.example.game.physics.ControlInputs
import com.example.game.physics.ObjectPool
import com.example.game.physics.ProceduralTerrain
import com.example.game.physics.StuntBikeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApexMotoGameTest {

  @Test
  fun gasAcceleratesProgressivelyWithHoldAndBrakeStopsThenReverses() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)
    val startX = engine.x

    var peakFirstSec = 0f
    repeat(60) {
      engine.step(1f / 60f, ControlInputs(gas = true))
      peakFirstSec = maxOf(peakFirstSec, engine.vx)
    }
    assertTrue("Expected bike to move forward on GAS", engine.x > startX + 100f)

    var peakHold = peakFirstSec
    repeat(180) {
      engine.step(1f / 60f, ControlInputs(gas = true))
      peakHold = maxOf(peakHold, engine.vx)
    }
    assertTrue("Expected overdrive speed to rise when GAS is held longer", peakHold > peakFirstSec + 30f)

    // Releasing GAS should slow the bike down promptly instead of coasting endlessly
    val preReleaseVx = engine.vx
    val xAtRelease = engine.x
    repeat(60) {
      engine.step(1f / 60f, ControlInputs())
    }
    assertTrue("Expected bike to slow sharply when GAS is released", engine.vx < preReleaseVx * 0.25f)
    val coastDist = engine.x - xAtRelease
    assertTrue("Expected short coasting distance after releasing GAS, got $coastDist", coastDist < 240f)

    // Restart run and test Brake then Reverse
    engine.resetRun(spec, stats, seed = 42L)
    repeat(90) { engine.step(1f / 60f, ControlInputs(gas = true)) }
    val preBrakeVx = engine.vx
    repeat(50) {
      engine.step(1f / 60f, ControlInputs(gas = true, brake = true))
    }
    assertTrue("Expected brake to cut speed drastically", engine.vx < preBrakeVx * 0.45f)
    assertTrue("Expected braking HUD flag", engine.hudSnapshot().isBraking)

    repeat(60) {
      engine.step(1f / 60f, ControlInputs(brake = true))
    }
    assertTrue("Expected bike to reverse when stopped", engine.vx < 0f)
    assertFalse("Should not crash on flat launch", engine.isGameOver)
  }

  @Test
  fun fixedTimestepPhysicsMatchesAcrossFrameRates() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())

    val engine60 = StuntBikeEngine(spec, stats).apply { resetRun(spec, stats, seed = 99L) }
    repeat(60) { engine60.step(1f / 60f, ControlInputs(gas = true)) }

    val engine30 = StuntBikeEngine(spec, stats).apply { resetRun(spec, stats, seed = 99L) }
    repeat(30) { engine30.step(1f / 30f, ControlInputs(gas = true)) }

    assertEquals(engine60.x, engine30.x, 0.5f)
    assertEquals(engine60.vx, engine30.vx, 0.5f)
  }

  @Test
  fun objectPoolReusesPreallocatedInstancesWithoutOverflow() {
    val pool = ObjectPool(4) { IntArray(1) }
    val a = pool.acquire()!!
    a[0] = 10
    val b = pool.acquire()!!
    b[0] = 20
    assertEquals(2, pool.activeCount)
    pool.releaseAt(0)
    assertEquals(1, pool.activeCount)
    assertEquals(20, pool[0][0])
    val recycled = pool.acquire()!!
    assertEquals(10, recycled[0])
  }

  @Test
  fun fuelIdleDoesNotDrainAndPeriodicFuelPickupsSpawnAlongEndlessRoad() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)

    repeat(120) {
      engine.step(1f / 60f, ControlInputs())
    }
    assertEquals(100f, engine.fuel, 0.01f)

    repeat(120) {
      engine.step(1f / 60f, ControlInputs(gas = true))
    }
    assertTrue("Expected fuel to drain while holding GAS", engine.fuel < 100f)

    val terrain = ProceduralTerrain(seed = 123L)
    val seenFuelIds = mutableSetOf<Int>()
    for (wx in 0..12000 step 1500) {
      terrain.ensureGeneratedAhead(wx.toFloat())
      val pool = terrain.collectiblePool
      for (i in 0 until pool.activeCount) {
        val item = pool[i]
        if (item.type == CollectibleType.FUEL_NITRO) seenFuelIds.add(item.id)
      }
    }
    assertTrue("Expected multiple fuel canisters along endless road, got ${seenFuelIds.size}", seenFuelIds.size >= 8)
  }

  @Test
  fun noAutomaticFlyingOrFlippingInMidAir() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    // Holding GAS in mid-air must NOT flip the bike
    engine.vx = 380f
    engine.y -= 260f
    engine.vy = -120f
    engine.rearOnGround = false
    engine.frontOnGround = false
    repeat(90) {
      engine.step(1f / 60f, ControlInputs(gas = true))
    }
    assertEquals("Expected no backflips in air on GAS", 0, engine.backflips)
    assertEquals("Expected no frontflips in air on GAS", 0, engine.frontflips)

    // Holding BRAKE in mid-air must NOT flip the bike
    engine.resetRun(spec, stats, seed = 42L)
    engine.vx = 380f
    engine.y -= 260f
    engine.vy = -120f
    engine.rearOnGround = false
    engine.frontOnGround = false
    repeat(90) {
      engine.step(1f / 60f, ControlInputs(brake = true))
    }
    assertEquals("Expected no frontflips in air on BRAKE", 0, engine.frontflips)
    assertEquals("Expected no backflips in air on BRAKE", 0, engine.backflips)
  }

  @Test
  fun coinsLieOnGroundInSpacedRowsAndFuelIsIsolated() {
    val terrain = ProceduralTerrain(seed = 42L)
    val seenCoins = mutableMapOf<Int, Pair<Float, Float>>()
    val seenFuelX = mutableMapOf<Int, Float>()

    for (wx in 0..10000 step 1200) {
      terrain.ensureGeneratedAhead(wx.toFloat())
      val pool = terrain.collectiblePool
      for (i in 0 until pool.activeCount) {
        val item = pool[i]
        when (item.type) {
          CollectibleType.COIN -> {
            seenCoins[item.id] = item.x to item.y
            val expectedGroundY = terrain.rawHeightAt(item.x) - ProceduralTerrain.COIN_GROUND_OFFSET
            assertEquals(
              "Coin ${item.id} must lie on the ground contour at x=${item.x}",
              expectedGroundY,
              item.y,
              1.0f,
            )
          }
          CollectibleType.FUEL_NITRO -> {
            seenFuelX[item.id] = item.x
            val expectedFuelY = terrain.rawHeightAt(item.x) - ProceduralTerrain.FUEL_GROUND_OFFSET
            assertEquals(
              "Fuel ${item.id} must sit on the ground contour at x=${item.x}",
              expectedFuelY,
              item.y,
              1.0f,
            )
          }
        }
      }
    }

    val sortedCoins = seenCoins.values.sortedBy { it.first }
    assertTrue("Expected plenty of coins along road", sortedCoins.size >= 15)
    for (i in 1 until sortedCoins.size) {
      val spacing = sortedCoins[i].first - sortedCoins[i - 1].first
      assertTrue(
        "Coins must not touch each other (min spacing >= 55f, got $spacing)",
        spacing >= 55f,
      )
    }

    val sortedFuel = seenFuelX.values.sorted()
    assertTrue("Expected isolated fuel canisters along road, got ${sortedFuel.size}", sortedFuel.size >= 6)
    for (i in 1 until sortedFuel.size) {
      val fuelSpacing = sortedFuel[i] - sortedFuel[i - 1]
      assertTrue(
        "Fuel canisters must be spaced far apart (not in a row), got $fuelSpacing",
        fuelSpacing >= ProceduralTerrain.MIN_FUEL_SPACING - 1f,
      )
    }
  }

  @Test
  fun fastDrivingOverHillsStaysGroundedWithoutAutoFlyOrFlip() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 77L)

    repeat(600) {
      engine.step(1f / 60f, ControlInputs(gas = true))
    }
    assertEquals("Expected no automatic hill jump launches", 0, engine.hillJumps)
    assertEquals("Expected no automatic backflips", 0, engine.backflips)
    assertEquals("Expected no automatic frontflips", 0, engine.frontflips)
    assertFalse("Bike should remain stable and upright across rolling hills", engine.isGameOver)
  }

  @Test
  fun suspensionSquatDiveAndGearProgressionWorkRealistically() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    // Hard acceleration should squat the rear, lean rider forward, and shift gears up
    repeat(180) {
      engine.step(1f / 60f, ControlInputs(gas = true))
    }
    assertTrue("Expected positive rear weight transfer on GAS", engine.weightTransfer > 0.2f)
    assertTrue("Expected rider to lean forward on GAS", engine.riderLean > 0.2f)
    assertTrue("Expected bike to shift beyond 1st gear at speed, got G${engine.currentGear}", engine.currentGear >= 2)
    assertTrue("Expected rear shock to remain smoothly compressed", engine.rearCompression > 0.05f)

    // Braking from speed should dive the front fork and brace rider backward
    repeat(20) {
      engine.step(1f / 60f, ControlInputs(brake = true))
    }
    assertTrue("Expected negative front weight transfer on BRAKE", engine.weightTransfer < -0.1f)
    assertTrue("Expected rider to brace backward on BRAKE", engine.riderLean < -0.1f)
  }

  @Test
  fun upgradeStatsIncreasePhysicsCapabilities() {
    val spec = BikeCatalog.findBike("hyperion")
    val base = ComputedBikeStats.from(spec, BikeUpgrades())
    val maxed =
      ComputedBikeStats.from(
        spec,
        BikeUpgrades(engineLevel = 5, suspensionLevel = 5, gripLevel = 5, nitroLevel = 5),
      )
    assertTrue(maxed.topSpeed > base.topSpeed)
    assertTrue(maxed.suspension > base.suspension)
    assertTrue(maxed.torque > base.torque)
    assertTrue(maxed.nitroCapacity > base.nitroCapacity)
  }

  @Test
  fun storageRepositoryPersistsUnlocksUpgradesAndSafeReset() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameStorageRepository(context)
    repo.resetAllProgress()

    repo.recordRunResult(distanceMeters = 320, score = 4500, maxCombo = 4, coinsEarned = 300)
    assertEquals(400, repo.saveData.value.coins)
    assertEquals(320, repo.saveData.value.bestDistanceMeters)

    assertTrue(repo.unlockBike("valkyrie"))
    assertEquals("valkyrie", repo.saveData.value.equippedBikeId)
    assertTrue(repo.upgradeStat("valkyrie", UpgradeStat.ENGINE))
    assertEquals(2, repo.saveData.value.upgradesFor("valkyrie").engineLevel)

    val reloaded = GameStorageRepository(context)
    assertEquals("valkyrie", reloaded.saveData.value.equippedBikeId)
    assertEquals(2, reloaded.saveData.value.upgradesFor("valkyrie").engineLevel)

    reloaded.resetAllProgress()
    assertEquals("trailblazer", reloaded.saveData.value.equippedBikeId)
    assertEquals("countryside", reloaded.saveData.value.equippedStageId)
    assertEquals(100, reloaded.saveData.value.coins)
    assertEquals(0, reloaded.saveData.value.bestDistanceMeters)
  }

  @Test
  fun checkpointsAwardCoinsFuelAndCountEvery200Meters() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    engine.fuel = 45f
    val coinsBefore = engine.runCoins
    // 200m mark is at x = 140 + 200 * 14 = 2940f
    engine.x = 2960f
    engine.step(1f / 60f, ControlInputs(gas = true))

    assertEquals(1, engine.checkpointsCleared)
    assertEquals(coinsBefore + StuntBikeEngine.CHECKPOINT_COIN_BONUS, engine.runCoins)
    assertTrue("Expected checkpoint to refill fuel", engine.fuel > 70f)
    assertEquals(400, engine.hudSnapshot().nextCheckpointMeters)
    var sawCheckpointSound = false
    for (i in 0 until engine.soundEventCount) {
      if (engine.soundEventAt(i) is com.example.game.physics.GameSoundEvent.Checkpoint) {
        sawCheckpointSound = true
      }
    }
    assertTrue("Expected Checkpoint sound event on 200m milestone", sawCheckpointSound)
  }

  @Test
  fun nextFuelDistanceUpdatesAsBikeApproachesCanister() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    val initialFuelMeters = engine.hudSnapshot().nextFuelMeters
    assertTrue("Expected positive distance to first fuel canister", initialFuelMeters > 20)

    repeat(180) {
      engine.step(1f / 60f, ControlInputs(gas = true))
    }
    val closerFuelMeters = engine.hudSnapshot().nextFuelMeters
    assertTrue(
      "Expected distance to next fuel canister to shrink while driving forward ($initialFuelMeters -> $closerFuelMeters)",
      closerFuelMeters < initialFuelMeters,
    )
    assertTrue("Expected nextFuelProgress in [0, 1]", engine.hudSnapshot().nextFuelProgress in 0f..1f)
  }

  @Test
  fun storageRepositoryUnlocksAndPersistsStages() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameStorageRepository(context)
    repo.resetAllProgress()

    assertFalse("Should not unlock Desert with only 100 starting coins", repo.selectOrUnlockStage("desert"))
    assertEquals("countryside", repo.saveData.value.equippedStageId)

    repo.recordRunResult(distanceMeters = 250, score = 2000, maxCombo = 2, coinsEarned = 200)
    assertTrue("Should unlock Desert for 150 coins", repo.selectOrUnlockStage("desert"))
    assertEquals("desert", repo.saveData.value.equippedStageId)
    assertEquals(150, repo.saveData.value.coins)
    assertTrue("desert" in repo.saveData.value.unlockedStageIds)

    val reloaded = GameStorageRepository(context)
    assertEquals("desert", reloaded.saveData.value.equippedStageId)
    assertTrue("desert" in reloaded.saveData.value.unlockedStageIds)

    reloaded.resetAllProgress()
    assertEquals("countryside", reloaded.saveData.value.equippedStageId)
  }

  @Test
  fun accelerationFollowsSmoothGearAndRpmCurveWithoutSuddenSpikes() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    assertEquals(0f, engine.vx, 0.01f)
    assertEquals(1, engine.currentGear)

    var prevVx = 0f
    var maxFrameDeltaVx = 0f
    val gearSamples = mutableSetOf<Int>()
    val speedsPerSecond = mutableListOf<Float>()

    for (frame in 1..300) {
      engine.step(1f / 60f, ControlInputs(gas = true))
      val dv = engine.vx - prevVx
      if (dv > maxFrameDeltaVx) maxFrameDeltaVx = dv
      prevVx = engine.vx
      gearSamples.add(engine.currentGear)
      if (frame % 60 == 0) {
        speedsPerSecond.add(engine.vx)
      }
    }

    assertTrue("No sudden single-frame speed jump allowed, max dv=$maxFrameDeltaVx", maxFrameDeltaVx < 22f)
    assertTrue("Should progress through gears G1..G3+, saw $gearSamples", gearSamples.size >= 3)
    assertTrue("Speed at 2s (${speedsPerSecond[1]}) > speed at 1s (${speedsPerSecond[0]})", speedsPerSecond[1] > speedsPerSecond[0])
    assertTrue("Speed at 4s (${speedsPerSecond[3]}) > speed at 2s (${speedsPerSecond[1]})", speedsPerSecond[3] > speedsPerSecond[1])
  }

  @Test
  fun landingCompressesSuspensionAndSettlesWithoutPogoBounce() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    // Simulate a controlled drop onto flat launch stretch from 110 units up
    engine.y -= 110f
    engine.vx = 280f
    engine.vy = 40f
    engine.rearOnGround = false
    engine.frontOnGround = false

    var peakCompression = 0f
    var landed = false
    var airFramesAfterLand = 0
    repeat(120) {
      engine.step(1f / 60f, ControlInputs())
      peakCompression = maxOf(peakCompression, maxOf(engine.rearCompression, engine.frontCompression))
      if (engine.rearOnGround || engine.frontOnGround) {
        landed = true
      } else if (landed) {
        airFramesAfterLand++
      }
    }

    assertTrue("Expected bike to land on flat ground", landed)
    assertTrue("Expected suspension to compress clearly on landing (peak=$peakCompression)", peakCompression > 0.35f)
    assertTrue("Expected rebound damping to prevent pogo bounce (post-land air frames=$airFramesAfterLand)", airFramesAfterLand <= 4)
    assertTrue("Expected bike upright after landing, angle=${engine.angle}", kotlin.math.abs(engine.angle) < 0.25f)
    assertFalse("Should not crash from normal drop landing", engine.isGameOver)
  }

  @Test
  fun airbornePitchIsControlledAndNeverFlipsWithUpwardLaunchMomentum() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val engine = StuntBikeEngine(spec, stats)
    engine.resetRun(spec, stats, seed = 42L)

    // Launch fast with upward velocity and initial pitch velocity (high enough to stay airborne all 90 frames under GRAVITY=1280)
    engine.vx = 520f
    engine.vy = -420f
    engine.y -= 950f
    engine.angularVel = -3.2f
    engine.rearOnGround = false
    engine.frontOnGround = false

    var maxAbsAngle = 0f
    var sawNegativePitch = false
    var sawPositivePitch = false
    repeat(50) {
      engine.step(1f / 60f, ControlInputs(gas = true))
      maxAbsAngle = maxOf(maxAbsAngle, kotlin.math.abs(engine.angle))
      if (engine.angle < -0.10f) sawNegativePitch = true
    }
    assertTrue("Holding GAS in air should allow controlled nose-up trim", sawNegativePitch)
    assertTrue("Anti-flip envelope must keep airborne angle bounded ($maxAbsAngle)", maxAbsAngle < 0.85f)

    // Switch to BRAKE in air to trim nose down cleanly before landing
    repeat(40) {
      engine.step(1f / 60f, ControlInputs(brake = true))
      maxAbsAngle = maxOf(maxAbsAngle, kotlin.math.abs(engine.angle))
      if (engine.angle > 0.05f) sawPositivePitch = true
    }
    assertTrue(
      "Holding BRAKE in air should allow controlled nose-down trim (angle=${engine.angle}, y=${engine.y}, groundY=${engine.terrain.rawHeightAt(engine.x)}, gameOver=${engine.isGameOver}, crash=${engine.crashReason})",
      sawPositivePitch,
    )
    assertTrue("Airborne angle must remain within safe envelope ($maxAbsAngle)", maxAbsAngle < 0.85f)
    assertEquals(0, engine.backflips)
    assertEquals(0, engine.frontflips)
  }

  @Test
  fun stageTerrainsProduceDistinctSuspensionAndTractionResponses() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())
    val desert = com.example.game.model.StageCatalog.findStage("desert")
    val snow = com.example.game.model.StageCatalog.findStage("snow")

    val desertEngine = StuntBikeEngine(spec, stats, desert).apply { resetRun(spec, stats, desert, seed = 42L) }
    val snowEngine = StuntBikeEngine(spec, stats, snow).apply { resetRun(spec, stats, snow, seed = 42L) }

    repeat(60) {
      desertEngine.step(1f / 60f, ControlInputs(gas = true))
      snowEngine.step(1f / 60f, ControlInputs(gas = true))
    }

    // Desert has higher gripFactor (0.94 vs 0.88) than slick snow, so 1s launch speed is higher
    assertTrue(
      "Desert (${desertEngine.vx}) should accelerate faster off the line than slick snow (${snowEngine.vx})",
      desertEngine.vx > snowEngine.vx,
    )
  }

  @Test
  fun bikeCrashesOnSteepNoseDiveAndHeadGroundImpact() {
    val spec = BikeCatalog.bikes.first()
    val stats = ComputedBikeStats.from(spec, BikeUpgrades())

    // 1. Steep nose-dive landing crashes realistically
    val noseDiveEngine = StuntBikeEngine(spec, stats).apply {
      resetRun(spec, stats, seed = 42L)
      y -= 95f
      vx = 360f
      vy = 320f
      angle = 0.72f
      rearOnGround = false
      frontOnGround = false
    }
    repeat(60) {
      noseDiveEngine.step(1f / 60f, ControlInputs())
    }
    assertTrue("Expected steep nose-dive landing to trigger crash", noseDiveEngine.isGameOver)
    assertEquals("NOSE DIVE!", noseDiveEngine.crashReason)

    // 2. Rider head striking ground crashes realistically
    val headHitEngine = StuntBikeEngine(spec, stats).apply {
      resetRun(spec, stats, seed = 42L)
      angle = 2.15f // flipped upside-down so rider helmet strikes terrain
      y = ProceduralTerrain.BASE_GROUND_Y - 6f
    }
    headHitEngine.step(1f / 60f, ControlInputs())
    assertTrue("Expected rider head impact to trigger WIPED OUT! crash", headHitEngine.isGameOver)
    assertEquals("WIPED OUT!", headHitEngine.crashReason)

    // 3. Catastrophic uncontrolled vertical drop triggers HARD IMPACT!
    val hardDropEngine = StuntBikeEngine(spec, stats).apply {
      resetRun(spec, stats, seed = 42L)
      y -= 380f
      vy = 860f
      rearOnGround = false
      frontOnGround = false
    }
    repeat(40) {
      hardDropEngine.step(1f / 60f, ControlInputs())
    }
    assertTrue("Expected catastrophic vertical drop to trigger crash", hardDropEngine.isGameOver)
    assertEquals("HARD IMPACT!", hardDropEngine.crashReason)
  }

  @Test
  fun lobbyPreferencesAndChallengesPersistAndRewardCoins() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameStorageRepository(context)
    repo.resetAllProgress()

    assertTrue(repo.saveData.value.hapticsEnabled)
    assertFalse(repo.toggleHaptics())
    assertFalse(repo.saveData.value.hapticsEnabled)

    val startCoins = repo.saveData.value.coins
    val reward = repo.completeChallenge("meadow_dash")
    assertEquals(80, reward)
    assertEquals(startCoins + 80, repo.saveData.value.coins)
    assertTrue("meadow_dash" in repo.saveData.value.completedChallengeIds)

    // Completing same challenge twice should not double-award
    assertEquals(0, repo.completeChallenge("meadow_dash"))

    val reloaded = GameStorageRepository(context)
    assertFalse(reloaded.saveData.value.hapticsEnabled)
    assertTrue("meadow_dash" in reloaded.saveData.value.completedChallengeIds)

    reloaded.resetAllProgress()
    assertTrue(reloaded.saveData.value.hapticsEnabled)
    assertTrue(reloaded.saveData.value.completedChallengeIds.isEmpty())
  }

  @Test
  fun eightMapsAndLobbyRewardsAndSettingsPersistCorrectly() {
    val expectedNames = listOf(
      "Mountain Trail",
      "Desert Rally",
      "Snow Valley",
      "Sky Road",
      "Forest Ride",
      "City Highway",
      "Volcano Zone",
      "Moon Base",
    )
    assertEquals(expectedNames, com.example.game.model.StageCatalog.stages.map { it.name })

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameStorageRepository(context)
    repo.resetAllProgress()

    val startCoins = repo.saveData.value.coins
    val startGems = repo.saveData.value.gems
    assertTrue(repo.claimDailyReward(coinsBonus = 500, gemsBonus = 10))
    assertEquals(startCoins + 500, repo.saveData.value.coins)
    assertEquals(startGems + 10, repo.saveData.value.gems)

    assertTrue(repo.claimFreeGems(15))
    assertEquals(startGems + 25, repo.saveData.value.gems)

    assertTrue(repo.exchangeGemsForCoins(gemCost = 20, coinGain = 2000))
    assertEquals(startCoins + 2500, repo.saveData.value.coins)
    assertEquals(startGems + 5, repo.saveData.value.gems)

    assertTrue(repo.selectOrUnlockStage("moon_base"))
    assertEquals("moon_base", repo.saveData.value.equippedStageId)

    repo.updateSettings(
      musicEnabled = false,
      sfxEnabled = true,
      hapticsEnabled = false,
      controlType = com.example.game.model.ControlType.BUTTONS,
      graphicsQuality = com.example.game.model.GraphicsQuality.MEDIUM,
      language = "Hindi",
    )

    val reloaded = GameStorageRepository(context)
    assertEquals("moon_base", reloaded.saveData.value.equippedStageId)
    assertFalse(reloaded.saveData.value.musicEnabled)
    assertTrue(reloaded.saveData.value.sfxEnabled)
    assertFalse(reloaded.saveData.value.hapticsEnabled)
    assertEquals(com.example.game.model.ControlType.BUTTONS, reloaded.saveData.value.controlType)
    assertEquals(com.example.game.model.GraphicsQuality.MEDIUM, reloaded.saveData.value.graphicsQuality)
    assertEquals("Hindi", reloaded.saveData.value.language)
  }

  @Test
  fun tiltInputStateAndGameStringsWorkCorrectly() {
    val input = com.example.game.physics.LiveInputState()
    assertFalse(input.isGasActive)
    assertFalse(input.isBrakeActive)

    input.tiltGas = true
    input.tiltValue = 0.65f
    assertTrue(input.isGasActive)
    assertFalse(input.isBrakeActive)

    input.clearAll()
    assertFalse(input.isGasActive)
    assertEquals(0f, input.tiltValue, 0.001f)

    input.tiltBrake = true
    input.tiltValue = -0.8f
    assertTrue(input.isBrakeActive)

    val en = com.example.game.model.GameStrings.forLanguage("English")
    val hing = com.example.game.model.GameStrings.forLanguage("Hinglish")
    val hindi = com.example.game.model.GameStrings.forLanguage("Hindi")
    assertEquals("PLAY >>", en.playCta)
    assertEquals("KHELO >>", hing.playCta)
    assertEquals("KHELO >>", hindi.playCta)
    assertEquals("Dukaan", hing.shop)
  }
}
