package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppScreen
import com.example.game.GameViewModel
import com.example.game.engine.ActiveModal
import com.example.game.model.ProtagonistId
import com.example.game.model.TileType
import com.example.game.world.PixelArtAtlas
import com.example.ui.canvas.WorldCanvas
import com.example.ui.hud.GameHudOverlay
import com.example.ui.modals.ModalDispatcher
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.RotateToLandscapeScreen
import com.example.ui.screens.SplashLoadingScreen
import com.example.ui.theme.EchoesTheme
import com.example.ui.theme.ObsidianNight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      EchoesTheme {
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val hud by viewModel.engine.hudState.collectAsStateWithLifecycle()
        val saveSlots by viewModel.saveSlots.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val saveMessage by viewModel.saveMessage.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current

        fun triggerHaptic() {
          if (settings.vibrationEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          }
        }

        // Cold startup splash & brief world loading screen with official DRX emblem
        var showColdSplash by remember { mutableStateOf(true) }
        var splashProgress by remember { mutableFloatStateOf(0.12f) }
        var loadingLabel by remember { mutableStateOf("Awakening Elarion...") }
        var showWorldLoading by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
          withContext(Dispatchers.Default) {
            PixelArtAtlas.getTile(TileType.GRASS, 0)
            PixelArtAtlas.getProtagonistPortrait(ProtagonistId.NANAY)
            PixelArtAtlas.getProtagonistPortrait(ProtagonistId.DERREX)
            PixelArtAtlas.getCompanionPortrait()
          }
          splashProgress = 0.55f
          loadingLabel = "Preparing 16-bit Pixel Atlas..."
          delay(280)
          splashProgress = 0.90f
          loadingLabel = "Entering Elarion..."
          delay(260)
          splashProgress = 1f
          showColdSplash = false
        }

        fun launchWithLoading(label: String, action: () -> Unit) {
          scope.launch {
            loadingLabel = label
            splashProgress = 0.25f
            showWorldLoading = true
            delay(140)
            splashProgress = 0.72f
            action()
            delay(200)
            splashProgress = 1f
            showWorldLoading = false
          }
        }

        // Track hardware keyboard WASD keys for PC/Chromebook play
        val pressedKeys = remember { mutableStateListOf<Key>() }

        fun syncKeyboardMovement() {
          var kx = 0f
          var ky = 0f
          if (Key.A in pressedKeys || Key.DirectionLeft in pressedKeys) kx -= 1f
          if (Key.D in pressedKeys || Key.DirectionRight in pressedKeys) kx += 1f
          if (Key.W in pressedKeys || Key.DirectionUp in pressedKeys) ky -= 1f
          if (Key.S in pressedKeys || Key.DirectionDown in pressedKeys) ky += 1f
          viewModel.engine.inputMoveX = kx
          viewModel.engine.inputMoveY = ky
        }

        BackHandler(enabled = screen == AppScreen.PLAYING && !showWorldLoading) {
          if (hud.activeModal != ActiveModal.NONE) {
            viewModel.engine.closeModal()
          } else {
            viewModel.engine.openModal(ActiveModal.PAUSE_SAVE)
          }
        }

        BoxWithConstraints(
          modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .onPreviewKeyEvent { event ->
              if (screen != AppScreen.PLAYING || showWorldLoading || showColdSplash) return@onPreviewKeyEvent false
              when (event.type) {
                KeyEventType.KeyDown -> {
                  when (event.key) {
                    Key.W, Key.A, Key.S, Key.D,
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                      if (event.key !in pressedKeys) pressedKeys.add(event.key)
                      syncKeyboardMovement()
                      true
                    }
                    Key.Tab -> { viewModel.engine.switchProtagonist(); true }
                    Key.ShiftLeft, Key.ShiftRight -> { viewModel.engine.isSprinting = true; true }
                    Key.Spacebar -> { viewModel.engine.performDodge(); true }
                    Key.R -> { viewModel.engine.performJump(); true }
                    Key.V -> { viewModel.engine.toggleMountVehicle(); true }
                    Key.J, Key.Enter -> { viewModel.engine.performAttack(); true }
                    Key.L -> { viewModel.engine.performHeavyAttack(); true }
                    Key.K -> { viewModel.engine.performSpecialSkill(); true }
                    Key.F -> { viewModel.engine.performCoupleSynergy(); true }
                    Key.E -> { viewModel.engine.performInteract(); true }
                    Key.P -> { viewModel.engine.openModal(ActiveModal.COUPLE_BOND); true }
                    Key.G -> { viewModel.engine.openModal(ActiveModal.GARAGE); true }
                    Key.H -> { viewModel.engine.openModal(ActiveModal.PROPERTY); true }
                    Key.I -> { viewModel.engine.openModal(ActiveModal.INVENTORY); true }
                    Key.C -> { viewModel.engine.openModal(ActiveModal.CRAFTING); true }
                    Key.Q -> { viewModel.engine.openModal(ActiveModal.QUESTS); true }
                    Key.M -> { viewModel.engine.openModal(ActiveModal.MAP); true }
                    Key.One -> { viewModel.engine.selectOrUseHotbar(0); true }
                    Key.Two -> { viewModel.engine.selectOrUseHotbar(1); true }
                    Key.Three -> { viewModel.engine.selectOrUseHotbar(2); true }
                    Key.Four -> { viewModel.engine.selectOrUseHotbar(3); true }
                    Key.Five -> { viewModel.engine.selectOrUseHotbar(4); true }
                    Key.Six -> { viewModel.engine.selectOrUseHotbar(5); true }
                    Key.Escape -> {
                      if (hud.activeModal != ActiveModal.NONE) viewModel.engine.closeModal()
                      else viewModel.engine.openModal(ActiveModal.PAUSE_SAVE)
                      true
                    }
                    else -> false
                  }
                }
                KeyEventType.KeyUp -> {
                  when {
                    event.key == Key.ShiftLeft || event.key == Key.ShiftRight -> {
                      viewModel.engine.isSprinting = false
                      true
                    }
                    pressedKeys.remove(event.key) -> {
                      syncKeyboardMovement()
                      true
                    }
                    else -> false
                  }
                }
                else -> false
              }
            }
        ) {
          val isPortrait = maxWidth < maxHeight

          if (isPortrait) {
            RotateToLandscapeScreen()
          } else {
            Box(modifier = Modifier.fillMaxSize()) {
              when (screen) {
                AppScreen.MAIN_MENU -> {
                  MainMenuScreen(
                    saveSlots = saveSlots,
                    settings = settings,
                    saveMessage = saveMessage,
                    onContinue = {
                      launchWithLoading("Loading Latest Adventure...") { viewModel.continueLatestGame() }
                    },
                    onNewGame = { startHero ->
                      launchWithLoading("Generating Elarion Biomes...") { viewModel.startNewGame(startHero) }
                    },
                    onLoadSlot = { slotId ->
                      launchWithLoading("Restoring Save Slot $slotId...") { viewModel.loadFromSlot(slotId) }
                    },
                    onDeleteSlot = { viewModel.deleteSlot(it) },
                    onImportBackup = { viewModel.importSaveJson(it) },
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onClearMessage = { viewModel.clearSaveMessage() },
                    onExitApp = { finish() },
                  )
                }
                AppScreen.PLAYING -> {
                  WorldCanvas(
                    engine = viewModel.engine,
                    settings = settings,
                    onTick = { dt -> viewModel.onGameTick(dt) },
                  )
                  GameHudOverlay(
                    hud = hud,
                    engine = viewModel.engine,
                    settings = settings,
                    onJoystickMove = { x, y ->
                      viewModel.engine.inputMoveX = x
                      viewModel.engine.inputMoveY = y
                    },
                    onAttack = {
                      triggerHaptic()
                      viewModel.engine.performAttack()
                    },
                    onHeavyAttack = {
                      triggerHaptic()
                      viewModel.engine.performHeavyAttack()
                    },
                    onSpecial = {
                      triggerHaptic()
                      viewModel.engine.performSpecialSkill()
                    },
                    onCoupleSynergy = {
                      triggerHaptic()
                      viewModel.engine.performCoupleSynergy()
                    },
                    onDodge = { viewModel.engine.performDodge() },
                    onJump = { viewModel.engine.performJump() },
                    onToggleSprint = { viewModel.engine.toggleSprint() },
                    onToggleMount = { viewModel.engine.toggleMountVehicle() },
                    onSwitchHero = {
                      triggerHaptic()
                      viewModel.engine.switchProtagonist()
                    },
                    onInteract = { viewModel.engine.performInteract() },
                    onSelectHotbar = { viewModel.engine.selectOrUseHotbar(it) },
                    onOpenModal = { viewModel.engine.openModal(it) },
                  )
                  ModalDispatcher(
                    hud = hud,
                    engine = viewModel.engine,
                    settings = settings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onSaveSlot = { slot -> viewModel.saveToSlot(slot) },
                    onExportBackup = { viewModel.exportSaveJson() },
                    onReturnToMenu = { viewModel.returnToMainMenu() },
                  )
                }
              }

              AnimatedVisibility(
                visible = showColdSplash || showWorldLoading,
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(260)),
              ) {
                SplashLoadingScreen(
                  progress = splashProgress,
                  statusText = loadingLabel,
                )
              }
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.soundEngine.onLifecycleResume()
  }

  override fun onPause() {
    super.onPause()
    viewModel.soundEngine.onLifecyclePause()
    if (viewModel.screen.value == AppScreen.PLAYING && viewModel.settings.value.autoSaveEnabled) {
      viewModel.saveToSlot(0)
    }
  }
}
