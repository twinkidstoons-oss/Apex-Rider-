package com.example.game.physics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class CollectibleType {
  COIN,
  FUEL_NITRO,
}

class Collectible(
  var id: Int = 0,
  var x: Float = 0f,
  var y: Float = 0f,
  var type: CollectibleType = CollectibleType.COIN,
  var collected: Boolean = false,
)

data class TerrainSample(
  val y: Float,
  val slopeAngle: Float,
)

/**
 * Zero-allocation procedural endless Hill Climb road generator.
 * Uses a fixed FloatArray ring buffer for smooth continuous terrain heights and an ObjectPool
 * for grounded coin clusters and isolated fuel canisters.
 */
class ProceduralTerrain(seed: Long = System.currentTimeMillis()) {
  private var random = Random(seed)

  // Power-of-2 ring buffer covering ~49,000 world units without ever reallocating
  private val ringMask = RING_CAPACITY - 1
  private val ringHeights = FloatArray(RING_CAPACITY) { BASE_GROUND_Y }
  private val stepX = STEP_X

  // Object pool for zero-GC infinite collectible recycling
  val collectiblePool = ObjectPool(220) { Collectible() }

  private var nextCollectibleId = 1
  private var generatedUpToIndex = 0
  private var currentY = BASE_GROUND_Y
  private var difficultyFactor = 0f
  private var terrainScale = 1f

  // Track placement cursors for spaced coin rows and isolated fuel pickups
  private var nextCoinClusterX = 320f
  private var nextFuelX = 940f
  private var lastFuelX = -2000f

  init {
    reset(seed)
  }

  private fun writePoint(index: Int, y: Float) {
    ringHeights[index and ringMask] = y
  }

  private fun readPoint(index: Int): Float {
    val safeIdx = index.coerceAtLeast(0)
    return ringHeights[safeIdx and ringMask]
  }

  fun reset(seed: Long = System.currentTimeMillis(), scale: Float = 1f) {
    random = Random(seed)
    collectiblePool.clear()

    nextCollectibleId = 1
    currentY = BASE_GROUND_Y
    difficultyFactor = 0f
    terrainScale = scale.coerceIn(0.85f, 1.5f)
    generatedUpToIndex = 0

    // Flat, welcoming launch stretch
    val launchPoints = (640f / stepX).toInt()
    for (i in 0 until launchPoints) {
      writePoint(i, BASE_GROUND_Y)
    }
    generatedUpToIndex = launchPoints

    // First small row of spaced ground coins on the launch stretch
    for (i in 0 until 4) {
      val cx = 290f + i * COIN_SPACING
      spawnCollectible(cx, BASE_GROUND_Y - COIN_GROUND_OFFSET, CollectibleType.COIN)
    }
    // Next coin row starts further down the road
    nextCoinClusterX = 820f
    // First fuel canister isolated further down the hills (never grouped with another fuel can)
    nextFuelX = 1180f + random.nextFloat() * 240f
    lastFuelX = -2000f

    ensureGeneratedAhead(3600f)
  }

  fun ensureGeneratedAhead(worldX: Float) {
    val targetX = worldX + 3000f
    while (generatedUpToIndex * stepX < targetX) {
      generateNextHillSegment()
    }

    // Recycle passed collectibles back into the object pool (O(1) swap-pop)
    val cullX = worldX - 1600f
    if (cullX > 0f) {
      recycleCollectiblesBefore(cullX)
    }
  }

  private fun recycleCollectiblesBefore(cullX: Float) {
    var i = 0
    while (i < collectiblePool.activeCount) {
      val item = collectiblePool[i]
      if (item.x < cullX || item.collected) collectiblePool.releaseAt(i) else i++
    }
  }

  private fun generateNextHillSegment() {
    val segStartX = generatedUpToIndex * stepX
    difficultyFactor = (segStartX / 18000f).coerceIn(0f, 1f)

    // Choose between smooth rolling hill, big crest hill, or valley climb for Hill Climb feel
    val styleRoll = random.nextFloat()
    val segPts: Int
    val startY = currentY

    when {
      styleRoll < 0.40f -> {
        // Big single rounded hilltop crest
        segPts = random.nextInt(26, 38)
        val crestHeight = (72f + difficultyFactor * 88f) * terrainScale
        val endOffset = (random.nextFloat() * 48f - 24f) * terrainScale
        val targetEndY = (startY + endOffset).coerceIn(BASE_GROUND_Y - 140f, BASE_GROUND_Y + 125f)
        for (i in 1..segPts) {
          val t = i.toFloat() / segPts
          val ease = 0.5f - 0.5f * cos(t * PI).toFloat()
          val base = startY + (targetEndY - startY) * ease
          // Smooth rounded peak shaped like a classic hill climb hill
          val bell = sin(t * PI).toFloat()
          val bump = bell * bell * crestHeight
          val y = base - bump
          writePoint(generatedUpToIndex, y)
          generatedUpToIndex++
          currentY = y
        }
      }
      styleRoll < 0.72f -> {
        // Classic undulating rolling hills
        segPts = random.nextInt(32, 48)
        val cycles = random.nextInt(2, 3)
        val amp = (34f + difficultyFactor * 52f) * terrainScale
        val endOffset = (random.nextFloat() * 54f - 27f) * terrainScale
        val targetEndY = (startY + endOffset).coerceIn(BASE_GROUND_Y - 145f, BASE_GROUND_Y + 125f)
        for (i in 1..segPts) {
          val t = i.toFloat() / segPts
          val ease = 0.5f - 0.5f * cos(t * PI).toFloat()
          val base = startY + (targetEndY - startY) * ease
          val envelope = sin(t * PI).toFloat()
          val wave = sin(t * PI * 2f * cycles).toFloat() * amp * envelope
          val y = base + wave
          writePoint(generatedUpToIndex, y)
          generatedUpToIndex++
          currentY = y
        }
      }
      else -> {
        // Valley dip followed by a climb
        segPts = random.nextInt(28, 40)
        val dipDepth = (56f + difficultyFactor * 64f) * terrainScale
        val endOffset = (random.nextFloat() * 44f - 22f) * terrainScale
        val targetEndY = (startY + endOffset).coerceIn(BASE_GROUND_Y - 125f, BASE_GROUND_Y + 125f)
        for (i in 1..segPts) {
          val t = i.toFloat() / segPts
          val ease = 0.5f - 0.5f * cos(t * PI).toFloat()
          val base = startY + (targetEndY - startY) * ease
          val bell = sin(t * PI).toFloat()
          val y = base + bell * bell * dipDepth
          writePoint(generatedUpToIndex, y)
          generatedUpToIndex++
          currentY = y
        }
      }
    }

    val segEndX = generatedUpToIndex * stepX

    // 1. Place isolated FUEL canister at a single varied spot along the road (never in a row)
    if (nextFuelX <= segEndX - 80f) {
      val fx = nextFuelX.coerceIn(segStartX + 80f, segEndX - 80f)
      if (fx - lastFuelX >= MIN_FUEL_SPACING) {
        spawnCollectible(fx, rawHeightAt(fx) - FUEL_GROUND_OFFSET, CollectibleType.FUEL_NITRO)
        lastFuelX = fx
      }
      // Randomize next fuel location across varied distances & terrain spots
      nextFuelX = fx + MIN_FUEL_SPACING + random.nextFloat() * 460f
    }

    // 2. Place small spaced rows of grounded COINS from place to place (never in the sky, never touching)
    while (nextCoinClusterX <= segEndX - 180f) {
      val clusterCount = random.nextInt(3, 6) // 3 to 5 coins per group
      val clusterStartX = nextCoinClusterX.coerceAtLeast(segStartX + 40f)
      val clusterEndX = clusterStartX + (clusterCount - 1) * COIN_SPACING

      if (clusterEndX > segEndX - 40f) break

      // Only spawn coins safely separated from any fuel canister
      var tooCloseToFuel = false
      for (i in 0 until collectiblePool.activeCount) {
        val existing = collectiblePool[i]
        if (existing.type == CollectibleType.FUEL_NITRO &&
          existing.x >= clusterStartX - 95f &&
          existing.x <= clusterEndX + 95f
        ) {
          tooCloseToFuel = true
          break
        }
      }

      if (!tooCloseToFuel) {
        for (c in 0 until clusterCount) {
          val cx = clusterStartX + c * COIN_SPACING
          // Always lie directly on the ground contour, never floating in the sky
          val cy = rawHeightAt(cx) - COIN_GROUND_OFFSET
          spawnCollectible(cx, cy, CollectibleType.COIN)
        }
      }

      // Leave a noticeable empty gap before the next coin cluster
      nextCoinClusterX = clusterEndX + CLUSTER_GAP_MIN + random.nextFloat() * CLUSTER_GAP_RANGE
    }
  }

  private fun spawnCollectible(x: Float, y: Float, type: CollectibleType) {
    val item = collectiblePool.acquire() ?: return
    item.id = nextCollectibleId++
    item.x = x
    item.y = y
    item.type = type
    item.collected = false
  }

  fun nextFuelAheadX(worldX: Float): Float {
    var best = Float.MAX_VALUE
    for (i in 0 until collectiblePool.activeCount) {
      val item = collectiblePool[i]
      if (!item.collected && item.type == CollectibleType.FUEL_NITRO && item.x > worldX - 18f) {
        if (item.x < best) best = item.x
      }
    }
    return if (best < Float.MAX_VALUE) best else nextFuelX
  }

  fun rawHeightAt(x: Float): Float {
    if (generatedUpToIndex <= 0) return BASE_GROUND_Y
    if (x <= 0f) return readPoint(0)
    val fIndex = x / stepX
    val maxIdx = generatedUpToIndex - 1
    val i0 = fIndex.toInt().coerceIn(0, maxIdx)
    val i1 = (i0 + 1).coerceIn(0, maxIdx)
    val frac = (fIndex - i0).coerceIn(0f, 1f)
    return readPoint(i0) * (1f - frac) + readPoint(i1) * frac
  }

  fun slopeAt(x: Float): Float {
    val y0 = rawHeightAt(x - 8f)
    val y1 = rawHeightAt(x + 8f)
    return atan2(y1 - y0, 16f)
  }

  fun sampleAt(x: Float): TerrainSample =
    TerrainSample(
      y = rawHeightAt(x),
      slopeAngle = slopeAt(x),
    )

  /**
   * Zero-allocation terrain sampling into caller-provided FloatArray buffers (xs, ys).
   * Returns the number of points written.
   */
  fun fillSamplesInto(
    startX: Float,
    endX: Float,
    step: Float,
    outX: FloatArray,
    outY: FloatArray,
  ): Int {
    val snappedStart = (floor(startX / step) * step).coerceAtLeast(0f)
    var x = snappedStart
    var count = 0
    val maxCount = minOf(outX.size, outY.size)
    while (x <= endX && count < maxCount) {
      outX[count] = x
      outY[count] = rawHeightAt(x)
      count++
      x += step
    }
    return count
  }

  companion object {
    const val STEP_X = 24f
    const val BASE_GROUND_Y = 460f
    const val COIN_GROUND_OFFSET = 26f
    const val FUEL_GROUND_OFFSET = 32f
    const val COIN_SPACING = 66f
    const val MIN_FUEL_SPACING = 940f
    private const val CLUSTER_GAP_MIN = 360f
    private const val CLUSTER_GAP_RANGE = 280f
    private const val RING_CAPACITY = 2048
  }
}

fun normalizeAngle(angleRad: Float): Float {
  var a = angleRad % (2f * PI.toFloat())
  if (a > PI.toFloat()) a -= 2f * PI.toFloat()
  if (a < -PI.toFloat()) a += 2f * PI.toFloat()
  return a
}

fun distSq(ax: Float, ay: Float, bx: Float, by: Float): Float {
  val dx = ax - bx
  val dy = ay - by
  return dx * dx + dy * dy
}

fun clampFloat(v: Float, min: Float, max: Float): Float = v.coerceIn(min, max)
fun len(x: Float, y: Float): Float = sqrt(x * x + y * y)
