package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SfxType
import com.example.game.audio.SoundEngine
import com.example.game.data.AppDatabase
import com.example.game.data.SaveRepository
import com.example.game.data.SaveSlotEntity
import com.example.game.data.SettingsRepository
import com.example.game.engine.ActiveModal
import com.example.game.engine.GameEngine
import com.example.game.engine.SaveSerializer
import com.example.game.model.GameSettings
import com.example.game.model.ProtagonistId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
  MAIN_MENU,
  PLAYING,
}

class GameViewModel(app: Application) : AndroidViewModel(app) {

  private val db = AppDatabase.getInstance(app)
  private val saveRepo = SaveRepository(db.saveSlotDao())
  private val settingsRepo = SettingsRepository(app)
  val soundEngine = SoundEngine()
  val engine = GameEngine(soundEngine)

  private val _screen = MutableStateFlow(AppScreen.MAIN_MENU)
  val screen: StateFlow<AppScreen> = _screen.asStateFlow()

  private val _saveMessage = MutableStateFlow<String?>(null)
  val saveMessage: StateFlow<String?> = _saveMessage.asStateFlow()

  val saveSlots: StateFlow<List<SaveSlotEntity>> = saveRepo.slots
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings: StateFlow<GameSettings> = settingsRepo.settings
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

  private var autoSaveAccumSec = 0f

  init {
    soundEngine.initBgm(app)
    viewModelScope.launch {
      settings.collect { s ->
        val sfxVol = (s.masterVolume * s.sfxVolume).coerceIn(0f, 1f)
        val menuDuck = if (_screen.value == AppScreen.MAIN_MENU) 0.78f else 1.0f
        val bgmVol = (s.masterVolume * s.musicVolume * menuDuck).coerceIn(0f, 1f)
        soundEngine.updateVolumes(s.soundEnabled, sfxVol, bgmVol)
      }
    }
    viewModelScope.launch {
      _screen.collect { scr ->
        val s = settings.value
        val sfxVol = (s.masterVolume * s.sfxVolume).coerceIn(0f, 1f)
        val bgmVol = (s.masterVolume * s.musicVolume * if (scr == AppScreen.MAIN_MENU) 0.78f else 1.0f).coerceIn(0f, 1f)
        soundEngine.updateVolumes(s.soundEnabled, sfxVol, bgmVol)
      }
    }
  }

  fun startNewGame(startingHero: ProtagonistId = ProtagonistId.NANAY) {
    engine.resetToNewWorld()
    engine.selectProtagonist(startingHero)
    engine.closeModal()
    _screen.value = AppScreen.PLAYING
    soundEngine.play(SfxType.UI_CLICK)
  }

  fun continueLatestGame() {
    viewModelScope.launch {
      val latest = withContext(Dispatchers.IO) { saveRepo.getLatestSlot() }
      if (latest != null && SaveSerializer.restore(engine, latest.payloadJson)) {
        engine.closeModal()
        _screen.value = AppScreen.PLAYING
        engine.showBanner("Loaded: ${latest.slotName} (Day ${latest.dayCount})")
      } else {
        startNewGame()
      }
    }
  }

  fun loadFromSlot(slotId: Int) {
    viewModelScope.launch {
      val slot = withContext(Dispatchers.IO) { saveRepo.getSlot(slotId) }
      if (slot != null && SaveSerializer.restore(engine, slot.payloadJson)) {
        engine.closeModal()
        _screen.value = AppScreen.PLAYING
        engine.showBanner("Loaded ${slot.slotName}!")
      } else {
        _saveMessage.value = "Save slot is empty or corrupted."
      }
    }
  }

  fun saveToSlot(slotId: Int, customLabel: String? = null) {
    viewModelScope.launch {
      val json = SaveSerializer.serialize(engine)
      val hud = engine.hudState.value
      val name = customLabel ?: if (slotId == 0) "Auto-Save" else "Adventure Slot $slotId"
      val entity = SaveSlotEntity(
        slotId = slotId,
        slotName = name,
        playerLevel = hud.level,
        biomeName = hud.currentBiome.displayName,
        dayCount = hud.dayCount,
        playTimeSeconds = hud.playTimeSeconds,
        updatedAtMillis = System.currentTimeMillis(),
        payloadJson = json,
      )
      withContext(Dispatchers.IO) { saveRepo.saveSlot(entity) }
      if (slotId != 0) {
        soundEngine.play(SfxType.QUEST_DONE)
        engine.showBanner("Saved to Slot $slotId!")
        _saveMessage.value = "Saved to Slot $slotId"
      }
    }
  }

  fun deleteSlot(slotId: Int) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) { saveRepo.deleteSlot(slotId) }
    }
  }

  fun exportSaveJson(): String = SaveSerializer.serialize(engine)

  fun importSaveJson(rawJson: String): Boolean {
    val ok = SaveSerializer.restore(engine, rawJson.trim())
    if (ok) {
      saveToSlot(0, "Auto-Save")
      _screen.value = AppScreen.PLAYING
      engine.closeModal()
      engine.showBanner("Backup Save Restored!")
    } else {
      _saveMessage.value = "Invalid backup save JSON."
    }
    return ok
  }

  fun onGameTick(dt: Float) {
    if (_screen.value != AppScreen.PLAYING) return
    engine.step(dt)
    if (settings.value.autoSaveEnabled && engine.activeModal == ActiveModal.NONE) {
      autoSaveAccumSec += dt
      if (autoSaveAccumSec >= 60f) {
        autoSaveAccumSec = 0f
        saveToSlot(0)
      }
    }
  }

  fun returnToMainMenu() {
    if (settings.value.autoSaveEnabled) saveToSlot(0)
    engine.closeModal()
    _screen.value = AppScreen.MAIN_MENU
  }

  fun updateSettings(transform: (GameSettings) -> GameSettings) {
    viewModelScope.launch { settingsRepo.update(transform) }
  }

  fun clearSaveMessage() {
    _saveMessage.value = null
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
  }
}
