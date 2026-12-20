package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameStrings
import com.example.game.model.UiStrings
import com.example.game.physics.RunHudSnapshot
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StuntCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PauseOverlay(
  isMuted: Boolean,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onGarage: () -> Unit,
  onToggleMute: () -> Unit,
  onMainMenu: () -> Unit,
  strings: UiStrings = GameStrings.english,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xBB070B16))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = CarbonPanel,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.5.dp, Color(0x33FFFFFF)),
      modifier = Modifier.width(380.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(text = strings.pausedTitle, style = MaterialTheme.typography.displayMedium, color = TextPrimary)

        Button(
          onClick = onResume,
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldGo, contentColor = ObsidianNight),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.resumeBtn, style = MaterialTheme.typography.titleLarge)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onRestart,
            border = BorderStroke(1.dp, ApexOrange),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_restart_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ApexOrange, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.retryBtn, color = ApexOrange, style = MaterialTheme.typography.labelLarge)
          }
          OutlinedButton(
            onClick = onGarage,
            border = BorderStroke(1.dp, NitroCyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_garage_button"),
          ) {
            Icon(Icons.Rounded.Build, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.garage.uppercase(), color = NitroCyan, style = MaterialTheme.typography.labelLarge)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onToggleMute,
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_mute_button"),
          ) {
            Icon(
              imageVector =
                if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = null,
              tint = TextPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (isMuted) strings.mutedBtn else strings.soundOnBtn,
              color = TextPrimary,
              style = MaterialTheme.typography.labelMedium,
            )
          }
          OutlinedButton(
            onClick = onMainMenu,
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_menu_button"),
          ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.menuBtn, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: RunHudSnapshot,
  bestDistanceMeters: Int,
  isNewBestDistance: Boolean,
  onRetry: () -> Unit,
  onGarage: () -> Unit,
  onMainMenu: () -> Unit,
  strings: UiStrings = GameStrings.english,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xCC070B16))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = CarbonPanel,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.5.dp, Color(0x44FFFFFF)),
      modifier = Modifier.width(620.dp),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = hud.crashReason ?: "RUN COMPLETE!",
              style = MaterialTheme.typography.displayMedium,
              color = StuntCrimson,
            )
            Text(
              text = "${strings.bestRunPrefix} ${bestDistanceMeters}m",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }

          if (isNewBestDistance) {
            Surface(
              color = CoinGold.copy(alpha = 0.18f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, CoinGold),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.EmojiEvents,
                  contentDescription = null,
                  tint = CoinGold,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.newRecord,
                  style = MaterialTheme.typography.labelLarge,
                  color = CoinGold,
                )
              }
            }
          }
        }

        // Two-column stats: Run Totals + Stunt Highlights
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianNight.copy(alpha = 0.65f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SummaryRow(strings.distanceLabel, "${hud.distanceMeters} m", ApexOrange)
            SummaryRow(strings.finalScoreLabel, "${hud.score}", TextPrimary)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = strings.coinsEarnedLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.MonetizationOn,
                  contentDescription = null,
                  tint = CoinGold,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "+${hud.runCoins}",
                  style = MaterialTheme.typography.labelLarge,
                  color = CoinGold,
                )
              }
            }
            SummaryRow(strings.topSpeedLabel, "${hud.peakSpeedKmh} km/h", EmeraldGo)
          }

          Column(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianNight.copy(alpha = 0.65f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(text = strings.driveSummaryLabel, style = MaterialTheme.typography.labelSmall, color = NitroCyan)
            SummaryRow(strings.checkpointsLabel, "${hud.checkpointsCleared}", NitroCyan)
            SummaryRow(strings.fuelPickupsLabel, "${hud.fuelPickups}", EmeraldGo)
            SummaryRow(strings.wheelieDistLabel, "${hud.wheelieMeters} m", ApexOrange)
            SummaryRow(strings.stageLabel, hud.stageName.uppercase(), CoinGold)
          }
        }

        // Action Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = ApexOrange, contentColor = ObsidianNight),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1.4f).height(50.dp).testTag("gameover_retry_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.instantRetryBtn, style = MaterialTheme.typography.titleLarge)
          }

          OutlinedButton(
            onClick = onGarage,
            border = BorderStroke(1.5.dp, NitroCyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(50.dp).testTag("gameover_garage_button"),
          ) {
            Icon(Icons.Rounded.Build, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.garage.uppercase(), color = NitroCyan, style = MaterialTheme.typography.titleMedium)
          }

          OutlinedButton(
            onClick = onMainMenu,
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(0.75f).height(50.dp).testTag("gameover_menu_button"),
          ) {
            Icon(Icons.Rounded.Home, contentDescription = "Menu", tint = TextSecondary)
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor)
  }
}
