package com.example.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.game.engine.GameEngine
import com.example.game.model.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class SunShadowVec(
  val offsetX: Float,
  val offsetY: Float,
  val stretchX: Float,
  val alpha: Float,
)

internal fun computeSunShadow(hours: Float, inDungeon: Boolean): SunShadowVec {
  if (inDungeon) return SunShadowVec(0.06f, 0.14f, 1.0f, 0.34f)
  val h = ((hours % 24f) + 24f) % 24f
  return when {
    h in 5.5f..18.5f -> {
      val dayProgress = (h - 6f) / 12f // 0 morning -> 0.5 noon -> 1 sunset
      val angle = (dayProgress - 0.5f) * PI.toFloat() * 0.85f
      val ox = -sin(angle) * 0.34f
      val oy = 0.14f + abs(dayProgress - 0.5f) * 0.14f
      val stretch = 1.0f + abs(dayProgress - 0.5f) * 0.65f
      val a = (0.34f - abs(dayProgress - 0.5f) * 0.08f).coerceIn(0.20f, 0.36f)
      SunShadowVec(ox, oy, stretch, a)
    }
    else -> SunShadowVec(0.10f, 0.15f, 1.08f, 0.22f)
  }
}

internal fun DrawScope.drawDirectionalShadow(
  cx: Float,
  baseY: Float,
  widthPx: Float,
  heightPx: Float,
  shadowQuality: Int,
  sun: SunShadowVec,
  elevationRatio: Float = 0f,
) {
  val shrink = (1f - elevationRatio * 0.38f).coerceIn(0.55f, 1f)
  val alphaScale = (1f - elevationRatio * 0.45f).coerceIn(0.35f, 1f)
  val w = widthPx * shrink * (if (shadowQuality >= 2) sun.stretchX else 1f)
  val h = heightPx * shrink
  val dx = if (shadowQuality >= 2) sun.offsetX * widthPx else 0f
  val dy = if (shadowQuality >= 2) sun.offsetY * heightPx * 0.35f else 0f
  val baseAlpha = sun.alpha * alphaScale

  if (shadowQuality >= 1) {
    drawOval(
      color = Color(0xFF040812).copy(alpha = baseAlpha * 0.48f),
      topLeft = Offset(cx - w * 0.60f + dx, baseY - h * 0.58f + dy),
      size = Size(w * 1.20f, h * 1.18f),
    )
  }
  drawOval(
    color = Color(0xFF040812).copy(alpha = baseAlpha),
    topLeft = Offset(cx - w * 0.48f + dx * 0.7f, baseY - h * 0.48f + dy * 0.7f),
    size = Size(w * 0.96f, h * 0.96f),
  )
}

internal fun DrawScope.drawTileMicroLighting(
  tile: TileType,
  biome: Biome,
  sx: Float,
  sy: Float,
  tilePx: Float,
  tick: Long,
  tx: Int,
  ty: Int,
  weather: WeatherType,
  ambientOcclusion: Boolean,
  northTile: TileType?,
) {
  // Contact Ambient Occlusion beneath walls/cliffs
  if (ambientOcclusion && (northTile == TileType.WALL_CLIFF || northTile == TileType.WALL_RUIN || northTile == TileType.DUNGEON_WALL)) {
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(Color(0x55040710), Color.Transparent),
        startY = sy,
        endY = sy + tilePx * 0.36f,
      ),
      topLeft = Offset(sx, sy),
      size = Size(tilePx + 1f, tilePx * 0.36f),
    )
  }

  // Biome-flavored water tints & caustic shimmers
  if (tile == TileType.SHALLOW_WATER || tile == TileType.DEEP_WATER) {
    val biomeWaterTint = when (biome) {
      Biome.LOST_COAST -> Color(0x1F2CE6D8)
      Biome.FROSTPEAK -> Color(0x2299E6FF)
      Biome.CRYSTAL_CAVERNS -> Color(0x289966FF)
      Biome.SHADOWLANDS -> Color(0x333B1A5C)
      else -> Color.Transparent
    }
    if (biomeWaterTint != Color.Transparent) {
      drawRect(biomeWaterTint, topLeft = Offset(sx, sy), size = Size(tilePx + 1f, tilePx + 1f))
    }
    if (((tx + ty * 3 + (tick / 14L).toInt()) and 7) == 0) {
      val shimmer = (0.14f + 0.12f * sin(tick * 0.08f + tx)).coerceIn(0.05f, 0.28f)
      drawRect(
        color = Color.White.copy(alpha = shimmer),
        topLeft = Offset(sx + tilePx * 0.25f, sy + tilePx * 0.35f),
        size = Size(tilePx * 0.28f, (tilePx * 0.08f).coerceAtLeast(2f)),
      )
    }
  } else if ((weather == WeatherType.RAIN || weather == WeatherType.STORM) &&
    tile != TileType.LAVA_HAZARD &&
    ((tx * 13 + ty * 7) % 11 == 0)
  ) {
    // Reflective rain puddles on flat terrain
    drawOval(
      color = Color(0x2EA6DCFF),
      topLeft = Offset(sx + tilePx * 0.20f, sy + tilePx * 0.45f),
      size = Size(tilePx * 0.52f, tilePx * 0.26f),
    )
  }
}

internal fun DrawScope.drawAaaAtmosphereAndLighting(
  engine: GameEngine,
  settings: GameSettings,
  tick: Long,
  pxScreen: Float,
  pyScreen: Float,
  lightPositions: FloatArray,
  lightColors: Array<Color>,
  lightRadii: FloatArray,
  lightCount: Int,
  tilePx: Float,
) {
  val lightingLevel = settings.lightingQuality.coerceIn(0, 2)
  val isDungeon = engine.activeDungeon != null
  val h = engine.timeOfDayHours
  val flicker = 0.92f + 0.08f * sin(tick * 0.24f)

  // 1. Time-of-day sunlight & color temperature
  if (isDungeon) {
    drawRect(Color(0x4A060814), size = size)
  } else {
    val nightAlpha = when {
      h >= 21f || h < 5f -> 0.46f
      h in 18.5f..21f -> ((h - 18.5f) / 2.5f) * 0.46f
      h in 5f..7f -> ((7f - h) / 2f) * 0.46f
      else -> 0f
    }
    when {
      nightAlpha > 0.02f -> {
        drawRect(Color(0xFF080E24).copy(alpha = nightAlpha), size = size)
      }
      h in 6.5f..8.8f -> {
        // Morning golden clarity
        drawRect(Color(0x16FFD9A3), size = size)
      }
      h in 16.5f..18.8f -> {
        // Dramatic sunset golden hour
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color(0x28FF7E38), Color(0x1AE89C46)),
          ),
          size = size,
        )
      }
    }
  }

  // 2. Per-Biome subtle cinematic color grading
  if (!isDungeon) {
    val grade = when (engine.currentBiome()) {
      Biome.GREENWOOD -> Color(0x0E38C964)
      Biome.LOST_COAST -> Color(0x0E3CDCE6)
      Biome.ROYAL_CAPITAL -> Color(0x0EFFD875)
      Biome.ASHEN_DESERT -> Color(0x18F29F3D)
      Biome.CRYSTAL_CAVERNS -> Color(0x1C7B52FF)
      Biome.FROSTPEAK -> Color(0x168CE0FF)
      Biome.DRAGONS_PEAK -> Color(0x1EFF5124)
      Biome.SHADOWLANDS -> Color(0x226824A6)
      Biome.FORGOTTEN_KINGDOM -> Color(0x12C4B07A)
    }
    drawRect(grade, size = size)
  }

  // 3. Hero Rim Aura + Dynamic Local Lightmap + GI Bounce
  val isNight = !isDungeon && (h >= 18.2f || h < 6.2f)
  val heroHaloColor = if (engine.activeHero == ProtagonistId.NANAY) Color(0xFF3CE5D0) else Color(0xFFFF8F38)
  val heroLightAlpha = if (isDungeon) 0.24f else if (isNight) 0.22f else 0.07f
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(heroHaloColor.copy(alpha = heroLightAlpha), Color.Transparent),
      center = Offset(pxScreen, pyScreen),
      radius = tilePx * (if (isNight || isDungeon) 3.1f else 1.8f),
    ),
    radius = tilePx * (if (isNight || isDungeon) 3.1f else 1.8f),
    center = Offset(pxScreen, pyScreen),
  )

  if (lightingLevel >= 1 && (isNight || isDungeon || settings.bloomEnabled)) {
    for (i in 0 until lightCount) {
      val pos = Offset(lightPositions[i * 2], lightPositions[i * 2 + 1])
      val r = lightRadii[i] * tilePx * flicker
      val col = lightColors[i]
      val coreAlpha = if (isNight || isDungeon) 0.30f else 0.14f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(col.copy(alpha = coreAlpha), col.copy(alpha = coreAlpha * 0.38f), Color.Transparent),
          center = pos,
          radius = r,
        ),
        radius = r,
        center = pos,
      )
      if (lightingLevel >= 2) {
        // Secondary bounce light pool
        drawCircle(
          color = col.copy(alpha = if (isNight || isDungeon) 0.10f else 0.05f),
          radius = r * 1.35f,
          center = pos,
        )
      }
    }
  }

  // 4. Selective Volumetric God Rays (Morning / Sunset / Crystal Caverns / Dungeon)
  if (settings.volumetricEnabled && lightingLevel >= 2 &&
    (isDungeon || engine.currentBiome() == Biome.CRYSTAL_CAVERNS || engine.currentBiome() == Biome.GREENWOOD || h in 6.5f..10f || h in 16f..18.5f)
  ) {
    val rayColor = when {
      isDungeon -> Color(0x0D62E8FF)
      engine.currentBiome() == Biome.CRYSTAL_CAVERNS -> Color(0x109D78FF)
      h in 16f..18.5f -> Color(0x14FF9F45)
      else -> Color(0x10FFF0BA)
    }
    val drift = (sin(tick * 0.018f) * size.width * 0.04f)
    for (rayIdx in 0..2) {
      val startX = size.width * (0.14f + rayIdx * 0.30f) + drift
      val path = Path().apply {
        moveTo(startX, 0f)
        lineTo(startX + size.width * 0.10f, 0f)
        lineTo(startX + size.width * 0.28f, size.height)
        lineTo(startX + size.width * 0.14f, size.height)
        close()
      }
      drawPath(path, color = rayColor)
    }
  }

  // 5. Weather Layer (Rain / Storm / Snowfall / Mist)
  val weatherMult = settings.graphicsQuality.weatherDensity
  when (engine.weather) {
    WeatherType.RAIN, WeatherType.STORM -> {
      val baseCount = if (engine.weather == WeatherType.STORM) 58 else 32
      val count = (baseCount * weatherMult).toInt().coerceAtLeast(10)
      val wInt = size.width.toInt().coerceAtLeast(1)
      val hInt = size.height.toInt().coerceAtLeast(1)
      for (i in 0 until count) {
        val rx = ((i * 173 + tick * 10) % wInt).toFloat()
        val ry = ((i * 251 + tick * 24) % hInt).toFloat()
        drawLine(
          color = Color(0x70AEDBFF),
          start = Offset(rx, ry),
          end = Offset(rx - 9f, ry + 24f),
          strokeWidth = 2f,
        )
      }
      if (engine.weather == WeatherType.STORM && abs(sin(tick * 0.025)) > 0.994) {
        drawRect(Color(0x33FFFFFF), size = size)
      }
    }
    WeatherType.SNOWFALL -> {
      val count = (38 * weatherMult).toInt().coerceAtLeast(10)
      val wInt = size.width.toInt().coerceAtLeast(1)
      val hInt = size.height.toInt().coerceAtLeast(1)
      for (i in 0 until count) {
        val sx = ((i * 197 + (sin(tick * 0.04f + i) * 35f).toInt()) % wInt).let {
          if (it < 0) it + size.width else it.toFloat()
        }
        val sy = ((i * 149 + tick * 6) % hInt).toFloat()
        drawCircle(Color(0xC2FFFFFF), radius = if (i % 3 == 0) 4f else 2.6f, center = Offset(sx, sy))
      }
    }
    WeatherType.MIST -> {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0x28DCE8F5), Color(0x10DCE8F5), Color(0x24DCE8F5)),
        ),
        size = size,
      )
    }
    WeatherType.CLEAR -> Unit
  }

  // 6. Subtle Cinema Vignette + Low-HP Pulse + Area Transition Veil
  drawRect(
    brush = Brush.radialGradient(
      colors = listOf(Color.Transparent, Color(0x42040710)),
      center = Offset(size.width * 0.5f, size.height * 0.5f),
      radius = maxOf(size.width, size.height) * 0.72f,
    ),
    size = size,
  )

  val maxHp = engine.activeState.maxHp().coerceAtLeast(1)
  if (engine.hp <= (maxHp * 0.28f).toInt() || engine.invulnTimer > 0.45f) {
    val pulse = (0.16f + 0.10f * sin(tick * 0.26f)).coerceIn(0.08f, 0.28f)
    drawRect(
      brush = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color(0xFFFF1E42).copy(alpha = pulse)),
        center = Offset(size.width * 0.5f, size.height * 0.5f),
        radius = maxOf(size.width, size.height) * 0.65f,
      ),
      size = size,
    )
  }

  if (engine.areaTransitionAlpha > 0.01f) {
    drawRect(
      color = Color(0xFF070912).copy(alpha = engine.areaTransitionAlpha.coerceIn(0f, 1f)),
      size = size,
    )
  }
}
