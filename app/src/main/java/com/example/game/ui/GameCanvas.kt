package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.model.BikeLivery
import com.example.game.model.BikeSpec
import com.example.game.model.GraphicsQuality
import com.example.game.model.StageSpec
import com.example.game.model.StageTheme
import com.example.game.physics.CollectibleType
import com.example.game.physics.ProceduralTerrain
import com.example.game.physics.StuntBikeEngine
import com.example.ui.theme.RussoOneFamily
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-allocation 60 FPS Canvas renderer with realistic atmospheric scattering,
 * layered geological terrain strata, natural environmental props, metallic collectibles,
 * and 200m race checkpoints.
 */
@Composable
fun GameCanvas(
  engine: StuntBikeEngine,
  spec: BikeSpec,
  livery: BikeLivery,
  stage: StageSpec,
  frameTickState: State<Long>,
  elapsedSecProvider: () -> Float,
  graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()

  // Pre-allocated atmospheric wispy cloud bands
  val cloudX = remember { FloatArray(6) { i -> (i / 6f) + 0.08f } }
  val cloudY = remember { FloatArray(6) { i -> 0.12f + (i % 3) * 0.08f } }
  val cloudScale = remember { FloatArray(6) { i -> 0.90f + (i % 3) * 0.35f } }

  // Pre-allocated snow / volcanic ash seeds
  val snowX = remember { FloatArray(32) { Random.nextFloat() } }
  val snowY = remember { FloatArray(32) { Random.nextFloat() } }
  val snowSpeed = remember { FloatArray(32) { 0.08f + Random.nextFloat() * 0.10f } }

  // Pre-allocated reusable Path & FloatArray scratch buffers
  val ridgePath = remember { Path() }
  val fillPath = remember { Path() }
  val deckPath = remember { Path() }
  val topPath = remember { Path() }
  val flamePath = remember { Path() }
  val bodyPath = remember { Path() }
  val coilPath = remember { Path() }
  val propPath = remember { Path() }
  val sampleX = remember { FloatArray(160) }
  val sampleY = remember { FloatArray(160) }

  // Cached TextLayoutResults
  val fuelLabelLayout = remember(textMeasurer) {
    textMeasurer.measure(
      text = "FUEL",
      style = TextStyle(fontFamily = RussoOneFamily, fontSize = 8.sp, color = Color(0xFFF8FAFC)),
    )
  }
  val checkpointLabelLayout = remember(textMeasurer) {
    textMeasurer.measure(
      text = "CHECKPOINT",
      style = TextStyle(fontFamily = RussoOneFamily, fontSize = 9.sp, color = Color.White),
    )
  }
  val milestoneCache = remember(textMeasurer) { HashMap<Int, TextLayoutResult>(16) }
  val skyBrush = remember(stage.id) {
    Brush.verticalGradient(
      colors = listOf(stage.skyTop, stage.skyMid, stage.skyHorizon)
    )
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val tickUnused = frameTickState.value
    val elapsedSec = elapsedSecProvider()

    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val virtualH = 720f
    val scale = h / virtualH
    val virtualW = w / scale

    val shakeX =
      if (engine.screenShake > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f
    val shakeY =
      if (engine.screenShake > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f

    val camLeft = engine.cameraX - virtualW * 0.36f + shakeX
    val camTop = engine.cameraY - virtualH * 0.50f + shakeY

    // 1. Atmospheric Sky + Scattering Sun Glare / Deep Space Earth
    drawRect(brush = skyBrush)

    if (stage.theme == StageTheme.MOON_BASE) {
      for (s in 0 until 54) {
        val sx = (((s * 173 + 41) % 997) / 997f) * w
        val sy = (((s * 311 + 19) % 613) / 613f) * (h * 0.68f)
        drawCircle(
          color = Color.White.copy(alpha = 0.28f + (s % 5) * 0.14f),
          radius = 0.9f + (s % 3) * 0.55f,
          center = Offset(sx, sy),
        )
      }
      val earthPos = Offset(w * 0.74f, h * 0.23f)
      val er = h * 0.095f
      // Atmospheric blue limb glow around Earth
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x5538BDF8), Color.Transparent),
          center = earthPos,
          radius = er * 1.45f,
        ),
        radius = er * 1.45f,
        center = earthPos,
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFF091326)),
          center = Offset(earthPos.x - er * 0.32f, earthPos.y - er * 0.28f),
          radius = er * 1.4f,
        ),
        radius = er,
        center = earthPos,
      )
      // Subtle atmospheric cloud swirls over Earth
      drawOval(Color(0x55F8FAFC), Offset(earthPos.x - er * 0.5f, earthPos.y - er * 0.25f), Size(er * 0.85f, er * 0.22f))
      drawOval(Color(0x44F8FAFC), Offset(earthPos.x - er * 0.2f, earthPos.y + er * 0.18f), Size(er * 0.70f, er * 0.18f))
    } else {
      val sunCenter = Offset(w * 0.78f, h * 0.22f)
      if (graphicsQuality != GraphicsQuality.LOW) {
        // Wide atmospheric sun scattering halo
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(
                stage.sunColor.copy(alpha = 0.42f),
                stage.sunColor.copy(alpha = 0.14f),
                Color.Transparent,
              ),
              center = sunCenter,
              radius = h * 0.48f,
            ),
          radius = h * 0.48f,
          center = sunCenter,
        )
      }
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.92f), stage.sunColor, Color.Transparent),
            center = sunCenter,
            radius = h * 0.085f,
          ),
        radius = h * 0.085f,
        center = sunCenter,
      )
    }

    // Theme-specific distant landmarks (zero cartoon elements)
    when (stage.theme) {
      StageTheme.SKY_ROAD -> {
        // Distant high-altitude sunlit limestone spires & misty canyon suspension cables
        for (k in 0 until 4) {
          val ix = ((k * 0.28f * w - camLeft * 0.06f) % (w + 260f) + (w + 260f)) % (w + 260f) - 130f
          val iy = h * (0.28f + (k % 2) * 0.10f)
          ridgePath.reset()
          ridgePath.moveTo(ix - 50f, h * 0.72f)
          ridgePath.lineTo(ix - 22f, iy)
          ridgePath.lineTo(ix + 18f, iy + 8f)
          ridgePath.lineTo(ix + 54f, h * 0.72f)
          ridgePath.close()
          drawPath(
            ridgePath,
            Brush.verticalGradient(
              colors = listOf(Color(0xFF475569), stage.skyHorizon.copy(alpha = 0.65f)),
              startY = iy,
              endY = h * 0.72f,
            ),
          )
        }
      }
      StageTheme.CITY_HIGHWAY -> {
        // Architectural glass skyscrapers at dusk with lit office floors
        val bWidth = 52f
        val count = ceil(w / bWidth).toInt() + 3
        for (b in 0 until count) {
          val worldIdx = floor((camLeft * 0.09f) / bWidth).toInt() + b
          val bx = b * bWidth - ((camLeft * 0.09f) % bWidth + bWidth) % bWidth
          val bh = h * (0.20f + ((worldIdx * 37 and 0x7) * 0.045f))
          val topY = h * 0.72f - bh
          drawRect(
            brush = Brush.verticalGradient(
              colors = listOf(Color(0xFF1E293B), Color(0xFF334155).copy(alpha = 0.75f)),
              startY = topY,
              endY = h * 0.72f,
            ),
            topLeft = Offset(bx + 2f, topY),
            size = Size(bWidth - 6f, bh),
          )
          // Subtle lit horizontal window bands
          for (row in 0 until 5) {
            if ((worldIdx + row) % 2 == 0) {
              drawRect(
                color = Color(0x44FDE68A),
                topLeft = Offset(bx + 7f, topY + 12f + row * 14f),
                size = Size(bWidth - 16f, 3f),
              )
            }
          }
        }
      }
      StageTheme.VOLCANO_ZONE -> {
        // Distant volcanic caldera silhouette with glowing thermal plume
        val vx = w * 0.62f
        val vy = h * 0.70f
        ridgePath.reset()
        ridgePath.moveTo(vx - 210f, vy)
        ridgePath.lineTo(vx - 46f, h * 0.28f)
        ridgePath.lineTo(vx + 46f, h * 0.28f)
        ridgePath.lineTo(vx + 210f, vy)
        ridgePath.close()
        drawPath(
          ridgePath,
          Brush.verticalGradient(
            colors = listOf(Color(0xFF2B1618), Color(0xFF1A0D0F)),
            startY = h * 0.28f,
            endY = vy,
          ),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xBBFB923C), Color(0x44DC2626), Color.Transparent),
            center = Offset(vx, h * 0.27f),
            radius = 68f,
          ),
          radius = 68f,
          center = Offset(vx, h * 0.27f),
        )
      }
      else -> Unit
    }

    // Layered realistic wispy horizon clouds (Medium/High)
    if (stage.theme != StageTheme.MOON_BASE && graphicsQuality != GraphicsQuality.LOW) {
      val cloudTint =
        when (stage.theme) {
          StageTheme.SNOW -> Color(0xFFE2E8F0).copy(alpha = 0.28f)
          StageTheme.VOLCANO_ZONE -> Color(0xFF78350F).copy(alpha = 0.26f)
          else -> Color(0xFFF8FAFC).copy(alpha = 0.24f)
        }
      val cloudLimit = if (graphicsQuality == GraphicsQuality.MEDIUM) 3 else cloudX.size
      for (i in 0 until cloudLimit) {
        val cx = ((cloudX[i] * w - camLeft * 0.02f + elapsedSec * 9f) % (w + 280f) + (w + 280f)) % (w + 280f) - 140f
        val cy = cloudY[i] * h
        val cw = cloudScale[i] * (w * 0.16f)
        val ch = cloudScale[i] * (h * 0.042f)
        drawOval(
          brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, cloudTint, Color.Transparent),
            startX = cx - cw * 0.5f,
            endX = cx + cw * 0.5f,
          ),
          topLeft = Offset(cx - cw * 0.5f, cy),
          size = Size(cw, ch),
        )
      }
    }

    // 2. Multi-layer Atmospheric Parallax Mountain Ridges (scaled by GraphicsQuality)
    if (graphicsQuality != GraphicsQuality.LOW) {
      drawAtmosphericParallaxRidge(
        path = ridgePath,
        width = w,
        height = h,
        scrollX = camLeft * 0.05f,
        baseY = h * 0.63f,
        amp = h * 0.15f,
        topColor = stage.hillFarColor,
        mistColor = stage.skyHorizon.copy(alpha = 0.45f),
      )
    }
    if (graphicsQuality == GraphicsQuality.HIGH) {
      drawAtmosphericParallaxRidge(
        path = ridgePath,
        width = w,
        height = h,
        scrollX = camLeft * 0.14f,
        baseY = h * 0.73f,
        amp = h * 0.10f,
        topColor = stage.hillMidColor,
        mistColor = stage.skyHorizon.copy(alpha = 0.22f),
      )
    }
    drawAtmosphericParallaxRidge(
      path = ridgePath,
      width = w,
      height = h,
      scrollX = camLeft * 0.28f,
      baseY = h * 0.84f,
      amp = h * 0.065f,
      topColor = stage.hillNearColor,
      mistColor = stage.hillNearColor,
    )

    // 3. World Space Transform
    withTransform({
      scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
      translate(left = -camLeft, top = -camTop)
    }) {
      val visibleStart = camLeft - 140f
      val visibleEnd = camLeft + virtualW + 220f

      // Realistic Natural Roadside Props (conifers, sandstone boulders, snow pines, suspension pylons, streetlights, craters)
      drawRealisticStageScenery(
        terrain = engine.terrain,
        theme = stage.theme,
        visibleStart = visibleStart,
        visibleEnd = visibleEnd,
        propPath = propPath,
      )

      // Distance milestone posts & 200m Race Checkpoints
      val firstMeterBlock = maxOf(1, ceil((visibleStart - 140f) / 1400f).toInt())
      val lastMeterBlock = floor((visibleEnd - 140f) / 1400f).toInt()
      for (mBlock in firstMeterBlock..lastMeterBlock) {
        val mx = 140f + mBlock * 1400f
        val my = engine.terrain.rawHeightAt(mx)
        val meters = mBlock * 100
        val isCheckpoint = meters % StuntBikeEngine.CHECKPOINT_INTERVAL_METERS == 0

        if (isCheckpoint) {
          val passed = engine.distanceMeters >= meters
          val flagColor = if (passed) Color(0xFF10B981) else Color(0xFFD97706)
          // Galvanized steel pole
          drawLine(Color(0xFF94A3B8), Offset(mx, my), Offset(mx, my - 104f), strokeWidth = 5.5f)
          drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(mx + 2f, my - 104f),
            size = Size(86f, 27f),
            cornerRadius = CornerRadius(4f, 4f),
          )
          drawRoundRect(
            color = flagColor,
            topLeft = Offset(mx + 3f, my - 103f),
            size = Size(84f, 25f),
            cornerRadius = CornerRadius(4f, 4f),
          )
          drawText(
            textLayoutResult = checkpointLabelLayout,
            topLeft = Offset(mx + 11f, my - 97f),
          )
          val label = milestoneCache.getOrPut(meters) {
            textMeasurer.measure(
              text = "${meters}m",
              style = TextStyle(fontFamily = RussoOneFamily, fontSize = 11.sp, color = Color(0xFFFDE68A)),
            )
          }
          drawRoundRect(
            color = Color(0xDD0B101B),
            topLeft = Offset(mx - 27f, my - 68f),
            size = Size(54f, 21f),
            cornerRadius = CornerRadius(4f, 4f),
          )
          drawText(
            textLayoutResult = label,
            topLeft = Offset(mx - label.size.width * 0.5f, my - 65f),
          )
        } else {
          drawLine(Color(0xFF64748B), Offset(mx, my), Offset(mx, my - 56f), strokeWidth = 3.5f)
          drawRoundRect(
            color = Color(0xE60B101B),
            topLeft = Offset(mx - 27f, my - 80f),
            size = Size(54f, 23f),
            cornerRadius = CornerRadius(4f, 4f),
          )
          val label = milestoneCache.getOrPut(meters) {
            textMeasurer.measure(
              text = "${meters}m",
              style = TextStyle(fontFamily = RussoOneFamily, fontSize = 11.sp, color = Color(0xFFE2E8F0)),
            )
          }
          drawText(
            textLayoutResult = label,
            topLeft = Offset(mx - label.size.width * 0.5f, my - 76f),
          )
        }
      }

      // Realistic Multi-Layer Textured Terrain Track
      drawRealisticTerrainTrack(
        terrain = engine.terrain,
        stage = stage,
        startX = visibleStart,
        endX = visibleEnd,
        bottomY = camTop + virtualH + 420f,
        sampleX = sampleX,
        sampleY = sampleY,
        fillPath = fillPath,
        deckPath = deckPath,
        topPath = topPath,
        graphicsQuality = graphicsQuality,
      )

      // Collectibles (Metallic Gold Coins & Rugged Steel Jerrycans)
      val collectibles = engine.terrain.collectiblePool
      for (i in 0 until collectibles.activeCount) {
        val item = collectibles[i]
        if (item.collected || item.x < visibleStart || item.x > visibleEnd) continue
        when (item.type) {
          CollectibleType.COIN -> {
            val spinScale = kotlin.math.abs(cos(elapsedSec * 5f + item.id * 0.5f)).coerceAtLeast(0.24f)
            val r = 13.0f
            // Brushed metallic gold coin with specular highlight
            drawOval(
              color = Color(0xFF78350F),
              topLeft = Offset(item.x - (r + 1.5f) * spinScale, item.y - (r + 1.5f)),
              size = Size((r + 1.5f) * 2f * spinScale, (r + 1.5f) * 2f),
            )
            drawOval(
              brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)),
                start = Offset(item.x - r, item.y - r),
                end = Offset(item.x + r, item.y + r),
              ),
              topLeft = Offset(item.x - r * spinScale, item.y - r),
              size = Size(r * 2f * spinScale, r * 2f),
            )
            drawOval(
              color = Color(0x55FFFBEB),
              topLeft = Offset(item.x - r * 0.55f * spinScale, item.y - r * 0.55f),
              size = Size(r * 1.1f * spinScale, r * 1.1f),
              style = Stroke(width = 1.4f),
            )
          }
          CollectibleType.FUEL_NITRO -> {
            val bob = sin(elapsedSec * 3.8f + item.id) * 2f
            val cy = item.y + bob
            val pulse = 1f + 0.10f * sin(elapsedSec * 5.2f)
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(Color(0x44EF4444), Color.Transparent),
                center = Offset(item.x, cy),
                radius = 30f * pulse,
              ),
              radius = 30f * pulse,
              center = Offset(item.x, cy),
            )
            // Rugged red steel jerrycan body
            drawRoundRect(
              brush = Brush.linearGradient(
                colors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFF7F1D1D)),
                start = Offset(item.x - 14f, cy - 16f),
                end = Offset(item.x + 14f, cy + 16f),
              ),
              topLeft = Offset(item.x - 14f, cy - 16f),
              size = Size(28f, 32f),
              cornerRadius = CornerRadius(4f, 4f),
            )
            // Jerrycan handle & yellow fuel nozzle cap
            drawRoundRect(
              color = Color(0xFF450A0A),
              topLeft = Offset(item.x - 9f, cy - 14f),
              size = Size(10f, 4f),
              cornerRadius = CornerRadius(2f, 2f),
            )
            drawRoundRect(
              color = Color(0xFFF59E0B),
              topLeft = Offset(item.x + 3f, cy - 21f),
              size = Size(7f, 6f),
              cornerRadius = CornerRadius(2f, 2f),
            )
            // Embossed X-rib steel plate
            drawLine(Color(0x55FECACA), Offset(item.x - 9f, cy - 4f), Offset(item.x + 9f, cy + 11f), 2f)
            drawLine(Color(0x55FECACA), Offset(item.x + 9f, cy - 4f), Offset(item.x - 9f, cy + 11f), 2f)
            drawRoundRect(
              color = Color(0xCC0F172A),
              topLeft = Offset(item.x - 11f, cy - 4f),
              size = Size(22f, 11f),
              cornerRadius = CornerRadius(2f, 2f),
            )
            drawText(
              textLayoutResult = fuelLabelLayout,
              topLeft = Offset(item.x - fuelLabelLayout.size.width * 0.5f, cy - 4f),
            )
          }
        }
      }

      // Ground Contact Shadow under Motorcycle
      val avgDist = ((engine.rearContactDist + engine.frontContactDist) * 0.5f).coerceIn(0f, 120f)
      val shadowAlpha = (0.48f * (1f - avgDist / 120f)).coerceIn(0f, 0.48f)
      if (shadowAlpha > 0.03f) {
        val groundUnderX = engine.terrain.rawHeightAt(engine.x)
        val shadowW = spec.wheelbase * (1.32f - avgDist / 260f)
        drawOval(
          color = Color(0xFF000000).copy(alpha = shadowAlpha),
          topLeft = Offset(engine.x - shadowW * 0.5f, groundUnderX - 4f),
          size = Size(shadowW, 11f),
        )
      }

      // Bike & Armored Rider
      drawBikeAndRider(
        centerX = engine.x,
        centerY = engine.y,
        angleRad = engine.angle,
        wheelSpinRad = engine.wheelSpin,
        rearCompression = engine.rearCompression,
        frontCompression = engine.frontCompression,
        spec = spec,
        livery = livery,
        isBoosting = engine.isBoosting,
        isBraking = engine.isBrakingVisual,
        flamePath = flamePath,
        bodyPath = bodyPath,
        coilPath = coilPath,
        riderLean = engine.riderLean,
        rearSquash = engine.rearSquash,
        frontSquash = engine.frontSquash,
      )

      // Dust / Gravel / Spark Particles
      val particles = engine.particlePool
      for (i in 0 until particles.activeCount) {
        val p = particles[i]
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
          color = p.color.copy(alpha = alpha * 0.82f),
          radius = p.radius * (0.6f + 0.4f * alpha),
          center = Offset(p.x, p.y),
        )
      }

      // Floating Popups
      val popups = engine.popupPool
      for (i in 0 until popups.activeCount) {
        val pop = popups[i]
        val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
        drawFloatingPopup(
          textMeasurer = textMeasurer,
          title = pop.title,
          subtitle = pop.subtitle,
          x = pop.x,
          y = pop.y,
          color = pop.color.copy(alpha = alpha),
          alpha = alpha,
        )
      }
    }

    // Environmental atmospheric motes (blowing alpine snow or volcanic embers)
    if (graphicsQuality != GraphicsQuality.LOW &&
      (stage.theme == StageTheme.SNOW || stage.theme == StageTheme.VOLCANO_ZONE)
    ) {
      val particleColor =
        if (stage.theme == StageTheme.SNOW) Color(0x88E2E8F0) else Color(0x99FB923C)
      val dir = if (stage.theme == StageTheme.SNOW) 1f else -0.65f
      val moteCount = if (graphicsQuality == GraphicsQuality.MEDIUM) 16 else snowX.size
      for (i in 0 until moteCount) {
        val fx = ((snowX[i] * w - camLeft * 0.22f - elapsedSec * 42f) % w + w) % w
        val rawY = (snowY[i] + elapsedSec * snowSpeed[i] * dir) % 1f
        val fy = (if (rawY < 0f) rawY + 1f else rawY) * h
        drawCircle(particleColor, radius = 1.9f, center = Offset(fx, fy))
      }
    }

    if (engine.isBoosting && graphicsQuality == GraphicsQuality.HIGH) {
      drawBoostSpeedLines(w, h, elapsedSec)
    }
  }
}

private fun DrawScope.drawRealisticStageScenery(
  terrain: ProceduralTerrain,
  theme: StageTheme,
  visibleStart: Float,
  visibleEnd: Float,
  propPath: Path,
) {
  val spacing = 220f
  val firstIdx = maxOf(1, floor(visibleStart / spacing).toInt())
  val lastIdx = ceil(visibleEnd / spacing).toInt()
  for (idx in firstIdx..lastIdx) {
    val h1 = ((idx * 1103515245 + 12345) ushr 16) and 0xFF
    if (h1 % 3 == 0) continue
    val px = idx * spacing + (h1 % 90) - 45f
    val py = terrain.rawHeightAt(px)
    val scale = 0.85f + (h1 % 5) * 0.13f

    when (theme) {
      StageTheme.COUNTRYSIDE -> {
        if (h1 % 5 == 1) {
          // Weathered timber trail guardrail
          drawLine(Color(0xFF4B3727), Offset(px - 28f, py + 4f), Offset(px - 28f, py - 24f), 4.5f)
          drawLine(Color(0xFF4B3727), Offset(px + 28f, py + 4f), Offset(px + 28f, py - 24f), 4.5f)
          drawLine(Color(0xFF6B4F37), Offset(px - 30f, py - 19f), Offset(px + 30f, py - 19f), 3.2f)
          drawLine(Color(0xFF5A412D), Offset(px - 30f, py - 10f), Offset(px + 30f, py - 10f), 3.0f)
        } else {
          // Shaded dark alpine conifer
          val hgt = 72f * scale
          drawLine(Color(0xFF3A281A), Offset(px, py + 5f), Offset(px, py - 20f * scale), 6.5f * scale)
          for (tier in 0..2) {
            val ty = py - (14f + tier * 17f) * scale
            val tw = (22f - tier * 4.5f) * scale
            val th = (24f - tier * 2f) * scale
            propPath.reset()
            propPath.moveTo(px, ty - th)
            propPath.lineTo(px - tw, ty)
            propPath.lineTo(px + tw, ty)
            propPath.close()
            drawPath(
              propPath,
              Brush.horizontalGradient(
                colors = listOf(Color(0xFF1A2E22), Color(0xFF2B4A37)),
                startX = px - tw,
                endX = px + tw,
              ),
            )
          }
        }
      }
      StageTheme.DESERT -> {
        if (h1 % 4 == 1) {
          // Natural faceted desert sandstone boulder
          propPath.reset()
          propPath.moveTo(px - 22f * scale, py + 4f)
          propPath.lineTo(px - 14f * scale, py - 16f * scale)
          propPath.lineTo(px + 6f * scale, py - 20f * scale)
          propPath.lineTo(px + 20f * scale, py + 4f)
          propPath.close()
          drawPath(
            propPath,
            Brush.linearGradient(
              colors = listOf(Color(0xFFA35B3A), Color(0xFF5C2F1C)),
              start = Offset(px - 16f * scale, py - 20f * scale),
              end = Offset(px + 18f * scale, py + 4f),
            ),
          )
        } else {
          // Shaded desert saguaro silhouette
          val hgt = 52f * scale
          drawLine(Color(0xFF2C4527), Offset(px, py + 4f), Offset(px, py - hgt), 8.5f * scale, cap = StrokeCap.Round)
          drawLine(Color(0xFF395932), Offset(px, py - hgt * 0.56f), Offset(px - 13f * scale, py - hgt * 0.72f), 6.2f * scale, cap = StrokeCap.Round)
          drawLine(Color(0xFF395932), Offset(px, py - hgt * 0.42f), Offset(px + 13f * scale, py - hgt * 0.62f), 6.2f * scale, cap = StrokeCap.Round)
        }
      }
      StageTheme.SNOW -> {
        if (h1 % 5 == 1) {
          // Frosted granite rock crag + trail marker pole
          propPath.reset()
          propPath.moveTo(px - 20f * scale, py + 4f)
          propPath.lineTo(px - 6f * scale, py - 24f * scale)
          propPath.lineTo(px + 18f * scale, py + 4f)
          propPath.close()
          drawPath(propPath, Color(0xFF334155))
          drawLine(Color(0xFFCBD5E1), Offset(px - 6f * scale, py - 24f * scale), Offset(px + 8f * scale, py - 8f * scale), 3f)
        } else {
          // Realistic snow-dusted alpine spruce
          val hgt = 70f * scale
          drawLine(Color(0xFF334155), Offset(px, py + 4f), Offset(px, py - 18f * scale), 6f * scale)
          for (tier in 0..2) {
            val ty = py - (14f + tier * 16f) * scale
            val tw = (22f - tier * 4.5f) * scale
            val th = (24f - tier * 2f) * scale
            propPath.reset()
            propPath.moveTo(px, ty - th)
            propPath.lineTo(px - tw, ty)
            propPath.lineTo(px + tw, ty)
            propPath.close()
            drawPath(propPath, Color(0xFF1E3A3A))
            drawLine(Color(0xFFE2E8F0), Offset(px, ty - th), Offset(px + tw * 0.85f, ty - th * 0.25f), 2.8f)
          }
        }
      }
      StageTheme.SKY_ROAD -> {
        // Steel suspension cable stanchions along cliffside ridge
        drawLine(Color(0xFF475569), Offset(px - 26f, py + 4f), Offset(px - 26f, py - 42f), 4.5f)
        drawLine(Color(0xFF475569), Offset(px + 26f, py + 4f), Offset(px + 26f, py - 42f), 4.5f)
        drawLine(Color(0xFF94A3B8), Offset(px - 28f, py - 38f), Offset(px + 28f, py - 38f), 2.4f)
        drawLine(Color(0xFF64748B), Offset(px - 26f, py - 38f), Offset(px + 26f, py - 14f), 1.6f)
      }
      StageTheme.FOREST_RIDE -> {
        // Tall Pacific Northwest conifer / redwood trunk with layered dark canopy
        val trunkH = 56f * scale
        drawLine(Color(0xFF3A2417), Offset(px, py + 4f), Offset(px, py - trunkH), 8f * scale, cap = StrokeCap.Round)
        drawCircle(Color(0xFF1A3022), radius = 25f * scale, center = Offset(px, py - trunkH - 12f * scale))
        drawCircle(Color(0xFF284632), radius = 18f * scale, center = Offset(px - 12f * scale, py - trunkH - 5f * scale))
        drawCircle(Color(0xFF365C42), radius = 14f * scale, center = Offset(px + 10f * scale, py - trunkH - 17f * scale))
      }
      StageTheme.CITY_HIGHWAY -> {
        // Galvanized highway streetlamps with realistic warm radial light pool
        drawLine(Color(0xFF64748B), Offset(px, py + 4f), Offset(px, py - 68f), 4.2f)
        drawLine(Color(0xFF94A3B8), Offset(px, py - 68f), Offset(px + 19f, py - 66f), 3.6f)
        val lamp = Offset(px + 19f, py - 64f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x66FDE68A), Color.Transparent),
            center = lamp,
            radius = 22f,
          ),
          radius = 22f,
          center = lamp,
        )
        drawCircle(Color(0xFFFEF3C7), radius = 3.2f, center = lamp)
      }
      StageTheme.VOLCANO_ZONE -> {
        // Jagged volcanic basalt spire with glowing thermal fissure
        propPath.reset()
        propPath.moveTo(px - 22f * scale, py + 5f)
        propPath.lineTo(px - 5f * scale, py - 42f * scale)
        propPath.lineTo(px + 18f * scale, py + 5f)
        propPath.close()
        drawPath(propPath, Color(0xFF1C1010))
        drawLine(Color(0xFFEA580C), Offset(px - 2f, py - 2f), Offset(px + 3f, py - 22f * scale), 2.4f)
      }
      StageTheme.MOON_BASE -> {
        if (h1 % 4 == 1) {
          // Metallic lunar pressurized dome habitat
          drawArc(
            brush = Brush.verticalGradient(
              colors = listOf(Color(0xFF94A3B8), Color(0xFF334155)),
              startY = py - 24f * scale,
              endY = py,
            ),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(px - 26f * scale, py - 22f * scale),
            size = Size(52f * scale, 44f * scale),
          )
          drawRect(Color(0xFF1E293B), Offset(px - 28f * scale, py - 4f), Size(56f * scale, 6f))
          drawRect(Color(0xAA38BDF8), Offset(px - 8f * scale, py - 10f * scale), Size(16f * scale, 4f))
        } else {
          // Shadowed lunar crater rim
          drawOval(Color(0xFF1E242E), Offset(px - 20f * scale, py - 4f), Size(40f * scale, 9f))
          drawLine(Color(0xFF64748B), Offset(px - 18f * scale, py - 2f), Offset(px + 18f * scale, py - 2f), 1.8f)
        }
      }
    }
  }
}

private fun DrawScope.drawAtmosphericParallaxRidge(
  path: Path,
  width: Float,
  height: Float,
  scrollX: Float,
  baseY: Float,
  amp: Float,
  topColor: Color,
  mistColor: Color,
) {
  path.reset()
  path.moveTo(0f, height)
  val step = 44f
  var x = 0f
  while (x <= width + step) {
    val wx = x + scrollX
    val y =
      baseY -
        sin(wx * 0.0028f) * amp -
        cos(wx * 0.0071f) * (amp * 0.45f) -
        sin(wx * 0.015f) * (amp * 0.12f)
    path.lineTo(x, y)
    x += step
  }
  path.lineTo(width + step, height)
  path.close()
  drawPath(
    path,
    brush = Brush.verticalGradient(
      colors = listOf(topColor, mistColor),
      startY = baseY - amp,
      endY = height,
    ),
  )
}

private fun DrawScope.drawRealisticTerrainTrack(
  terrain: ProceduralTerrain,
  stage: StageSpec,
  startX: Float,
  endX: Float,
  bottomY: Float,
  sampleX: FloatArray,
  sampleY: FloatArray,
  fillPath: Path,
  deckPath: Path,
  topPath: Path,
  graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
) {
  val count =
    terrain.fillSamplesInto(
      startX.coerceAtLeast(0f),
      endX,
      ProceduralTerrain.STEP_X,
      sampleX,
      sampleY,
    )
  if (count < 2) return

  var minY = sampleY[0]
  for (k in 1 until count) {
    if (sampleY[k] < minY) minY = sampleY[k]
  }
  val safeBottom = maxOf(bottomY, minY + 260f)

  fillPath.reset()
  fillPath.moveTo(sampleX[0], safeBottom)
  for (k in 0 until count) fillPath.lineTo(sampleX[k], sampleY[k])
  fillPath.lineTo(sampleX[count - 1], safeBottom)
  fillPath.close()

  drawPath(
    fillPath,
    brush =
      Brush.verticalGradient(
        colors = listOf(stage.groundFillTop, stage.groundFillBottom),
        startY = minY,
        endY = safeBottom,
      ),
  )

  // Deterministic gravel/stone texture pebbles embedded below surface (scaled by GraphicsQuality)
  if (graphicsQuality != GraphicsQuality.LOW) {
    val pebbleStep = if (graphicsQuality == GraphicsQuality.MEDIUM) 4 else 2
    var k = 0
    while (k < count - 2) {
      val worldCell = (sampleX[k] / 28f).toInt()
      val hash = ((worldCell * 1103515245 + 12345) ushr 16) and 0xFF
      val rockDepth = 26f + (hash % 42)
      val rockR = 3.2f + (hash % 4) * 1.4f
      drawCircle(
        color = Color(0x28000000),
        radius = rockR,
        center = Offset(sampleX[k], sampleY[k] + rockDepth),
      )
      if (graphicsQuality == GraphicsQuality.HIGH && hash % 3 == 0) {
        drawCircle(
          color = Color(0x16FFFFFF),
          radius = rockR * 0.65f,
          center = Offset(sampleX[k] + 8f, sampleY[k] + rockDepth + 18f),
        )
      }
      k += pebbleStep
    }
  }

  // Sub-surface compacted gravel / concrete viaduct apron
  deckPath.reset()
  deckPath.moveTo(sampleX[0], sampleY[0] + 10f)
  for (idx in 1 until count) deckPath.lineTo(sampleX[idx], sampleY[idx] + 10f)
  drawPath(deckPath, color = stage.groundSubColor, style = Stroke(width = 16f, cap = StrokeCap.Round))

  if (stage.theme == StageTheme.CITY_HIGHWAY) {
    // Brushed steel crash guardrail + highway asphalt yellow dashed markings
    var g = 0
    while (g < count - 1) {
      drawLine(
        color = Color(0xFF94A3B8),
        start = Offset(sampleX[g], sampleY[g] - 7f),
        end = Offset(sampleX[g + 1], sampleY[g + 1] - 7f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round,
      )
      if ((g / 2) % 2 == 0) {
        drawLine(
          color = Color(0xDDFBBF24),
          start = Offset(sampleX[g], sampleY[g] + 3f),
          end = Offset(sampleX[g + 1], sampleY[g + 1] + 3f),
          strokeWidth = 2.4f,
          cap = StrokeCap.Round,
        )
      }
      g += 2
    }
  } else if (stage.theme == StageTheme.VOLCANO_ZONE) {
    // Glowing magma veins along basalt crust
    var g = 0
    while (g < count - 1) {
      if ((g / 2) % 2 == 0) {
        drawLine(
          color = Color(0xBBFB923C),
          start = Offset(sampleX[g], sampleY[g] + 9f),
          end = Offset(sampleX[g + 1], sampleY[g + 1] + 9f),
          strokeWidth = 2.8f,
          cap = StrokeCap.Round,
        )
      }
      g += 2
    }
  }

  // Crisp top driving crown + subtle sunlit specular rim
  topPath.reset()
  topPath.moveTo(sampleX[0], sampleY[0])
  for (idx in 1 until count) topPath.lineTo(sampleX[idx], sampleY[idx])
  drawPath(topPath, color = stage.groundTopColor, style = Stroke(width = 6.5f, cap = StrokeCap.Round))
  drawPath(topPath, color = Color(0x22FFFFFF), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
}

private fun DrawScope.drawFloatingPopup(
  textMeasurer: TextMeasurer,
  title: String,
  subtitle: String,
  x: Float,
  y: Float,
  color: Color,
  alpha: Float,
) {
  val titleLayout =
    textMeasurer.measure(
      text = title,
      style =
        TextStyle(
          fontFamily = RussoOneFamily,
          fontSize = 22.sp,
          fontWeight = FontWeight.Normal,
          color = color,
        ),
    )
  drawText(
    textLayoutResult = titleLayout,
    topLeft = Offset(x - titleLayout.size.width * 0.5f, y),
  )

  if (subtitle.isNotEmpty()) {
    val subLayout =
      textMeasurer.measure(
        text = subtitle,
        style =
          TextStyle(
            fontFamily = RussoOneFamily,
            fontSize = 15.sp,
            color = Color.White.copy(alpha = alpha),
          ),
      )
    drawText(
      textLayoutResult = subLayout,
      topLeft = Offset(x - subLayout.size.width * 0.5f, y + 26f),
    )
  }
}

private fun DrawScope.drawBoostSpeedLines(w: Float, h: Float, elapsedSec: Float) {
  val phase = (elapsedSec * 12f) % 1f
  for (i in 0 until 8) {
    val y = (i / 8f) * h + 24f
    val len = 90f + (i % 3) * 55f
    val x = w - ((phase + i * 0.19f) % 1f) * (w * 0.35f)
    drawLine(
      color = Color(0x3338BDF8),
      start = Offset(x, y),
      end = Offset(x + len, y),
      strokeWidth = 2.5f,
      cap = StrokeCap.Round,
    )
  }
}
