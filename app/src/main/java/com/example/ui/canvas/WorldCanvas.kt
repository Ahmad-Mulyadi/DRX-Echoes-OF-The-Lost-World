package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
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
import kotlin.math.*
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
  var isRing = false
  var color = Color.White
}

private class ParticlePool(capacity: Int = 180) {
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
    isRing: Boolean = false,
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
    p.isRing = isRing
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

  // camState = [camTileX, camTileY, bossZoomScale]
  val camState = remember { floatArrayOf(engine.playerX, engine.playerY, 1f) }
  val pool = remember { ParticlePool(180) }
  val lightPositions = remember { FloatArray(64) }
  val lightRadii = remember { FloatArray(32) }
  val lightColors = remember { Array(32) { Color.White } }

  LaunchedEffect(settings.fpsLimit, settings.graphicsQuality, settings.cameraSensitivity) {
    var lastNanos = withFrameNanos { it }
    var accumNanos = 0L
    var ambientTimer = 0f
    var footprintTimer = 0f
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

      // Smooth Cinematic Camera with Dead-Zone, Directional Look-Ahead & Boss Zoom
      val targetX = engine.playerX + engine.inputMoveX * 0.72f
      val targetY = engine.playerY + engine.inputMoveY * 0.52f
      val dx = targetX - camState[0]
      val dy = targetY - camState[1]
      val camRate = 8.4f * settings.cameraSensitivity.coerceIn(0.6f, 1.6f)
      val lerpFactor = 1f - exp(-camRate * dt)
      if (abs(dx) > 0.16f || abs(dy) > 0.16f) {
        camState[0] += dx * lerpFactor
        camState[1] += dy * lerpFactor
      }
      if (abs(engine.playerX - camState[0]) > 18f || abs(engine.playerY - camState[1]) > 18f) {
        camState[0] = engine.playerX
        camState[1] = engine.playerY
      }
      val nearBoss = engine.enemies.any {
        it.hp > 0 && it.kind.isBoss && hypot(it.x - engine.playerX, it.y - engine.playerY) <= 13f
      }
      val targetBossZoom = if (nearBoss) 0.89f else 1.0f
      camState[2] += (targetBossZoom - camState[2]) * (1f - exp(-3.5f * dt))

      // Pooled ambient particles, water ripples, snow footprints & weapon sparks
      pool.update(dt)
      val cap = settings.graphicsQuality.particleCap
      ambientTimer += dt
      footprintTimer += dt

      val moving = hypot(engine.inputMoveX, engine.inputMoveY) > 0.12f
      if (moving && footprintTimer >= 0.16f) {
        footprintTimer = 0f
        val tile = engine.tileAt(engine.playerX.toInt(), engine.playerY.toInt())
        if (tile == TileType.SHALLOW_WATER) {
          pool.spawn(engine.playerX, engine.playerY + 0.34f, 0f, 0f, 0.55f, 3.6f, Color(0xFFA6F0FF), cap, isRing = true)
        } else if (tile == TileType.SNOW) {
          pool.spawn(engine.playerX, engine.playerY + 0.34f, 0f, 0f, 1.25f, 3.0f, Color(0xFF9BB8CF), cap)
        } else if (engine.isSprinting || engine.dodgeTimer > 0f) {
          pool.spawn(
            engine.playerX + (Random.nextFloat() - 0.5f) * 0.25f,
            engine.playerY + 0.32f,
            -engine.inputMoveX * 0.8f,
            -0.25f,
            0.35f,
            3.6f,
            Color(0xFFD6C9A9),
            cap,
          )
        }
      }

      val interval = when (settings.graphicsQuality) {
        GraphicsQuality.LOW -> 0.26f
        GraphicsQuality.MEDIUM -> 0.17f
        GraphicsQuality.HIGH -> 0.11f
        GraphicsQuality.ULTRA -> 0.075f
      }
      if (ambientTimer >= interval) {
        ambientTimer = 0f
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
          wx = camState[0] + (Random.nextFloat() * 15f - 7.5f),
          wy = camState[1] + (Random.nextFloat() * 9.5f - 4.75f),
          vx = (Random.nextFloat() - 0.3f) * 0.52f,
          vy = -0.34f - Random.nextFloat() * 0.34f,
          life = 1.65f,
          radius = 3.1f,
          color = pColor,
          cap = cap,
        )
        if (engine.attackAnimTimer > 0.12f || engine.heavyAnimTimer > 0.10f) {
          val swingCol = if (engine.activeHero == ProtagonistId.DERREX) Color(0xFFFF7A2F) else Color(0xFF3CE5D0)
          val count = if (engine.heavyAnimTimer > 0f) 3 else 1
          repeat(count) {
            pool.spawn(
              engine.playerX + (Random.nextFloat() - 0.5f) * 0.9f,
              engine.playerY + (Random.nextFloat() - 0.5f) * 0.9f,
              (Random.nextFloat() - 0.5f) * 3.0f,
              (Random.nextFloat() - 0.5f) * 3.0f,
              0.34f,
              if (engine.heavyAnimTimer > 0f) 4.6f else 3.8f,
              swingCol,
              cap,
            )
          }
        }
      }
    }
  }

  val labelPaint = remember {
    Paint().apply {
      isAntiAlias = true
      textSize = 21f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  }
  val outlinePaint = remember {
    Paint().apply {
      isAntiAlias = true
      textSize = 21f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      style = Paint.Style.STROKE
      strokeWidth = 4f
      color = android.graphics.Color.argb(210, 10, 14, 24)
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val tick = frameTick
    val animFrame = ((tick / 18L) % 2L).toInt()
    val idleBreathePx = (sin(tick * 0.11f) * 2.0f).roundToInt()

    val baseTilePx = (minOf(size.width, size.height) / 9.2f).coerceIn(46f, 84f)
    val tilePx = (baseTilePx * settings.cameraZoom.coerceIn(0.80f, 1.35f) * camState[2]).coerceIn(38f, 114f)

    val dung = engine.activeDungeon
    val mapSize = if (dung != null) DUNGEON_SIZE else WORLD_SIZE
    val maxWorldW = mapSize * tilePx
    val maxWorldH = mapSize * tilePx
    val shakeX = if (engine.cameraShakeTimer > 0f) sin(tick * 1.9f) * engine.cameraShakeStrength * tilePx * 0.35f else 0f
    val shakeY = if (engine.cameraShakeTimer > 0f) cos(tick * 2.3f) * engine.cameraShakeStrength * tilePx * 0.35f else 0f

    val rawCamX = camState[0] * tilePx - size.width / 2f
    val rawCamY = camState[1] * tilePx - size.height / 2f
    val camX = (if (maxWorldW > size.width) rawCamX.coerceIn(0f, maxWorldW - size.width) else rawCamX) + shakeX
    val camY = (if (maxWorldH > size.height) rawCamY.coerceIn(0f, maxWorldH - size.height) else rawCamY) + shakeY

    val isNight = dung == null && (engine.timeOfDayHours >= 18.2f || engine.timeOfDayHours < 6.2f)
    val sunVec = computeSunShadow(engine.timeOfDayHours, dung != null)

    // Atmospheric backdrop behind world bounds
    drawRect(
      brush = Brush.verticalGradient(
        colors = if (dung != null) {
          listOf(Color(0xFF0A0D18), Color(0xFF14182B))
        } else if (isNight) {
          listOf(Color(0xFF070C1C), Color(0xFF10203E))
        } else {
          listOf(Color(0xFF163D69), Color(0xFF1E5382))
        },
      ),
      size = size,
    )

    val minTx = (camX / tilePx).toInt().coerceAtLeast(0)
    val maxTx = ((camX + size.width) / tilePx).toInt().coerceAtMost(mapSize - 1)
    val minTy = (camY / tilePx).toInt().coerceAtLeast(0)
    val maxTy = ((camY + size.height) / tilePx).toInt().coerceAtMost(mapSize - 1)
    val tileInt = tilePx.toInt() + 1

    var lightCount = 0

    // 1. Chunk-Culled Animated Terrain Tiles + Micro Shading / Wetness / AO
    for (ty in minTy..maxTy) {
      for (tx in minTx..maxTx) {
        val t = engine.tileAt(tx, ty)
        val bmp = PixelArtAtlas.getTile(t, tx * 7 + ty * 13, animFrame)
        val sx = tx * tilePx - camX
        val sy = ty * tilePx - camY
        drawImage(
          image = bmp,
          dstOffset = IntOffset(sx.toInt(), sy.toInt()),
          dstSize = IntSize(tileInt, tileInt),
          filterQuality = FilterQuality.None,
        )
        val northTile = if (ty > 0) engine.tileAt(tx, ty - 1) else null
        val biome = if (dung != null) Biome.CRYSTAL_CAVERNS else engine.world.biomes[ty][tx]
        drawTileMicroLighting(
          tile = t,
          biome = biome,
          sx = sx,
          sy = sy,
          tilePx = tilePx,
          tick = tick,
          tx = tx,
          ty = ty,
          weather = engine.weather,
          ambientOcclusion = settings.ambientOcclusion,
          northTile = northTile,
        )
        if (lightCount < 32 && t == TileType.LAVA_HAZARD && ((tx + ty) % 3 == 0)) {
          lightPositions[lightCount * 2] = sx + tilePx * 0.5f
          lightPositions[lightCount * 2 + 1] = sy + tilePx * 0.5f
          lightRadii[lightCount] = 2.6f
          lightColors[lightCount] = Color(0xFFFF6E24)
          lightCount++
        }
      }
    }

    // 2. Props & Buildings with Dynamic Sun-Angled Shadows & Foreground Canopy Auto-Fade
    val propMap = dung?.props ?: engine.world.props
    for (ty in minTy..maxTy) {
      for (tx in minTx..maxTx) {
        val prop = propMap[WorldGenerator.tileKey(tx, ty)] ?: continue
        if (prop.respawnTimer > 0f) continue
        val sx = tx * tilePx - camX
        val sy = ty * tilePx - camY
        if (prop.type.solid) {
          drawDirectionalShadow(
            cx = sx + tilePx * 0.50f,
            baseY = sy + tilePx * 0.88f,
            widthPx = tilePx * 0.78f,
            heightPx = tilePx * 0.28f,
            shadowQuality = settings.shadowQuality,
            sun = sunVec,
          )
        }
        val bmp = PixelArtAtlas.getProp(prop.type, animFrame, isNight)
        val scale = when (prop.type) {
          PropType.ROYAL_KEEP, PropType.ROYAL_VILLA -> 1.56f
          PropType.VILLAGE_HOUSE, PropType.PLAYER_CABIN, PropType.VEHICLE_GARAGE -> 1.38f
          PropType.OAK_TREE, PropType.PINE_TREE, PropType.PALM_TREE, PropType.DEAD_TREE -> 1.20f
          else -> 1.0f
        }
        val isTallCover = prop.type == PropType.OAK_TREE || prop.type == PropType.PINE_TREE ||
          prop.type == PropType.PALM_TREE || prop.type == PropType.DEAD_TREE ||
          prop.type == PropType.VILLAGE_HOUSE || prop.type == PropType.PLAYER_CABIN ||
          prop.type == PropType.ROYAL_KEEP || prop.type == PropType.ROYAL_VILLA
        val occludingHero = isTallCover &&
          (ty + 0.5f) > engine.playerY &&
          (ty + 0.5f - engine.playerY) <= 1.35f &&
          abs(tx + 0.5f - engine.playerX) <= 1.15f

        val drawSz = (tilePx * scale).toInt()
        val off = ((drawSz - tilePx) / 2f).toInt()
        drawImage(
          image = bmp,
          dstOffset = IntOffset(sx.toInt() - off, sy.toInt() - off),
          dstSize = IntSize(drawSz, drawSz),
          alpha = if (occludingHero) 0.48f else 1f,
          filterQuality = FilterQuality.None,
        )

        if (lightCount < 32) {
          val lightSpec: Pair<Color, Float>? = when (prop.type) {
            PropType.CAMPFIRE -> Color(0xFFFF8C2B) to 3.4f
            PropType.LANTERN -> Color(0xFFFFD66B) to 2.9f
            PropType.WAYSTONE, PropType.DUNGEON_PORTAL, PropType.FINAL_ALTAR -> Color(0xFF3CE5D0) to 3.4f
            PropType.CRYSTAL_ORE -> Color(0xFF54B6FF) to 2.3f
            PropType.VILLAGE_HOUSE, PropType.PLAYER_CABIN, PropType.ROYAL_KEEP, PropType.ROYAL_VILLA ->
              if (isNight) Color(0xFFFFC95C) to 2.8f else null
            else -> null
          }
          if (lightSpec != null) {
            lightPositions[lightCount * 2] = sx + tilePx * 0.5f
            lightPositions[lightCount * 2 + 1] = sy + tilePx * 0.5f
            lightColors[lightCount] = lightSpec.first
            lightRadii[lightCount] = lightSpec.second
            lightCount++
          }
        }
      }
    }

    // 3. Dropped Items
    val pulse = sin(tick * 0.12f) * 3.5f
    for (drop in engine.drops) {
      val sx = drop.x * tilePx - camX
      val sy = drop.y * tilePx - camY + pulse
      if (sx < -tilePx || sx > size.width + tilePx || sy < -tilePx || sy > size.height + tilePx) continue
      val key = GameRegistry.items[drop.itemId]?.iconKey ?: "coin"
      drawCircle(Color(0x38FFE073), radius = tilePx * 0.28f, center = Offset(sx, sy))
      drawImage(
        image = PixelArtAtlas.getItemIcon(key),
        dstOffset = IntOffset((sx - tilePx * 0.27f).toInt(), (sy - tilePx * 0.27f).toInt()),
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
        drawDirectionalShadow(sx, sy + tilePx * 0.36f, tilePx * 0.56f, tilePx * 0.22f, settings.shadowQuality, sunVec)
        drawImage(
          image = PixelArtAtlas.getNpc(npc.role),
          dstOffset = IntOffset((sx - tilePx * 0.48f).toInt(), (sy - tilePx * 0.48f).toInt() + idleBreathePx / 2),
          dstSize = IntSize((tilePx * 0.96f).toInt(), (tilePx * 0.96f).toInt()),
          filterQuality = FilterQuality.None,
        )
        drawContext.canvas.nativeCanvas.drawText(npc.name, sx, sy - tilePx * 0.55f, outlinePaint)
        labelPaint.color = android.graphics.Color.rgb(244, 236, 216)
        drawContext.canvas.nativeCanvas.drawText(npc.name, sx, sy - tilePx * 0.55f, labelPaint)
      }
    }

    // 5. Enemies & Guardians
    for (enemy in engine.enemies) {
      if (enemy.hp <= 0) continue
      val sx = enemy.x * tilePx - camX
      val sy = enemy.y * tilePx - camY
      if (sx < -tilePx * 2 || sx > size.width + tilePx * 2 || sy < -tilePx * 2 || sy > size.height + tilePx * 2) continue

      val mult = if (enemy.kind.isBoss) 1.66f else 1.04f
      val drawSz = (tilePx * mult).toInt()
      drawDirectionalShadow(sx, sy + drawSz * 0.38f, drawSz * 0.64f, drawSz * 0.22f, settings.shadowQuality, sunVec)
      if (enemy.telegraphTimer > 0f) {
        val pulseR = tilePx * (1.25f + 0.25f * sin(tick * 0.35f))
        drawCircle(
          color = Color(0x88FF2E63),
          radius = pulseR,
          center = Offset(sx, sy),
          style = Stroke(width = 4.5f),
        )
      }
      drawImage(
        image = PixelArtAtlas.getEnemy(enemy.kind),
        dstOffset = IntOffset((sx - drawSz / 2).toInt(), (sy - drawSz / 2).toInt()),
        dstSize = IntSize(drawSz, drawSz),
        alpha = if (enemy.hitFlash > 0f) 0.55f else 1f,
        filterQuality = FilterQuality.None,
      )
      if (enemy.hp < enemy.maxHp && !enemy.kind.isBoss) {
        val barW = tilePx * 0.90f
        val barH = 6f
        val bx = sx - barW / 2f
        val by = sy - drawSz / 2f - 10f
        drawRect(Color(0xD90A0E18), Offset(bx - 1f, by - 1f), Size(barW + 2f, barH + 2f))
        drawRect(
          Color(0xFFE84F5A),
          Offset(bx, by),
          Size(barW * (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f), barH),
        )
      }
    }

    // 6. Inactive AI Partner Hero + Active Vehicle + Active Hero (32x32 8-dir Sprites)
    val heroSz = (tilePx * 1.10f).toInt()
    val partner = engine.partnerState
    val partnerScreenX = partner.x * tilePx - camX
    val partnerScreenY = partner.y * tilePx - camY
    val mounted = engine.garageState.mountedVehicle

    if (mounted == null) {
      val partnerAct = engine.partnerActionState()
      drawDirectionalShadow(partnerScreenX, partnerScreenY + heroSz * 0.38f, heroSz * 0.56f, heroSz * 0.20f, settings.shadowQuality, sunVec)
      drawImage(
        image = PixelArtAtlas.getHeroFrame(engine.partnerHero, partner.dir, partner.walkStepFrame, partnerAct),
        dstOffset = IntOffset(
          (partnerScreenX - heroSz / 2).toInt(),
          (partnerScreenY - heroSz / 2).toInt() + if (partnerAct == HeroActionState.IDLE) idleBreathePx else 0,
        ),
        dstSize = IntSize(heroSz, heroSz),
        filterQuality = FilterQuality.None,
      )
      drawContext.canvas.nativeCanvas.drawText(engine.partnerHero.displayName, partnerScreenX, partnerScreenY - heroSz * 0.56f, outlinePaint)
      labelPaint.color = if (engine.partnerHero == ProtagonistId.NANAY) android.graphics.Color.rgb(60, 229, 208) else android.graphics.Color.rgb(255, 138, 66)
      drawContext.canvas.nativeCanvas.drawText(engine.partnerHero.displayName, partnerScreenX, partnerScreenY - heroSz * 0.56f, labelPaint)
    }

    val pxScreen = engine.playerX * tilePx - camX
    val pyScreen = engine.playerY * tilePx - camY
    val jumpProgress = if (engine.jumpTimer > 0f) sin((engine.jumpTimer / 0.36f) * PI).toFloat() else 0f
    val jumpOffset = jumpProgress * tilePx * 0.44f
    val activeAct = engine.activeHeroActionState()

    if (mounted != null) {
      val vSz = (tilePx * 1.56f).toInt()
      drawDirectionalShadow(pxScreen, pyScreen + vSz * 0.28f, vSz * 0.78f, vSz * 0.24f, settings.shadowQuality, sunVec, jumpProgress)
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
      drawDirectionalShadow(pxScreen, pyScreen + heroSz * 0.38f, heroSz * 0.60f, heroSz * 0.22f, settings.shadowQuality, sunVec, jumpProgress)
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
        radius = tilePx * (0.98f - engine.switchFlashTimer * 0.45f),
        center = Offset(pxScreen, pyScreen),
        style = Stroke(width = 5f),
      )
    }

    if (engine.synergyNovaTimer > 0f) {
      val prog = 1f - (engine.synergyNovaTimer / 0.6f)
      drawCircle(Color(0xFF3CE5D0).copy(alpha = 1f - prog), radius = tilePx * (1.0f + prog * 3.5f), center = Offset(pxScreen, pyScreen), style = Stroke(width = 10f))
      drawCircle(Color(0xFFFF7A2F).copy(alpha = (1f - prog) * 0.85f), radius = tilePx * (0.6f + prog * 2.7f), center = Offset(pxScreen, pyScreen), style = Stroke(width = 7f))
    }

    if (engine.attackAnimTimer > 0f || engine.heavyAnimTimer > 0f) {
      val startDeg = when (engine.playerDir) {
        1 -> -135f; 2 -> 135f; 3 -> -45f; 4 -> 90f; 5 -> 0f; 6 -> 180f; 7 -> -90f; else -> 45f
      }
      val isHeavy = engine.heavyAnimTimer > 0f
      val arcSize = tilePx * (if (isHeavy) 2.35f else 1.85f)
      val arcCol = if (engine.activeHero == ProtagonistId.DERREX) Color(0xFFFF7A2F) else Color(0xFF3CE5D0)
      drawArc(
        color = arcCol.copy(alpha = if (isHeavy) 0.90f else 0.78f),
        startAngle = startDeg - (if (isHeavy) 25f else 0f),
        sweepAngle = if (isHeavy) 140f else 90f,
        useCenter = false,
        topLeft = Offset(pxScreen - arcSize / 2f, pyScreen - arcSize / 2f),
        size = Size(arcSize, arcSize),
        style = Stroke(width = if (isHeavy) 12f else 8f),
      )
    }

    // 7. Pooled Environment, Water Ripples, Footprints & Combat Particles
    for (p in pool.items) {
      if (!p.active) continue
      val sx = p.wx * tilePx - camX
      val sy = p.wy * tilePx - camY
      if (sx < -24f || sx > size.width + 24f || sy < -24f || sy > size.height + 24f) continue
      val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
      if (p.isRing) {
        drawCircle(
          color = p.color.copy(alpha = progress * 0.72f),
          radius = p.radius * (1f + (1f - progress) * 2.4f),
          center = Offset(sx, sy),
          style = Stroke(width = 2.2f),
        )
      } else {
        drawCircle(p.color.copy(alpha = progress * 0.80f), radius = p.radius, center = Offset(sx, sy))
      }
    }

    // 8. Projectiles with Optional Selective Bloom
    for (p in engine.projectiles) {
      val sx = p.x * tilePx - camX
      val sy = p.y * tilePx - camY
      val col = Color(p.colorHex)
      if (settings.bloomEnabled) {
        drawCircle(col.copy(alpha = 0.24f), radius = 20f, center = Offset(sx, sy))
      }
      drawCircle(col.copy(alpha = 0.45f), radius = 13f, center = Offset(sx, sy))
      drawCircle(col, radius = 8.5f, center = Offset(sx, sy))
      drawCircle(Color.White, radius = 3.8f, center = Offset(sx, sy))
      if (lightCount < 32 && settings.lightingQuality >= 1) {
        lightPositions[lightCount * 2] = sx
        lightPositions[lightCount * 2 + 1] = sy
        lightColors[lightCount] = col
        lightRadii[lightCount] = 1.6f
        lightCount++
      }
    }

    // 9. Outlined Floating Combat / Loot Numbers
    for (ft in engine.floatingTexts) {
      val sx = ft.x * tilePx - camX
      val sy = ft.y * tilePx - camY
      drawContext.canvas.nativeCanvas.drawText(ft.text, sx, sy, outlinePaint)
      labelPaint.color = ft.colorHex.toInt()
      drawContext.canvas.nativeCanvas.drawText(ft.text, sx, sy, labelPaint)
    }

    // 10. AAA Lighting, Shadows, GI, Volumetric Rays, Biome Grading, Weather & Transitions
    drawAaaAtmosphereAndLighting(
      engine = engine,
      settings = settings,
      tick = tick,
      pxScreen = pxScreen,
      pyScreen = pyScreen,
      lightPositions = lightPositions,
      lightColors = lightColors,
      lightRadii = lightRadii,
      lightCount = lightCount,
      tilePx = tilePx,
    )
  }
}
