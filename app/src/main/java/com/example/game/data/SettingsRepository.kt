package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.ControlLayout
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "echoes_settings")

class SettingsRepository(private val context: Context) {
  private object Keys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val MASTER_VOLUME = floatPreferencesKey("master_volume")
    val MUSIC_VOLUME = floatPreferencesKey("music_volume")
    val SFX_VOLUME = floatPreferencesKey("sfx_volume")
    val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
    val SHADOW_QUALITY = intPreferencesKey("shadow_quality")
    val LIGHTING_QUALITY = intPreferencesKey("lighting_quality")
    val AMBIENT_OCCLUSION = booleanPreferencesKey("ambient_occlusion")
    val BLOOM_ENABLED = booleanPreferencesKey("bloom_enabled")
    val VOLUMETRIC_ENABLED = booleanPreferencesKey("volumetric_enabled")
    val CAMERA_ZOOM = floatPreferencesKey("camera_zoom")
    val HUD_OPACITY = floatPreferencesKey("hud_opacity")
    val BUTTON_SIZE_SCALE = floatPreferencesKey("button_size_scale")
    val UI_SCALE = floatPreferencesKey("ui_scale")
    val JOYSTICK_SCALE = floatPreferencesKey("joystick_scale")
    val FPS_LIMIT = intPreferencesKey("fps_limit")
    val CAMERA_SENSITIVITY = floatPreferencesKey("camera_sensitivity")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val CONTROL_LAYOUT = stringPreferencesKey("control_layout")
    val SHOW_HINTS = booleanPreferencesKey("show_hints")
    val AUTO_SAVE = booleanPreferencesKey("auto_save")
  }

  private fun parseSettings(prefs: Preferences): GameSettings {
    val quality = prefs[Keys.GRAPHICS_QUALITY]
      ?.let { name -> GraphicsQuality.entries.firstOrNull { it.name == name } }
      ?: GraphicsQuality.HIGH
    val layout = prefs[Keys.CONTROL_LAYOUT]
      ?.let { name -> ControlLayout.entries.firstOrNull { it.name == name } }
      ?: ControlLayout.STANDARD
    return GameSettings(
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.75f,
      musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.65f,
      sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.80f,
      graphicsQuality = quality,
      shadowQuality = (prefs[Keys.SHADOW_QUALITY] ?: quality.defaultShadowQuality).coerceIn(0, 2),
      lightingQuality = (prefs[Keys.LIGHTING_QUALITY] ?: quality.defaultLightingQuality).coerceIn(0, 2),
      ambientOcclusion = prefs[Keys.AMBIENT_OCCLUSION] ?: quality.defaultAo,
      bloomEnabled = prefs[Keys.BLOOM_ENABLED] ?: quality.defaultBloom,
      volumetricEnabled = prefs[Keys.VOLUMETRIC_ENABLED] ?: quality.defaultVolumetric,
      cameraZoom = (prefs[Keys.CAMERA_ZOOM] ?: 1.0f).coerceIn(0.80f, 1.35f),
      hudOpacity = (prefs[Keys.HUD_OPACITY] ?: 0.90f).coerceIn(0.55f, 1.0f),
      buttonSizeScale = (prefs[Keys.BUTTON_SIZE_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
      uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
      joystickScale = (prefs[Keys.JOYSTICK_SCALE] ?: 1.0f).coerceIn(0.80f, 1.35f),
      fpsLimit = if (prefs[Keys.FPS_LIMIT] == 30) 30 else 60,
      cameraSensitivity = (prefs[Keys.CAMERA_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.6f),
      vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
      controlLayout = layout,
      showControlHints = prefs[Keys.SHOW_HINTS] ?: true,
      autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
    )
  }

  val settings: Flow<GameSettings> = context.settingsDataStore.data.map(::parseSettings)

  suspend fun update(transform: (GameSettings) -> GameSettings) {
    context.settingsDataStore.edit { prefs ->
      val current = parseSettings(prefs)
      val next = transform(current)
      prefs[Keys.SOUND_ENABLED] = next.soundEnabled
      prefs[Keys.MASTER_VOLUME] = next.masterVolume
      prefs[Keys.MUSIC_VOLUME] = next.musicVolume
      prefs[Keys.SFX_VOLUME] = next.sfxVolume
      prefs[Keys.GRAPHICS_QUALITY] = next.graphicsQuality.name
      prefs[Keys.SHADOW_QUALITY] = next.shadowQuality
      prefs[Keys.LIGHTING_QUALITY] = next.lightingQuality
      prefs[Keys.AMBIENT_OCCLUSION] = next.ambientOcclusion
      prefs[Keys.BLOOM_ENABLED] = next.bloomEnabled
      prefs[Keys.VOLUMETRIC_ENABLED] = next.volumetricEnabled
      prefs[Keys.CAMERA_ZOOM] = next.cameraZoom
      prefs[Keys.HUD_OPACITY] = next.hudOpacity
      prefs[Keys.BUTTON_SIZE_SCALE] = next.buttonSizeScale
      prefs[Keys.UI_SCALE] = next.uiScale
      prefs[Keys.JOYSTICK_SCALE] = next.joystickScale
      prefs[Keys.FPS_LIMIT] = next.fpsLimit
      prefs[Keys.CAMERA_SENSITIVITY] = next.cameraSensitivity
      prefs[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
      prefs[Keys.CONTROL_LAYOUT] = next.controlLayout.name
      prefs[Keys.SHOW_HINTS] = next.showControlHints
      prefs[Keys.AUTO_SAVE] = next.autoSaveEnabled
    }
  }
}
