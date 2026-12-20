package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.example.game.audio.HapticFeedbackHelper
import com.example.game.audio.SynthAudioEngine
import com.example.game.data.GameStorageRepository
import com.example.game.input.TiltControlController
import com.example.game.model.BikeCatalog
import com.example.game.model.ChallengeCatalog
import com.example.game.model.ChallengeSpec
import com.example.game.model.ComputedBikeStats
import com.example.game.model.ControlType
import com.example.game.model.GameStrings
import com.example.game.model.StageCatalog
import com.example.game.physics.LiveInputState
import com.example.game.physics.RunHudSnapshot
import com.example.game.physics.StuntBikeEngine
import com.example.game.ui.GameCanvas
import com.example.game.ui.GameHudAndControls
import com.example.game.ui.GameOverOverlay
import com.example.game.ui.GarageScreen
import com.example.game.ui.LobbyScreen
import com.example.game.ui.PauseOverlay
import com.example.ui.theme.ApexMotoTheme
import kotlin.math.abs

private enum class AppScreen {
  TITLE,
  GARAGE,
  PLAYING,
}

class MainActivity : ComponentActivity() {
  private lateinit var storage: GameStorageRepository
  private lateinit var audioEngine: SynthAudioEngine
  private lateinit var haptics: HapticFeedbackHelper

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureImmersiveLandscape()

    storage = GameStorageRepository(applicationContext)
    haptics = HapticFeedbackHelper(applicationContext).apply {
      enabled = storage.saveData.value.hapticsEnabled
    }
    audioEngine = SynthAudioEngine().apply {
      val s = storage.saveData.value
      setAudioSettings(music = s.musicEnabled, sfx = s.sfxEnabled)
      start()
    }

    setContent {
      ApexMotoTheme {
        ApexMotoApp(storage = storage, audioEngine = audioEngine, haptics = haptics)
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    audioEngine.release()
  }

  private fun configureImmersiveLandscape() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }
}

@Composable
private fun ApexMotoApp(
  storage: GameStorageRepository,
  audioEngine: SynthAudioEngine,
  haptics: HapticFeedbackHelper,
) {
  val saveData by storage.saveData.collectAsStateWithLifecycle()
  var currentScreen by remember { mutableStateOf(AppScreen.TITLE) }
  var isPaused by remember { mutableStateOf(false) }
  var runGeneration by remember { mutableIntStateOf(0) }
  var recordedRunId by remember { mutableIntStateOf(-1) }
  var prevBestDistance by remember { mutableIntStateOf(saveData.bestDistanceMeters) }
  var isNewBestDistance by remember { mutableStateOf(false) }

  val equippedSpec = BikeCatalog.findBike(saveData.equippedBikeId)
  val equippedStats =
    ComputedBikeStats.from(equippedSpec, saveData.upgradesFor(saveData.equippedBikeId))
  val equippedLivery = BikeCatalog.findLivery(saveData.equippedLiveryId)
  val equippedStage = StageCatalog.findStage(saveData.equippedStageId)
  val strings = remember(saveData.language) { GameStrings.forLanguage(saveData.language) }

  val engine = remember { StuntBikeEngine(equippedSpec, equippedStats, equippedStage) }
  val inputState = remember { LiveInputState() }
  val context = LocalContext.current
  val tiltController = remember(context, inputState) { TiltControlController(context, inputState) }
  var tiltValueHud by remember { mutableFloatStateOf(0f) }
  var hudSnapshot by remember { mutableStateOf(RunHudSnapshot()) }

  // Read ONLY inside Canvas draw scope so gameplay frames skip Compose recomposition
  val frameTickState = remember { mutableLongStateOf(0L) }
  val runElapsedRef = remember { floatArrayOf(0f) }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          inputState.clearAll()
          tiltController.stop()
          audioEngine.updateEngineState(active = false, rpmNormalized = 0f, boosting = false, lowFuel = false)
          if (currentScreen == AppScreen.PLAYING && !hudSnapshot.isGameOver) {
            isPaused = true
          }
        }
        Lifecycle.Event.ON_RESUME -> {
          val latest = storage.saveData.value
          audioEngine.setAudioSettings(music = latest.musicEnabled, sfx = latest.sfxEnabled)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      tiltController.stop()
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(currentScreen, isPaused, hudSnapshot.isGameOver, saveData.controlType) {
    val shouldListenTilt =
      currentScreen == AppScreen.PLAYING &&
        !isPaused &&
        !hudSnapshot.isGameOver &&
        saveData.controlType == ControlType.TILT
    if (shouldListenTilt) {
      tiltController.start()
    } else {
      tiltController.stop()
      tiltValueHud = 0f
    }
    onDispose {
      if (shouldListenTilt) tiltController.stop()
    }
  }

  fun startRunWithStage(stageOverrideId: String? = null) {
    val stageId = stageOverrideId ?: saveData.equippedStageId
    if (stageOverrideId != null && stageOverrideId != saveData.equippedStageId) {
      storage.selectOrUnlockStage(stageOverrideId)
    }
    val spec = BikeCatalog.findBike(saveData.equippedBikeId)
    val stats = ComputedBikeStats.from(spec, saveData.upgradesFor(spec.id))
    val stage = StageCatalog.findStage(stageId)
    prevBestDistance = saveData.bestDistanceMeters
    isNewBestDistance = false
    engine.resetRun(spec, stats, stage)
    inputState.clearAll()
    tiltValueHud = 0f
    hudSnapshot = engine.hudSnapshot()
    runElapsedRef[0] = 0f
    isPaused = false
    runGeneration++
    currentScreen = AppScreen.PLAYING
  }

  fun startNewRun() = startRunWithStage(null)

  LaunchedEffect(
    currentScreen,
    isPaused,
    hudSnapshot.isGameOver,
    saveData.musicEnabled,
    saveData.sfxEnabled,
    saveData.hapticsEnabled,
  ) {
    audioEngine.setAudioSettings(music = saveData.musicEnabled, sfx = saveData.sfxEnabled)
    haptics.enabled = saveData.hapticsEnabled
    if (currentScreen != AppScreen.PLAYING || isPaused || hudSnapshot.isGameOver) {
      audioEngine.updateEngineState(active = false, rpmNormalized = 0f, boosting = false, lowFuel = false)
    }
  }

  // Non-blocking vsync-locked 60 FPS loop with strict delta-time synchronization
  LaunchedEffect(currentScreen, isPaused, runGeneration) {
    if (currentScreen != AppScreen.PLAYING) return@LaunchedEffect
    var lastNanos = 0L
    var hudSyncAccum = 0f
    var maxComboInRun = 1
    var lastHudDist = -1
    var lastHudCoins = -1
    var lastHudCombo = 1

    while (currentScreen == AppScreen.PLAYING) {
      withFrameNanos { frameNanos ->
        if (lastNanos == 0L) {
          lastNanos = frameNanos
          return@withFrameNanos
        }
        val dt = ((frameNanos - lastNanos) * 1e-9f).coerceIn(0f, 0.05f)
        lastNanos = frameNanos

        if (!isPaused) {
          runElapsedRef[0] += dt
          val gasNow = inputState.isGasActive
          val brakeNow = inputState.isBrakeActive

          engine.step(dt, gasNow, brakeNow)

          // Zero-allocation sound + haptic event dispatch
          val evCount = engine.soundEventCount
          for (i in 0 until evCount) {
            engine.soundEventAt(i)?.let { ev ->
              audioEngine.emitEvent(ev)
              haptics.onGameEvent(ev)
            }
          }

          maxComboInRun = maxOf(maxComboInRun, engine.combo)

          if (!engine.isGameOver) {
            audioEngine.updateEngineState(
              active = true,
              rpmNormalized = engine.engineRpm,
              boosting = engine.isBoosting,
              lowFuel = engine.fuel in 0.1f..25f,
            )
          } else if (recordedRunId != runGeneration) {
            recordedRunId = runGeneration
            isNewBestDistance = engine.distanceMeters > prevBestDistance
            storage.recordRunResult(
              distanceMeters = engine.distanceMeters,
              score = engine.score,
              maxCombo = maxComboInRun,
              coinsEarned = engine.runCoins,
            )
            // Automatically award any Challenge targets reached on the current stage
            for (ch in ChallengeCatalog.challenges) {
              if (ch.stageId == equippedStage.id && engine.distanceMeters >= ch.targetMeters) {
                storage.completeChallenge(ch.id)
              }
            }
            audioEngine.updateEngineState(active = false, rpmNormalized = 0f, boosting = false, lowFuel = false)
            hudSnapshot = engine.hudSnapshot()
          }

          // Throttle HUD state snapshots (~18Hz or on discrete score/combo/gameover events)
          hudSyncAccum += dt
          val discreteChanged =
            engine.distanceMeters != lastHudDist ||
              engine.runCoins != lastHudCoins ||
              engine.combo != lastHudCombo ||
              engine.isGameOver
          if (hudSyncAccum >= 0.055f || discreteChanged) {
            hudSyncAccum = 0f
            lastHudDist = engine.distanceMeters
            lastHudCoins = engine.runCoins
            lastHudCombo = engine.combo
            if (saveData.controlType == ControlType.TILT) {
              tiltValueHud = inputState.tiltValue
            }
            hudSnapshot = engine.hudSnapshot()
          }

          // Trigger Draw-phase only Canvas refresh
          frameTickState.longValue++
        }
      }
    }
  }

  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(currentScreen, isPaused, hudSnapshot.isGameOver) {
    if (isPaused || hudSnapshot.isGameOver || currentScreen != AppScreen.PLAYING) {
      inputState.clearAll()
    } else {
      try {
        focusRequester.requestFocus()
      } catch (_: Throwable) {}
    }
  }

  when (currentScreen) {
    AppScreen.TITLE -> {
      LobbyScreen(
        saveData = saveData,
        onPlayClick = ::startNewRun,
        onStartChallenge = { ch: ChallengeSpec -> startRunWithStage(ch.stageId) },
        onGarageClick = { currentScreen = AppScreen.GARAGE },
        onSelectOrUnlockStage = { storage.selectOrUnlockStage(it) },
        onSaveSettings = { music, sfx, hapticsEnabled, ctrl, gfx, lang ->
          storage.updateSettings(music, sfx, hapticsEnabled, ctrl, gfx, lang)
          audioEngine.setAudioSettings(music = music, sfx = sfx)
          haptics.enabled = hapticsEnabled
        },
        onToggleMute = {
          val muted = storage.toggleMute()
          audioEngine.setAudioSettings(music = !muted, sfx = !muted)
        },
        onClaimDailyReward = { coins, gems -> storage.claimDailyReward(coins, gems) },
        onClaimFreeGems = { storage.claimFreeGems(15) },
        onExchangeGemsForCoins = { gemCost, coinGain ->
          storage.exchangeGemsForCoins(gemCost, coinGain)
        },
        onResetProgress = { storage.resetAllProgress() },
        strings = strings,
      )
    }

    AppScreen.GARAGE -> {
      BackHandler { currentScreen = AppScreen.TITLE }
      GarageScreen(
        saveData = saveData,
        onSelectOrUnlockBike = { bikeId ->
          if (bikeId in saveData.unlockedBikeIds) {
            storage.selectBike(bikeId)
            true
          } else {
            storage.unlockBike(bikeId)
          }
        },
        onSelectLivery = { storage.selectLivery(it) },
        onUpgradeStat = { bikeId, stat -> storage.upgradeStat(bikeId, stat) },
        onResetProgress = { storage.resetAllProgress() },
        onBackClick = { currentScreen = AppScreen.TITLE },
        onRaceClick = ::startNewRun,
        onExchangeGemsForCoins = { gemCost, coinGain ->
          storage.exchangeGemsForCoins(gemCost, coinGain)
        },
        onUpgradeFx = {
          audioEngine.playUpgradeFx()
          haptics.onUpgradeFx()
        },
        onUnlockFx = {
          audioEngine.playUnlockFx()
          haptics.onUnlockFx()
        },
        onRevFx = {
          audioEngine.playRevFx()
          haptics.onLightTap()
        },
        strings = strings,
      )
    }

    AppScreen.PLAYING -> {
      BackHandler {
        if (!hudSnapshot.isGameOver) {
          isPaused = !isPaused
        } else {
          currentScreen = AppScreen.TITLE
        }
      }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
              val isDown = keyEvent.type == KeyEventType.KeyDown
              val isUp = keyEvent.type == KeyEventType.KeyUp
              if (!isDown && !isUp) return@onPreviewKeyEvent false
              when (keyEvent.key) {
                Key.W, Key.DirectionUp, Key.D, Key.DirectionRight, Key.Spacebar -> {
                  inputState.keyGas = isDown
                  true
                }
                Key.S, Key.DirectionDown, Key.A, Key.DirectionLeft -> {
                  inputState.keyBrake = isDown
                  true
                }
                Key.Escape, Key.P -> {
                  if (isDown && !hudSnapshot.isGameOver) {
                    isPaused = !isPaused
                  }
                  true
                }
                else -> false
              }
            }
      ) {
        GameCanvas(
          engine = engine,
          spec = equippedSpec,
          livery = equippedLivery,
          stage = equippedStage,
          frameTickState = frameTickState,
          elapsedSecProvider = { runElapsedRef[0] },
          graphicsQuality = saveData.graphicsQuality,
        )

        if (!hudSnapshot.isGameOver && !isPaused) {
          GameHudAndControls(
            hud = hudSnapshot,
            inputState = inputState,
            isMuted = saveData.isMuted,
            showHint = runElapsedRef[0] < 4.5f,
            onToggleMute = {
              val muted = storage.toggleMute()
              audioEngine.setAudioSettings(music = !muted, sfx = !muted)
            },
            onPauseClick = { isPaused = true },
            controlType = saveData.controlType,
            tiltValue = tiltValueHud,
            tiltSensorAvailable = tiltController.isAvailable,
            onRecalibrateTilt = {
              tiltController.recalibrate()
              tiltValueHud = 0f
              haptics.onLightTap()
            },
            strings = strings,
          )
        }

        if (isPaused && !hudSnapshot.isGameOver) {
          PauseOverlay(
            isMuted = saveData.isMuted,
            onResume = { isPaused = false },
            onRestart = ::startNewRun,
            onGarage = {
              isPaused = false
              currentScreen = AppScreen.GARAGE
            },
            onToggleMute = {
              val muted = storage.toggleMute()
              audioEngine.setAudioSettings(music = !muted, sfx = !muted)
            },
            onMainMenu = {
              isPaused = false
              currentScreen = AppScreen.TITLE
            },
            strings = strings,
          )
        }

        if (hudSnapshot.isGameOver) {
          GameOverOverlay(
            hud = hudSnapshot,
            bestDistanceMeters = saveData.bestDistanceMeters,
            isNewBestDistance = isNewBestDistance,
            onRetry = ::startNewRun,
            onGarage = { currentScreen = AppScreen.GARAGE },
            onMainMenu = { currentScreen = AppScreen.TITLE },
            strings = strings,
          )
        }
      }
    }
  }
}
