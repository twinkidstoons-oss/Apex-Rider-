package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ControlType
import com.example.game.model.GameStrings
import com.example.game.model.UiStrings
import com.example.game.physics.LiveInputState
import com.example.game.physics.RunHudSnapshot
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.StuntCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameHudAndControls(
  hud: RunHudSnapshot,
  inputState: LiveInputState,
  isMuted: Boolean,
  showHint: Boolean,
  onToggleMute: () -> Unit,
  onPauseClick: () -> Unit,
  controlType: ControlType = ControlType.BUTTONS,
  tiltValue: Float = 0f,
  tiltSensorAvailable: Boolean = true,
  onRecalibrateTilt: () -> Unit = {},
  strings: UiStrings = GameStrings.english,
  modifier: Modifier = Modifier,
) {
  var brakeVisualActive by remember { mutableStateOf(false) }
  var gasVisualActive by remember { mutableStateOf(false) }

  DisposableEffect(inputState) {
    onDispose {
      inputState.touchBrake = false
      inputState.touchGas = false
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    // TOP HUD ROW
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      // Left: Speedometer + Overdrive meter, Distance, Score, Combo & Stunt Zone
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val speedGlowBorder =
          when {
            hud.isBraking -> StuntCrimson
            hud.isBoosting -> NitroCyan
            hud.engineRpm > 0.80f -> CoinGold
            else -> Color(0x33FFFFFF)
          }
        Column(
          modifier =
            Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(if (hud.isBoosting) Color(0xDD0B1E33) else Color(0xCC0B101B))
              .border(if (hud.isBoosting) 2.dp else 1.dp, speedGlowBorder, RoundedCornerShape(12.dp))
              .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (hud.isBraking) strings.brakeLabel
                else if (hud.isBoosting) strings.boostLabel
                else strings.rpmLabel,
              style = MaterialTheme.typography.labelSmall,
              color =
                when {
                  hud.isBraking -> StuntCrimson
                  hud.isBoosting -> NitroCyan
                  else -> TextSecondary
                },
            )
            Text(
              text = "G${hud.currentGear}",
              style = MaterialTheme.typography.labelSmall,
              color = CoinGold,
            )
          }
          Text(
            text = "${hud.speedKmh} km/h",
            style = MaterialTheme.typography.labelLarge,
            color =
              when {
                hud.isBraking -> StuntCrimson
                hud.isBoosting -> NitroCyan
                else -> EmeraldGo
              },
            fontSize = 15.sp,
          )
          Spacer(modifier = Modifier.height(3.dp))
          // Live 8-segment Tachometer RPM bar
          Row(
            modifier = Modifier.width(86.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            val activeSegs = (hud.engineRpm * 8f).toInt().coerceIn(0, 8)
            for (seg in 1..8) {
              val lit = seg <= activeSegs
              val segColor =
                when {
                  !lit -> Color(0x28FFFFFF)
                  hud.isBoosting && seg >= 6 -> NitroCyan
                  seg >= 7 -> StuntCrimson
                  seg >= 5 -> CoinGold
                  else -> EmeraldGo
                }
              Box(
                modifier =
                  Modifier.weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(segColor)
              )
            }
          }
        }

        HudMetricPill(
          label = "${strings.distLabel} • CP ${hud.nextCheckpointMeters}m",
          value = "${hud.distanceMeters}m",
          accent = ApexOrange,
        )
        HudMetricPill(
          label = strings.scoreLabel,
          value = "${hud.score}",
          accent = TextPrimary,
        )
        if (hud.combo > 1) {
          Column(
            modifier =
              Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xDD1B263B))
                .border(1.5.dp, NitroCyan, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "COMBO x${hud.combo}",
              style = MaterialTheme.typography.labelLarge,
              color = NitroCyan,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
              modifier =
                Modifier
                  .width(68.dp)
                  .height(4.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(Color(0x44FFFFFF))
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(hud.comboTimerRatio)
                    .background(NitroCyan)
              )
            }
          }
        }
      }

      // Center: Fuel Bar & Low-Fuel Telegraphing
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(205.dp),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xCC0B101B))
              .border(
                1.5.dp,
                if (hud.isLowFuel || hud.isOutOfFuel) StuntCrimson else Color(0x33FFFFFF),
                RoundedCornerShape(12.dp),
              )
              .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalGasStation,
            contentDescription = "Fuel gauge",
            tint = if (hud.isLowFuel || hud.isOutOfFuel) StuntCrimson else EmeraldGo,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0x33FFFFFF))
          ) {
            val fuelColor =
              when {
                hud.fuelRatio < 0.25f -> StuntCrimson
                hud.fuelRatio < 0.50f -> CoinGold
                else -> EmeraldGo
              }
            Box(
              modifier =
                Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(hud.fuelRatio)
                  .clip(RoundedCornerShape(5.dp))
                  .background(fuelColor)
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${(hud.fuelRatio * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = if (hud.isLowFuel || hud.isOutOfFuel) StuntCrimson else TextPrimary,
          )
        }

        // Next Fuel Distance Progress Bar
        Row(
          modifier =
            Modifier
              .padding(top = 4.dp)
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(Color(0xB80B101B))
              .padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = strings.nextFuelLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0x33FFFFFF))
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(hud.nextFuelProgress)
                  .clip(RoundedCornerShape(3.dp))
                  .background(Brush.horizontalGradient(listOf(CoinGold, EmeraldGo)))
            )
          }
          Text(
            text = "${hud.nextFuelMeters}m",
            style = MaterialTheme.typography.labelSmall,
            color = if (hud.nextFuelMeters <= 15) EmeraldGo else CoinGold,
          )
        }

        AnimatedVisibility(
          visible = hud.isLowFuel || hud.isOutOfFuel,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Row(
            modifier =
              Modifier
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xE6FF2A5F))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = null,
              tint = TextPrimary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (hud.isOutOfFuel) strings.noFuelWarning else strings.lowFuelWarning,
              style = MaterialTheme.typography.labelSmall,
              color = TextPrimary,
            )
          }
        }
      }

      // Right: Coins, Mute, Pause
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xCC0B101B))
              .border(1.dp, Color(0x44FFD600), RoundedCornerShape(12.dp))
              .padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = "Run coins",
            tint = CoinGold,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${hud.runCoins}",
            style = MaterialTheme.typography.labelLarge,
            color = CoinGold,
          )
        }

        IconButton(
          onClick = onToggleMute,
          modifier =
            Modifier
              .testTag("hud_mute_button")
              .clip(CircleShape)
              .background(Color(0xCC0B101B)),
        ) {
          Icon(
            imageVector =
              if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
            tint = TextPrimary,
          )
        }

        IconButton(
          onClick = onPauseClick,
          modifier =
            Modifier
              .testTag("hud_pause_button")
              .clip(CircleShape)
              .background(Color(0xCC0B101B)),
        ) {
          Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = "Pause game",
            tint = TextPrimary,
          )
        }
      }
    }

    // Active stunt badge + compact hint
    Column(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 58.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (hud.activeStuntLabel != null) {
        Surface(
          color = Color(0xCC131B2E),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = hud.activeStuntLabel,
            style = MaterialTheme.typography.titleMedium,
            color = CoinGold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }
      AnimatedVisibility(visible = showHint, enter = fadeIn(), exit = fadeOut()) {
        Surface(
          color = Color(0xB30B101B),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.padding(top = 6.dp),
        ) {
          Text(
            text = if (controlType == ControlType.TILT) strings.hintTilt else strings.hintButtons,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Bottom Center live Tilt Steering Indicator & Recalibrate button when ControlType.TILT is active
    if (controlType == ControlType.TILT) {
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD40B101B))
            .border(1.2.dp, NitroCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = if (tiltSensorAvailable) strings.tiltLabel else "NO SENSOR",
          style = MaterialTheme.typography.labelSmall,
          color = if (tiltSensorAvailable) NitroCyan else StuntCrimson,
        )
        Box(
          modifier =
            Modifier.width(120.dp)
              .height(10.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(Color(0xFF1E293B)),
          contentAlignment = Alignment.Center,
        ) {
          val clampedTilt = tiltValue.coerceIn(-1f, 1f)
          val indicatorColor =
            when {
              clampedTilt > 0.22f -> EmeraldGo
              clampedTilt < -0.22f -> StuntCrimson
              else -> CoinGold
            }
          Box(
            modifier =
              Modifier.align(
                if (clampedTilt >= 0f) Alignment.CenterEnd else Alignment.CenterStart
              )
                .fillMaxWidth(0.5f)
          ) {
            Box(
              modifier =
                Modifier.align(
                  if (clampedTilt >= 0f) Alignment.CenterStart else Alignment.CenterEnd
                )
                  .fillMaxHeight()
                  .fillMaxWidth(kotlin.math.abs(clampedTilt))
                  .clip(RoundedCornerShape(5.dp))
                  .background(indicatorColor)
            )
          }
          Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.White))
        }
        Surface(
          color = Color(0xFF1E293B),
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier.testTag("hud_tilt_recalibrate_btn")
              .height(48.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onRecalibrateTilt)
              .padding(horizontal = 12.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = strings.recalibrateLabel,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
      }
    }

    // Zero-latency direct pointer touch pedals (PointerEventPass.Initial + immediate LiveInputState write)
    val tiltBrakeActive = controlType == ControlType.TILT && tiltValue < -0.22f
    val tiltGasActive = controlType == ControlType.TILT && tiltValue > 0.22f
    PedalTouchButton(
      title = strings.brakeLabel,
      subtitle = if (controlType == ControlType.TILT) "${strings.tiltLabel} / ${strings.brakeLabel}" else strings.brakeSubtitle,
      icon = Icons.Rounded.Speed,
      active = brakeVisualActive || tiltBrakeActive,
      accent = StuntCrimson,
      testTag = "brake_pedal_btn",
      onPressedChanged = { pressed ->
        inputState.touchBrake = pressed
        if (brakeVisualActive != pressed) brakeVisualActive = pressed
      },
      modifier = Modifier.align(Alignment.BottomStart),
    )

    PedalTouchButton(
      title = strings.gasLabel,
      subtitle = if (controlType == ControlType.TILT) "${strings.tiltLabel} / ${strings.gasLabel}" else strings.gasSubtitle,
      icon = Icons.Rounded.Bolt,
      active = gasVisualActive || tiltGasActive,
      accent = EmeraldGo,
      testTag = "gas_pedal_btn",
      onPressedChanged = { pressed ->
        inputState.touchGas = pressed
        if (gasVisualActive != pressed) gasVisualActive = pressed
      },
      modifier = Modifier.align(Alignment.BottomEnd),
    )
  }
}

@Composable
private fun HudMetricPill(label: String, value: String, accent: Color) {
  Column(
    modifier =
      Modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xCC0B101B))
        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(12.dp))
        .padding(horizontal = 11.dp, vertical = 5.dp)
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Text(text = value, style = MaterialTheme.typography.labelLarge, color = accent, fontSize = 15.sp)
  }
}

@Composable
private fun PedalTouchButton(
  title: String,
  subtitle: String,
  icon: ImageVector,
  active: Boolean,
  accent: Color,
  testTag: String,
  onPressedChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (active) accent.copy(alpha = 0.44f) else CarbonPanel.copy(alpha = 0.80f)
  val border = if (active) Color.White else accent.copy(alpha = 0.85f)
  Column(
    modifier =
      modifier
        .testTag(testTag)
        .width(140.dp)
        .height(96.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(bg)
        .border(2.5.dp, border, RoundedCornerShape(18.dp))
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              var anyPressed = false
              for (i in event.changes.indices) {
                val change = event.changes[i]
                if (change.pressed) {
                  anyPressed = true
                  change.consume()
                }
              }
              onPressedChanged(anyPressed)
            }
          }
        },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = if (active) Color.White else accent,
      modifier = Modifier.size(30.dp),
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = if (active) Color.White else TextPrimary,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) Color.White.copy(alpha = 0.9f) else TextSecondary,
    )
  }
}
