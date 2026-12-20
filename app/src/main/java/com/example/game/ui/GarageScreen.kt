package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.BikeCatalog
import com.example.game.model.BikeUpgrades
import com.example.game.model.GameStrings
import com.example.game.model.PlayerSaveData
import com.example.game.model.UiStrings
import com.example.game.model.UpgradeStat
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StuntCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GarageScreen(
  saveData: PlayerSaveData,
  onSelectOrUnlockBike: (String) -> Boolean,
  onSelectLivery: (String) -> Unit,
  onUpgradeStat: (String, UpgradeStat) -> Boolean,
  onResetProgress: () -> Unit,
  onBackClick: () -> Unit,
  onRaceClick: () -> Unit,
  onExchangeGemsForCoins: (gemCost: Int, coinGain: Int) -> Boolean = { _, _ -> false },
  onUpgradeFx: () -> Unit = {},
  onUnlockFx: () -> Unit = {},
  onRevFx: () -> Unit = {},
  strings: UiStrings = GameStrings.english,
  modifier: Modifier = Modifier,
) {
  var previewBikeId by remember { mutableStateOf(saveData.equippedBikeId) }
  var selectedStat by remember { mutableStateOf(UpgradeStat.ENGINE) }
  var showResetConfirm by remember { mutableStateOf(false) }
  var showShopModal by remember { mutableStateOf(false) }
  var fxLabel by remember { mutableStateOf<String?>(null) }
  var fxColor by remember { mutableStateOf(EmeraldGo) }
  var fxSeed by remember { mutableIntStateOf(0) }
  var toastMessage by remember { mutableStateOf<String?>(null) }

  val fxBurst = remember { Animatable(1f) }
  val revBoost = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()

  fun triggerFx(label: String, accent: Color, isUnlock: Boolean = false) {
    fxLabel = label
    fxColor = accent
    fxSeed++
    if (isUnlock) onUnlockFx() else onUpgradeFx()
    scope.launch {
      fxBurst.snapTo(0f)
      fxBurst.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }
    scope.launch {
      revBoost.snapTo(1f)
      revBoost.animateTo(0f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
    }
  }

  fun triggerRev() {
    onRevFx()
    scope.launch {
      revBoost.snapTo(0.85f)
      revBoost.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
    }
  }

  LaunchedEffect(fxSeed) {
    if (fxSeed > 0 && fxLabel != null) {
      delay(1300L)
      fxLabel = null
    }
  }

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2200L)
      toastMessage = null
    }
  }

  BackHandler(enabled = showShopModal) { showShopModal = false }

  val previewBike = BikeCatalog.findBike(previewBikeId)
  val isUnlocked = previewBike.id in saveData.unlockedBikeIds
  val isEquipped = previewBike.id == saveData.equippedBikeId
  val livery = BikeCatalog.findLivery(saveData.equippedLiveryId)
  val upgrades = saveData.upgradesFor(previewBike.id)

  val infinite = rememberInfiniteTransition(label = "garageIdle")
  val idlePhase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 6.28318f,
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "idlePhase",
    )

  Box(modifier = modifier.fillMaxSize().background(Color(0xFF090D14))) {
    // Photorealistic Factory Paddock Garage Background
    Image(
      painter = painterResource(id = R.drawable.img_garage_workshop_1797744674023),
      contentDescription = "Motocross Paddock Workshop",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    // Subtle dark readability vignette on right & bottom edges
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.horizontalGradient(
              0f to Color(0x2806090F),
              0.52f to Color.Transparent,
              1f to Color(0xAA06090F),
            )
          )
    )

    // Live Animated Bike & Armored Rider positioned directly on the brushed steel turntable podium
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (w <= 0f || h <= 0f) return@Canvas

      val podiumCenterX = w * 0.42f
      val podiumCenterY = h * 0.68f
      val bikeScale = (h / 185f).coerceIn(1.30f, 2.20f)
      val revAmt = revBoost.value
      val burstT = fxBurst.value
      val bounce = sin(idlePhase) * 1.6f - sin(revAmt * Math.PI).toFloat() * 14f

      // Realistic soft shadow cast on the steel turntable beneath tires
      drawOval(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xAA000000), Color(0x44000000), Color.Transparent),
            center = Offset(podiumCenterX, podiumCenterY + 6f),
            radius = w * 0.16f,
          ),
        topLeft = Offset(podiumCenterX - w * 0.14f, podiumCenterY - 6f),
        size = Size(w * 0.28f, 22f),
      )

      // Animated upgrade/unlock radial shockwave ring behind the bike
      if (burstT < 0.99f) {
        val ringAlpha = (1f - burstT).coerceIn(0f, 1f)
        val ringRadius = (56f + burstT * 175f)
        drawCircle(
          color = fxColor.copy(alpha = ringAlpha * 0.32f),
          radius = ringRadius * 0.85f,
          center = Offset(podiumCenterX, podiumCenterY - 64f),
        )
        drawCircle(
          color = fxColor.copy(alpha = ringAlpha * 0.95f),
          radius = ringRadius,
          center = Offset(podiumCenterX, podiumCenterY - 64f),
          style = Stroke(width = (10f * ringAlpha).coerceAtLeast(1.5f)),
        )
      }

      drawBikeAndRider(
        centerX = podiumCenterX,
        centerY = podiumCenterY - previewBike.wheelRadius * bikeScale * 0.66f - previewBike.chassisHeight * 0.45f + bounce,
        angleRad = -0.04f + sin(idlePhase * 0.5f) * 0.015f - revAmt * 0.09f,
        wheelSpinRad = idlePhase * 1.3f + revAmt * 6f,
        rearCompression = (0.14f + 0.05f * sin(idlePhase) + revAmt * 0.28f).coerceIn(0f, 1f),
        frontCompression = (0.12f - revAmt * 0.08f).coerceIn(0.02f, 1f),
        spec = previewBike,
        livery = livery,
        isBoosting = revAmt > 0.25f,
        scaleFactor = bikeScale,
      )

      // Upgrade/unlock metallic spark burst radiating outward around bike
      if (burstT < 0.99f) {
        val sparkAlpha = (1f - burstT).coerceIn(0f, 1f)
        val sparkCount = 16
        for (i in 0 until sparkCount) {
          val ang = (i.toFloat() / sparkCount) * 6.28318f + (fxSeed * 0.37f)
          val dist = 36f + burstT * (115f + (i % 3) * 32f)
          val sx = podiumCenterX + cos(ang) * dist
          val sy = (podiumCenterY - 66f) + sin(ang) * dist * 0.72f
          val color = if (i % 2 == 0) fxColor else Color(0xFFFDE68A)
          drawCircle(
            color = color.copy(alpha = sparkAlpha),
            radius = (5.5f * sparkAlpha + 1.5f),
            center = Offset(sx, sy),
          )
        }
      }
    }

    // Invisible tap target over turntable bike so tapping revs the engine!
    Box(
      modifier =
        Modifier.fillMaxWidth(0.55f)
          .fillMaxHeight(0.62f)
          .align(Alignment.CenterStart)
          .padding(top = 60.dp)
          .clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = { triggerRev() },
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // TOP HEADER BAR: Gunmetal Back + Garage | Wallet Coins & Gems + Reset
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Box(
            modifier =
              Modifier.testTag("garage_back_button")
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF283447), Color(0xFF131B26))))
                .border(1.2.dp, Color(0xFF64748B), RoundedCornerShape(12.dp))
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(26.dp))
          }
          Text(
            text = strings.garage,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          WalletPill(
            icon = Icons.Rounded.MonetizationOn,
            value = "${saveData.coins}",
            iconTint = CoinGold,
            showPlus = true,
            onClick = { showShopModal = true },
            testTag = "garage_coins_pill",
          )
          WalletPill(
            icon = Icons.Rounded.Diamond,
            value = "${saveData.gems}",
            iconTint = NitroCyan,
            showPlus = true,
            onClick = { showShopModal = true },
            testTag = "garage_gems_pill",
          )
          OutlinedButton(
            onClick = { showResetConfirm = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, StuntCrimson.copy(alpha = 0.75f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("garage_reset_button").height(48.dp),
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = "Reset progress", tint = StuntCrimson, modifier = Modifier.size(18.dp))
          }
        }
      }

      // MIDDLE SECTION: Left Turntable Livery Strip + Right Stats/Upgrade Card
      Row(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        // Left bottom overlay over turntable: Bike Name + Paint Swatches
        Row(
          modifier =
            Modifier.weight(0.58f)
              .padding(bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(previewBike.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(14.dp))
                  .background(Color(0xCC0D131D))
                  .border(1.dp, Color(0x5564748B), RoundedCornerShape(14.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              for (liv in BikeCatalog.liveries) {
                val selected = liv.id == livery.id
                Box(
                  modifier =
                    Modifier.testTag("livery_${liv.id}")
                      .minimumInteractiveComponentSize()
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(liv.primaryColor)
                      .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color(0x55FFFFFF), CircleShape)
                      .clickable { onSelectLivery(liv.id) }
                )
              }
            }
          }
        }

        // RIGHT FLOATING CARBON TELEMETRY PANEL (Speed, Control, Balance, Nitro + Upgrade CTA)
        Surface(
          color = Color(0xDC0C121C),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, Color(0xFF475569)),
          modifier = Modifier.weight(0.42f).fillMaxHeight(),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              GarageMockStatRow(
                icon = Icons.Rounded.Speed,
                label = strings.statSpeed,
                stat = UpgradeStat.ENGINE,
                level = upgrades.engineLevel,
                selected = selectedStat == UpgradeStat.ENGINE,
                testTag = "upgrade_engine",
                canUpgrade = isUnlocked && upgrades.engineLevel < BikeUpgrades.MAX_UPGRADE_LEVEL && saveData.coins >= BikeCatalog.upgradeCost(upgrades.engineLevel),
                onSelect = { selectedStat = UpgradeStat.ENGINE },
                onQuickUpgrade = {
                  if (onUpgradeStat(previewBike.id, UpgradeStat.ENGINE)) {
                    triggerFx("${strings.upgradedToastPrefix}! ${strings.statSpeed.uppercase()} LV.${upgrades.engineLevel + 1}", NitroCyan)
                  }
                },
              )
              GarageMockStatRow(
                icon = Icons.Rounded.SportsEsports,
                label = strings.statControl,
                stat = UpgradeStat.GRIP,
                level = upgrades.gripLevel,
                selected = selectedStat == UpgradeStat.GRIP,
                testTag = "upgrade_grip",
                canUpgrade = isUnlocked && upgrades.gripLevel < BikeUpgrades.MAX_UPGRADE_LEVEL && saveData.coins >= BikeCatalog.upgradeCost(upgrades.gripLevel),
                onSelect = { selectedStat = UpgradeStat.GRIP },
                onQuickUpgrade = {
                  if (onUpgradeStat(previewBike.id, UpgradeStat.GRIP)) {
                    triggerFx("${strings.upgradedToastPrefix}! ${strings.statControl.uppercase()} LV.${upgrades.gripLevel + 1}", NitroCyan)
                  }
                },
              )
              GarageMockStatRow(
                icon = Icons.Rounded.Balance,
                label = strings.statBalance,
                stat = UpgradeStat.SUSPENSION,
                level = upgrades.suspensionLevel,
                selected = selectedStat == UpgradeStat.SUSPENSION,
                testTag = "upgrade_suspension",
                canUpgrade = isUnlocked && upgrades.suspensionLevel < BikeUpgrades.MAX_UPGRADE_LEVEL && saveData.coins >= BikeCatalog.upgradeCost(upgrades.suspensionLevel),
                onSelect = { selectedStat = UpgradeStat.SUSPENSION },
                onQuickUpgrade = {
                  if (onUpgradeStat(previewBike.id, UpgradeStat.SUSPENSION)) {
                    triggerFx("${strings.upgradedToastPrefix}! ${strings.statBalance.uppercase()} LV.${upgrades.suspensionLevel + 1}", NitroCyan)
                  }
                },
              )
              GarageMockStatRow(
                icon = Icons.Rounded.Bolt,
                label = strings.statNitro,
                stat = UpgradeStat.NITRO,
                level = upgrades.nitroLevel,
                selected = selectedStat == UpgradeStat.NITRO,
                testTag = "upgrade_nitro",
                canUpgrade = isUnlocked && upgrades.nitroLevel < BikeUpgrades.MAX_UPGRADE_LEVEL && saveData.coins >= BikeCatalog.upgradeCost(upgrades.nitroLevel),
                onSelect = { selectedStat = UpgradeStat.NITRO },
                onQuickUpgrade = {
                  if (onUpgradeStat(previewBike.id, UpgradeStat.NITRO)) {
                    triggerFx("${strings.upgradedToastPrefix}! ${strings.statNitro.uppercase()} LV.${upgrades.nitroLevel + 1}", EmeraldGo)
                  }
                },
              )
            }

            // Bottom Primary Green Upgrade / Unlock + Ride Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (!isUnlocked) {
                val canAffordBike = saveData.coins >= previewBike.unlockCost
                Button(
                  onClick = {
                    if (onSelectOrUnlockBike(previewBike.id)) {
                      triggerFx("${strings.unlockedToastPrefix}! ${previewBike.name}", CoinGold, isUnlock = true)
                    }
                  },
                  enabled = canAffordBike,
                  colors = ButtonDefaults.buttonColors(containerColor = CoinGold, contentColor = ObsidianNight),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("garage_action_button").weight(1f).height(48.dp),
                ) {
                  Text("${strings.unlockPrefix} ${previewBike.unlockCost}", style = MaterialTheme.typography.labelLarge)
                }
              } else {
                val selLevel = upgrades.levelFor(selectedStat)
                val isMax = selLevel >= BikeUpgrades.MAX_UPGRADE_LEVEL
                val cost = BikeCatalog.upgradeCost(selLevel)
                val canUp = !isMax && saveData.coins >= cost
                val selLabel =
                  when (selectedStat) {
                    UpgradeStat.ENGINE -> strings.statSpeed
                    UpgradeStat.GRIP -> strings.statControl
                    UpgradeStat.SUSPENSION -> strings.statBalance
                    UpgradeStat.NITRO -> strings.statNitro
                  }
                Button(
                  onClick = {
                    if (!isEquipped) {
                      onSelectOrUnlockBike(previewBike.id)
                      triggerRev()
                    }
                    if (canUp && onUpgradeStat(previewBike.id, selectedStat)) {
                      triggerFx("${strings.upgradedToastPrefix}! ${selLabel.uppercase()} LV.${selLevel + 1}", EmeraldGo)
                    }
                  },
                  enabled = !isEquipped || canUp,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = if (isEquipped) Color(0xFF22C55E) else NitroCyan,
                      contentColor = if (isEquipped) Color.White else ObsidianNight,
                      disabledContainerColor = Color(0xFF334155),
                    ),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier.testTag("garage_action_button").weight(1f).height(48.dp),
                ) {
                  Text(
                    text =
                      when {
                        !isEquipped -> strings.equipBike
                        isMax -> strings.maxed
                        else -> "${strings.upgradePrefix}  $cost"
                      },
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }

              Button(
                onClick = {
                  if (isUnlocked && !isEquipped) onSelectOrUnlockBike(previewBike.id)
                  onRaceClick()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = ObsidianNight),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.testTag("garage_race_button").height(48.dp),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = strings.rideNow, modifier = Modifier.size(22.dp))
              }
            }
          }
        }
      }

      // BOTTOM CAROUSEL: < | 4 Bike Thumbnail Cards | >
      Row(
        modifier = Modifier.fillMaxWidth().height(72.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BlueNavArrowButton(
          isLeft = true,
          onClick = {
            val idx = BikeCatalog.bikes.indexOfFirst { it.id == previewBikeId }.coerceAtLeast(0)
            val prev = BikeCatalog.bikes[(idx - 1 + BikeCatalog.bikes.size) % BikeCatalog.bikes.size]
            previewBikeId = prev.id
            if (prev.id in saveData.unlockedBikeIds) onSelectOrUnlockBike(prev.id)
          },
          testTag = "garage_prev_bike",
        )

        Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          for (bike in BikeCatalog.bikes) {
            val unlocked = bike.id in saveData.unlockedBikeIds
            val equipped = bike.id == saveData.equippedBikeId
            val selected = bike.id == previewBike.id
            Surface(
              color = Color(0xE00C121C),
              shape = RoundedCornerShape(12.dp),
              border =
                BorderStroke(
                  width = if (selected) 2.2.dp else 1.dp,
                  color = if (selected) Color(0xFFF59E0B) else Color(0xFF475569),
                ),
              modifier =
                Modifier.testTag("bike_card_${bike.id}")
                  .weight(1f)
                  .fillMaxHeight()
                  .clickable {
                    previewBikeId = bike.id
                    if (unlocked) onSelectOrUnlockBike(bike.id)
                  },
            ) {
              Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawBikeAndRider(
                    centerX = size.width * 0.48f,
                    centerY = size.height * 0.54f,
                    angleRad = -0.05f,
                    wheelSpinRad = 0f,
                    rearCompression = 0.1f,
                    frontCompression = 0.1f,
                    spec = bike,
                    livery = livery,
                    isBoosting = false,
                    scaleFactor = 0.52f,
                  )
                }
                Text(
                  text = bike.category.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                  color = Color(0xFF93C5FD),
                  modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
                )
                if (equipped) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(EmeraldGo),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Equipped", tint = ObsidianNight, modifier = Modifier.size(14.dp))
                  }
                } else if (!unlocked) {
                  Row(
                    modifier =
                      Modifier.align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC0B101B))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = CoinGold, modifier = Modifier.size(11.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("${bike.unlockCost}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = CoinGold)
                  }
                }
              }
            }
          }
        }

        BlueNavArrowButton(
          isLeft = false,
          onClick = {
            val idx = BikeCatalog.bikes.indexOfFirst { it.id == previewBikeId }.coerceAtLeast(0)
            val next = BikeCatalog.bikes[(idx + 1) % BikeCatalog.bikes.size]
            previewBikeId = next.id
            if (next.id in saveData.unlockedBikeIds) onSelectOrUnlockBike(next.id)
          },
          testTag = "garage_next_bike",
        )
      }
    }

    // Floating Upgrade / Unlock celebration badge over turntable
    AnimatedVisibility(
      visible = fxLabel != null,
      enter = fadeIn() + scaleIn(initialScale = 0.72f),
      exit = fadeOut() + scaleOut(targetScale = 1.08f),
      modifier = Modifier.align(Alignment.TopStart).padding(start = 110.dp, top = 74.dp),
    ) {
      Surface(
        color = Color(0xEE0B1220),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, fxColor),
      ) {
        Text(
          text = fxLabel.orEmpty(),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
          color = fxColor,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    // Transient Toast banner (e.g., coins purchased from in-garage shop)
    AnimatedVisibility(
      visible = toastMessage != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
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

    if (showShopModal) {
      LobbyQuickModalOverlay(
        title = strings.shop,
        icon = Icons.Rounded.ShoppingCart,
        strings = strings,
        onDismiss = { showShopModal = false },
      ) {
        ShopModalBody(
          saveData = saveData,
          strings = strings,
          onExchangeGems = { gemCost, coinGain ->
            if (onExchangeGemsForCoins(gemCost, coinGain)) {
              onUpgradeFx()
              toastMessage = "+$coinGain ${strings.coinsSuffix}!"
            }
          },
          onOpenGarage = { showShopModal = false },
          inGarage = true,
        )
      }
    }

    if (showResetConfirm) {
      AlertDialog(
        onDismissRequest = { showResetConfirm = false },
        containerColor = CarbonPanel,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Reset All Progress?", style = MaterialTheme.typography.titleLarge) },
        text = {
          Text(
            "This safely clears your unlocked bikes, upgrades, coins, gems, and best records back to default.",
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          Button(
            onClick = {
              showResetConfirm = false
              onResetProgress()
              previewBikeId = "trailblazer"
            },
            colors = ButtonDefaults.buttonColors(containerColor = StuntCrimson),
            modifier = Modifier.testTag("confirm_reset_button"),
          ) { Text("RESET SAVE") }
        },
        dismissButton = {
          TextButton(onClick = { showResetConfirm = false }) { Text("CANCEL", color = TextPrimary) }
        },
      )
    }
  }
}

@Composable
private fun GarageMockStatRow(
  icon: ImageVector,
  label: String,
  stat: UpgradeStat,
  level: Int,
  selected: Boolean,
  testTag: String,
  canUpgrade: Boolean,
  onSelect: () -> Unit,
  onQuickUpgrade: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(34.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) Color(0x44334155) else Color(0x55090D14))
        .border(1.dp, if (selected) Color(0xFF38BDF8) else Color(0x2294A3B8), RoundedCornerShape(8.dp))
        .clickable(onClick = onSelect)
        .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(icon, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
      modifier = Modifier.width(62.dp),
    )
    Box(
      modifier =
        Modifier.weight(1f)
          .height(9.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(Color(0xFF1E293B))
    ) {
      val fillFrac = (level.toFloat() / BikeUpgrades.MAX_UPGRADE_LEVEL.toFloat()).coerceIn(0.15f, 1f)
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fillFrac)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF22D3EE))))
      )
    }
    Box(
      modifier =
        Modifier.testTag(testTag)
          .minimumInteractiveComponentSize()
          .size(24.dp)
          .clip(CircleShape)
          .background(if (canUpgrade) EmeraldGo else Color(0xFF334155))
          .clickable(enabled = canUpgrade) {
            onSelect()
            onQuickUpgrade()
          },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = if (level >= BikeUpgrades.MAX_UPGRADE_LEVEL) "M" else "+",
        style = MaterialTheme.typography.labelSmall,
        color = if (canUpgrade) ObsidianNight else TextSecondary,
      )
    }
  }
}
