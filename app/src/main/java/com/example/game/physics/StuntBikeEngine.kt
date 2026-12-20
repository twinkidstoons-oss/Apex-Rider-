package com.example.game.physics

import androidx.compose.ui.graphics.Color
import com.example.game.model.BikeSpec
import com.example.game.model.ComputedBikeStats
import com.example.game.model.StageCatalog
import com.example.game.model.StageSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lock-free volatile input state updated directly from raw pointer/key callbacks
 * to eliminate Compose recomposition latency on mobile touch events.
 */
class LiveInputState {
  @Volatile var touchGas: Boolean = false
  @Volatile var touchBrake: Boolean = false
  @Volatile var keyGas: Boolean = false
  @Volatile var keyBrake: Boolean = false
  @Volatile var tiltGas: Boolean = false
  @Volatile var tiltBrake: Boolean = false
  @Volatile var tiltValue: Float = 0f // -1f full brake .. +1f full gas

  val isGasActive: Boolean get() = touchGas || keyGas || tiltGas
  val isBrakeActive: Boolean get() = touchBrake || keyBrake || tiltBrake

  fun clearAll() {
    touchGas = false
    touchBrake = false
    keyGas = false
    keyBrake = false
    tiltGas = false
    tiltBrake = false
    tiltValue = 0f
  }
}

data class ControlInputs(
  val gas: Boolean = false,
  val brake: Boolean = false,
)

class Particle(
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var life: Float = 0f,
  var maxLife: Float = 1f,
  var radius: Float = 4f,
  var color: Color = Color.White,
)

class FloatingPopup(
  var id: Int = 0,
  var x: Float = 0f,
  var y: Float = 0f,
  var title: String = "",
  var subtitle: String = "",
  var color: Color = Color.White,
  var life: Float = 0f,
  var maxLife: Float = 1.45f,
)

sealed interface GameSoundEvent {
  data class Landing(val intensity: Float) : GameSoundEvent
  data object Coin : GameSoundEvent
  data object FuelPickup : GameSoundEvent
  data object Checkpoint : GameSoundEvent
  data class Stunt(val isMajor: Boolean) : GameSoundEvent
  data object Crash : GameSoundEvent
}

data class RunHudSnapshot(
  val distanceMeters: Int = 0,
  val score: Int = 0,
  val combo: Int = 1,
  val comboTimerRatio: Float = 0f,
  val runCoins: Int = 0,
  val fuelRatio: Float = 1f,
  val nextFuelMeters: Int = 0,
  val nextFuelProgress: Float = 0f,
  val nextCheckpointMeters: Int = 200,
  val overdriveRatio: Float = 0f,
  val speedKmh: Int = 0,
  val peakSpeedKmh: Int = 0,
  val currentGear: Int = 1,
  val engineRpm: Float = 0f,
  val isBraking: Boolean = false,
  val isBoosting: Boolean = false,
  val activeStuntLabel: String? = null,
  val isLowFuel: Boolean = false,
  val isOutOfFuel: Boolean = false,
  val crashReason: String? = null,
  val isGameOver: Boolean = false,
  val checkpointsCleared: Int = 0,
  val fuelPickups: Int = 0,
  val wheelieMeters: Int = 0,
  val backflips: Int = 0,
  val frontflips: Int = 0,
  val hillJumps: Int = 0,
  val nearMisses: Int = 0,
  val bestAirTimeSec: Float = 0f,
  val stageName: String = "Countryside",
)

/**
 * Zero-allocation Hill Climb bike driving physics engine synchronized
 * via a strict fixed-timestep delta-time accumulator (120Hz physics substeps).
 *
 * Features:
 * - Strictly grounded Hill Climb driving: no automatic flying/crest launch and no mid-air flips
 * - Bike moves only while Gas is held and stops promptly when Gas is released
 * - Speed ramps up progressively the longer Gas is held
 */
class StuntBikeEngine(
  private var spec: BikeSpec,
  private var stats: ComputedBikeStats,
  private var stage: StageSpec = StageCatalog.stages.first(),
) {
  val terrain = ProceduralTerrain()
  val particlePool = ObjectPool(220) { Particle() }
  val popupPool = ObjectPool(24) { FloatingPopup() }

  // Bike rigid-body state
  var x: Float = 140f
  var y: Float = ProceduralTerrain.BASE_GROUND_Y - spec.chassisHeight
  var vx: Float = 0f
  var vy: Float = 0f
  var angle: Float = 0f
  var angularVel: Float = 0f
  var wheelSpin: Float = 0f

  // Independent spring-damper suspension & realistic drive telemetry
  var rearCompression: Float = 0f
  var frontCompression: Float = 0f
  var rearSquash: Float = 0f
  var frontSquash: Float = 0f
  var rearContactDist: Float = 0f
  var frontContactDist: Float = 0f
  var riderLean: Float = 0f // -1 brake brace .. +1 accel/climb tuck
  var weightTransfer: Float = 0f // -1 front dive .. +1 rear squat
  var throttleLoad: Float = 0f
  var engineRpm: Float = 0.12f
  var currentGear: Int = 1
  var rearOnGround: Boolean = true
  var frontOnGround: Boolean = true
  var isBrakingVisual: Boolean = false

  // Camera & feel
  var cameraX: Float = 140f
  var cameraY: Float = ProceduralTerrain.BASE_GROUND_Y - 120f
  var screenShake: Float = 0f

  // Run telemetry
  var distanceMeters: Int = 0
  var score: Int = 0
  var combo: Int = 1
  var comboTimer: Float = 0f
  var runCoins: Int = 0
  var fuel: Float = 100f
  var gasHoldTime: Float = 0f
  var isBoosting: Boolean = false
  var isGameOver: Boolean = false
  var crashReason: String? = null

  // Driving & suspension internals
  private var rearSuspVel: Float = 0f
  private var frontSuspVel: Float = 0f
  private var throttleOpen: Float = 0f
  private var airTime: Float = 0f
  private var wheelieTimer: Float = 0f
  private var wheelieDistanceAccum: Float = 0f
  private var nextPopupId = 1
  private var wasInAir = false
  private var maxAirVy = 0f
  private var outOfFuelCoastTimer = 0f
  private var tractionGraceTimer = 0f
  private var bumpSoundCooldown = 0f
  private var exhaustPuffTimer = 0f
  private var wheelSlipSpeed = 0f
  private var lastFuelRefX = 140f
  private var nextCheckpointMetersTarget = CHECKPOINT_INTERVAL_METERS
  private var accumulator = 0f

  // Summary counters
  var peakSpeedKmh: Int = 0
  var checkpointsCleared: Int = 0
  var fuelPickups: Int = 0
  var backflips: Int = 0
  var frontflips: Int = 0
  var wheelieMeters: Int = 0
  var hillJumps: Int = 0
  var nearMisses: Int = 0
  var bestAirTimeSec: Float = 0f

  // Pre-allocated sound event ring to avoid per-frame list allocations
  private val soundEvents = arrayOfNulls<GameSoundEvent>(16)
  var soundEventCount: Int = 0
    private set

  fun resetRun(
    newSpec: BikeSpec,
    newStats: ComputedBikeStats,
    newStage: StageSpec = stage,
    seed: Long = System.currentTimeMillis(),
  ) {
    spec = newSpec
    stats = newStats
    stage = newStage
    terrain.reset(seed, stage.terrainScale)
    particlePool.clear()
    popupPool.clear()
    soundEventCount = 0
    accumulator = 0f

    x = 140f
    y = ProceduralTerrain.BASE_GROUND_Y - spec.chassisHeight * 0.45f - spec.wheelRadius + 2f
    vx = 0f
    vy = 0f
    angle = 0f
    angularVel = 0f
    wheelSpin = 0f
    rearCompression = 0.16f
    frontCompression = 0.16f
    rearSuspVel = 0f
    frontSuspVel = 0f
    rearSquash = 0.08f
    frontSquash = 0.08f
    rearContactDist = 0f
    frontContactDist = 0f
    riderLean = 0f
    weightTransfer = 0f
    throttleLoad = 0f
    engineRpm = 0.12f
    currentGear = 1
    rearOnGround = true
    frontOnGround = true
    isBrakingVisual = false

    cameraX = x + 160f
    cameraY = y - 60f
    screenShake = 0f

    distanceMeters = 0
    score = 0
    combo = 1
    comboTimer = 0f
    runCoins = 0
    fuel = 100f
    gasHoldTime = 0f
    isBoosting = false
    isGameOver = false
    crashReason = null

    throttleOpen = 0f
    airTime = 0f
    wheelieTimer = 0f
    wheelieDistanceAccum = 0f
    wasInAir = false
    maxAirVy = 0f
    outOfFuelCoastTimer = 0f
    tractionGraceTimer = 0f
    bumpSoundCooldown = 0f
    exhaustPuffTimer = 0f
    wheelSlipSpeed = 0f
    lastFuelRefX = 140f
    nextCheckpointMetersTarget = CHECKPOINT_INTERVAL_METERS

    peakSpeedKmh = 0
    checkpointsCleared = 0
    fuelPickups = 0
    backflips = 0
    frontflips = 0
    wheelieMeters = 0
    hillJumps = 0
    nearMisses = 0
    bestAirTimeSec = 0f
  }

  private fun pushSound(event: GameSoundEvent) {
    if (soundEventCount < soundEvents.size) {
      soundEvents[soundEventCount++] = event
    }
  }

  fun soundEventAt(index: Int): GameSoundEvent? = soundEvents[index]

  fun step(dtRaw: Float, input: ControlInputs) {
    step(dtRaw, input.gas, input.brake)
  }

  fun step(dtRaw: Float, gas: Boolean, brake: Boolean) {
    soundEventCount = 0
    val clampedDt = dtRaw.coerceIn(0f, MAX_FRAME_DT)
    if (clampedDt <= 0f) return

    if (isGameOver) {
      updateEffectsOnly(clampedDt)
      return
    }

    terrain.ensureGeneratedAhead(x)

    // Strict fixed-timestep delta-time synchronization (120Hz physics steps)
    accumulator = min(accumulator + clampedDt, MAX_FRAME_DT)
    var steps = 0
    while (accumulator >= FIXED_DT && steps < MAX_SUBSTEPS) {
      if (combo > 1) {
        comboTimer -= FIXED_DT
        if (comboTimer <= 0f) {
          combo = 1
          comboTimer = 0f
        }
      }

      if (!isGameOver) {
        stepPhysics(FIXED_DT, gas, brake)
        checkCollectibles()
      }
      accumulator -= FIXED_DT
      steps++
    }

    updateEffectsOnly(clampedDt)

    // Smooth camera tracking synced to real frame dt
    val lookAhead = 165f + (vx / stats.topSpeed).coerceIn(0f, 1.35f) * 140f
    val targetCamX = x + lookAhead
    val targetCamY = y - 48f + (vy * 0.06f).coerceIn(-65f, 80f)
    val camLerpX = 1f - kotlin.math.exp(-7.5f * clampedDt)
    val camLerpY = 1f - kotlin.math.exp(-5.5f * clampedDt)
    cameraX += (targetCamX - cameraX) * camLerpX
    cameraY += (targetCamY - cameraY) * camLerpY
    screenShake = max(0f, screenShake - clampedDt * 28f)

    val newMeters = max(0, ((x - 140f) / 14f).toInt())
    if (newMeters > distanceMeters) {
      score += (newMeters - distanceMeters) * 2
      distanceMeters = newMeters
      if (distanceMeters >= nextCheckpointMetersTarget) {
        onCheckpointReached(nextCheckpointMetersTarget)
        nextCheckpointMetersTarget += CHECKPOINT_INTERVAL_METERS
      }
    }
    val curKmh = (abs(vx) * 0.24f).toInt()
    if (curKmh > peakSpeedKmh) peakSpeedKmh = curKmh
  }

  private fun onCheckpointReached(checkpointMeters: Int) {
    checkpointsCleared++
    runCoins += CHECKPOINT_COIN_BONUS
    score += 150
    fuel = min(100f, fuel + CHECKPOINT_FUEL_BONUS)
    pushSound(GameSoundEvent.Checkpoint)
    spawnPopup(
      px = x,
      py = y - 64f,
      title = "CHECKPOINT ${checkpointMeters}m!",
      subtitle = "+$CHECKPOINT_COIN_BONUS COINS • +${CHECKPOINT_FUEL_BONUS.toInt()}% FUEL",
      color = Color(0xFF38BDF8),
    )
    repeat(12) { spawnSpark(x, y - 10f, if (it % 2 == 0) Color(0xFFFFD600) else Color(0xFF38BDF8)) }
  }

  private fun stepPhysics(dt: Float, gas: Boolean, brake: Boolean) {
    val hasFuel = fuel > 0.1f
    val brakingNow = brake
    val gassingNow = hasFuel && gas && !brakingNow

    val turboScale = (stats.nitroCapacity / 100f).coerceIn(0.95f, 1.55f)
    if (gassingNow) {
      throttleOpen = min(1f, throttleOpen + 6.8f * dt)
      gasHoldTime = min(5.5f, gasHoldTime + dt)
    } else if (brakingNow) {
      throttleOpen = max(0f, throttleOpen - 12.0f * dt)
      gasHoldTime = max(0f, gasHoldTime - dt * 4.5f)
    } else {
      throttleOpen = max(0f, throttleOpen - 9.5f * dt)
      gasHoldTime = max(0f, gasHoldTime - dt * 2.8f)
    }

    val holdRatio = (gasHoldTime / 4.8f).coerceIn(0f, 1f)
    isBoosting = gassingNow && holdRatio > 0.55f
    isBrakingVisual = brakingNow

    if (hasFuel) {
      val isMoving = abs(vx) > 15f
      val drainRate =
        when {
          gassingNow -> 2.45f + holdRatio * 0.65f
          isMoving -> 0.35f
          else -> 0f
        }
      fuel = max(0f, fuel - drainRate * dt)
    }

    // Gravity & mild air drag (momentum conserved cleanly in flight)
    vy += GRAVITY * dt
    vx *= (1f - 0.08f * dt)
    vy *= (1f - 0.04f * dt)

    // True rigid-body wheel axle coordinates rotated around Center of Mass
    val hw = spec.wheelbase * 0.5f
    val chassisOffset = spec.chassisHeight * 0.45f
    val cosA = cos(angle)
    val sinA = sin(angle)
    val rearRx = -hw * cosA - chassisOffset * sinA
    val rearRy = -hw * sinA + chassisOffset * cosA
    val frontRx = hw * cosA - chassisOffset * sinA
    val frontRy = hw * sinA + chassisOffset * cosA

    val rearX = x + rearRx
    val rearY = y + rearRy
    val frontX = x + frontRx
    val frontY = y + frontRy

    // Tire contact-patch footprint smoothing prevents 24-unit terrain vertex jitter at speed
    val rearGroundY =
      terrain.rawHeightAt(rearX - 5f) * 0.25f +
        terrain.rawHeightAt(rearX) * 0.50f +
        terrain.rawHeightAt(rearX + 5f) * 0.25f
    val frontGroundY =
      terrain.rawHeightAt(frontX - 5f) * 0.25f +
        terrain.rawHeightAt(frontX) * 0.50f +
        terrain.rawHeightAt(frontX + 5f) * 0.25f
    val rearSlope =
      (terrain.slopeAt(rearX - 6f) + terrain.slopeAt(rearX) + terrain.slopeAt(rearX + 6f)) / 3f
    val frontSlope =
      (terrain.slopeAt(frontX - 6f) + terrain.slopeAt(frontX) + terrain.slopeAt(frontX + 6f)) / 3f

    val wheelR = spec.wheelRadius
    val rearCosS = cos(rearSlope).coerceAtLeast(0.45f)
    val rearSinS = sin(rearSlope)
    val frontCosS = cos(frontSlope).coerceAtLeast(0.45f)
    val frontSinS = sin(frontSlope)

    // Perpendicular surface penetration so steep slopes do not artificially stiffen springs
    val rearVertOverlap = (rearY + wheelR) - rearGroundY
    val frontVertOverlap = (frontY + wheelR) - frontGroundY
    val rearPen = rearVertOverlap * rearCosS
    val frontPen = frontVertOverlap * frontCosS

    rearOnGround = rearPen > -5.5f
    frontOnGround = frontPen > -5.5f
    val anyGround = rearOnGround || frontOnGround

    if (anyGround) {
      tractionGraceTimer = 0.06f
    } else {
      tractionGraceTimer = max(0f, tractionGraceTimer - dt)
    }
    val hasTraction = anyGround || tractionGraceTimer > 0f

    if (bumpSoundCooldown > 0f) {
      bumpSoundCooldown = max(0f, bumpSoundCooldown - dt)
    }

    // Dynamic longitudinal weight transfer from throttle, braking, and hill pitch
    val avgSlope =
      when {
        rearOnGround && frontOnGround -> (rearSlope + frontSlope) * 0.5f
        rearOnGround -> rearSlope
        frontOnGround -> frontSlope
        else -> 0f
      }
    val slopeCos = cos(avgSlope)
    val slopeSin = sin(avgSlope)
    val slopePitchLoad = (-slopeSin * 0.30f).coerceIn(-0.22f, 0.28f)
    val targetWeight =
      when {
        gassingNow -> (0.42f + throttleOpen * 0.26f + holdRatio * 0.32f + slopePitchLoad).coerceIn(-0.5f, 1f)
        brakingNow && vx > 25f -> (-(vx / stats.topSpeed).coerceIn(0.35f, 1.0f) + slopePitchLoad * 0.5f).coerceIn(-1f, 0.3f)
        else -> slopePitchLoad * 0.65f
      }
    val wtRate = if (brakingNow) 11f else 7.2f
    weightTransfer += (targetWeight - weightTransfer) * (wtRate * dt).coerceAtMost(1f)

    // Stage-specific terrain compliance & damping characteristics
    val stageSpringMult: Float
    val stageDampMult: Float
    val stageReboundMult: Float
    when (stage.theme) {
      com.example.game.model.StageTheme.COUNTRYSIDE -> {
        stageSpringMult = 1.00f
        stageDampMult = 1.00f
        stageReboundMult = 1.00f
      }
      com.example.game.model.StageTheme.DESERT -> {
        // Soft sand absorbs impacts deeply with extra hydraulic damping
        stageSpringMult = 0.92f
        stageDampMult = 1.14f
        stageReboundMult = 1.10f
      }
      com.example.game.model.StageTheme.SNOW -> {
        // Hard-packed snow/ice has firmer response & crisper rebound
        stageSpringMult = 1.08f
        stageDampMult = 0.95f
        stageReboundMult = 0.94f
      }
      com.example.game.model.StageTheme.SKY_ROAD -> {
        stageSpringMult = 1.02f
        stageDampMult = 1.02f
        stageReboundMult = 0.98f
      }
      com.example.game.model.StageTheme.FOREST_RIDE -> {
        stageSpringMult = 0.98f
        stageDampMult = 1.04f
        stageReboundMult = 1.02f
      }
      com.example.game.model.StageTheme.CITY_HIGHWAY -> {
        stageSpringMult = 1.08f
        stageDampMult = 0.94f
        stageReboundMult = 0.92f
      }
      com.example.game.model.StageTheme.VOLCANO_ZONE -> {
        stageSpringMult = 1.04f
        stageDampMult = 1.06f
        stageReboundMult = 1.02f
      }
      com.example.game.model.StageTheme.MOON_BASE -> {
        stageSpringMult = 0.94f
        stageDampMult = 0.96f
        stageReboundMult = 1.05f
      }
    }

    val suspStat = stats.suspension.coerceIn(0.85f, 2.0f)
    val rearSpringK = 195f * suspStat * stageSpringMult
    val frontSpringK = 188f * suspStat * stageSpringMult
    val bumpDamp = 11.5f * suspStat * stageDampMult
    val reboundDamp = 26.0f * suspStat * stageReboundMult

    rearContactDist = max(0f, -rearPen)
    frontContactDist = max(0f, -frontPen)

    // Unilateral normal forces along local terrain upward normal (sinS, -cosS)
    // A tire can only PUSH out of the ground (N >= 0), never pull/glue the chassis down!
    var rearNormalForce = 0f
    var frontNormalForce = 0f
    val invInertia = 1f / (hw * hw * 1.15f)

    if (rearPen > 0f) {
      val disp = rearPen
      val normTravel = (disp / MAX_SUSP_TRAVEL).coerceIn(0f, 1.4f)
      val progK = rearSpringK * (1f + 0.85f * normTravel * normTravel)
      val springPush = disp * progK + if (disp > MAX_SUSP_TRAVEL) (disp - MAX_SUSP_TRAVEL) * 460f else 0f

      // Exact axle velocity projected onto inward surface normal (-sinS, cosS)
      val axleVx = vx - angularVel * rearRy
      val axleVy = vy + angularVel * rearRx
      val compVel = -axleVx * rearSinS + axleVy * rearCosS
      val dampForce = if (compVel > 0f) compVel * bumpDamp else compVel * reboundDamp

      rearNormalForce = max(0f, springPush + dampForce)
      val fx = rearNormalForce * rearSinS
      val fy = -rearNormalForce * rearCosS
      vx += fx * dt
      vy += fy * dt
      val torque = rearRx * fy - rearRy * fx
      angularVel += torque * invInertia * dt

      // Extreme safety rail only beyond full physical bump-stop collapse (never snaps normal landings)
      if (disp > 34f) {
        val excess = (disp - 34f) * 0.45f
        x += rearSinS * excess
        y -= rearCosS * excess
      }
    }

    if (frontPen > 0f) {
      val disp = frontPen
      val normTravel = (disp / MAX_SUSP_TRAVEL).coerceIn(0f, 1.4f)
      val progK = frontSpringK * (1f + 0.85f * normTravel * normTravel)
      val springPush = disp * progK + if (disp > MAX_SUSP_TRAVEL) (disp - MAX_SUSP_TRAVEL) * 460f else 0f

      val axleVx = vx - angularVel * frontRy
      val axleVy = vy + angularVel * frontRx
      val compVel = -axleVx * frontSinS + axleVy * frontCosS
      val dampForce = if (compVel > 0f) compVel * bumpDamp else compVel * reboundDamp

      frontNormalForce = max(0f, springPush + dampForce)
      val fx = frontNormalForce * frontSinS
      val fy = -frontNormalForce * frontCosS
      vx += fx * dt
      vy += fy * dt
      val torque = frontRx * fy - frontRy * fx
      angularVel += torque * invInertia * dt

      if (disp > 34f) {
        val excess = (disp - 34f) * 0.45f
        x += frontSinS * excess
        y -= frontCosS * excess
      }
    }

    // Visual shock travel & tire squash driven directly by actual suspension deflection & load transfer
    val rearTargetComp =
      if (rearOnGround) {
        (max(0f, rearPen) / MAX_SUSP_TRAVEL + 0.08f + max(0f, weightTransfer) * 0.16f - max(0f, -weightTransfer) * 0.10f)
          .coerceIn(0.05f, 1f)
      } else {
        0f
      }
    val frontTargetComp =
      if (frontOnGround) {
        (max(0f, frontPen) / MAX_SUSP_TRAVEL + 0.08f + max(0f, -weightTransfer) * 0.26f - max(0f, weightTransfer) * 0.10f)
          .coerceIn(0.05f, 1f)
      } else {
        0f
      }

    val shockFollowK = 240f * (0.9f + 0.12f * suspStat)
    val rearShockDamp = if (rearTargetComp > rearCompression) 20f else 28f
    rearSuspVel += ((rearTargetComp - rearCompression) * shockFollowK - rearSuspVel * rearShockDamp) * dt
    rearCompression = (rearCompression + rearSuspVel * dt).coerceIn(0f, 1f)

    val frontShockDamp = if (frontTargetComp > frontCompression) 20f else 28f
    frontSuspVel += ((frontTargetComp - frontCompression) * shockFollowK - frontSuspVel * frontShockDamp) * dt
    frontCompression = (frontCompression + frontSuspVel * dt).coerceIn(0f, 1f)

    val rearSquashTarget = if (rearOnGround) (rearCompression * 0.65f + max(0f, rearSuspVel) * 0.07f).coerceIn(0f, 1f) else 0f
    val frontSquashTarget = if (frontOnGround) (frontCompression * 0.65f + max(0f, frontSuspVel) * 0.07f).coerceIn(0f, 1f) else 0f
    rearSquash += (rearSquashTarget - rearSquash) * (18f * dt).coerceAtMost(1f)
    frontSquash += (frontSquashTarget - frontSquash) * (18f * dt).coerceAtMost(1f)

    val maxSuspRate = max(rearSuspVel, frontSuspVel)
    if ((rearOnGround || frontOnGround) && maxSuspRate > 2.4f && bumpSoundCooldown <= 0f) {
      val intensity = ((maxSuspRate - 2.0f) / 3.4f).coerceIn(0.16f, 0.45f)
      pushSound(GameSoundEvent.Landing(intensity))
      screenShake = max(screenShake, intensity * 3.4f)
      bumpSoundCooldown = 0.28f
    }

    // 4-Gear Transmission + Engine RPM Torque Curve + Aerodynamic Drag
    val vTangent = vx * slopeCos + vy * slopeSin
    val gearNormSpeed = (abs(vTangent) / max(1f, stats.topSpeed)).coerceIn(0f, 1.5f)
    currentGear =
      when (currentGear) {
        1 -> if (gearNormSpeed > 0.24f) 2 else 1
        2 -> when {
          gearNormSpeed < 0.20f -> 1
          gearNormSpeed > 0.50f -> 3
          else -> 2
        }
        3 -> when {
          gearNormSpeed < 0.45f -> 2
          gearNormSpeed > 0.78f -> 4
          else -> 3
        }
        else -> if (gearNormSpeed < 0.72f) 3 else 4
      }
    val gearBandStart = when (currentGear) {
      1 -> 0f
      2 -> 0.20f
      3 -> 0.45f
      else -> 0.72f
    }
    val gearBandSpan = when (currentGear) {
      1 -> 0.24f
      2 -> 0.30f
      3 -> 0.33f
      else -> 0.55f
    }
    val inGearRatio = ((gearNormSpeed - gearBandStart) / gearBandSpan).coerceIn(0f, 1f)
    val gearTorqueMult = when (currentGear) {
      1 -> 1.36f
      2 -> 1.08f
      3 -> 0.86f
      else -> 0.72f
    }
    val targetRpm =
      when {
        !hasFuel -> 0f
        gassingNow -> (0.24f + inGearRatio * 0.66f + throttleOpen * 0.08f + holdRatio * 0.04f).coerceIn(0.22f, 1f)
        abs(vTangent) > 20f -> (0.14f + inGearRatio * 0.34f).coerceIn(0.12f, 0.55f)
        else -> 0.12f
      }
    engineRpm += (targetRpm - engineRpm) * (10.5f * dt).coerceAtMost(1f)

    // Bell-shaped engine powerband torque multiplier (peaks in mid-to-upper RPM)
    val rpmPowerCurve = 0.72f + 0.40f * sin(engineRpm.coerceIn(0.05f, 1f) * PI.toFloat() * 0.82f)
    val overdriveMult = 1f + holdRatio * 0.28f * turboScale
    val targetVmax = stats.topSpeed * (1.10f + 0.28f * turboScale)
    val peakG4Drive = stats.torque * 0.82f * 0.72f * 1.08f * (1f + 0.28f * turboScale)
    val aeroDragK = peakG4Drive / (targetVmax * targetVmax)

    var targetLoad = 0f
    var driveAccelApplied = 0f
    var brakeTorqueLoad = 0f

    if (hasTraction) {
      if (brakingNow) {
        wheelSlipSpeed = 0f
        if (vx > 20f) {
          val brakeDecel = 1420f * stage.gripFactor.coerceAtLeast(0.85f)
          vx = max(0f, vx - brakeDecel * slopeCos * dt)
          vy = vy - brakeDecel * slopeSin * dt
          brakeTorqueLoad = (vx / stats.topSpeed).coerceIn(0.2f, 1f)
          if (anyGround && Random.nextFloat() < 0.40f) {
            spawnSpark(rearX, rearGroundY - 2f, Color(0xFFFF6B1A))
            spawnDirtDust(rearX, rearGroundY)
          }
        } else if (hasFuel) {
          vx = max(-210f, vx - 490f * slopeCos * dt)
        } else {
          vx = max(0f, vx - 620f * dt)
        }
      } else if (gassingNow) {
        val rearLoadGrip = if (rearOnGround) 1.0f else 0.78f
        val climbAssist = if (avgSlope < -0.12f) 1f + abs(min(0f, slopeSin)) * 0.55f else 1f
        val rawDrive =
          stats.torque * 0.82f * throttleOpen * gearTorqueMult * rpmPowerCurve * overdriveMult *
            rearLoadGrip * stage.gripFactor * climbAssist
        val aeroDrag = aeroDragK * vTangent * abs(vTangent)
        val rollDrag = 18f + abs(vTangent) * 0.04f
        val netDrive = (rawDrive - aeroDrag - rollDrag)

        driveAccelApplied = max(0f, rawDrive)
        vx += slopeCos * netDrive * dt
        vy += slopeSin * netDrive * dt * 0.55f

        targetLoad = (0.40f + throttleOpen * 0.32f + holdRatio * 0.20f + (if (avgSlope < -0.08f) 0.20f else 0f))
          .coerceIn(0f, 1f)

        val slipTarget =
          if (rearOnGround && (vx < 180f || avgSlope < -0.14f)) {
            (72f * (1f - (vx / 260f).coerceIn(0f, 1f)) + abs(min(0f, slopeSin)) * 88f)
          } else {
            0f
          }
        wheelSlipSpeed += (slipTarget - wheelSlipSpeed) * (10f * dt).coerceAtMost(1f)

        val roostChance = (0.18f + throttleLoad * 0.24f + (if (wheelSlipSpeed > 25f) 0.22f else 0f)).coerceAtMost(0.62f)
        if (isBoosting && Random.nextFloat() < 0.45f) {
          spawnNitroFlame()
        } else if (rearOnGround && Random.nextFloat() < roostChance) {
          spawnDirtDust(rearX, rearGroundY)
        }
      } else {
        wheelSlipSpeed *= (1f - 10f * dt).coerceAtLeast(0f)
        // Natural engine braking + rolling resistance when throttle is closed
        val stopDecel = if (hasFuel) 520f else 620f
        vx *= (1f - 2.6f * dt)
        when {
          vx > 10f -> vx = max(0f, vx - stopDecel * dt)
          vx < -10f -> vx = min(0f, vx + stopDecel * dt)
          else -> vx = 0f
        }
      }
    } else {
      // Airborne: preserve realistic ballistic momentum (no magical mid-air thrust or air brakes)
      wheelSlipSpeed *= (1f - 6f * dt).coerceAtLeast(0f)
    }

    throttleLoad += (targetLoad - throttleLoad) * (8.5f * dt).coerceAtMost(1f)

    // Subtle idle / cruise exhaust puffs
    exhaustPuffTimer -= dt
    val puffInterval = when {
      !hasFuel -> 99f
      gassingNow -> 0.09f - holdRatio * 0.03f
      else -> 0.26f
    }
    if (exhaustPuffTimer <= 0f && !isBoosting) {
      exhaustPuffTimer = puffInterval
      spawnExhaustPuff()
    }

    // Physical pitch dynamics & anti-flip stability
    val relAngle = normalizeAngle(angle - avgSlope)
    if (anyGround) {
      // Wheelie pitch torque under hard low-gear drive; brake dive torque under braking
      val driveWheelieTorque =
        if (gassingNow && rearOnGround) {
          -(driveAccelApplied / max(1f, stats.torque)) * (0.95f + (if (currentGear == 1) 0.45f else 0f)) *
            (1f - (-relAngle / 0.55f).coerceIn(0f, 0.85f))
        } else {
          0f
        }
      val brakeDiveTorque = if (brakingNow && frontOnGround) brakeTorqueLoad * 1.45f else 0f

      // Natural suspension pitch damping + rider counter-balance envelope preventing unexpected flips
      val bothPlanted = rearOnGround && frontOnGround
      val groundStability = if (bothPlanted) -relAngle * 7.5f else -relAngle * 4.5f
      val pitchDamping = -angularVel * (if (bothPlanted) 7.8f else 5.2f)
      angularVel += (driveWheelieTorque + brakeDiveTorque + groundStability + pitchDamping) * dt

      // Progressive wheelie-bar / rider save on normal ground; steep climbs still punish reckless throttle
      val steepClimbPenalty = if (avgSlope < -0.18f && gassingNow) 0.45f else 1.0f
      if (relAngle < -0.56f) {
        angularVel += (-0.56f - relAngle) * 18f * steepClimbPenalty * dt
      } else if (relAngle > 0.52f) {
        angularVel += (0.52f - relAngle) * 20f * dt
      }
    } else {
      // Airborne: preserve ramp takeoff angular momentum with smooth aero damping + controlled rider pitch trim
      val rawPitchInput =
        when {
          gassingNow && !brakingNow -> -4.5f
          brakingNow && !gassingNow -> 4.5f
          else -> 0f
        }
      val flightAngle = angle
      // Rider pitch leverage tapers off when pushing deeper into an extreme tilt, while recovery torque stays full
      val pushingOutward = rawPitchInput * flightAngle > 0f
      val pitchLeverage =
        if (pushingOutward) (1f - (abs(flightAngle) / 0.68f).coerceIn(0f, 0.85f)) else 1f
      val pitchInput = rawPitchInput * pitchLeverage
      val airAeroDamp = -angularVel * 1.65f
      angularVel += (pitchInput + airAeroDamp) * dt

      // Anti-flip envelope in air prevents full unintended flips while still allowing crash-prone steep nose-dives
      if (flightAngle > 0.60f) {
        val outwardVel = max(0f, angularVel)
        angularVel += ((0.60f - flightAngle) * 48f - outwardVel * 9.5f) * dt
      } else if (flightAngle < -0.60f) {
        val outwardVel = min(0f, angularVel)
        angularVel += ((-0.60f - flightAngle) * 48f - outwardVel * 9.5f) * dt
      }
    }

    // Rider body lean reacting smoothly to acceleration, braking, and hill pitch
    val targetLean =
      when {
        gassingNow -> (0.45f + holdRatio * 0.35f + (if (avgSlope < -0.10f) 0.20f else 0f)).coerceIn(0f, 1f)
        brakingNow && vx > 30f -> -0.78f
        avgSlope > 0.14f -> -0.32f
        else -> 0f
      }
    riderLean += (targetLean - riderLean) * (7.5f * dt).coerceAtMost(1f)

    angularVel = clampFloat(angularVel, -4.5f, 4.5f)
    angle = normalizeAngle(angle + angularVel * dt)

    if (!anyGround) {
      if (!wasInAir) {
        wasInAir = true
        airTime = 0f
        maxAirVy = 0f
      }
      airTime += dt
      maxAirVy = max(maxAirVy, vy)
      bestAirTimeSec = max(bestAirTimeSec, airTime)
    } else {
      if (wasInAir) {
        onLanded(avgSlope, maxAirVy)
        wasInAir = false
        if (isGameOver) return
      }
    }

    // Mild wheelie distance bonus while riding on the rear tire
    if (rearOnGround && !frontOnGround && vx > 110f) {
      wheelieTimer += dt
      wheelieDistanceAccum += vx * dt / 14f
      if (wheelieDistanceAccum >= 4f) {
        val gainedMeters = wheelieDistanceAccum.toInt()
        wheelieMeters += gainedMeters
        wheelieDistanceAccum -= gainedMeters
      }
      if (wheelieTimer >= 0.65f) {
        wheelieTimer = 0f
        awardMove(
          title = "WHEELIE!",
          basePoints = 55,
          bonusCoins = 2,
          fuelBonus = 2.5f,
          color = Color(0xFFFF9248),
          major = false,
        )
      }
    } else {
      wheelieTimer = 0f
    }

    x += vx * dt
    y += vy * dt
    if (x < 80f) {
      x = 80f
      if (vx < 0f) vx = 0f
    }
    vx = clampFloat(vx, -220f, stats.topSpeed * 1.65f)
    vy = clampFloat(vy, -900f, 1020f)

    wheelSpin += ((vx + wheelSlipSpeed) / wheelR) * dt

    // Realistic head / helmet ground-strike & high-speed front fork slam checks
    val headOffset = spec.chassisHeight * 1.45f
    val headX = x + sin(angle) * headOffset
    val headY = y - cos(angle) * headOffset
    val headGroundY = terrain.rawHeightAt(headX)
    val headSlope = terrain.slopeAt(headX)
    val relTilt = abs(normalizeAngle(angle - headSlope))

    if (headY + 4f > headGroundY && (relTilt > 0.92f || abs(angle) > 1.38f)) {
      triggerCrash("WIPED OUT!")
      return
    }
    if (anyGround && abs(relAngle) > 1.12f) {
      triggerCrash(if (relAngle > 0f) "NOSE DIVE!" else "WIPED OUT!")
      return
    }
    if (frontOnGround && frontPen > MAX_SUSP_TRAVEL + 9f && vx > 420f && (angle - frontSlope) > 0.48f) {
      triggerCrash("HARD IMPACT!")
      return
    }

    val groundY = terrain.rawHeightAt(x)
    if (y > groundY + 70f) {
      y = groundY - spec.chassisHeight * 0.6f
      vy = min(0f, vy)
    }

    if (fuel <= 0.05f && abs(vx) < 24f && anyGround && distanceMeters > 3) {
      outOfFuelCoastTimer += dt
      if (outOfFuelCoastTimer > 0.65f) {
        triggerCrash("OUT OF FUEL!")
      }
    } else {
      outOfFuelCoastTimer = 0f
    }
  }

  private fun onLanded(slopeAngle: Float, impactVy: Float) {
    val signedTilt = normalizeAngle(angle - slopeAngle)
    val relTilt = abs(signedTilt)
    val landingIntensity = (impactVy / 750f).coerceIn(0.15f, 1f)

    // Steeply angled nose-dive / tail-slam landings crash realistically
    if (relTilt > 0.58f && impactVy > 340f) {
      triggerCrash(if (signedTilt > 0f) "NOSE DIVE!" else "WIPED OUT!")
      return
    }

    // Extreme vertical drops beyond structural suspension tolerance wreck the bike
    val maxSafeImpactVy = 760f + stats.suspension * 120f
    if (impactVy > maxSafeImpactVy) {
      triggerCrash("HARD IMPACT!")
      return
    }

    // Preload shock velocity slightly on heavy touch-down so suspension visually soaks landing smoothly
    if (impactVy > 150f) {
      val shockImpulse = (impactVy / 650f).coerceIn(0.2f, 1.4f)
      rearSuspVel += shockImpulse * 1.8f
      frontSuspVel += shockImpulse * 1.8f
    }

    if (impactVy > 180f) {
      pushSound(GameSoundEvent.Landing(landingIntensity))
      screenShake = max(screenShake, landingIntensity * 7.5f)
      val count = (5 + landingIntensity * 7).toInt()
      repeat(count) { spawnDirtDust(x, y + spec.chassisHeight * 0.6f) }
    }

    if (airTime >= 1.15f) {
      val label = if (airTime >= 1.9f) "HUGE AIR!" else "NICE AIR!"
      val pts = (airTime * 120f).toInt()
      awardMove(
        title = label,
        basePoints = pts,
        bonusCoins = 4,
        fuelBonus = 5f,
        color = Color(0xFF10E88A),
      )
    }

    if (relTilt in 0.42f..0.58f && impactVy > 260f) {
      nearMisses++
      awardMove(
        title = "CLOSE SAVE!",
        basePoints = 140,
        bonusCoins = 4,
        fuelBonus = 6f,
        color = Color(0xFFFF2A5F),
      )
      repeat(6) { spawnSpark(x, y + 12f, Color(0xFFFFD600)) }
    }
  }

  private fun checkCollectibles() {
    // Generous ground-level pickup radius so coins sitting right on the road collect reliably
    val pickupRadiusSq = 58f * 58f
    val pool = terrain.collectiblePool
    for (i in 0 until pool.activeCount) {
      val item = pool[i]
      if (item.collected) continue
      if (distSq(x, y, item.x, item.y) <= pickupRadiusSq) {
        item.collected = true
        when (item.type) {
          CollectibleType.COIN -> {
            runCoins += 1
            score += 25 * combo
            pushSound(GameSoundEvent.Coin)
            repeat(5) { spawnSpark(item.x, item.y, Color(0xFFFFD600)) }
          }
          CollectibleType.FUEL_NITRO -> {
            fuelPickups++
            lastFuelRefX = item.x
            fuel = min(100f, fuel + 45f)
            score += 75
            pushSound(GameSoundEvent.FuelPickup)
            spawnPopup(
              px = item.x,
              py = item.y - 24f,
              title = "+FUEL REFILL!",
              subtitle = "+45% TANK",
              color = Color(0xFF10E88A),
            )
            repeat(10) { spawnSpark(item.x, item.y, Color(0xFF10E88A)) }
          }
        }
      }
    }
  }

  private fun awardMove(
    title: String,
    basePoints: Int,
    bonusCoins: Int,
    fuelBonus: Float,
    color: Color,
    major: Boolean = true,
  ) {
    if (major) {
      combo = (combo + 1).coerceAtMost(10)
      comboTimer = 3.2f
    } else if (comboTimer > 0f) {
      comboTimer = max(comboTimer, 2.2f)
    }
    val totalPts = basePoints * combo
    score += totalPts
    runCoins += bonusCoins
    fuel = min(100f, fuel + fuelBonus)

    val multTag =
      buildString {
        if (combo > 1) append("x$combo ")
        append("+$totalPts")
      }

    spawnPopup(
      px = x,
      py = y - 55f,
      title = title,
      subtitle = multTag,
      color = color,
    )
    pushSound(GameSoundEvent.Stunt(isMajor = major))
  }

  private fun triggerCrash(reason: String) {
    if (isGameOver) return
    isGameOver = true
    crashReason = reason
    isBoosting = false
    isBrakingVisual = false
    screenShake = 16f
    pushSound(GameSoundEvent.Crash)
    repeat(20) {
      spawnSpark(x, y, if (it % 2 == 0) Color(0xFFFF6B1A) else Color(0xFFFFD600))
    }
  }

  private fun spawnPopup(
    px: Float,
    py: Float,
    title: String,
    subtitle: String,
    color: Color,
  ) {
    val pop = popupPool.acquire() ?: return
    pop.id = nextPopupId++
    pop.x = px
    pop.y = py
    pop.title = title
    pop.subtitle = subtitle
    pop.color = color
    pop.life = 1.35f
    pop.maxLife = 1.35f
  }

  private fun spawnDirtDust(px: Float, py: Float) {
    val p = particlePool.acquire() ?: return
    p.x = px + Random.nextFloat() * 12f - 6f
    p.y = py - 4f
    p.vx = -vx * 0.22f + Random.nextFloat() * 50f - 25f
    p.vy = -Random.nextFloat() * 90f - 20f
    p.life = 0.42f
    p.maxLife = 0.42f
    p.radius = 4f + Random.nextFloat() * 4f
    p.color = Color(0xFFB4784E)
  }

  private fun spawnSpark(px: Float, py: Float, color: Color) {
    val p = particlePool.acquire() ?: return
    val ang = Random.nextFloat() * 2f * PI.toFloat()
    val spd = 80f + Random.nextFloat() * 220f
    p.x = px
    p.y = py
    p.vx = cos(ang) * spd
    p.vy = sin(ang) * spd - 60f
    p.life = 0.55f
    p.maxLife = 0.55f
    p.radius = 3f + Random.nextFloat() * 3f
    p.color = color
  }

  private fun spawnExhaustPuff() {
    val p = particlePool.acquire() ?: return
    val exhaustX = x - cos(angle) * (spec.wheelbase * 0.48f)
    val exhaustY = y - sin(angle) * (spec.wheelbase * 0.48f) + 2f
    p.x = exhaustX
    p.y = exhaustY
    p.vx = -cos(angle) * (55f + engineRpm * 90f) + Random.nextFloat() * 18f - 9f
    p.vy = -18f - Random.nextFloat() * 24f
    p.life = 0.36f
    p.maxLife = 0.36f
    p.radius = 2.8f + engineRpm * 2.5f
    p.color = Color(0x8894A3B8)
  }

  private fun spawnNitroFlame() {
    val p = particlePool.acquire() ?: return
    val exhaustX = x - cos(angle) * (spec.wheelbase * 0.48f)
    val exhaustY = y - sin(angle) * (spec.wheelbase * 0.48f)
    p.x = exhaustX
    p.y = exhaustY
    p.vx = -cos(angle) * 260f + Random.nextFloat() * 40f - 20f
    p.vy = -sin(angle) * 260f + Random.nextFloat() * 40f - 20f
    p.life = 0.26f
    p.maxLife = 0.26f
    p.radius = 5f + Random.nextFloat() * 5f
    p.color = if (Random.nextBoolean()) Color(0xFF00E5FF) else Color(0xFFFF6B1A)
  }

  private fun updateEffectsOnly(dt: Float) {
    var i = 0
    while (i < particlePool.activeCount) {
      val p = particlePool[i]
      p.life -= dt
      if (p.life <= 0f) {
        particlePool.releaseAt(i)
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vy += 320f * dt
        i++
      }
    }

    var j = 0
    while (j < popupPool.activeCount) {
      val pop = popupPool[j]
      pop.life -= dt
      if (pop.life <= 0f) {
        popupPool.releaseAt(j)
      } else {
        pop.y -= 36f * dt
        j++
      }
    }
  }

  fun hudSnapshot(): RunHudSnapshot {
    val activeLabel =
      when {
        wasInAir && airTime > 0.35f -> "AIRTIME"
        rearOnGround && !frontOnGround && vx > 110f -> "WHEELIE"
        else -> null
      }

    val nextFuelX = terrain.nextFuelAheadX(x)
    val distUnits = max(0f, nextFuelX - x)
    val nextFuelMeters = max(0, (distUnits / 14f).toInt())
    val span = max(240f, nextFuelX - lastFuelRefX)
    val nextFuelProgress = ((x - lastFuelRefX) / span).coerceIn(0f, 1f)

    return RunHudSnapshot(
      distanceMeters = distanceMeters,
      score = score,
      combo = combo,
      comboTimerRatio = (comboTimer / 3.2f).coerceIn(0f, 1f),
      runCoins = runCoins,
      fuelRatio = (fuel / 100f).coerceIn(0f, 1f),
      nextFuelMeters = nextFuelMeters,
      nextFuelProgress = nextFuelProgress,
      nextCheckpointMeters = nextCheckpointMetersTarget,
      overdriveRatio = (gasHoldTime / 4.8f).coerceIn(0f, 1f),
      speedKmh = (abs(vx) * 0.24f).toInt(),
      peakSpeedKmh = peakSpeedKmh,
      currentGear = currentGear,
      engineRpm = engineRpm,
      isBraking = isBrakingVisual,
      isBoosting = isBoosting,
      activeStuntLabel = activeLabel,
      isLowFuel = fuel in 0.1f..25f,
      isOutOfFuel = fuel <= 0.1f,
      crashReason = crashReason,
      isGameOver = isGameOver,
      checkpointsCleared = checkpointsCleared,
      fuelPickups = fuelPickups,
      wheelieMeters = wheelieMeters,
      backflips = backflips,
      frontflips = frontflips,
      hillJumps = hillJumps,
      nearMisses = nearMisses,
      bestAirTimeSec = bestAirTimeSec,
      stageName = stage.name,
    )
  }

  companion object {
    private const val GRAVITY = 1280f
    private const val FIXED_DT = 1f / 120f
    private const val MAX_FRAME_DT = 0.05f
    private const val MAX_SUBSTEPS = 6
    private const val MAX_SUSP_TRAVEL = 22f
    const val CHECKPOINT_INTERVAL_METERS = 200
    const val CHECKPOINT_COIN_BONUS = 25
    const val CHECKPOINT_FUEL_BONUS = 30f
  }
}
