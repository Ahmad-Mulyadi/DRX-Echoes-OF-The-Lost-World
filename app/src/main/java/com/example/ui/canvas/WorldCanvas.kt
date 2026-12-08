package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.world.DUNGEON_SIZE
import com.example.game.world.PixelArtAtlas
import com.example.game.world.WORLD_SIZE
import com.example.game.world.WorldGenerator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private class PooledParticle {
  var active = false
  var wx = 0f
  var wy = 0f
  var vx = 0f
  var vy = 0f
  var life = 0f
  var maxLife = 1f
  var radius = 3f
  var color = Color.White
}

private class ParticlePool(capacity: Int = 160) {
  val items = Array(capacity) { PooledParticle() }
  private var cursor = 0

  fun spawn(
    wx: Float,
    wy: Float,
    vx: Float,
    vy: Float,
    life: Float,
    radius: Float,
    color: Color,
    cap: Int,
  ) {
    val limit = cap.coerceIn(16, items.size)
    val p = items[cursor % limit]
    cursor = (cursor + 1) % limit
    p.active = true
    p.wx = wx
    p.wy = wy
    p.vx = vx
    p.vy = vy
    p.life = life
    p.maxLife = life
    p.radius = radius
    p.color = color
  }

  fun update(dt: Float) {
    for (p in items) {
      if (!p.active) continue
      p.life -= dt
      if (p.life <= 0f) {
        p.active = false
      } else {
        p.wx += p.vx * dt
        p.wy += p.vy * dt
      }
    }
  }
}

@Composable
fun WorldCanvas(
  engine: GameEngine,
  settings: GameSettings,
  onTick: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val frameTick by engine.frameTick.collectAsState()

  val camState = remember { floatArrayOf(engine.playerX, engine.playerY) }
  val pool = remember { ParticlePool(160) }
  val lightPositions = remember { FloatArray(64) }
  val lightColors = remember { Array(32) { Color.White } }

  LaunchedEffect(settings.fpsLimit, settings.graphicsQuality, settings.cameraSensitivity) {
    var lastNanos = withFrameNanos { it }
    var accumNanos = 0L
    var ambientTimer = 0f
    val minFrameNanos = if (settings.fpsLimit <= 30) 32_000_000L else 0L

    while (true) {
      val now = withFrameNanos { it }
      val elapsedNanos = now - lastNanos
      lastNanos = now
      accumNanos += elapsedNanos
      if (minFrameNanos > 0L && accumNanos < minFrameNanos) {
        continue
      }
      val dt = (accumNanos / 1_000_000_000f).coerceIn(0.001f, 0.05f)
      accumNanos = 0L
      onTick(dt)

      val camRate = 9.5f * settings.cameraSensitivity.coerceIn(0.6f, 1.6f)
      val lerpFactor = 1f - exp(-camRate * dt)
      camState[0] += (engine.playerX - camState[0]) * lerpFactor
      camState[1] += (engine.playerY - camState[1]) * lerpFactor
      if (abs(engine.playerX - camState[0]) > 20f || abs(engine.playerY - camState[1]) > 20f) {
        camState[0] = engine.playerX
        camState[1] = engine.playerY
      }

      pool.update(dt)
      ambientTimer += dt
      val interval = when (settings.graphicsQuality) {
        GraphicsQuality.LOW -> 0.28f
        GraphicsQuality.MEDIUM -> 0.18f
        GraphicsQuality.HIGH -> 0.12f
        GraphicsQuality.ULTRA -> 0.08f
      }
      if (ambientTimer >= interval) {
        ambientTimer = 0f
        val cap = settings.graphicsQuality.particleCap
        val biome = engine.currentBiome()
        val pColor = when {
          engine.activeDungeon != null -> Color(0xFF3CE5D0)
          biome == Biome.GREENWOOD -> Color(0xFF8BE878)
          biome == Biome.ROYAL_CAPITAL -> Color(0xFFFFD86B)
          biome == Biome.DRAGONS_PEAK -> Color(0xFFFF7A2F)
          biome == Biome.CRYSTAL_CAVERNS -> Color(0xFF5CE0FF)
          biome == Biome.FROSTPEAK -> Color(0xFFE8FAFF)
          biome == Biome.SHADOWLANDS -> Color(0xFFBA6BFF)
          biome == Biome.ASHEN_DESERT -> Color(0xFFF5C97B)
          else -> Color(0xFF9DF2FF)
        }
        pool.spawn(
          wx = camState[0] + (Random.nextFloat() * 14f - 7f),
          wy = camState[1] + (Random.nextFloat() * 9f - 4.5f),
          vx = (Random.nextFloat() - 0.3f) * 0.55f,
          vy = -0.35f - Random.nextFloat() * 0.35f,
          life = 1.6f,
          radius = 3.2f,
          color = pColor,
          cap = cap,
        )
        if (engine.tileAt(engine.playerX.toInt(), engine.playerY.toInt()) == TileType.SHALLOW_WATER &&
          (abs(engine.inputMoveX) > 0.1f || abs(engine.inputMoveY) > 0.1f)
        ) {
          pool.spawn(engine.playerX, engine.playerY + 0.3f, 0f, 0.1f, 0.45f, 4.5f, Color(0xFFA8F0FF), cap)
        }
        if (engine.attackAnimTimer > 0.14f) {
          val swingCol = if (engine.activeHero == ProtagonistId.DERREX) Color(0xFFFF7A2F) else Color(0xFF3CE5D0)
          pool.spawn(
            engine.playerX + (Random.nextFloat() - 0.5f),
            engine.playerY + (Random.nextFloat() - 0.5f),
            (Random.nextFloat() - 0.5f) * 2.5f,
            (Random.nextFloat() - 0.5f) * 2.5f,
            0.3f,
            4f,
            swingCol,
            cap,
          )
        }
      }
    }
  }

  val labelPaint = remember {
    Paint().apply {
      isAntiAlias = true
      textSize = 22f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val tick = frameTick
    val animFrame = ((tick / 18L) % 2L).toInt()
    val idleBreathePx = (sin(tick * 0.11f) * 2.2f).roundToInt()

    val tilePx = (minOf(size.width, size.height) / 9.2f).coerceIn(48f, 86f)
    val camX = camState[0] * tilePx - size.width / 2f
    val camY = camState[1] * tilePx - size.height / 2f

    drawRect(
      color = if (engine.activeDungeon != null) Color(0xFF0E101A) else Color(0xFF15365C),
      size = size,
    )

    val dung = engine.activeDungeon
    val mapSize = if (dung != null) DUNGEON_SIZE else WORLD_SIZE
    val minTx = (camX / tilePx).toInt().coerceAtLeast(0)
    val maxTx = ((camX + size.width) / tilePx).toInt().coerceAtMost(mapSize - 1)
    val minTy = (camY / tilePx).toInt().coerceAtLeast(0)
    val maxTy = ((camY + size.height) / tilePx).toInt().coerceAtMost(mapSize - 1)
    val tileInt = tilePx.toInt() + 1

    // 1. Chunk-Culled Animated Terrain Tiles
    for (ty in minTy..maxTy) {
      for (tx in minTx..maxTx) {
        val t = engine.tileAt(tx, ty)
        val bmp = PixelArtAtlas.getTile(t, tx * 7 + ty * 13, animFrame)
        val sx = (tx * tilePx - camX).toInt()
        val sy = (ty * tilePx - camY).toInt()
        drawImage(
          image = bmp,
          dstOffset = IntOffset(sx, sy),
          dstSize = IntSize(tileInt, tileInt),
          filterQuality = FilterQuality.None,
        )
      }
    }

    // 2. Props & Outlined 24x24 Landmarks with Ground Shadows & Point Lights
    val propMap = dung?.props ?: engine.world.props
    var lightCount = 0
    for (ty in minTy..maxTy) {
      for (tx in minTx..maxTx) {
        val prop = propMap[WorldGenerator.tileKey(tx, ty)] ?: continue
        if (prop.respawnTimer > 0f) continue
        val sx = tx * tilePx - camX
        val sy = ty * tilePx - camY
        if (prop.type.solid) {
          drawOval(
            color = Color(0x4A060A14),
            topLeft = Offset(sx + tilePx * 0.12f, sy + tilePx * 0.72f),
            size = Size(tilePx * 0.76f, tilePx * 0.26f),
          )
        }
        val bmp = PixelArtAtlas.getProp(prop.type, animFrame)
        val scale = when (prop.type) {
          PropType.ROYAL_KEEP, PropType.ROYAL_VILLA -> 1.54f
          PropType.VILLAGE_HOUSE, PropType.PLAYER_CABIN, PropType.VEHICLE_GARAGE -> 1.38f
          PropType.OAK_TREE, PropType.PINE_TREE, PropType.PALM_TREE, PropType.DEAD_TREE -> 1.18f
          else -> 1.0f
        }
        val drawSz = (tilePx * scale).toInt()
        val off = ((drawSz - tilePx) / 2f).toInt()
        drawImage(
          image = bmp,
          dstOffset = IntOffset(sx.toInt() - off, sy.toInt() - off),
          dstSize = IntSize(drawSz, drawSz),
          filterQuality = FilterQuality.None,
        )
        if (lightCount < 32 && (prop.type == PropType.CAMPFIRE || prop.type == PropType.LANTERN || prop.type == PropType.WAYSTONE || prop.type == PropType.DUNGEON_PORTAL || prop.type == PropType.FINAL_ALTAR || prop.type == PropType.ROYAL_KEEP)) {
          lightPositions[lightCount * 2] = sx + tilePx / 2f
          lightPositions[lightCount * 2 + 1] = sy + tilePx / 2f
          lightColors[lightCount] = if (prop.type == PropType.WAYSTONE || prop.type == PropType.DUNGEON_PORTAL || prop.type == PropType.FINAL_ALTAR) {
            Color(0xFF3CE5D0)
          } else {
            Color(0xFFFFB84D)
          }
          lightCount++
        }
      }
    }

    // 3. Dropped Items
    val pulse = sin(tick * 0.12f) * 3.5f
    for (drop in engine.drops) {
      val sx = (drop.x * tilePx - camX - tilePx * 0.25f).toInt()
      val sy = (drop.y * tilePx - camY - tilePx * 0.25f + pulse).toInt()
      val key = GameRegistry.items[drop.itemId]?.iconKey ?: "coin"
      drawImage(
        image = PixelArtAtlas.getItemIcon(key),
        dstOffset = IntOffset(sx, sy),
        dstSize = IntSize((tilePx * 0.54f).toInt(), (tilePx * 0.54f).toInt()),
        filterQuality = FilterQuality.None,
      )
    }

    // 4. NPCs & Fenrir (Husky)
    if (dung == null || engine.companionRecruited) {
      for (npc in engine.npcs) {
        if (dung != null && npc.id != "npc_companion") continue
        val sx = npc.x * tilePx - camX
        val sy = npc.y * tilePx - camY
        if (sx < -tilePx || sx > size.width + tilePx || sy < -tilePx || sy > size.height + tilePx) continue
        drawOval(
          color = Color(0x4D060A14),
          topLeft = Offset(sx - tilePx * 0.28f, sy + tilePx * 0.26f),
          size = Size(tilePx * 0.56f, tilePx * 0.22f),
        )
        drawImage(
          image = PixelArtAtlas.getNpc(npc.role),
          dstOffset = IntOffset((sx - tilePx * 0.48f).toInt(), (sy - tilePx * 0.48f).toInt() + idleBreathePx / 2),
          dstSize = IntSize((tilePx * 0.96f).toInt(), (tilePx * 0.96f).toInt()),
          filterQuality = FilterQuality.None,
        )
        labelPaint.color = android.graphics.Color.rgb(244, 236, 216)
        drawContext.canvas.nativeCanvas.drawText(npc.name, sx, sy - tilePx * 0.54f, labelPaint)
      }
    }

    // 5. Enemies & Guardians
    for (enemy in engine.enemies) {
      if (enemy.hp <= 0) continue
      val sx = enemy.x * tilePx - camX
      val sy = enemy.y * tilePx - camY
      if (sx < -tilePx * 2 || sx > size.width + tilePx * 2 || sy < -tilePx * 2 || sy > size.height + tilePx * 2) continue

      val mult = if (enemy.kind.isBoss) 1.62f else 1.02f
      val drawSz = (tilePx * mult).toInt()
      drawOval(
        color = Color(0x52060A14),
        topLeft = Offset(sx - drawSz * 0.32f, sy + drawSz * 0.28f),
        size = Size(drawSz * 0.64f, drawSz * 0.22f),
      )
      if (enemy.telegraphTimer > 0f) {
        drawCircle(
          color = Color(0x66FF2E63),
          radius = tilePx * 1.4f,
          center = Offset(sx, sy),
          style = Stroke(width = 4f),
        )
      }
      drawImage(
        image = PixelArtAtlas.getEnemy(enemy.kind),
        dstOffset = IntOffset((sx - drawSz / 2).toInt(), (sy - drawSz / 2).toInt()),
        dstSize = IntSize(drawSz, drawSz),
        alpha = if (enemy.hitFlash > 0f) 0.55f else 1f,
        filterQuality = FilterQuality.None,
      )
      if (enemy.hp < enemy.maxHp || enemy.kind.isBoss) {
        val barW = if (enemy.kind.isBoss) tilePx * 1.45f else tilePx * 0.88f
        val barH = if (enemy.kind.isBoss) 9f else 6f
        val bx = sx - barW / 2f
        val by = sy - drawSz / 2f - 12f
        drawRect(Color(0xCC0B101D), Offset(bx, by), Size(barW, barH))
        drawRect(
          if (enemy.kind.isBoss) Color(0xFFFFB838) else Color(0xFFE84F5A),
          Offset(bx, by),
          Size(barW * (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f), barH),
        )
      }
    }

    // 6. Inactive AI Partner Hero + Active Vehicle + Active Hero (32x32 8-dir Sprites!)
    val heroSz = (tilePx * 1.08f).toInt()
    val partner = engine.partnerState
    val partnerScreenX = partner.x * tilePx - camX
    val partnerScreenY = partner.y * tilePx - camY
    val mounted = engine.garageState.mountedVehicle

    if (mounted == null) {
      val partnerAct = engine.partnerActionState()
      drawOval(
        color = Color(0x55060A14),
        topLeft = Offset(partnerScreenX - heroSz * 0.28f, partnerScreenY + heroSz * 0.30f),
        size = Size(heroSz * 0.56f, heroSz * 0.20f),
      )
      drawImage(
        image = PixelArtAtlas.getHeroFrame(engine.partnerHero, partner.dir, partner.walkStepFrame, partnerAct),
        dstOffset = IntOffset(
          (partnerScreenX - heroSz / 2).toInt(),
          (partnerScreenY - heroSz / 2).toInt() + if (partnerAct == HeroActionState.IDLE) idleBreathePx else 0,
        ),
        dstSize = IntSize(heroSz, heroSz),
        filterQuality = FilterQuality.None,
      )
      labelPaint.color = if (engine.partnerHero == ProtagonistId.NANAY) {
        android.graphics.Color.rgb(60, 229, 208)
      } else {
        android.graphics.Color.rgb(255, 138, 66)
      }
      drawContext.canvas.nativeCanvas.drawText(engine.partnerHero.displayName, partnerScreenX, partnerScreenY - heroSz * 0.56f, labelPaint)
    }

    val pxScreen = engine.playerX * tilePx - camX
    val pyScreen = engine.playerY * tilePx - camY
    val jumpOffset = if (engine.jumpTimer > 0f) {
      sin((engine.jumpTimer / 0.36f) * PI).toFloat() * tilePx * 0.44f
    } else 0f
    val activeAct = engine.activeHeroActionState()

    if (mounted != null) {
      val vSz = (tilePx * 1.54f).toInt()
      drawOval(
        color = Color(0x66060A14),
        topLeft = Offset(pxScreen - vSz * 0.38f, pyScreen + vSz * 0.16f),
        size = Size(vSz * 0.76f, vSz * 0.24f),
      )
      drawImage(
        image = PixelArtAtlas.getVehicleSprite(mounted, engine.playerDir),
        dstOffset = IntOffset((pxScreen - vSz / 2).toInt(), (pyScreen - vSz / 2).toInt()),
        dstSize = IntSize(vSz, vSz),
        filterQuality = FilterQuality.None,
      )
      val riderSz = (tilePx * 0.74f).toInt()
      drawImage(
        image = PixelArtAtlas.getHeroFrame(engine.activeHero, engine.playerDir, 0, HeroActionState.RIDE),
        dstOffset = IntOffset((pxScreen - riderSz / 2).toInt(), (pyScreen - riderSz * 0.80f - jumpOffset).toInt()),
        dstSize = IntSize(riderSz, riderSz),
        filterQuality = FilterQuality.None,
      )
    } else {
      drawOval(
        color = Color(0x55060A14),
        topLeft = Offset(pxScreen - heroSz * 0.30f, pyScreen + heroSz * 0.30f),
        size = Size(heroSz * 0.60f, heroSz * 0.22f),
      )
      drawImage(
        image = PixelArtAtlas.getHeroFrame(engine.activeHero, engine.playerDir, engine.walkStepFrame, activeAct),
        dstOffset = IntOffset(
          (pxScreen - heroSz / 2).toInt(),
          (pyScreen - heroSz / 2 - jumpOffset).toInt() + if (activeAct == HeroActionState.IDLE) idleBreathePx else 0,
        ),
        dstSize = IntSize(heroSz, heroSz),
        alpha = if (engine.invulnTimer > 0f && (tick % 4 < 2)) 0.55f else 1f,
        filterQuality = FilterQuality.None,
      )
    }

    if (engine.switchFlashTimer > 0f) {
      drawCircle(
        color = engine.activeHero.accentColor.copy(alpha = engine.switchFlashTimer),
        radius = tilePx * (0.95f - engine.switchFlashTimer * 0.5f),
        center = Offset(pxScreen, pyScreen),
        style = Stroke(width = 5f),
      )
    }

    if (engine.synergyNovaTimer > 0f) {
      val prog = 1f - (engine.synergyNovaTimer / 0.6f)
      drawCircle(
        color = Color(0xFF3CE5D0).copy(alpha = 1f - prog),
        radius = tilePx * (1.0f + prog * 3.4f),
        center = Offset(pxScreen, pyScreen),
        style = Stroke(width = 9f),
      )
      drawCircle(
        color = Color(0xFFFF7A2F).copy(alpha = (1f - prog) * 0.85f),
        radius = tilePx * (0.6f + prog * 2.6f),
        center = Offset(pxScreen, pyScreen),
        style = Stroke(width = 7f),
      )
    }

    if (engine.attackAnimTimer > 0f) {
      val startDeg = when (engine.playerDir) {
        1 -> -135f
        2 -> 135f
        3 -> -45f
        4 -> 90f
        5 -> 0f
        6 -> 180f
        7 -> -90f
        else -> 45f
      }
      drawArc(
        color = if (engine.activeHero == ProtagonistId.DERREX) Color(0xCCFF7A2F) else Color(0xCC3CE5D0),
        startAngle = startDeg,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(pxScreen - tilePx * 0.92f, pyScreen - tilePx * 0.92f),
        size = Size(tilePx * 1.84f, tilePx * 1.84f),
        style = Stroke(width = 8f),
      )
    }

    // 7. Pooled Environment & Magic Particles
    for (p in pool.items) {
      if (!p.active) continue
      val sx = p.wx * tilePx - camX
      val sy = p.wy * tilePx - camY
      if (sx < -20f || sx > size.width + 20f || sy < -20f || sy > size.height + 20f) continue
      val alpha = (p.life / p.maxLife).coerceIn(0f, 1f) * 0.78f
      drawCircle(p.color.copy(alpha = alpha), radius = p.radius, center = Offset(sx, sy))
    }

    // 8. Projectiles
    for (p in engine.projectiles) {
      val sx = p.x * tilePx - camX
      val sy = p.y * tilePx - camY
      drawCircle(Color(p.colorHex).copy(alpha = 0.4f), radius = 14f, center = Offset(sx, sy))
      drawCircle(Color(p.colorHex), radius = 9f, center = Offset(sx, sy))
      drawCircle(Color.White, radius = 4f, center = Offset(sx, sy))
    }

    // 9. Floating Combat / Loot Numbers
    for (ft in engine.floatingTexts) {
      val sx = ft.x * tilePx - camX
      val sy = ft.y * tilePx - camY
      labelPaint.color = ft.colorHex.toInt()
      drawContext.canvas.nativeCanvas.drawText(ft.text, sx, sy, labelPaint)
    }

    // 10. Day-Night Lighting & Weather Overlay respecting GraphicsQuality
    drawAtmosphere(
      engine = engine,
      settings = settings,
      tick = tick,
      pxScreen = pxScreen,
      pyScreen = pyScreen,
      lightPositions = lightPositions,
      lightColors = lightColors,
      lightCount = lightCount,
      tilePx = tilePx,
    )
  }
}

private fun DrawScope.drawAtmosphere(
  engine: GameEngine,
  settings: GameSettings,
  tick: Long,
  pxScreen: Float,
  pyScreen: Float,
  lightPositions: FloatArray,
  lightColors: Array<Color>,
  lightCount: Int,
  tilePx: Float,
) {
  val quality = settings.graphicsQuality
  if (engine.activeDungeon != null) {
    drawRect(Color(0x36080A18), size = size)
    drawCircle(Color(0x1E3CE5D0), radius = tilePx * 2.5f, center = Offset(pxScreen, pyScreen))
    return
  }

  val h = engine.timeOfDayHours
  val nightAlpha = when {
    h >= 21f || h < 5f -> 0.45f
    h in 18f..21f -> ((h - 18f) / 3f) * 0.45f
    h in 5f..7f -> ((7f - h) / 2f) * 0.45f
    else -> 0f
  }
  if (nightAlpha > 0.02f) {
    drawRect(Color(0xFF090E22).copy(alpha = nightAlpha), size = size)
    drawCircle(Color(0x28FFE08A), radius = tilePx * 2.4f, center = Offset(pxScreen, pyScreen))
    for (i in 0 until lightCount) {
      val pos = Offset(lightPositions[i * 2], lightPositions[i * 2 + 1])
      drawCircle(lightColors[i].copy(alpha = 0.24f), radius = tilePx * 2.5f, center = pos)
      if (quality.lightingPasses >= 2) {
        drawCircle(lightColors[i].copy(alpha = 0.14f), radius = tilePx * 3.4f, center = pos)
      }
    }
  } else if (h in 17f..19f) {
    drawRect(Color(0x1EE88B38), size = size)
  }

  val weatherMult = quality.weatherDensity
  when (engine.weather) {
    WeatherType.RAIN, WeatherType.STORM -> {
      val baseCount = if (engine.weather == WeatherType.STORM) 48 else 28
      val count = (baseCount * weatherMult).toInt().coerceAtLeast(8)
      for (i in 0 until count) {
        val rx = ((i * 173 + tick * 9) % size.width.toInt().coerceAtLeast(1)).toFloat()
        val ry = ((i * 251 + tick * 22) % size.height.toInt().coerceAtLeast(1)).toFloat()
        drawLine(
          color = Color(0x66A8D8FF),
          start = Offset(rx, ry),
          end = Offset(rx - 8f, ry + 22f),
          strokeWidth = 2f,
        )
      }
      if (engine.weather == WeatherType.STORM && abs(sin(tick * 0.03)) > 0.994) {
        drawRect(Color(0x28FFFFFF), size = size)
      }
    }
    WeatherType.SNOWFALL -> {
      val count = (32 * weatherMult).toInt().coerceAtLeast(8)
      for (i in 0 until count) {
        val wInt = size.width.toInt().coerceAtLeast(1)
        val hInt = size.height.toInt().coerceAtLeast(1)
        val sx = ((i * 197 + (sin(tick * 0.04f + i) * 35f).toInt()) % wInt).let {
          if (it < 0) it + size.width else it.toFloat()
        }
        val sy = ((i * 149 + tick * 6) % hInt).toFloat()
        drawCircle(Color(0xBBFFFFFF), radius = 3.5f, center = Offset(sx, sy))
      }
    }
    WeatherType.MIST -> {
      drawRect(Color(0x1CD8E6F2), size = size)
    }
    WeatherType.CLEAR -> Unit
  }
}
