package com.example.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.BikeCategory
import com.example.game.model.BikeLivery
import com.example.game.model.BikeSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-detail metallic motocross & rally bike + armored rider renderer used both in
 * 60 FPS gameplay and interactive Lobby / Garage previews.
 *
 * Renders vented brake discs, wire-spoked CNC alloy rims, knobby rubber tires, inverted
 * USD front forks, piggyback coil-over rear shock, tuned titanium exhaust, shaded multi-panel
 * bodywork, and an armored motocross rider with visor peak & reflective goggles.
 */
fun DrawScope.drawBikeAndRider(
  centerX: Float,
  centerY: Float,
  angleRad: Float,
  wheelSpinRad: Float,
  rearCompression: Float,
  frontCompression: Float,
  spec: BikeSpec,
  livery: BikeLivery,
  isBoosting: Boolean,
  isBraking: Boolean = false,
  scaleFactor: Float = 1f,
  flamePath: Path = Path(),
  bodyPath: Path = Path(),
  coilPath: Path = Path(),
  riderLean: Float = 0f,
  rearSquash: Float = 0f,
  frontSquash: Float = 0f,
) {
  val angleDeg = (angleRad * 180f / PI.toFloat())
  withTransform({
    translate(left = centerX, top = centerY)
    scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
    rotate(degrees = angleDeg, pivot = Offset.Zero)
  }) {
    val hw = spec.wheelbase * 0.5f
    val rTravel = 15f
    val fTravel = 16f
    val rComp = rearCompression.coerceIn(0f, 1f) * rTravel
    val fComp = frontCompression.coerceIn(0f, 1f) * fTravel

    val baseWheelY = spec.chassisHeight * 0.45f
    val rearCenter = Offset(-hw + rComp * 0.14f, baseWheelY - rComp)
    val frontCenter = Offset(hw - fComp * 0.24f, baseWheelY - fComp)

    // Volumetric warm-white LED headlight cone
    val lightOrigin = Offset(hw * 0.72f, -15f)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0x66FFF7DF), Color(0x00FFF7DF)),
          center = lightOrigin,
          radius = 22f,
        ),
      radius = 22f,
      center = lightOrigin,
    )
    flamePath.reset()
    flamePath.moveTo(lightOrigin.x, lightOrigin.y - 4f)
    flamePath.lineTo(lightOrigin.x + 135f, lightOrigin.y - 26f)
    flamePath.lineTo(lightOrigin.x + 135f, lightOrigin.y + 36f)
    flamePath.lineTo(lightOrigin.x, lightOrigin.y + 4f)
    flamePath.close()
    drawPath(
      flamePath,
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color(0x2EFFFAEB), Color(0x00FFFAEB)),
          startX = lightOrigin.x,
          endX = lightOrigin.x + 135f,
        ),
    )

    // Overdrive / tuned exhaust afterburner glow
    if (isBoosting) {
      flamePath.reset()
      flamePath.moveTo(-hw - 8f, -5f)
      flamePath.lineTo(-hw - 58f, -13f)
      flamePath.lineTo(-hw - 44f, -2f)
      flamePath.lineTo(-hw - 68f, 3f)
      flamePath.lineTo(-hw - 8f, 7f)
      flamePath.close()
      drawPath(
        flamePath,
        brush =
          Brush.horizontalGradient(
            colors = listOf(Color(0x0038BDF8), Color(0xDD38BDF8), Color(0xFFFDE68A)),
            startX = -hw - 68f,
            endX = -hw - 8f,
          ),
      )
      drawCircle(color = Color(0xEEFFFFFF), radius = 6.5f, center = Offset(-hw - 12f, 1f))
    }

    // LED Brake lamp flare
    if (isBraking) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xCCEF4444), Color(0x00EF4444)),
            center = Offset(-hw + 2f, -16f),
            radius = 18f,
          ),
        radius = 18f,
        center = Offset(-hw + 2f, -16f),
      )
      drawCircle(color = Color(0xFFFF4D4D), radius = 4.5f, center = Offset(-hw + 2f, -16f))
    }

    // Realistic Rear & Front knobby tires, alloy rims, brake rotors & wire spokes
    drawMotoWheel(rearCenter, spec.wheelRadius, wheelSpinRad, livery.accentColor, rearSquash, isFront = false)
    drawMotoWheel(frontCenter, spec.wheelRadius, wheelSpinRad, livery.accentColor, frontSquash, isFront = true)

    // Cast-aluminum tapered Rear Swingarm with machined highlight
    val swingPivot = Offset(-11f, 3f)
    drawLine(
      color = Color(0xFF475569),
      start = swingPivot,
      end = rearCenter,
      strokeWidth = 7.5f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFF94A3B8),
      start = Offset(swingPivot.x, swingPivot.y - 1.2f),
      end = Offset(rearCenter.x, rearCenter.y - 1.2f),
      strokeWidth = 2.6f,
      cap = StrokeCap.Round,
    )
    // Rear hydraulic brake caliper
    drawRoundRect(
      color = Color(0xFF1E293B),
      topLeft = Offset(rearCenter.x - 6f, rearCenter.y - 10f),
      size = Size(9f, 7f),
      cornerRadius = CornerRadius(2f, 2f),
    )

    // Articulated Helical Coil-Over Rear Shock + Piggyback Reservoir
    val shockTop = Offset(-15f, -12f)
    val shockBottom = Offset(
      (swingPivot.x + rearCenter.x) * 0.56f,
      (swingPivot.y + rearCenter.y) * 0.56f - 2f,
    )
    drawRoundRect(
      color = Color(0xFFD97706),
      topLeft = Offset(shockTop.x - 6f, shockTop.y - 3f),
      size = Size(9f, 5f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawLine(
      color = Color(0xFF334155),
      start = shockTop,
      end = shockBottom,
      strokeWidth = 3.6f,
      cap = StrokeCap.Round,
    )
    drawCoilSpring(
      path = coilPath,
      start = shockTop,
      end = shockBottom,
      coils = 6,
      amplitude = 3.8f + rearCompression.coerceIn(0f, 1f) * 1.4f,
      color = livery.accentColor,
    )

    // Inverted Telescopic Front Forks (USD): outer anodized barrel + chrome lower stanchion + caliper
    val steerHead = Offset(hw * 0.50f, -spec.chassisHeight * 0.58f)
    val fdx = frontCenter.x - steerHead.x
    val fdy = frontCenter.y - steerHead.y
    val fLen = sqrt(fdx * fdx + fdy * fdy).coerceAtLeast(1f)
    val fxu = fdx / fLen
    val fyu = fdy / fLen
    // Inner chrome stanchion tube
    drawLine(
      color = Color(0xFFE2E8F0),
      start = steerHead,
      end = frontCenter,
      strokeWidth = 4.6f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFF94A3B8),
      start = steerHead,
      end = frontCenter,
      strokeWidth = 1.6f,
      cap = StrokeCap.Round,
    )
    // Fixed-length outer anodized USD fork barrel
    val outerLen = 21f
    val sleeveEnd = Offset(steerHead.x + fxu * outerLen, steerHead.y + fyu * outerLen)
    drawLine(
      color = Color(0xFF334155),
      start = steerHead,
      end = sleeveEnd,
      strokeWidth = 8.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = livery.accentColor.copy(alpha = 0.85f),
      start = steerHead,
      end = sleeveEnd,
      strokeWidth = 5.4f,
      cap = StrokeCap.Round,
    )
    // Fork seal collar & front brake caliper
    drawLine(
      color = Color(0xFF090D14),
      start = Offset(sleeveEnd.x - fyu * 4.5f, sleeveEnd.y + fxu * 4.5f),
      end = Offset(sleeveEnd.x + fyu * 4.5f, sleeveEnd.y - fxu * 4.5f),
      strokeWidth = 2.8f,
    )
    drawRoundRect(
      color = Color(0xFF1E293B),
      topLeft = Offset(frontCenter.x - 10f, frontCenter.y - 4f),
      size = Size(8f, 9f),
      cornerRadius = CornerRadius(2f, 2f),
    )

    // Perimeter Tubular Steel / Aluminum Trellis Frame + Engine Block + Tuned Titanium Exhaust
    drawLine(Color(0xFF475569), Offset(-14f, -13f), steerHead, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFF334155), Offset(-14f, -13f), swingPivot, strokeWidth = 4.0f, cap = StrokeCap.Round)

    // Engine crankcase with metallic cylinder cooling fins
    drawRoundRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color(0xFF334155), Color(0xFF0F172A)),
          startY = -7f,
          endY = 12f,
        ),
      topLeft = Offset(-15f, -7f),
      size = Size(30f, 19f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    // Clutch cover + cooling fins
    drawCircle(color = Color(0xFF475569), radius = 5.5f, center = Offset(-4f, 5f))
    drawCircle(color = Color(0xFF1E293B), radius = 3.5f, center = Offset(-4f, 5f))
    for (fin in 0..2) {
      drawLine(Color(0xFF64748B), Offset(-7f, -5f + fin * 2.5f), Offset(9f, -5f + fin * 2.5f), strokeWidth = 1.1f)
    }

    // Swept Titanium Exhaust Header & Carbon-tip Muffler
    drawLine(
      color = Color(0xFF94A3B8),
      start = Offset(6f, 2f),
      end = Offset(10f, 9f),
      strokeWidth = 4.2f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFFCBD5E1),
      start = Offset(10f, 9f),
      end = Offset(-14f, 6f),
      strokeWidth = 4.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color(0xFF64748B),
      start = Offset(-14f, 6f),
      end = Offset(-hw + 3f, -5f),
      strokeWidth = 6.2f,
      cap = StrokeCap.Round,
    )
    drawCircle(color = Color(0xFF0F172A), radius = 3.0f, center = Offset(-hw + 3f, -5f))

    // Category-specific metallic shaded chassis / fairing bodywork
    bodyPath.reset()
    when (spec.category) {
      BikeCategory.DIRT -> {
        bodyPath.moveTo(-hw + 6f, -14f)
        bodyPath.lineTo(-10f, -16f)
        bodyPath.lineTo(14f, -24f)
        bodyPath.lineTo(hw * 0.62f, -20f)
        bodyPath.lineTo(hw * 0.45f, -6f)
        bodyPath.lineTo(-8f, -2f)
        bodyPath.close()
      }
      BikeCategory.STREET -> {
        bodyPath.moveTo(-hw * 0.78f, -16f)
        bodyPath.lineTo(-8f, -15f)
        bodyPath.lineTo(16f, -26f)
        bodyPath.lineTo(hw * 0.68f, -18f)
        bodyPath.lineTo(hw * 0.48f, -4f)
        bodyPath.lineTo(-12f, 2f)
        bodyPath.close()
      }
      BikeCategory.ENDURO -> {
        bodyPath.moveTo(-hw + 2f, -17f)
        bodyPath.lineTo(-12f, -18f)
        bodyPath.lineTo(14f, -27f)
        bodyPath.lineTo(hw * 0.70f, -20f)
        bodyPath.lineTo(hw * 0.46f, -5f)
        bodyPath.lineTo(-14f, 2f)
        bodyPath.close()
      }
      BikeCategory.SUPERBIKE -> {
        bodyPath.moveTo(-hw * 0.85f, -19f)
        bodyPath.lineTo(-6f, -14f)
        bodyPath.lineTo(18f, -25f)
        bodyPath.lineTo(hw * 0.82f, -14f)
        bodyPath.lineTo(hw * 0.50f, 3f)
        bodyPath.lineTo(-14f, 4f)
        bodyPath.close()
      }
    }
    drawPath(
      bodyPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(
            livery.primaryColor,
            livery.primaryColor.copy(
              red = livery.primaryColor.red * 0.62f,
              green = livery.primaryColor.green * 0.62f,
              blue = livery.primaryColor.blue * 0.62f,
            ),
          ),
          startY = -28f,
          endY = 4f,
        ),
    )
    // Metallic rim specular highlight & dark carbon lower fairing vent
    drawPath(
      bodyPath,
      color = Color(0x55FFFFFF),
      style = Stroke(width = 1.4f, join = StrokeJoin.Round),
    )
    // Gripper black textured seat saddle
    drawLine(
      color = Color(0xFF0F172A),
      start = Offset(-22f, -17f),
      end = Offset(4f, -20f),
      strokeWidth = 5.5f,
      cap = StrokeCap.Round,
    )
    // Side number plate + handlebar riser
    drawRoundRect(
      color = Color(0xFFE2E8F0),
      topLeft = Offset(-25f, -14f),
      size = Size(13f, 8f),
      cornerRadius = CornerRadius(2f, 2f),
    )
    drawLine(Color(0xFF94A3B8), steerHead, Offset(hw * 0.45f, -25f), strokeWidth = 3.2f, cap = StrokeCap.Round)

    // Front MX fender / aero cowl + LED headlight housing
    if (spec.category == BikeCategory.DIRT || spec.category == BikeCategory.ENDURO) {
      drawLine(
        color = livery.primaryColor,
        start = Offset(hw * 0.52f, -18f),
        end = Offset(hw + 11f, -12f),
        strokeWidth = 4.6f,
        cap = StrokeCap.Round,
      )
    }
    drawRoundRect(
      color = Color(0xFF0F172A),
      topLeft = Offset(hw * 0.56f, -20f),
      size = Size(6f, 8f),
      cornerRadius = CornerRadius(2f, 2f),
    )

    // Articulated Armored Motocross Rider (identical pivot coords so head-crash hitbox stays exact!)
    val lean = riderLean.coerceIn(-1f, 1f)
    val bumpBob = ((rearCompression + frontCompression) * 0.5f - 0.16f) * 3.5f
    val hip = Offset(-12f - lean * 2f, -18f + bumpBob * 0.4f)
    val footPeg = Offset(-4f, 6f)
    val knee = Offset(6f + lean * 1.5f, -7f + bumpBob * 0.2f)
    val shoulder = Offset(2f + lean * 9.5f, -42f + kotlin.math.abs(lean) * 2.2f + bumpBob)
    val handGrip = Offset(hw * 0.45f, -25f)
    val headCenter = Offset(shoulder.x + 6f + lean * 2.5f, shoulder.y - 13f)

    // Motocross riding pants + knee armor + armored leather boot
    drawLine(Color(0xFF0B111A), hip, knee, strokeWidth = 9.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFF334155), hip, knee, strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFF1E293B), knee, footPeg, strokeWidth = 8.4f, cap = StrokeCap.Round)
    // Shin plate & motocross boot
    drawCircle(color = Color(0xFF475569), radius = 4.5f, center = knee)
    drawLine(Color(0xFF0F172A), footPeg, Offset(footPeg.x + 8f, footPeg.y), strokeWidth = 6.2f, cap = StrokeCap.Round)
    drawLine(livery.accentColor, Offset(footPeg.x + 1f, footPeg.y - 2f), Offset(footPeg.x + 7f, footPeg.y - 2f), strokeWidth = 2.0f)

    // Armored Torso Jacket + Chest Roost Protector
    drawLine(Color(0xFF111827), hip, shoulder, strokeWidth = 12.5f, cap = StrokeCap.Round)
    drawLine(
      livery.primaryColor.copy(alpha = 0.90f),
      Offset(hip.x + 2f, hip.y - 4f),
      Offset(shoulder.x + 1f, shoulder.y + 4f),
      strokeWidth = 5.4f,
      cap = StrokeCap.Round,
    )
    // Shoulder pad & back spine armor detail
    drawCircle(color = Color(0xFF334155), radius = 5.2f, center = shoulder)

    // Articulated Arm + Elbow guard + MX Glove
    val elbow = Offset((shoulder.x + handGrip.x) * 0.45f - 3f, (shoulder.y + handGrip.y) * 0.55f + 2f)
    drawLine(Color(0xFF1E293B), shoulder, elbow, strokeWidth = 6.8f, cap = StrokeCap.Round)
    drawLine(Color(0xFF334155), elbow, handGrip, strokeWidth = 6.0f, cap = StrokeCap.Round)
    drawCircle(color = livery.accentColor, radius = 3.2f, center = handGrip)

    // Full-Face Motocross Helmet + Extended Peak Visor + Chin Bar + Reflective Iridium Goggles
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color.White, livery.helmetColor, Color(0xFF334155)),
          center = Offset(headCenter.x - 3f, headCenter.y - 4f),
          radius = 13f,
        ),
      radius = 10.6f,
      center = headCenter,
    )
    // Racing stripe along helmet crown
    drawCircle(
      color = livery.accentColor.copy(alpha = 0.78f),
      radius = 10.6f,
      center = headCenter,
      style = Stroke(width = 1.8f),
    )
    // Extended MX Sun Peak Visor
    drawLine(
      color = Color(0xFF0F172A),
      start = Offset(headCenter.x + 2f, headCenter.y - 8.5f),
      end = Offset(headCenter.x + 16f, headCenter.y - 6.5f),
      strokeWidth = 3.2f,
      cap = StrokeCap.Round,
    )
    // Chin bar protruding forward
    drawLine(
      color = livery.helmetColor,
      start = Offset(headCenter.x + 4f, headCenter.y + 6f),
      end = Offset(headCenter.x + 12f, headCenter.y + 4.5f),
      strokeWidth = 4.2f,
      cap = StrokeCap.Round,
    )
    // Tinted Reflective MX Goggles
    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFF090D14)),
          startX = headCenter.x + 2f,
          endX = headCenter.x + 12f,
        ),
      topLeft = Offset(headCenter.x + 2f, headCenter.y - 4.5f),
      size = Size(9.5f, 5.8f),
      cornerRadius = CornerRadius(2f, 2f),
    )
  }
}

private fun DrawScope.drawCoilSpring(
  path: Path,
  start: Offset,
  end: Offset,
  coils: Int,
  amplitude: Float,
  color: Color,
) {
  val dx = end.x - start.x
  val dy = end.y - start.y
  val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
  val nx = -dy / length
  val ny = dx / length

  path.reset()
  path.moveTo(start.x, start.y)
  val segments = coils * 2
  for (i in 1 until segments) {
    val t = i.toFloat() / segments
    val side = if (i % 2 == 1) 1f else -1f
    path.lineTo(
      start.x + dx * t + nx * amplitude * side,
      start.y + dy * t + ny * amplitude * side,
    )
  }
  path.lineTo(end.x, end.y)
  drawPath(
    path = path,
    color = color,
    style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
}

private fun DrawScope.drawMotoWheel(
  center: Offset,
  radius: Float,
  spinRad: Float,
  rimColor: Color,
  squash: Float,
  isFront: Boolean,
) {
  val s = squash.coerceIn(0f, 1f) * 0.08f
  val scaleX = 1f + s
  val scaleY = 1f - s

  withTransform({
    translate(left = center.x, top = center.y)
    scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
  }) {
    // Deep rubber tire carcass with subtle sidewall lighting
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFF1E242E), Color(0xFF0A0D12)),
          center = Offset.Zero,
          radius = radius,
        ),
      radius = radius,
      center = Offset.Zero,
    )
    // Tire sidewall highlight bevel
    drawCircle(
      color = Color(0x28CBD5E1),
      radius = radius * 0.80f,
      center = Offset.Zero,
      style = Stroke(width = 1.4f),
    )

    // Machined aluminum rim outer flange + anodized stripe
    drawCircle(
      color = Color(0xFF94A3B8),
      radius = radius * 0.67f,
      center = Offset.Zero,
      style = Stroke(width = 2.8f),
    )
    drawCircle(
      color = rimColor.copy(alpha = 0.88f),
      radius = radius * 0.62f,
      center = Offset.Zero,
      style = Stroke(width = 1.6f),
    )

    // Slotted stainless steel brake rotor disc
    val rotorR = if (isFront) radius * 0.44f else radius * 0.38f
    drawCircle(
      color = Color(0x5594A3B8),
      radius = rotorR,
      center = Offset.Zero,
      style = Stroke(width = 3.2f),
    )

    // Rotating stainless spokes (8 crossed spokes)
    val spokeR = radius * 0.60f
    for (i in 0 until 8) {
      val a = spinRad + i * (PI.toFloat() * 0.25f)
      val dx = cos(a) * spokeR
      val dy = sin(a) * spokeR
      drawLine(
        color = Color(0x88CBD5E1),
        start = Offset(dx * 0.28f, dy * 0.28f),
        end = Offset(dx, dy),
        strokeWidth = 1.25f,
      )
    }

    // CNC anodized hub + steel axle nut
    drawCircle(color = Color(0xFF475569), radius = radius * 0.22f, center = Offset.Zero)
    drawCircle(color = Color(0xFFE2E8F0), radius = radius * 0.10f, center = Offset.Zero)

    // Precision knobby tread lugs around the outer tire circumference
    val treadR = radius - 0.8f
    val lugCount = 16
    for (i in 0 until lugCount) {
      val a = spinRad + i * (2f * PI.toFloat() / lugCount)
      val cosA = cos(a)
      val sinA = sin(a)
      drawLine(
        color = Color(0xFF272E3A),
        start = Offset(cosA * (treadR - 2.2f), sinA * (treadR - 2.2f)),
        end = Offset(cosA * (treadR + 1.4f), sinA * (treadR + 1.4f)),
        strokeWidth = 2.6f,
        cap = StrokeCap.Butt,
      )
    }
  }
}
