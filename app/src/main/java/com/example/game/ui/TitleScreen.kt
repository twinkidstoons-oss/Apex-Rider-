package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.BikeCatalog
import com.example.game.model.PlayerSaveData
import com.example.game.model.StageCatalog
import com.example.game.model.StageSpec
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TitleScreen(
  saveData: PlayerSaveData,
  onPlayClick: () -> Unit,
  onGarageClick: () -> Unit,
  onSelectOrUnlockStage: (String) -> Unit,
  onToggleMute: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val equippedBike = BikeCatalog.findBike(saveData.equippedBikeId)
  val equippedStage = StageCatalog.findStage(saveData.equippedStageId)

  Box(modifier = modifier.fillMaxSize().background(ObsidianNight)) {
    // Full-bleed generated 16:9 stunt canyon key art
    Image(
      painter = painterResource(id = R.drawable.img_title_hero),
      contentDescription = "Stunt bike canyon backdrop",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Left-heavy dark gradient scrim so title & buttons pop cleanly
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color(0xEE0B101B),
                  Color(0xCC0B101B),
                  Color(0x440B101B),
                  Color(0x220B101B),
                )
            )
          )
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
      // Top-right wallet + mute bar
      Row(
        modifier = Modifier.align(Alignment.TopEnd),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color(0xCC0B101B),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.border(1.dp, Color(0x44FFD600), RoundedCornerShape(12.dp)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = "Coins",
              tint = CoinGold,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${saveData.coins}",
              style = MaterialTheme.typography.labelLarge,
              color = CoinGold,
            )
          }
        }

        IconButton(
          onClick = onToggleMute,
          modifier =
            Modifier.testTag("title_mute_button")
              .clip(CircleShape)
              .background(Color(0xCC0B101B)),
        ) {
          Icon(
            imageVector =
              if (saveData.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = if (saveData.isMuted) "Unmute audio" else "Mute audio",
            tint = TextPrimary,
          )
        }
      }

      // Left column: Branding, Records, Actions
      Column(
        modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(410.dp),
        verticalArrangement = Arrangement.Center,
      ) {
        Surface(
          color = ApexOrange.copy(alpha = 0.20f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.border(1.dp, ApexOrange, RoundedCornerShape(8.dp)),
        ) {
          Text(
            text = "ENDLESS HILL CLIMB RUNNER",
            style = MaterialTheme.typography.labelSmall,
            color = ApexOrange,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "APEX MOTO",
          style = MaterialTheme.typography.displayLarge,
          color = TextPrimary,
        )

        Text(
          text = "Hold Gas to climb rolling hills, balance with Brake, grab fuel, and upgrade your bike.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Best stats + equipped bike + stage row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatTag(
            icon = Icons.Rounded.EmojiEvents,
            label = "BEST",
            value = "${saveData.bestDistanceMeters}m",
            accent = CoinGold,
          )
          StatTag(
            icon = Icons.Rounded.SportsMotorsports,
            label = "BIKE",
            value = equippedBike.category.label,
            accent = NitroCyan,
          )
          StatTag(
            icon = Icons.Rounded.Terrain,
            label = "STAGE",
            value = equippedStage.name,
            accent = equippedStage.accentColor,
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Button(
            onClick = onPlayClick,
            colors = ButtonDefaults.buttonColors(containerColor = ApexOrange, contentColor = ObsidianNight),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("title_play_button").height(52.dp).weight(1.25f),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "RIDE NOW", style = MaterialTheme.typography.titleLarge)
          }

          OutlinedButton(
            onClick = onGarageClick,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, NitroCyan),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = CarbonPanel.copy(alpha = 0.85f),
              contentColor = NitroCyan,
            ),
            modifier = Modifier.testTag("title_garage_button").height(52.dp).weight(1f),
          ) {
            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "GARAGE", style = MaterialTheme.typography.titleMedium)
          }
        }
      }

      // Right column: Unlockable Stage Selector + compact control legend
      Column(
        modifier = Modifier.align(Alignment.BottomEnd),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = Color(0xD90B101B),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp).width(310.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "SELECT STAGE",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
            for (stage in StageCatalog.stages) {
              val unlocked = stage.id in saveData.unlockedStageIds
              val selected = stage.id == equippedStage.id
              val canAfford = saveData.coins >= stage.unlockCost
              StageChipRow(
                stage = stage,
                unlocked = unlocked,
                selected = selected,
                canAfford = canAfford,
                onClick = { onSelectOrUnlockStage(stage.id) },
              )
            }
          }
        }

        Surface(
          color = Color(0xCC0B101B),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ControlLegendChip(keys = "LEFT PEDAL / A-S", action = "Brake & Balance")
            ControlLegendChip(keys = "RIGHT PEDAL / W-D", action = "Gas & Speed")
          }
        }
      }
    }
  }
}

@Composable
private fun StageChipRow(
  stage: StageSpec,
  unlocked: Boolean,
  selected: Boolean,
  canAfford: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    when {
      selected -> stage.accentColor
      unlocked -> Color(0x33FFFFFF)
      canAfford -> CoinGold.copy(alpha = 0.7f)
      else -> Color(0x22FFFFFF)
    }
  Row(
    modifier =
      Modifier.testTag("stage_card_${stage.id}")
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (selected) stage.accentColor.copy(alpha = 0.20f) else Color(0xFF131B2E))
        .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
        .clickable(enabled = unlocked || canAfford, onClick = onClick)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Box(
        modifier =
          Modifier.size(12.dp)
            .clip(CircleShape)
            .background(stage.groundTopColor)
            .border(1.dp, Color.White, CircleShape)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column {
        Text(text = stage.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Text(text = stage.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    }
    if (selected) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Selected stage",
        tint = stage.accentColor,
        modifier = Modifier.size(18.dp),
      )
    } else if (!unlocked) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = "Locked stage",
          tint = CoinGold,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = "${stage.unlockCost}", style = MaterialTheme.typography.labelSmall, color = CoinGold)
      }
    }
  }
}

@Composable
private fun StatTag(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  accent: Color,
) {
  Row(
    modifier =
      Modifier.clip(RoundedCornerShape(10.dp))
        .background(Color(0xCC131B2E))
        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        .padding(horizontal = 9.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ControlLegendChip(keys: String, action: String) {
  Column {
    Text(text = keys, style = MaterialTheme.typography.labelSmall, color = NitroCyan)
    Text(text = action, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
  }
}
