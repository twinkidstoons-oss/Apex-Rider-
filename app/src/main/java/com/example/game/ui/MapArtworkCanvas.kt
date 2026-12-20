package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.game.model.StageSpec
import com.example.game.model.StageTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Photorealistic map preview artwork combining bundled Unreal-Engine-style raster backdrops
 * with atmospheric matte-painted Canvas scenery for every track.
 */
@Composable
fun MapSceneArtwork(
  stage: StageSpec,
  modifier: Modifier = Modifier,
) {
  val drawableRes =
    when (stage.theme) {
      StageTheme.COUNTRYSIDE -> R.drawable.img_lobby_backdrop_1797744674845
      StageTheme.DESERT -> R.drawable.img_map_desert_1797744674384
      StageTheme.SNOW -> R.drawable.img_map_snow_1797744675103
      StageTheme.CITY_HIGHWAY -> R.drawable.img_map_highway_1797744674310
      else -> null
    }

  if (drawableRes != null) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = stage.name,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
    return
  }

  val pathA = remember { Path() }
  val pathB = remember { Path() }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    drawRect(brush = Brush.verticalGradient(listOf(stage.skyTop, stage.skyMid, stage.skyHorizon)))

    when (stage.theme) {
      StageTheme.SKY_ROAD -> drawRealisticSkyRoadArt(w, h, pathA, pathB, stage)
      StageTheme.FOREST_RIDE -> drawRealisticForestRideArt(w, h, pathA, pathB, stage)
      StageTheme.VOLCANO_ZONE -> drawRealisticVolcanoZoneArt(w, h, pathA, pathB, stage)
      StageTheme.MOON_BASE -> drawRealisticMoonBaseArt(w, h, pathA, stage)
      else -> Unit
    }
  }
}

/**
 * Full-bleed photorealistic Lobby hero backdrop using bundled high-resolution alpine / stage
 * photography with subtle vignette & atmospheric grading so the live bike sits cleanly on the trail.
 */
@Composable
fun LobbyHeroBackdrop(
  stage: StageSpec,
  modifier: Modifier = Modifier,
) {
  val photoRes =
    when (stage.theme) {
      StageTheme.DESERT -> R.drawable.img_map_desert_1797744674384
      StageTheme.SNOW -> R.drawable.img_map_snow_1797744675103
      StageTheme.CITY_HIGHWAY -> R.drawable.img_map_highway_1797744674310
      else -> R.drawable.img_lobby_backdrop_1797744674845
    }

  Box(modifier = modifier) {
    if (stage.theme == StageTheme.COUNTRYSIDE ||
      stage.theme == StageTheme.DESERT ||
      stage.theme == StageTheme.SNOW ||
      stage.theme == StageTheme.CITY_HIGHWAY
    ) {
      Image(
        painter = painterResource(id = photoRes),
        contentDescription = stage.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      MapSceneArtwork(stage = stage, modifier = Modifier.fillMaxSize())
    }

    // Subtle cinematic grade & depth vignette
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(Color.Transparent, Color(0x55060A12)),
            )
          )
    )
  }
}

private fun DrawScope.drawRealisticSkyRoadArt(
  w: Float,
  h: Float,
  pathA: Path,
  pathB: Path,
  stage: StageSpec,
) {
  // Volumetric golden sun glare & misty canyon layers
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xBBFFF3C4), Color(0x44FDE68A), Color.Transparent),
      center = Offset(w * 0.72f, h * 0.22f),
      radius = w * 0.45f,
    ),
    radius = w * 0.45f,
    center = Offset(w * 0.72f, h * 0.22f),
  )
  // Distant misty mountain ridges
  drawMistyRidge(pathA, w, h, baseY = h * 0.56f, amp = h * 0.14f, Color(0xFF4F697A), stage.skyHorizon.copy(alpha = 0.55f))
  drawMistyRidge(pathA, w, h, baseY = h * 0.68f, amp = h * 0.10f, Color(0xFF2D424A), Color(0xFF9FB4C2).copy(alpha = 0.4f))

  // Canyon cliff drop-off on left & right + suspension bridge span
  pathA.reset()
  pathA.moveTo(0f, h * 0.58f)
  pathA.lineTo(w * 0.34f, h * 0.65f)
  pathA.lineTo(w * 0.28f, h)
  pathA.lineTo(0f, h)
  pathA.close()
  drawPath(pathA, Brush.verticalGradient(listOf(Color(0xFF493A2C), Color(0xFF1A1410))))

  pathA.reset()
  pathA.moveTo(w, h * 0.54f)
  pathA.lineTo(w * 0.66f, h * 0.63f)
  pathA.lineTo(w * 0.74f, h)
  pathA.lineTo(w, h)
  pathA.close()
  drawPath(pathA, Brush.verticalGradient(listOf(Color(0xFF3E3125), Color(0xFF15100D))))

  // Suspension steel towers & cables spanning chasm
  drawLine(Color(0xFF334155), Offset(w * 0.32f, h * 0.66f), Offset(w * 0.32f, h * 0.38f), strokeWidth = 4.5f)
  drawLine(Color(0xFF334155), Offset(w * 0.68f, h * 0.64f), Offset(w * 0.68f, h * 0.36f), strokeWidth = 4.5f)
  pathB.reset()
  pathB.moveTo(w * 0.12f, h * 0.58f)
  pathB.lineTo(w * 0.32f, h * 0.38f)
  pathB.quadraticTo(w * 0.50f, h * 0.58f, w * 0.68f, h * 0.36f)
  pathB.lineTo(w * 0.88f, h * 0.55f)
  drawPath(pathB, Color(0xFF94A3B8), style = Stroke(width = 2.2f))

  // Bridge deck curving into chasm
  pathB.reset()
  pathB.moveTo(w * 0.24f, h)
  pathB.quadraticTo(w * 0.50f, h * 0.67f, w * 0.72f, h * 0.64f)
  drawPath(pathB, Color(0xFF1E293B), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
  drawPath(pathB, Color(0xFF64748B), style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
}

private fun DrawScope.drawRealisticForestRideArt(
  w: Float,
  h: Float,
  pathA: Path,
  pathB: Path,
  stage: StageSpec,
) {
  // Morning forest sun shafts filtering through mist
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0x88FDE68A), Color(0x22FEF3C7), Color.Transparent),
      center = Offset(w * 0.52f, h * 0.26f),
      radius = w * 0.55f,
    ),
    radius = w * 0.55f,
    center = Offset(w * 0.52f, h * 0.26f),
  )
  drawMistyRidge(pathA, w, h, baseY = h * 0.56f, amp = h * 0.11f, Color(0xFF334E44), Color(0xFFA7C4B5).copy(alpha = 0.45f))
  drawMistyRidge(pathA, w, h, baseY = h * 0.67f, amp = h * 0.08f, Color(0xFF1E3629), Color(0xFF14261C))

  // Dark redwood trunks on flanks
  for (tx in floatArrayOf(0.10f, 0.22f, 0.78f, 0.90f)) {
    drawRect(
      brush = Brush.horizontalGradient(listOf(Color(0xFF1C130E), Color(0xFF3A281E), Color(0xFF120C08))),
      topLeft = Offset(w * tx - w * 0.03f, h * 0.08f),
      size = Size(w * 0.06f, h * 0.72f),
    )
  }

  // Damp forest dirt trail winding through valley
  drawHillGroundRealistic(pathA, w, h, Color(0xFF284231), Color(0xFF3D2A1C), Color(0xFF567346))
  drawWindingTrailRealistic(pathB, w, h, Color(0xFF8C6343), Color(0xFF47301E))
}

private fun DrawScope.drawRealisticVolcanoZoneArt(
  w: Float,
  h: Float,
  pathA: Path,
  pathB: Path,
  stage: StageSpec,
) {
  // Glowing caldera plume
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xEEFB923C), Color(0x66DC2626), Color.Transparent),
      center = Offset(w * 0.50f, h * 0.28f),
      radius = w * 0.40f,
    ),
    radius = w * 0.40f,
    center = Offset(w * 0.50f, h * 0.28f),
  )

  // Jagged volcanic mountain silhouette
  pathA.reset()
  pathA.moveTo(0f, h * 0.70f)
  pathA.lineTo(w * 0.40f, h * 0.28f)
  pathA.lineTo(w * 0.48f, h * 0.31f)
  pathA.lineTo(w * 0.56f, h * 0.27f)
  pathA.lineTo(w, h * 0.68f)
  pathA.lineTo(w, h)
  pathA.lineTo(0f, h)
  pathA.close()
  drawPath(pathA, Brush.verticalGradient(listOf(Color(0xFF2C1718), Color(0xFF13090A))))

  // Molten lava fissure down slope
  pathB.reset()
  pathB.moveTo(w * 0.49f, h * 0.29f)
  pathB.quadraticTo(w * 0.44f, h * 0.52f, w * 0.58f, h * 0.66f)
  pathB.quadraticTo(w * 0.64f, h * 0.80f, w * 0.42f, h)
  drawPath(pathB, Color(0xFFEA580C), style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
  drawPath(pathB, Color(0xFFFDE047), style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))

  drawHillGroundRealistic(pathA, w, h, Color(0xFF261616), Color(0xFF170D0C), Color(0xFF59423B))
  drawWindingTrailRealistic(pathB, w, h, Color(0xFF4F3E38), Color(0xFFEA580C))
}

private fun DrawScope.drawRealisticMoonBaseArt(
  w: Float,
  h: Float,
  pathA: Path,
  stage: StageSpec,
) {
  for (s in 0 until 26) {
    val sx = ((s * 53 + 17) % 100) / 100f * w
    val sy = ((s * 29 + 11) % 52) / 100f * h
    drawCircle(Color.White.copy(alpha = 0.45f + (s % 4) * 0.12f), radius = 1.1f, center = Offset(sx, sy))
  }
  // Shaded realistic Earth orb
  val ex = w * 0.72f
  val ey = h * 0.23f
  val er = w * 0.11f
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0x5538BDF8), Color.Transparent),
      center = Offset(ex, ey),
      radius = er * 1.45f,
    ),
    radius = er * 1.45f,
    center = Offset(ex, ey),
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF070E1C)),
      center = Offset(ex - er * 0.3f, ey - er * 0.3f),
      radius = er * 1.4f,
    ),
    radius = er,
    center = Offset(ex, ey),
  )

  drawMistyRidge(pathA, w, h, baseY = h * 0.62f, amp = h * 0.08f, Color(0xFF3E4754), Color(0xFF1F252E))
  drawHillGroundRealistic(pathA, w, h, Color(0xFF343C47), Color(0xFF1B2029), Color(0xFF94A3B8))

  // Pressurized lunar base module + solar array
  drawArc(
    brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF475569))),
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(w * 0.12f, h * 0.52f),
    size = Size(w * 0.30f, h * 0.22f),
  )
  drawRect(Color(0xAA38BDF8), Offset(w * 0.20f, h * 0.59f), Size(w * 0.14f, h * 0.025f))
  // Metallic Crater rim in foreground
  drawOval(Color(0xFF11151D), Offset(w * 0.54f, h * 0.78f), Size(w * 0.34f, h * 0.09f))
  drawOval(Color(0xFF64748B), Offset(w * 0.54f, h * 0.78f), Size(w * 0.34f, h * 0.09f), style = Stroke(width = 2f))
}

private fun DrawScope.drawMistyRidge(
  path: Path,
  w: Float,
  h: Float,
  baseY: Float,
  amp: Float,
  topColor: Color,
  mistColor: Color,
) {
  path.reset()
  path.moveTo(0f, h)
  val steps = 16
  for (i in 0..steps) {
    val x = (i / steps.toFloat()) * w
    val y = baseY - sin(i * 0.65f) * amp - cos(i * 1.4f) * (amp * 0.35f)
    path.lineTo(x, y)
  }
  path.lineTo(w, h)
  path.close()
  drawPath(
    path,
    Brush.verticalGradient(listOf(topColor, mistColor), startY = baseY - amp, endY = h),
  )
}

private fun DrawScope.drawHillGroundRealistic(
  path: Path,
  w: Float,
  h: Float,
  ridgeColor: Color,
  soilColor: Color,
  topColor: Color,
) {
  path.reset()
  path.moveTo(0f, h * 0.64f)
  path.quadraticTo(w * 0.35f, h * 0.56f, w * 0.70f, h * 0.62f)
  path.quadraticTo(w * 0.88f, h * 0.66f, w, h * 0.58f)
  path.lineTo(w, h)
  path.lineTo(0f, h)
  path.close()
  drawPath(path, ridgeColor)

  path.reset()
  path.moveTo(0f, h * 0.70f)
  path.quadraticTo(w * 0.50f, h * 0.62f, w, h * 0.72f)
  path.lineTo(w, h)
  path.lineTo(0f, h)
  path.close()
  drawPath(path, Brush.verticalGradient(listOf(soilColor, Color(0xFF0A0D12)), startY = h * 0.64f, endY = h))
  drawLine(topColor, Offset(0f, h * 0.70f), Offset(w, h * 0.72f), strokeWidth = 3.5f)
}

private fun DrawScope.drawWindingTrailRealistic(path: Path, w: Float, h: Float, roadColor: Color, borderColor: Color) {
  path.reset()
  path.moveTo(w * 0.24f, h)
  path.quadraticTo(w * 0.66f, h * 0.84f, w * 0.48f, h * 0.66f)
  drawPath(path, borderColor, style = Stroke(width = w * 0.22f, cap = StrokeCap.Round))
  drawPath(path, roadColor, style = Stroke(width = w * 0.14f, cap = StrokeCap.Round))
}
