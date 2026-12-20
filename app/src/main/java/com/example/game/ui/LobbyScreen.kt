package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.BikeCatalog
import com.example.game.model.ChallengeSpec
import com.example.game.model.ControlType
import com.example.game.model.GameStrings
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSaveData
import com.example.game.model.StageCatalog
import com.example.game.model.UiStrings
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StuntCrimson
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.math.sin

private enum class LobbyOverlay {
  NONE,
  MAPS,
  SETTINGS,
  PROFILE,
  SHOP,
  DAILY_REWARDS,
  ACHIEVEMENTS,
  MISSIONS,
}

@Composable
fun LobbyScreen(
  saveData: PlayerSaveData,
  onPlayClick: () -> Unit,
  onStartChallenge: (ChallengeSpec) -> Unit,
  onGarageClick: () -> Unit,
  onSelectOrUnlockStage: (String) -> Boolean,
  onSaveSettings: (
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    hapticsEnabled: Boolean,
    controlType: ControlType,
    graphicsQuality: GraphicsQuality,
    language: String,
  ) -> Unit,
  onToggleMute: () -> Unit,
  onClaimDailyReward: (coins: Int, gems: Int) -> Boolean,
  onClaimFreeGems: () -> Boolean,
  onExchangeGemsForCoins: (gemCost: Int, coinGain: Int) -> Boolean,
  onResetProgress: () -> Unit,
  strings: UiStrings = GameStrings.english,
  modifier: Modifier = Modifier,
) {
  var activeOverlay by remember { mutableStateOf(LobbyOverlay.NONE) }
  var toastMessage by remember { mutableStateOf<String?>(null) }

  BackHandler(enabled = activeOverlay != LobbyOverlay.NONE) {
    activeOverlay = LobbyOverlay.NONE
  }

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2200L)
      toastMessage = null
    }
  }

  val equippedBike = BikeCatalog.findBike(saveData.equippedBikeId)
  val equippedLivery = BikeCatalog.findLivery(saveData.equippedLiveryId)
  val equippedStage = StageCatalog.findStage(saveData.equippedStageId)

  val infinite = rememberInfiniteTransition(label = "lobbyBike")
  val idlePhase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 6.28318f,
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "lobbyPhase",
    )

  Box(modifier = modifier.fillMaxSize().background(ObsidianNight)) {
    // Scenic Hero Backdrop matching the equipped Map (Mountain Trail by default)
    LobbyHeroBackdrop(stage = equippedStage, modifier = Modifier.fillMaxSize())

    // Live animated Dirtbike & Armored Rider perched on the photorealistic dirt trail crest
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (w <= 0f || h <= 0f) return@Canvas
      val groundY = h * 0.72f
      val scaleFactor = (h / 245f).coerceIn(1.35f, 2.25f)
      val bounce = sin(idlePhase) * 1.8f
      drawOval(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xBB000000), Color(0x44000000), Color.Transparent),
          center = Offset(w * 0.50f, groundY + 12f),
          radius = 96f,
        ),
        topLeft = Offset(w * 0.50f - 84f, groundY + 4f),
        size = androidx.compose.ui.geometry.Size(168f, 18f),
      )
      drawBikeAndRider(
        centerX = w * 0.50f,
        centerY = groundY - equippedBike.wheelRadius * scaleFactor - equippedBike.chassisHeight * 0.50f + bounce,
        angleRad = -0.04f + sin(idlePhase * 0.5f) * 0.015f,
        wheelSpinRad = idlePhase * 1.2f,
        rearCompression = (0.16f + 0.05f * sin(idlePhase)).coerceIn(0f, 1f),
        frontCompression = 0.14f,
        spec = equippedBike,
        livery = equippedLivery,
        isBoosting = false,
        scaleFactor = scaleFactor,
      )
    }

    // Subtle dark vignette along top and bottom rails for crisp contrast
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0f to Color(0x88060A12),
              0.24f to Color.Transparent,
              0.72f to Color.Transparent,
              1f to Color(0xCC060A12),
            )
          )
    )

    // Main Lobby HUD & Controls
    Box(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      // TOP BAR: Player Badge (Left) + Coins, Gems, Mute, Settings Gear (Right)
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Player_001 Profile Pill
        Row(
          modifier =
            Modifier.testTag("lobby_profile_badge")
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xDC0C121C))
              .border(1.2.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
              .clickable { activeOverlay = LobbyOverlay.PROFILE }
              .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))))
                .border(1.2.dp, Color(0xFFF59E0B), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Person, contentDescription = "Profile", tint = Color.White, modifier = Modifier.size(24.dp))
          }
          Column {
            Text(saveData.playerName, style = MaterialTheme.typography.labelLarge, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Lv. ${saveData.playerLevel}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
              Box(
                modifier =
                  Modifier.width(56.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E293B))
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxHeight()
                      .fillMaxWidth(saveData.levelProgressFraction)
                      .clip(RoundedCornerShape(3.dp))
                      .background(Color(0xFFF59E0B))
                )
              }
            }
          }
        }

        // Right Wallet + Audio Mute + Settings Gear
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          WalletPill(
            icon = Icons.Rounded.MonetizationOn,
            value = "${saveData.coins}",
            iconTint = CoinGold,
            showPlus = true,
            onClick = { activeOverlay = LobbyOverlay.SHOP },
          )
          WalletPill(
            icon = Icons.Rounded.Diamond,
            value = "${saveData.gems}",
            iconTint = NitroCyan,
            showPlus = true,
            onClick = { activeOverlay = LobbyOverlay.SHOP },
          )
          IconButton(
            onClick = onToggleMute,
            modifier =
              Modifier.testTag("title_mute_button")
                .clip(CircleShape)
                .background(Color(0xDC0C121C))
                .border(1.2.dp, Color(0xFF475569), CircleShape),
          ) {
            Icon(
              imageVector =
                if (saveData.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = if (saveData.isMuted) "Unmute audio" else "Mute audio",
              tint = Color.White,
            )
          }
          IconButton(
            onClick = { activeOverlay = LobbyOverlay.SETTINGS },
            modifier =
              Modifier.testTag("lobby_top_settings_button")
                .clip(CircleShape)
                .background(Color(0xDC0C121C))
                .border(1.2.dp, Color(0xFF475569), CircleShape),
          ) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
          }
        }
      }

      // UPPER-LEFT TITLE LOGO ("HILL BIKE RIDER / ENDLESS")
      Column(
        modifier = Modifier.align(Alignment.TopStart).padding(top = 56.dp, start = 4.dp),
      ) {
        Text(
          text = "HILL BIKE RIDER",
          style =
            MaterialTheme.typography.headlineLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              fontStyle = FontStyle.Italic,
              fontSize = 27.sp,
              shadow = Shadow(color = Color(0xDD060D1D), offset = Offset(3f, 3f), blurRadius = 6f),
            ),
          color = Color.White,
        )
        Text(
          text = "ENDLESS",
          style =
            MaterialTheme.typography.displayMedium.copy(
              fontWeight = FontWeight.Black,
              fontStyle = FontStyle.Italic,
              fontSize = 29.sp,
              shadow = Shadow(color = Color(0xDD060D1D), offset = Offset(3f, 3f), blurRadius = 6f),
            ),
          color = Color(0xFFFFB703),
          modifier = Modifier.offset(x = 18.dp, y = (-4).dp),
        )
      }

      // MID-LEFT STACKED WOODEN SIGNPOST
      Column(
        modifier = Modifier.align(Alignment.CenterStart).padding(top = 42.dp, start = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        WoodSignPlank(text = strings.ride, tiltDeg = -4f)
        WoodSignPlank(text = strings.explore, tiltDeg = 2f)
        WoodSignPlank(text = strings.beTheBest, tiltDeg = -2.5f)
      }

      // RIGHT VERTICAL RAIL: Daily Rewards | Free Gems | Achievements | Missions
      Column(
        modifier = Modifier.align(Alignment.CenterEnd).padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        RightActionBadge(
          icon = Icons.Rounded.WorkspacePremium,
          label = strings.dailyRewards,
          iconTint = Color(0xFFFACC15),
          showBadgeDot = saveData.dailyRewardClaimedDay < 5,
          testTag = "lobby_daily_rewards_btn",
          onClick = { activeOverlay = LobbyOverlay.DAILY_REWARDS },
        )
        RightActionBadge(
          icon = Icons.Rounded.CardGiftcard,
          label = strings.freeGems,
          iconTint = NitroCyan,
          showBadgeDot = saveData.freeGemsClaims < 3,
          testTag = "lobby_free_gems_btn",
          onClick = {
            if (onClaimFreeGems()) {
              toastMessage = strings.freeGemsAddedToast
            } else {
              toastMessage = strings.freeGemsDoneToast
            }
          },
        )
        RightActionBadge(
          icon = Icons.Rounded.EmojiEvents,
          label = strings.achievements,
          iconTint = Color(0xFFFACC15),
          showBadgeDot = false,
          testTag = "lobby_achievements_btn",
          onClick = { activeOverlay = LobbyOverlay.ACHIEVEMENTS },
        )
        RightActionBadge(
          icon = Icons.Rounded.CalendarMonth,
          label = strings.missions,
          iconTint = Color(0xFFF87171),
          showBadgeDot = false,
          testTag = "lobby_missions_btn",
          onClick = { activeOverlay = LobbyOverlay.MISSIONS },
        )
      }

      // BOTTOM BAR: 5 Glossy Blue Buttons (Profile, Garage, Shop, Maps, Settings) + Golden PLAY >> CTA
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DockBlueButton(
            icon = Icons.Rounded.Person,
            label = strings.profile,
            testTag = "lobby_tab_profile",
            onClick = { activeOverlay = LobbyOverlay.PROFILE },
          )
          DockBlueButton(
            icon = Icons.Rounded.TwoWheeler,
            label = strings.garage,
            testTag = "title_garage_button",
            onClick = onGarageClick,
          )
          DockBlueButton(
            icon = Icons.Rounded.ShoppingCart,
            label = strings.shop,
            testTag = "lobby_tab_shop",
            onClick = { activeOverlay = LobbyOverlay.SHOP },
          )
          DockBlueButton(
            icon = Icons.Rounded.LocationOn,
            label = strings.maps,
            testTag = "lobby_tab_maps",
            onClick = { activeOverlay = LobbyOverlay.MAPS },
          )
          DockBlueButton(
            icon = Icons.Rounded.Settings,
            label = strings.settings,
            testTag = "lobby_tab_options",
            onClick = { activeOverlay = LobbyOverlay.SETTINGS },
          )
        }

        // Equipped Map tag + Big PLAY >> CTA
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color = Color(0xDC0C121C),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, equippedStage.accentColor.copy(alpha = 0.85f)),
            modifier = Modifier.clickable { activeOverlay = LobbyOverlay.MAPS },
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
              Text(strings.trackLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
              Text(equippedStage.name, style = MaterialTheme.typography.labelLarge, color = equippedStage.accentColor)
            }
          }

          Button(
            onClick = onPlayClick,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color(0xFFF59E0B),
                contentColor = ObsidianNight,
              ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, Color(0xFFFDE68A)),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 10.dp),
            modifier = Modifier.testTag("title_play_button").height(56.dp),
          ) {
            Text(
              text = strings.playCta,
              style =
                MaterialTheme.typography.headlineMedium.copy(
                  fontWeight = FontWeight.Black,
                  fontStyle = FontStyle.Italic,
                  fontSize = 24.sp,
                ),
            )
          }
        }
      }

      // Transient Toast Feedback Banner
      AnimatedVisibility(
        visible = toastMessage != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
      ) {
        Surface(
          color = Color(0xEE0D1D3B),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.5.dp, EmeraldGo),
        ) {
          Text(
            text = toastMessage.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = EmeraldGo,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
        }
      }
    }

    // Active Modals matching Image 2 screens
    when (activeOverlay) {
      LobbyOverlay.NONE -> Unit
      LobbyOverlay.MAPS ->
        MapSelectionModalOverlay(
          saveData = saveData,
          onSelectOrUnlockStage = onSelectOrUnlockStage,
          onPlaySelected = {
            activeOverlay = LobbyOverlay.NONE
            onPlayClick()
          },
          onDismiss = { activeOverlay = LobbyOverlay.NONE },
          strings = strings,
        )
      LobbyOverlay.SETTINGS ->
        SettingsModalOverlay(
          saveData = saveData,
          onSaveSettings = { music, sfx, haptics, ctrl, gfx, lang ->
            onSaveSettings(music, sfx, haptics, ctrl, gfx, lang)
            toastMessage = com.example.game.model.GameStrings.forLanguage(lang).settingsSavedToast
          },
          onRequestResetProgress = {
            onResetProgress()
            toastMessage = strings.progressResetToast
          },
          onDismiss = { activeOverlay = LobbyOverlay.NONE },
          strings = strings,
        )
      LobbyOverlay.PROFILE ->
        LobbyQuickModalOverlay(title = strings.profile, icon = Icons.Rounded.Person, onDismiss = { activeOverlay = LobbyOverlay.NONE }, strings = strings) {
          ProfileModalBody(saveData = saveData)
        }
      LobbyOverlay.SHOP ->
        LobbyQuickModalOverlay(title = strings.shop, icon = Icons.Rounded.ShoppingCart, onDismiss = { activeOverlay = LobbyOverlay.NONE }, strings = strings) {
          ShopModalBody(
            saveData = saveData,
            strings = strings,
            onExchangeGems = { gemCost, coinGain ->
              if (onExchangeGemsForCoins(gemCost, coinGain)) {
                toastMessage = "+$coinGain ${strings.coinsSuffix}!"
              }
            },
            onOpenGarage = {
              activeOverlay = LobbyOverlay.NONE
              onGarageClick()
            },
          )
        }
      LobbyOverlay.DAILY_REWARDS ->
        LobbyQuickModalOverlay(
          title = strings.dailyRewards.replace("\n", " "),
          icon = Icons.Rounded.WorkspacePremium,
          onDismiss = { activeOverlay = LobbyOverlay.NONE },
          strings = strings,
        ) {
          DailyRewardsModalBody(
            saveData = saveData,
            onClaimDay = { c, g ->
              if (onClaimDailyReward(c, g)) {
                toastMessage = "Claimed +$c ${strings.coinsSuffix} & +$g Gems!"
              }
            },
          )
        }
      LobbyOverlay.ACHIEVEMENTS ->
        LobbyQuickModalOverlay(
          title = strings.achievements.replace("-\n", ""),
          icon = Icons.Rounded.EmojiEvents,
          onDismiss = { activeOverlay = LobbyOverlay.NONE },
          strings = strings,
        ) {
          AchievementsModalBody(saveData = saveData)
        }
      LobbyOverlay.MISSIONS ->
        LobbyQuickModalOverlay(
          title = strings.missions,
          icon = Icons.Rounded.CalendarMonth,
          onDismiss = { activeOverlay = LobbyOverlay.NONE },
          strings = strings,
        ) {
          MissionsModalBody(
            saveData = saveData,
            strings = strings,
            onStartChallenge = { ch ->
              activeOverlay = LobbyOverlay.NONE
              onStartChallenge(ch)
            },
            onOpenMaps = { activeOverlay = LobbyOverlay.MAPS },
          )
        }
    }
  }
}

@Composable
private fun WoodSignPlank(text: String, tiltDeg: Float) {
  Box(
    modifier =
      Modifier.rotate(tiltDeg)
        .clip(RoundedCornerShape(4.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xE6261E18), Color(0xE614100D))))
        .border(1.dp, Color(0x8894A3B8), RoundedCornerShape(4.dp))
        .padding(horizontal = 12.dp, vertical = 4.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
      color = Color(0xFFE2E8F0),
    )
  }
}

@Composable
private fun RightActionBadge(
  icon: ImageVector,
  label: String,
  iconTint: Color,
  showBadgeDot: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.testTag(testTag)
        .width(66.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Color(0xDC0C121C))
        .border(1.dp, Color(0xFF475569), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
        color = Color(0xFFE2E8F0),
        maxLines = 2,
        overflow = TextOverflow.Clip,
      )
    }
    if (showBadgeDot) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(3.dp)
            .size(12.dp)
            .clip(CircleShape)
            .background(StuntCrimson)
            .border(1.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text("!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color.White)
      }
    }
  }
}

@Composable
private fun DockBlueButton(
  icon: ImageVector,
  label: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier.testTag(testTag)
        .width(72.dp)
        .height(56.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Brush.verticalGradient(listOf(Color(0xE6222C3B), Color(0xE6101620))))
        .border(1.2.dp, Color(0xFF64748B), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 4.dp, vertical = 5.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = label, tint = Color(0xFFF8FAFC), modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.height(2.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2E8F0), maxLines = 1)
  }
}
