package com.example.game.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ChallengeCatalog
import com.example.game.model.ChallengeSpec
import com.example.game.model.ControlType
import com.example.game.model.GameStrings
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSaveData
import com.example.game.model.StageCatalog
import com.example.game.model.UiStrings
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StuntCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class SettingsTab(val label: String, val icon: ImageVector) {
  GAME("Game", Icons.Rounded.Gamepad),
  SOUND("Sound", Icons.AutoMirrored.Rounded.VolumeUp),
  GRAPHICS("Graphics", Icons.Rounded.Monitor),
  CONTROLS("Controls", Icons.Rounded.SportsEsports),
  LANGUAGE("Language", Icons.Rounded.Language),
}

private fun SettingsTab.localizedLabel(strings: UiStrings): String =
  when (this) {
    SettingsTab.GAME -> strings.tabGame
    SettingsTab.SOUND -> strings.tabSound
    SettingsTab.GRAPHICS -> strings.tabGraphics
    SettingsTab.CONTROLS -> strings.tabControls
    SettingsTab.LANGUAGE -> strings.tabLanguage
  }

private val ModalNavyTop = Color(0xFF161F2E)
private val ModalNavyBody = Color(0xF20B1019)
private val ModalBlueBorder = Color(0xFF475569)
private val ModalGold = Color(0xFFF59E0B)
private val ModalRed = Color(0xFFB91C1C)
private val ModalGreen = Color(0xFF16A34A)
private val ModalBlueBtn = Color(0xFF283548)

@Composable
fun SettingsModalOverlay(
  saveData: PlayerSaveData,
  onSaveSettings: (
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    hapticsEnabled: Boolean,
    controlType: ControlType,
    graphicsQuality: GraphicsQuality,
    language: String,
  ) -> Unit,
  onRequestResetProgress: () -> Unit,
  onDismiss: () -> Unit,
  strings: UiStrings = GameStrings.english,
) {
  var activeTab by remember { mutableStateOf(SettingsTab.GAME) }
  var music by remember(saveData) { mutableStateOf(saveData.musicEnabled) }
  var sfx by remember(saveData) { mutableStateOf(saveData.sfxEnabled) }
  var vibration by remember(saveData) { mutableStateOf(saveData.hapticsEnabled) }
  var controlType by remember(saveData) { mutableStateOf(saveData.controlType) }
  var graphicsQuality by remember(saveData) { mutableStateOf(saveData.graphicsQuality) }
  var language by remember(saveData) { mutableStateOf(if (saveData.language.lowercase().contains("hind") || saveData.language.lowercase().contains("hing")) "Hinglish" else "English") }
  var showResetConfirm by remember { mutableStateOf(false) }
  val previewStrings = GameStrings.forLanguage(language)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xB8050A14))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ModalNavyBody,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(2.dp, ModalBlueBorder.copy(alpha = 0.85f)),
      modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.92f),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Brush.horizontalGradient(listOf(ModalNavyTop, Color(0xFF0E141F))))
              .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Text(previewStrings.settings, style = MaterialTheme.typography.headlineMedium, color = Color.White)
          }
          CloseRedSquareButton(onClick = onDismiss, testTag = "settings_close_button")
        }

        // Body: Left vertical tab menu + Right pane
        Row(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Left Tabs
          Column(
            modifier =
              Modifier.width(170.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xBB080C14))
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(12.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            for (tab in SettingsTab.entries) {
              val selected = activeTab == tab
              Row(
                modifier =
                  Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (selected) Brush.horizontalGradient(listOf(ModalGold, Color(0xFFD97706)))
                      else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { activeTab = tab }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = null,
                  tint = if (selected) ObsidianNight else Color(0xFF94A3B8),
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = tab.localizedLabel(previewStrings),
                  style = MaterialTheme.typography.titleMedium,
                  color = if (selected) ObsidianNight else Color.White,
                )
              }
            }
          }

          // Right Settings Detail Pane
          Column(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xBB0A0F18))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(12.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              when (activeTab) {
                SettingsTab.GAME -> {
                  SettingsStaticBadgeRow(label = previewStrings.gameModeLabel, value = previewStrings.endlessValue)
                  SettingsCycleRow(
                    label = previewStrings.controlTypeLabel,
                    value = controlType.label,
                    onPrev = {
                      controlType =
                        if (controlType == ControlType.BUTTONS) ControlType.TILT else ControlType.BUTTONS
                    },
                    onNext = {
                      controlType =
                        if (controlType == ControlType.BUTTONS) ControlType.TILT else ControlType.BUTTONS
                    },
                  )
                  SettingsCheckRow(label = previewStrings.musicLabel, checked = music, testTag = "settings_music_check") { music = it }
                  SettingsCheckRow(label = previewStrings.sfxLabel, checked = sfx, testTag = "settings_sfx_check") { sfx = it }
                  SettingsCheckRow(
                    label = previewStrings.vibrationLabel,
                    checked = vibration,
                    testTag = "lobby_haptics_toggle",
                  ) { vibration = it }
                  SettingsCycleRow(
                    label = previewStrings.graphicsQualityLabel,
                    value = graphicsQuality.label,
                    onPrev = {
                      val entries = GraphicsQuality.entries
                      graphicsQuality = entries[(graphicsQuality.ordinal - 1 + entries.size) % entries.size]
                    },
                    onNext = {
                      val entries = GraphicsQuality.entries
                      graphicsQuality = entries[(graphicsQuality.ordinal + 1) % entries.size]
                    },
                  )
                }
                SettingsTab.SOUND -> {
                  SettingsCheckRow(label = previewStrings.musicEngineLabel, checked = music, testTag = "settings_music_check") { music = it }
                  SettingsCheckRow(label = previewStrings.sfxDetailLabel, checked = sfx, testTag = "settings_sfx_check") { sfx = it }
                  SettingsCheckRow(label = previewStrings.vibrationDetailLabel, checked = vibration, testTag = "lobby_haptics_toggle") { vibration = it }
                }
                SettingsTab.GRAPHICS -> {
                  SettingsCycleRow(
                    label = previewStrings.graphicsQualityLabel,
                    value = graphicsQuality.label,
                    onPrev = {
                      val entries = GraphicsQuality.entries
                      graphicsQuality = entries[(graphicsQuality.ordinal - 1 + entries.size) % entries.size]
                    },
                    onNext = {
                      val entries = GraphicsQuality.entries
                      graphicsQuality = entries[(graphicsQuality.ordinal + 1) % entries.size]
                    },
                  )
                  Text(
                    text = previewStrings.graphicsHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
                SettingsTab.CONTROLS -> {
                  SettingsCycleRow(
                    label = previewStrings.controlTypeLabel,
                    value = controlType.label,
                    onPrev = {
                      controlType =
                        if (controlType == ControlType.BUTTONS) ControlType.TILT else ControlType.BUTTONS
                    },
                    onNext = {
                      controlType =
                        if (controlType == ControlType.BUTTONS) ControlType.TILT else ControlType.BUTTONS
                    },
                  )
                  Text(
                    text = if (controlType == ControlType.TILT) previewStrings.controlsHintTilt else previewStrings.controlsHintButtons,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
                SettingsTab.LANGUAGE -> {
                  SettingsCycleRow(
                    label = previewStrings.languageLabel,
                    value = language,
                    onPrev = { language = if (language == "English") "Hinglish" else "English" },
                    onNext = { language = if (language == "English") "Hinglish" else "English" },
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  OutlinedButton(
                    onClick = { showResetConfirm = true },
                    border = BorderStroke(1.2.dp, StuntCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("lobby_reset_button").height(48.dp),
                  ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = StuntCrimson)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(previewStrings.resetSaveProgress, color = StuntCrimson, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }

            // Bottom Action Row: Default | Save | Back
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = {
                  music = true
                  sfx = true
                  vibration = true
                  controlType = ControlType.BUTTONS
                  graphicsQuality = GraphicsQuality.HIGH
                  language = "English"
                },
                colors = ButtonDefaults.buttonColors(containerColor = ModalBlueBtn, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Text(previewStrings.defaultBtn, style = MaterialTheme.typography.titleMedium)
              }
              Button(
                onClick = {
                  onSaveSettings(music, sfx, vibration, controlType, graphicsQuality, language)
                  onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ModalGreen, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("settings_save_button").weight(1f).height(48.dp),
              ) {
                Text(previewStrings.saveBtn, style = MaterialTheme.typography.titleMedium)
              }
              Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ModalRed, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Text(previewStrings.backBtn, style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = CarbonPanel,
      title = { Text("Reset All Progress?", color = TextPrimary) },
      text = {
        Text(
          "This clears coins, gems, unlocked maps, bikes, upgrades, and challenges back to starting defaults.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showResetConfirm = false
            onRequestResetProgress()
            onDismiss()
          }
        ) { Text("RESET", color = StuntCrimson) }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("CANCEL", color = TextPrimary) }
      },
    )
  }
}

@Composable
fun MapSelectionModalOverlay(
  saveData: PlayerSaveData,
  onSelectOrUnlockStage: (String) -> Boolean,
  onPlaySelected: () -> Unit,
  onDismiss: () -> Unit,
  strings: UiStrings = GameStrings.english,
) {
  val allStages = StageCatalog.stages
  val equippedIdx = allStages.indexOfFirst { it.id == saveData.equippedStageId }.coerceAtLeast(0)
  var page by remember { mutableIntStateOf(equippedIdx / 4) }
  var focusedStageId by remember { mutableStateOf(saveData.equippedStageId) }
  val totalPages = ((allStages.size + 3) / 4).coerceAtLeast(1)
  val pageStages = allStages.drop(page * 4).take(4)
  val focusedStage = StageCatalog.findStage(focusedStageId)
  val focusedUnlocked = focusedStage.id in saveData.unlockedStageIds
  val canAfford = saveData.coins >= focusedStage.unlockCost

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xB8050A14))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ModalNavyBody,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.5.dp, ModalBlueBorder),
      modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.92f),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Brush.horizontalGradient(listOf(ModalNavyTop, Color(0xFF0E141F))))
              .padding(horizontal = 16.dp, vertical = 9.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(26.dp))
            Text(strings.mapSelectionTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Surface(color = Color(0x88080C14), shape = RoundedCornerShape(8.dp)) {
              Text(
                text = "Page ${page + 1}/$totalPages • ${allStages.size} Maps",
                style = MaterialTheme.typography.labelSmall,
                color = ModalGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WalletPill(icon = Icons.Rounded.MonetizationOn, value = "${saveData.coins}", iconTint = CoinGold)
            CloseRedSquareButton(onClick = onDismiss, testTag = "maps_close_button")
          }
        }

        // 4 Map Cards Row
        Row(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          for (stage in pageStages) {
            val selected = stage.id == focusedStageId
            val unlocked = stage.id in saveData.unlockedStageIds
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color(0xFF0C121C),
              border =
                BorderStroke(
                  width = if (selected) 2.8.dp else 1.2.dp,
                  color = if (selected) ModalGold else Color(0xFF475569),
                ),
              modifier =
                Modifier.testTag("stage_card_${stage.id}")
                  .weight(1f)
                  .fillMaxHeight()
                  .clickable { focusedStageId = stage.id },
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                MapSceneArtwork(stage = stage, modifier = Modifier.fillMaxSize())

                // Top dark readability scrim + Title
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .align(Alignment.TopCenter)
                      .background(Brush.verticalGradient(listOf(Color(0xCC061024), Color.Transparent)))
                      .padding(horizontal = 8.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = stage.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                // Lock or Equipped pill in center-bottom
                if (!unlocked) {
                  Surface(
                    color = Color(0xCC0B101B),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CoinGold),
                    modifier = Modifier.align(Alignment.Center),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = CoinGold, modifier = Modifier.size(16.dp))
                      Text("${stage.unlockCost}", style = MaterialTheme.typography.labelLarge, color = CoinGold)
                    }
                  }
                } else if (stage.id == saveData.equippedStageId) {
                  Surface(
                    color = EmeraldGo,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp),
                  ) {
                    Icon(
                      Icons.Rounded.Check,
                      contentDescription = "Equipped",
                      tint = ObsidianNight,
                      modifier = Modifier.padding(3.dp),
                    )
                  }
                }

                // Bottom 5-Star Difficulty Row
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .align(Alignment.BottomCenter)
                      .background(Color(0xCC081329))
                      .padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (star in 1..5) {
                      Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (star <= stage.difficultyStars) ModalGold else Color(0x55CBD5E1),
                        modifier = Modifier.size(17.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Bottom Controls: < Arrow | ► Select CTA | > Arrow
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BlueNavArrowButton(
            isLeft = true,
            onClick = { page = (page - 1 + totalPages) % totalPages },
            testTag = "maps_prev_page",
          )

          Button(
            onClick = {
              if (focusedUnlocked) {
                onSelectOrUnlockStage(focusedStage.id)
                onPlaySelected()
              } else if (canAfford && onSelectOrUnlockStage(focusedStage.id)) {
                onDismiss()
              }
            },
            enabled = focusedUnlocked || canAfford,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ModalGold,
                contentColor = ObsidianNight,
                disabledContainerColor = Color(0xFF475569),
                disabledContentColor = Color(0xFFCBD5E1),
              ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 8.dp),
            modifier = Modifier.testTag("map_select_confirm_button").height(48.dp),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                when {
                  focusedUnlocked -> strings.selectAndRide
                  canAfford -> "${strings.unlockPrefix} ${focusedStage.unlockCost}"
                  else -> "${strings.needPrefix} ${focusedStage.unlockCost} ${strings.coinsSuffix}"
                },
              style = MaterialTheme.typography.titleLarge,
            )
          }

          BlueNavArrowButton(
            isLeft = false,
            onClick = { page = (page + 1) % totalPages },
            testTag = "maps_next_page",
          )
        }
      }
    }
  }
}

@Composable
fun LobbyQuickModalOverlay(
  title: String,
  icon: ImageVector,
  onDismiss: () -> Unit,
  strings: UiStrings = GameStrings.english,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xB8050A14))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ModalNavyBody,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(2.dp, ModalBlueBorder),
      modifier = Modifier.fillMaxWidth(0.86f).fillMaxHeight(0.86f),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Brush.horizontalGradient(listOf(ModalNavyTop, Color(0xFF0E141F))))
              .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = ModalGold, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
          }
          CloseRedSquareButton(onClick = onDismiss, testTag = "quick_modal_close")
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
          content()
        }
      }
    }
  }
}

@Composable
fun ProfileModalBody(saveData: PlayerSaveData) {
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier.size(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))))
            .border(2.dp, ModalGold, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
      }
      Column {
        Text(saveData.playerName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("Rider Level ${saveData.playerLevel}", style = MaterialTheme.typography.titleMedium, color = ModalGold)
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      StatTile("BEST DISTANCE", "${saveData.bestDistanceMeters} m", ApexOrange, Modifier.weight(1f))
      StatTile("BEST SCORE", "${saveData.bestScore}", NitroCyan, Modifier.weight(1f))
      StatTile("MAPS UNLOCKED", "${saveData.unlockedStageIds.size}/${StageCatalog.stages.size}", EmeraldGo, Modifier.weight(1f))
      StatTile("MISSIONS", "${saveData.completedChallengeIds.size}/${ChallengeCatalog.challenges.size}", CoinGold, Modifier.weight(1f))
    }

    Text(
      text = "Keep riding hills and completing map missions to level up your rider rank.",
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )
  }
}

@Composable
fun ShopModalBody(
  saveData: PlayerSaveData,
  onExchangeGems: (gemCost: Int, coinGain: Int) -> Unit,
  onOpenGarage: () -> Unit,
  strings: UiStrings = GameStrings.english,
  inGarage: Boolean = false,
) {
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = if (inGarage) "Exchange Gems for Coins to unlock bikes & upgrades right here" else "Exchange Gems for Coins or jump to Garage for Bike Liveries & Tuning",
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ShopPackCard(title = "Coin Pouch", coins = 250, gemCost = 10, canAfford = saveData.gems >= 10, modifier = Modifier.weight(1f)) {
        onExchangeGems(10, 250)
      }
      ShopPackCard(title = "Rally Crate", coins = 700, gemCost = 25, canAfford = saveData.gems >= 25, modifier = Modifier.weight(1f)) {
        onExchangeGems(25, 700)
      }
      ShopPackCard(title = "Pro Vault", coins = 1600, gemCost = 50, canAfford = saveData.gems >= 50, modifier = Modifier.weight(1f)) {
        onExchangeGems(50, 1600)
      }
    }
    Button(
      onClick = onOpenGarage,
      colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = ObsidianNight),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
      Icon(if (inGarage) Icons.Rounded.Check else Icons.Rounded.ShoppingCart, contentDescription = null)
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (inGarage) strings.backBtn.uppercase() else strings.browseBikesBtn,
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
fun DailyRewardsModalBody(
  saveData: PlayerSaveData,
  onClaimDay: (coins: Int, gems: Int) -> Unit,
) {
  val rewards = listOf(100 to 5, 180 to 10, 260 to 15, 380 to 20, 600 to 35)
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
    Text("Claim daily rider bonuses to unlock bikes and maps faster!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      rewards.forEachIndexed { idx, (c, g) ->
        val claimed = idx < saveData.dailyRewardClaimedDay
        val isNext = idx == saveData.dailyRewardClaimedDay
        Surface(
          color = if (isNext) Color(0xFF1E3A8A) else Color(0xEE101724),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(if (isNext) 2.dp else 1.dp, if (isNext) ModalGold else if (claimed) EmeraldGo else Color(0x33FFFFFF)),
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text("Day ${idx + 1}", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text("+$c Coins", style = MaterialTheme.typography.labelSmall, color = CoinGold)
            Text("+$g Gems", style = MaterialTheme.typography.labelSmall, color = NitroCyan)
            if (claimed) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = EmeraldGo, modifier = Modifier.size(20.dp))
            } else if (isNext) {
              Button(
                onClick = { onClaimDay(c, g) },
                colors = ButtonDefaults.buttonColors(containerColor = ModalGold, contentColor = ObsidianNight),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.height(48.dp),
              ) { Text("CLAIM", style = MaterialTheme.typography.labelSmall) }
            }
          }
        }
      }
    }
    Text(
      text = if (saveData.dailyRewardClaimedDay >= 5) "All 5 daily rewards claimed!" else "Tap CLAIM on your active day to collect Coins & Gems.",
      style = MaterialTheme.typography.bodyMedium,
      color = EmeraldGo,
    )
  }
}

@Composable
fun AchievementsModalBody(saveData: PlayerSaveData) {
  val items = listOf(
    Triple("Rookie Climber", "Ride 200m in a single run", saveData.bestDistanceMeters >= 200),
    Triple("Trail Explorer", "Unlock at least 2 maps", saveData.unlockedStageIds.size >= 2),
    Triple("Garage Collector", "Unlock at least 2 bikes", saveData.unlockedBikeIds.size >= 2),
    Triple("Hill Master", "Complete any map mission", saveData.completedChallengeIds.isNotEmpty()),
  )
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    for ((title, desc, done) in items) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xAA0A1730))
            .border(1.dp, if (done) EmeraldGo else Color(0x28FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = if (done) EmeraldGo else Color(0x66FFFFFF),
          )
          Text(if (done) "DONE" else "LOCKED", style = MaterialTheme.typography.labelLarge, color = if (done) EmeraldGo else TextSecondary)
        }
      }
    }
  }
}

@Composable
fun MissionsModalBody(
  saveData: PlayerSaveData,
  onStartChallenge: (ChallengeSpec) -> Unit,
  onOpenMaps: () -> Unit,
  strings: UiStrings = GameStrings.english,
) {
  LazyRow(
    modifier = Modifier.fillMaxSize(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    items(ChallengeCatalog.challenges, key = { it.id }) { ch ->
      val stage = StageCatalog.findStage(ch.stageId)
      val unlocked = ch.stageId in saveData.unlockedStageIds
      val completed = ch.id in saveData.completedChallengeIds
      Surface(
        color = Color(0xEE101724),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, if (completed) EmeraldGo else stage.accentColor.copy(alpha = 0.7f)),
        modifier = Modifier.width(210.dp).fillMaxHeight(),
      ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(stage.name, style = MaterialTheme.typography.labelSmall, color = stage.accentColor)
              if (completed) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = EmeraldGo, modifier = Modifier.size(16.dp))
              }
            }
            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(ch.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("Target: ${ch.targetMeters}m • +${ch.rewardCoins} ${strings.coinsSuffix}", style = MaterialTheme.typography.labelMedium, color = CoinGold)
          }
          Button(
            onClick = { if (unlocked) onStartChallenge(ch) else onOpenMaps() },
            colors = ButtonDefaults.buttonColors(containerColor = if (unlocked) ModalGold else Color(0xFF334155), contentColor = if (unlocked) ObsidianNight else Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text(
              text = if (!unlocked) strings.unlockMapBtn else if (completed) strings.replayBtn else strings.startBtn,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ShopPackCard(
  title: String,
  coins: Int,
  gemCost: Int,
  canAfford: Boolean,
  modifier: Modifier = Modifier,
  onBuy: () -> Unit,
) {
  Surface(
    color = Color(0xEE101724),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.55f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CoinGold, modifier = Modifier.size(28.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
      Text("+$coins Coins", style = MaterialTheme.typography.labelLarge, color = CoinGold)
      Button(
        onClick = onBuy,
        enabled = canAfford,
        colors = ButtonDefaults.buttonColors(containerColor = ModalBlueBtn, contentColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("$gemCost Gems", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xEE101724))
        .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        .padding(10.dp)
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Text(value, style = MaterialTheme.typography.titleLarge, color = color)
  }
}

@Composable
private fun SettingsStaticBadgeRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
    Box(
      modifier =
        Modifier.width(126.dp)
          .height(40.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(Color(0xFF151E2C))
          .border(1.dp, Color(0xFF475569), RoundedCornerShape(8.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Text(value, style = MaterialTheme.typography.labelLarge, color = ModalGold)
    }
  }
}

@Composable
private fun SettingsCycleRow(
  label: String,
  value: String,
  onPrev: () -> Unit,
  onNext: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      BlueNavArrowButton(isLeft = true, onClick = onPrev)
      Box(
        modifier =
          Modifier.width(126.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF151E2C))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(value, style = MaterialTheme.typography.labelLarge, color = Color.White)
      }
      BlueNavArrowButton(isLeft = false, onClick = onNext)
    }
  }
}

@Composable
private fun SettingsCheckRow(
  label: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.testTag(testTag)
        .fillMaxWidth()
        .height(48.dp)
        .clickable { onCheckedChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier.size(28.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (checked) ModalGold else Color(0xFF151E2C))
          .border(1.5.dp, if (checked) Color.White else Color(0xFF64748B), RoundedCornerShape(6.dp)),
      contentAlignment = Alignment.Center,
    ) {
      if (checked) {
        Icon(Icons.Rounded.Check, contentDescription = label, tint = ObsidianNight, modifier = Modifier.size(20.dp))
      }
    }
    Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
  }
}

@Composable
fun CloseRedSquareButton(onClick: () -> Unit, testTag: String) {
  Box(
    modifier =
      Modifier.testTag(testTag)
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .padding(4.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(ModalRed)
        .border(1.2.dp, Color(0xFFFCA5A5).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(24.dp))
  }
}

@Composable
fun BlueNavArrowButton(isLeft: Boolean, onClick: () -> Unit, testTag: String? = null) {
  Box(
    modifier =
      Modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .padding(4.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF283447), Color(0xFF131B26))))
        .border(1.2.dp, Color(0xFF64748B), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector =
        if (isLeft) Icons.AutoMirrored.Rounded.KeyboardArrowLeft
        else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = if (isLeft) "Previous" else "Next",
      tint = Color.White,
      modifier = Modifier.size(26.dp),
    )
  }
}

@Composable
fun WalletPill(
  icon: ImageVector,
  value: String,
  iconTint: Color,
  showPlus: Boolean = false,
  onClick: (() -> Unit)? = null,
  testTag: String? = null,
) {
  Row(
    modifier =
      Modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .height(48.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0xDC0C121C))
        .border(1.2.dp, Color(0xFF475569), RoundedCornerShape(24.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
      color = Color.White,
    )
    if (showPlus) {
      Box(
        modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF334155)),
        contentAlignment = Alignment.Center,
      ) {
        Text("+", style = MaterialTheme.typography.labelMedium, color = Color.White)
      }
    }
  }
}
