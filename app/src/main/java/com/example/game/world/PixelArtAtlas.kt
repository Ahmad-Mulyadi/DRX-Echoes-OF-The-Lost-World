package com.example.game.world

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.game.model.*

private class PixelGrid(val w: Int, val h: Int) {
  private val pixels = IntArray(w * h)

  fun set(x: Int, y: Int, argb: Int) {
    if (x in 0 until w && y in 0 until h) {
      pixels[y * w + x] = argb
    }
  }

  fun get(x: Int, y: Int): Int =
    if (x in 0 until w && y in 0 until h) pixels[y * w + x] else 0

  fun fill(argb: Int) {
    pixels.fill(argb)
  }

  fun rect(x: Int, y: Int, rw: Int, rh: Int, argb: Int) {
    for (yy in y until y + rh) {
      for (xx in x until x + rw) {
        set(xx, yy, argb)
      }
    }
  }

  fun circle(cx: Int, cy: Int, r: Int, argb: Int) {
    val r2 = r * r
    for (yy in (cy - r)..(cy + r)) {
      for (xx in (cx - r)..(cx + r)) {
        val dx = xx - cx
        val dy = yy - cy
        if (dx * dx + dy * dy <= r2) set(xx, yy, argb)
      }
    }
  }

  fun ellipse(cx: Int, cy: Int, rx: Int, ry: Int, argb: Int) {
    val rx2 = (rx * rx).coerceAtLeast(1)
    val ry2 = (ry * ry).coerceAtLeast(1)
    for (yy in (cy - ry)..(cy + ry)) {
      for (xx in (cx - rx)..(cx + rx)) {
        val dx = (xx - cx).toFloat()
        val dy = (yy - cy).toFloat()
        if ((dx * dx) / rx2 + (dy * dy) / ry2 <= 1f) set(xx, yy, argb)
      }
    }
  }

  fun applyOutline(outlineColor: Int = 0xFF0E1320.toInt()) {
    val copy = pixels.copyOf()
    for (y in 0 until h) {
      for (x in 0 until w) {
        if ((copy[y * w + x] ushr 24) != 0) continue
        val hasNeighbor =
          (x > 0 && (copy[y * w + x - 1] ushr 24) > 128) ||
            (x + 1 < w && (copy[y * w + x + 1] ushr 24) > 128) ||
            (y > 0 && (copy[(y - 1) * w + x] ushr 24) > 128) ||
            (y + 1 < h && (copy[(y + 1) * w + x] ushr 24) > 128)
        if (hasNeighbor) pixels[y * w + x] = outlineColor
      }
    }
  }

  fun toImageBitmap(): ImageBitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    return bmp.asImageBitmap()
  }
}

object PixelArtAtlas {

  private val tileCache = HashMap<Int, ImageBitmap>()
  private val propCache = HashMap<Int, ImageBitmap>()
  private val npcCache = HashMap<NpcRole, ImageBitmap>()
  private val enemyCache = HashMap<EnemyKind, ImageBitmap>()
  private val itemIconCache = HashMap<String, ImageBitmap>()
  private val heroSprites = HashMap<Int, ImageBitmap>()
  private val heroPortraits = HashMap<Int, ImageBitmap>()
  private val vehicleCache = HashMap<Int, ImageBitmap>()
  private var companionPortrait: ImageBitmap? = null

  fun getTile(type: TileType, variant: Int = 0, animFrame: Int = 0): ImageBitmap {
    val v = variant and 3
    val f = if (type == TileType.DEEP_WATER || type == TileType.SHALLOW_WATER || type == TileType.LAVA_HAZARD) (animFrame and 1) else 0
    val key = (type.ordinal * 8) + (v * 2) + f
    return tileCache.getOrPut(key) { buildTile(type, v, f) }
  }

  fun getProp(type: PropType, animFrame: Int = 0, isNight: Boolean = false): ImageBitmap {
    val f = when (type) {
      PropType.CAMPFIRE, PropType.WAYSTONE, PropType.DUNGEON_PORTAL,
      PropType.FINAL_ALTAR, PropType.OAK_TREE, PropType.PINE_TREE, PropType.PALM_TREE,
      PropType.LANTERN, PropType.CRYSTAL_ORE -> animFrame and 1
      else -> 0
    }
    val nightBit = if (isNight && (type == PropType.VILLAGE_HOUSE || type == PropType.PLAYER_CABIN || type == PropType.ROYAL_KEEP || type == PropType.ROYAL_VILLA || type == PropType.VEHICLE_GARAGE)) 1 else 0
    val key = (type.ordinal * 4) + (f * 2) + nightBit
    return propCache.getOrPut(key) { buildProp(type, f, nightBit == 1) }
  }

  fun getNpc(role: NpcRole): ImageBitmap =
    npcCache.getOrPut(role) { buildNpc(role) }

  fun getEnemy(kind: EnemyKind): ImageBitmap =
    enemyCache.getOrPut(kind) { buildEnemy(kind) }

  /**
   * 32x32 High-Detail Outlined Protagonist Sprites with 8 directions (0=S, 1=N, 2=W, 3=E, 4=SW, 5=SE, 6=NW, 7=NE)
   * and rich action states (IDLE, WALK, SPRINT, JUMP, ATTACK, DODGE, DAMAGE, RIDE).
   */
  fun getHeroFrame(
    hero: ProtagonistId,
    dir: Int,
    step: Int,
    action: HeroActionState = HeroActionState.IDLE,
  ): ImageBitmap {
    val d = dir.coerceIn(0, 7)
    val s = step and 1
    val key = (hero.ordinal * 256) + (d * 16) + (action.ordinal * 2) + s
    return heroSprites.getOrPut(key) { buildProtagonistSprite32(hero, d, s, action) }
  }

  fun getPlayerFrame(dir: Int, step: Int): ImageBitmap =
    getHeroFrame(ProtagonistId.DERREX, dir, step)

  /**
   * 48x48 Multi-Expression Protagonist Portraits.
   */
  fun getProtagonistPortrait(
    hero: ProtagonistId,
    mood: PortraitMood = PortraitMood.NORMAL,
  ): ImageBitmap {
    val key = hero.ordinal * 16 + mood.ordinal
    return heroPortraits.getOrPut(key) { buildProtagonistPortrait48(hero, mood) }
  }

  fun getHeroPortrait(): ImageBitmap =
    getProtagonistPortrait(ProtagonistId.NANAY, PortraitMood.NORMAL)

  fun getCompanionPortrait(): ImageBitmap =
    companionPortrait ?: buildCompanionPortrait48().also { companionPortrait = it }

  fun getVehicleSprite(kind: VehicleKind, dir: Int): ImageBitmap {
    val key = kind.ordinal * 8 + (dir.coerceIn(0, 7))
    return vehicleCache.getOrPut(key) { buildVehicleSprite(kind, dir.coerceIn(0, 7)) }
  }

  fun getItemIcon(iconKey: String): ImageBitmap =
    itemIconCache.getOrPut(iconKey) { buildItemIcon(iconKey) }

  private fun c(hex: Long): Int = hex.toInt()

  private fun buildTile(type: TileType, v: Int, f: Int): ImageBitmap {
    val g = PixelGrid(16, 16)
    when (type) {
      TileType.DEEP_WATER -> {
        g.fill(c(0xFF0F355C))
        val shift = f * 3
        g.rect(0, 0, 16, 2, c(0xFF133F6E))
        g.rect((v * 3 + shift) % 10, 3, 5, 1, c(0xFF1D5A94))
        g.rect((v * 5 + 4 - shift + 12) % 10, 8, 6, 1, c(0xFF2873B8))
        g.rect((v * 2 + shift + 2) % 11, 13, 4, 1, c(0xFF3E94D4))
        g.set((v * 7 + 2 + shift) % 14, 12, c(0xFF8BE2FF))
        if (v == 1) g.set((v * 3 + shift + 1) % 14, 4, c(0xFFA6F0FF))
      }
      TileType.SHALLOW_WATER -> {
        g.fill(c(0xFF2378A6))
        val shift = f * 2
        g.rect(0, 6, 16, 1, c(0xFF2985B5))
        g.rect((v * 4 + 1 + shift) % 10, 3, 5, 1, c(0xFF56BCE3))
        g.rect((v * 3 + 6 - shift + 10) % 10, 10, 5, 1, c(0xFF93E6FC))
        g.set((v * 2 + shift) % 15, 7, c(0xFF3FA2D0))
        g.set((v * 6 + shift) % 14, 14, c(0xFFD6FAFF))
      }
      TileType.SAND -> {
        g.fill(c(0xFFE3BE76))
        g.rect((v * 3 + 2) % 12, 3, 5, 1, c(0xFFCEA052))
        g.rect((v * 5 + 7) % 11, 10, 5, 1, c(0xFFF7DEA3))
        g.rect((v * 4 + 1) % 12, 13, 3, 1, c(0xFFD4A85D))
        g.set((v * 7 + 1) % 15, 7, c(0xFFB88A40))
        if (v == 3) {
          g.rect(10, 12, 2, 2, c(0xFFFFF2D6))
          g.set(11, 13, c(0xFFE8A4B4))
        }
      }
      TileType.GRASS -> {
        g.fill(c(0xFF3D8A40))
        g.rect(0, 0, 16, 1, c(0xFF47994A))
        g.rect((v * 4 + 1) % 11, 5, 3, 2, c(0xFF347837))
        g.set((v * 3 + 2) % 14, 4, c(0xFF5EB859))
        g.set((v * 3 + 2) % 14, 3, c(0xFF83DE7A))
        g.set((v * 5 + 8) % 14, 11, c(0xFF2B632E))
        g.set((v * 5 + 9) % 14, 10, c(0xFF58B056))
        g.set((v * 2 + 5) % 14, 7, c(0xFF66C260))
        if (v == 2) {
          g.set(11, 5, c(0xFFF7E46D))
          g.set(12, 6, c(0xFFFFFFFF))
          g.set(4, 12, c(0xFF68C5FF))
        } else if (v == 3) {
          g.set(3, 4, c(0xFFFF88A8))
          g.set(9, 12, c(0xFF91E87F))
          g.set(10, 12, c(0xFF72D468))
        }
      }
      TileType.DARK_GRASS -> {
        g.fill(c(0xFF285C31))
        g.rect((v * 3 + 2) % 11, 8, 3, 2, c(0xFF214E29))
        g.set((v * 4 + 3) % 14, 4, c(0xFF3A7F44))
        g.set((v * 4 + 3) % 14, 3, c(0xFF53A65B))
        g.set((v * 6 + 9) % 14, 12, c(0xFF1A3D20))
        if (v == 1) {
          g.set(10, 6, c(0xFF62B86A))
          g.set(4, 11, c(0xFF4BA85E))
        }
      }
      TileType.DIRT_PATH -> {
        g.fill(c(0xFFAE7F4F))
        g.rect((v * 3 + 1) % 11, 4, 4, 2, c(0xFF94663C))
        g.rect((v * 5 + 6) % 11, 11, 4, 2, c(0xFFC79B6B))
        g.set((v * 7 + 3) % 14, 8, c(0xFF784F2A))
        g.set((v * 2 + 9) % 14, 2, c(0xFFD9B284))
        if (v == 0) g.rect(6, 13, 2, 1, c(0xFF8C94A3))
      }
      TileType.STONE_FLOOR -> {
        g.fill(c(0xFF6A7485))
        g.rect(0, 0, 16, 1, c(0xFF454D5C))
        g.rect(0, 8, 16, 1, c(0xFF454D5C))
        g.rect(7, 0, 1, 8, c(0xFF454D5C))
        g.rect(3, 8, 1, 8, c(0xFF454D5C))
        g.rect(12, 8, 1, 8, c(0xFF454D5C))
        g.rect(1, 1, 5, 1, c(0xFF929EB3))
        g.rect(9, 9, 3, 1, c(0xFF929EB3))
        g.rect(1, 7, 5, 1, c(0xFF555E6E))
      }
      TileType.SNOW -> {
        g.fill(c(0xFFD9E9F5))
        g.rect((v * 3 + 2) % 11, 4, 5, 1, c(0xFFFFFFFF))
        g.rect((v * 5 + 6) % 11, 11, 5, 1, c(0xFFA9C7DE))
        g.set((v * 4 + 1) % 14, 8, c(0xFFF0F8FF))
      }
      TileType.ICE -> {
        g.fill(c(0xFF72C0DE))
        g.rect(2, 2, 6, 1, c(0xFFD4F5FF))
        g.rect(7, 9, 6, 1, c(0xFFC9F2FF))
        g.rect(3, 12, 3, 1, c(0xFF55A0BF))
        g.set(12, 4, c(0xFFFFFFFF))
      }
      TileType.CAVERN_FLOOR -> {
        g.fill(c(0xFF2F2747))
        g.rect((v * 3 + 2) % 11, 5, 4, 2, c(0xFF463C66))
        g.rect((v * 5 + 7) % 11, 10, 3, 1, c(0xFF211B33))
        g.set((v * 6 + 4) % 14, 12, c(0xFF5EDBFF))
        if (v == 2) g.set(11, 4, c(0xFFB18CFF))
      }
      TileType.ROYAL_PLAZA -> {
        g.fill(c(0xFF98A3B8))
        g.rect(0, 0, 16, 1, c(0xFFE6BD60))
        g.rect(0, 8, 16, 1, c(0xFF667187))
        g.rect(8, 0, 1, 16, c(0xFF667187))
        g.rect(2, 2, 5, 1, c(0xFFC6D1E6))
        g.rect(2, 3, 4, 3, c(0xFFAEB9CF))
        g.rect(10, 10, 4, 4, c(0xFFAEB9CF))
      }
      TileType.VOLCANO_FLOOR -> {
        g.fill(c(0xFF361D1B))
        g.rect((v * 3 + 2) % 11, 4, 4, 2, c(0xFF542E27))
        g.rect((v * 4 + 5) % 11, 12, 3, 1, c(0xFF241110))
        g.set((v * 5 + 3) % 14, 11, c(0xFFFF6B2E))
      }
      TileType.LAVA_HAZARD -> {
        g.fill(c(0xFFD63B1A))
        val shift = f * 3
        g.rect((v * 4 + shift) % 10, 4, 5, 2, c(0xFFFF9526))
        g.rect((v * 3 + 6 - shift + 10) % 10, 10, 4, 2, c(0xFFFFEA66))
        g.set((v * 5 + shift) % 13, 7, c(0xFFFFF59E))
      }
      TileType.OBSIDIAN_FLOOR -> {
        g.fill(c(0xFF1B1326))
        g.rect((v * 4 + 1) % 11, 3, 4, 1, c(0xFF392952))
        if (v == 1) g.rect(5, 10, 4, 1, c(0xFFA855FF))
      }
      TileType.WOOD_BRIDGE, TileType.WOOD_FLOOR -> {
        g.fill(c(0xFF87552F))
        for (y in listOf(0, 4, 8, 12)) {
          g.rect(0, y, 16, 1, c(0xFF4D2D16))
          g.rect(1, y + 1, 14, 1, c(0xFFA87042))
        }
        g.rect(2, 1, 1, 14, c(0xFF6B4124))
        g.rect(13, 1, 1, 14, c(0xFF6B4124))
      }
      TileType.TILLED_SOIL -> {
        g.fill(c(0xFF6E492A))
        for (y in listOf(2, 6, 10, 14)) g.rect(1, y, 14, 2, c(0xFF4F3119))
      }
      TileType.WATERED_SOIL -> {
        g.fill(c(0xFF452C19))
        for (y in listOf(2, 6, 10, 14)) {
          g.rect(1, y, 14, 2, c(0xFF2B190C))
          g.set(4 + y % 5, y, c(0xFF5FA0DB))
        }
      }
      TileType.WALL_CLIFF -> {
        g.fill(c(0xFF454B59))
        g.rect(0, 0, 16, 4, c(0xFF748096))
        g.rect(0, 0, 16, 1, c(0xFF98A6BD))
        g.rect(0, 13, 16, 3, c(0xFF202430))
        g.rect(4, 5, 3, 4, c(0xFF323745))
        g.rect(10, 7, 4, 4, c(0xFF323745))
      }
      TileType.WALL_RUIN -> {
        g.fill(c(0xFF5A6270))
        g.rect(0, 0, 16, 3, c(0xFF939EB0))
        g.rect(2, 5, 5, 3, c(0xFF3F4652))
        g.rect(9, 9, 5, 3, c(0xFF3F4652))
        g.rect(1, 2, 4, 2, c(0xFF4EA655))
      }
      TileType.DUNGEON_FLOOR -> {
        g.fill(c(0xFF252A38))
        g.rect(0, 0, 16, 1, c(0xFF181C29))
        g.rect(0, 0, 1, 16, c(0xFF181C29))
        g.rect(8, 8, 1, 8, c(0xFF181C29))
        g.rect(2, 2, 4, 1, c(0xFF333B52))
        g.set((v * 3 + 4) % 13, 5, c(0xFF465270))
      }
      TileType.DUNGEON_WALL -> {
        g.fill(c(0xFF151824))
        g.rect(0, 0, 16, 5, c(0xFF3D4761))
        g.rect(0, 0, 16, 1, c(0xFF5B698C))
        g.rect(2, 7, 5, 4, c(0xFF272D3E))
        g.rect(9, 7, 5, 4, c(0xFF272D3E))
      }
      TileType.DUNGEON_GATE_LOCKED -> {
        g.fill(c(0xFF291A2C))
        g.rect(2, 0, 2, 16, c(0xFF8690A6))
        g.rect(7, 0, 2, 16, c(0xFF8690A6))
        g.rect(12, 0, 2, 16, c(0xFF8690A6))
        g.rect(0, 6, 16, 3, c(0xFFE0A73E))
      }
    }
    return g.toImageBitmap()
  }

  private fun buildProp(type: PropType, f: Int, isNight: Boolean = false): ImageBitmap {
    val g = PixelGrid(24, 24)
    val sway = f
    val winGlow = if (isNight) c(0xFFFFD859) else c(0xFF8BC4EB)
    val winCore = if (isNight) c(0xFFFFF3B0) else c(0xFFD6F2FF)
    when (type) {
      PropType.OAK_TREE -> {
        g.rect(10, 14, 4, 9, c(0xFF5E381D))
        g.rect(11, 15, 1, 7, c(0xFF945D34))
        g.rect(9, 21, 6, 2, c(0xFF472914))
        g.circle(12 + sway, 10, 8, c(0xFF17451D))
        g.circle(11 + sway, 8, 7, c(0xFF2E7A32))
        g.circle(14 + sway, 10, 4, c(0xFF236127))
        g.circle(10 + sway, 6, 4, c(0xFF56B550))
        g.set(9 + sway, 5, c(0xFF8AE67E))
        g.set(13 + sway, 8, c(0xFF72CF68))
      }
      PropType.PINE_TREE -> {
        g.rect(10, 16, 4, 7, c(0xFF52311A))
        g.rect(11, 17, 1, 5, c(0xFF7D4E2B))
        for (i in 0..5) g.rect(12 - i + sway, 2 + i, i * 2 + 1, 2, c(0xFF16422D))
        for (i in 0..7) g.rect(12 - i, 8 + i, i * 2 + 1, 2, c(0xFF266E4B))
        g.rect(11 + sway, 3, 2, 2, c(0xFFCFF2FF))
        g.rect(8, 10, 3, 2, c(0xFFCFF2FF))
        g.rect(14, 13, 2, 1, c(0xFF419E6F))
      }
      PropType.PALM_TREE -> {
        g.rect(11, 9, 2, 14, c(0xFF85562E))
        g.rect(11, 11, 1, 10, c(0xFFB37D4D))
        g.rect(3 + sway, 6, 18, 2, c(0xFF3FA142))
        g.rect(6 + sway, 4, 12, 2, c(0xFF69D45F))
        g.rect(2 + sway, 8, 5, 2, c(0xFF296E2B))
        g.rect(17 + sway, 8, 5, 2, c(0xFF296E2B))
        g.rect(10, 8, 2, 2, c(0xFF59381F))
      }
      PropType.DEAD_TREE -> {
        g.rect(10, 9, 4, 14, c(0xFF2A2036))
        g.rect(11, 10, 1, 12, c(0xFF423354))
        g.rect(4, 5, 6, 2, c(0xFF47375C))
        g.rect(14, 6, 6, 2, c(0xFF47375C))
        g.rect(11, 2, 2, 8, c(0xFF47375C))
        g.set(6, 4, c(0xFFBA6BFF))
        g.set(17, 5, c(0xFF9C4BE8))
      }
      PropType.ROCK -> {
        g.ellipse(12, 14, 7, 5, c(0xFF474F5E))
        g.ellipse(11, 13, 6, 4, c(0xFF798499))
        g.rect(8, 10, 4, 2, c(0xFFB5C2D6))
      }
      PropType.IRON_ORE -> {
        g.ellipse(12, 14, 7, 5, c(0xFF444A59))
        g.ellipse(11, 13, 6, 4, c(0xFF6A7285))
        g.rect(7, 11, 3, 3, c(0xFFE08C4E))
        g.rect(13, 13, 3, 2, c(0xFFF7B87E))
      }
      PropType.CRYSTAL_ORE -> {
        g.rect(6, 11, 4, 10, c(0xFF2A79DB))
        g.rect(10, 4, 4, 17, if (f == 0) c(0xFF54AEFF) else c(0xFF70C4FF))
        g.rect(14, 9, 4, 12, c(0xFF48E5DC))
        g.rect(11, 6, 2, 5, c(0xFFE5FFFF))
      }
      PropType.BERRY_BUSH -> {
        g.circle(12, 13, 7, c(0xFF225C28))
        g.circle(11, 12, 6, c(0xFF409442))
        g.circle(10, 10, 3, c(0xFF60BD5C))
        g.rect(7, 10, 2, 2, c(0xFFE83E50))
        g.rect(13, 9, 2, 2, c(0xFFE83E50))
        g.rect(11, 14, 2, 2, c(0xFFFF6678))
      }
      PropType.HERB_PATCH -> {
        g.rect(6, 13, 3, 7, c(0xFF4BC462))
        g.rect(11, 10, 3, 10, c(0xFF74EB85))
        g.rect(16, 13, 3, 7, c(0xFF4BC462))
        g.rect(12, 8, 2, 2, c(0xFF9DF7FF))
      }
      PropType.CACTUS -> {
        g.rect(10, 5, 4, 17, c(0xFF34823E))
        g.rect(11, 6, 1, 15, c(0xFF52AD5C))
        g.rect(5, 9, 5, 5, c(0xFF34823E))
        g.rect(14, 8, 5, 5, c(0xFF34823E))
        g.rect(11, 3, 2, 2, c(0xFFF56476))
      }
      PropType.CAMPFIRE -> {
        g.rect(5, 16, 14, 4, c(0xFF663F20))
        g.rect(7, 15, 10, 2, c(0xFF8F5930))
        g.rect(7, 13, 10, 4, c(0xFFE85C2A))
        g.rect(9 + f, 7 - f, 6, 7, c(0xFFF7A633))
        g.rect(10, 5 + f, 4, 5, c(0xFFFFF285))
      }
      PropType.WAYSTONE -> {
        g.rect(6, 18, 12, 4, c(0xFF475061))
        g.rect(8, 5, 8, 13, c(0xFF6E7A91))
        g.rect(9, 3, 6, 3, c(0xFF9AA8C2))
        g.rect(11, 7, 2, 8, if (f == 0) c(0xFF3CE5D0) else c(0xFF8AF8FF))
        g.set(11, 9 + f, c(0xFFFFFFFF))
      }
      PropType.CHEST -> {
        g.rect(4, 8, 16, 12, c(0xFF7A4B24))
        g.rect(4, 8, 16, 4, c(0xFFAD6F39))
        g.rect(4, 12, 16, 2, c(0xFFD69F3A))
        g.rect(10, 11, 4, 4, c(0xFFFFDE66))
      }
      PropType.CHEST_OPEN -> {
        g.rect(4, 11, 16, 9, c(0xFF69401D))
        g.rect(4, 5, 16, 4, c(0xFF8C582B))
        g.rect(6, 9, 12, 3, c(0xFF211610))
      }
      PropType.DUNGEON_PORTAL -> {
        g.circle(12, 12, 10, c(0xFF34457D))
        g.circle(12, 12, 7, if (f == 0) c(0xFF3CE5D0) else c(0xFF4CA8FF))
        g.circle(12, 12, 3 + f, c(0xFFE0FFFF))
      }
      PropType.DUNGEON_EXIT -> {
        g.circle(12, 12, 9, c(0xFFD69F3A))
        g.circle(12, 12, 6, c(0xFFFFF0A6))
      }
      PropType.VILLAGE_HOUSE, PropType.PLAYER_CABIN -> {
        val roof = if (type == PropType.PLAYER_CABIN) c(0xFF2F6FB0) else c(0xFFB54632)
        val roofHi = if (type == PropType.PLAYER_CABIN) c(0xFF569AE0) else c(0xFFDF6C51)
        g.rect(2, 5, 20, 7, roof)
        g.rect(4, 2, 16, 3, roofHi)
        g.rect(16, 1, 3, 4, c(0xFF7D554B)) // Chimney
        g.rect(3, 12, 18, 10, c(0xFFE3CFA8))
        g.rect(3, 12, 18, 1, c(0xFFB09368))
        g.rect(3, 20, 18, 2, c(0xFF7D8596)) // Stone base trim
        g.rect(9, 15, 6, 7, c(0xFF6E4323))
        g.set(13, 18, c(0xFFE0B45A))
        g.rect(5, 14, 3, 3, winGlow)
        g.set(6, 15, winCore)
        g.rect(16, 14, 3, 3, winGlow)
        g.set(17, 15, winCore)
      }
      PropType.ROYAL_KEEP -> {
        g.rect(2, 5, 5, 17, c(0xFF8B99B3))
        g.rect(17, 5, 5, 17, c(0xFF8B99B3))
        g.rect(7, 7, 10, 15, c(0xFFD5DFEF))
        g.rect(2, 2, 5, 3, c(0xFF2B6BD6))
        g.rect(17, 2, 5, 3, c(0xFF2B6BD6))
        g.rect(9, 2, 6, 5, c(0xFF3E84F5))
        g.rect(4, 10, 2, 3, winGlow)
        g.rect(18, 10, 2, 3, winGlow)
        g.rect(10, 15, 4, 7, c(0xFFD69F3A))
      }
      PropType.ROYAL_VILLA -> {
        g.rect(2, 5, 20, 6, c(0xFF2B6BD6))
        g.rect(5, 2, 14, 3, c(0xFF5DA0FF))
        g.rect(3, 11, 18, 11, c(0xFFF5EFE4))
        g.rect(10, 15, 4, 7, c(0xFFD69F3A))
        g.rect(5, 13, 3, 3, winGlow)
        g.rect(16, 13, 3, 3, winGlow)
      }
      PropType.VEHICLE_GARAGE -> {
        g.rect(2, 5, 20, 6, c(0xFF2B3752))
        g.rect(3, 11, 18, 11, c(0xFF58657D))
        g.rect(6, 13, 12, 9, c(0xFF192133))
        g.rect(6, 12, 12, 1, c(0xFFE0A73E))
        g.rect(9, 17, 2, 2, if (isNight) c(0xFFFFD86B) else c(0xFF3CE5D0))
        g.rect(13, 17, 2, 2, if (isNight) c(0xFFFFD86B) else c(0xFF3CE5D0))
      }
      PropType.COUPLE_BENCH -> {
        g.rect(4, 12, 16, 4, c(0xFFA66B36))
        g.rect(5, 16, 3, 5, c(0xFF5E391B))
        g.rect(16, 16, 3, 5, c(0xFF5E391B))
        g.rect(10, 7, 4, 2, c(0xFFFF4D73))
        g.set(11, 6, c(0xFFFF88A4))
        g.set(13, 6, c(0xFFFF88A4))
      }
      PropType.STORAGE_BOX -> {
        g.rect(5, 9, 14, 11, c(0xFF7F522B))
        g.rect(5, 9, 14, 3, c(0xFFA8703D))
        g.rect(10, 12, 4, 3, c(0xFFC5CDD9))
      }
      PropType.LANTERN -> {
        g.rect(11, 9, 2, 13, c(0xFF4E3524))
        g.rect(8, 4, 8, 5, c(0xFF363D4A))
        g.rect(9, 5, 6, 3, c(0xFFFFDF73))
      }
      PropType.FISHING_SIGN -> {
        g.rect(11, 11, 2, 11, c(0xFF6B4323))
        g.rect(5, 6, 14, 7, c(0xFFA66E3E))
        g.rect(7, 9, 10, 2, c(0xFF5CE0FF))
      }
      PropType.SPIKE_TRAP -> {
        g.rect(4, 4, 16, 16, c(0xFF3E4454))
        for (px in listOf(6, 11, 16)) {
          for (py in listOf(6, 15)) g.rect(px, py, 3, 3, c(0xFFC8D2E3))
        }
      }
      PropType.RUNE_SWITCH -> {
        g.rect(5, 5, 14, 14, c(0xFF474E63))
        g.rect(8, 8, 8, 8, c(0xFF3CE5D0))
      }
      PropType.FINAL_ALTAR -> {
        g.rect(4, 15, 16, 7, c(0xFF423859))
        g.rect(6, 8, 12, 8, c(0xFF65548A))
        g.circle(12, 6, 4, if (f == 0) c(0xFF3CE5D0) else c(0xFF7CF5FF))
        g.set(12, 5, c(0xFFFFFFFF))
      }
      PropType.CROP_WHEAT -> {
        g.rect(5, 11, 3, 10, c(0xFFE6BA49))
        g.rect(11, 8, 3, 13, c(0xFFF5CF64))
        g.rect(16, 11, 3, 10, c(0xFFE6BA49))
      }
      PropType.CROP_MOONBERRY -> {
        g.circle(12, 14, 6, c(0xFF337357))
        g.rect(9, 11, 2, 2, c(0xFF68B6FF))
        g.rect(14, 12, 2, 2, c(0xFF9EE8FF))
      }
      PropType.CROP_SUNROOT -> {
        g.rect(9, 7, 6, 5, c(0xFF4EAB4A))
        g.rect(8, 12, 8, 8, c(0xFFF29F3D))
      }
    }
    g.applyOutline()
    return g.toImageBitmap()
  }

  private fun buildProtagonistSprite32(
    hero: ProtagonistId,
    dir: Int,
    step: Int,
    action: HeroActionState,
  ): ImageBitmap {
    val g = PixelGrid(32, 32)
    val bob = when (action) {
      HeroActionState.JUMP -> -3
      HeroActionState.SPRINT -> if (step == 1) -2 else 0
      HeroActionState.WALK -> if (step == 1) -1 else 0
      HeroActionState.ATTACK -> -1
      HeroActionState.HEAVY_ATTACK -> -2
      HeroActionState.SIT -> 3
      else -> 0
    }
    val stride = when (action) {
      HeroActionState.WALK, HeroActionState.SPRINT -> if (step == 1) 2 else -2
      HeroActionState.DODGE -> 3
      HeroActionState.HEAVY_ATTACK -> 2
      else -> 0
    }
    val facingNorth = dir == 1 || dir == 6 || dir == 7
    val facingWest = dir == 2 || dir == 4 || dir == 6
    val facingEast = dir == 3 || dir == 5 || dir == 7
    val sideSkew = if (facingWest) -1 else if (facingEast) 1 else 0
    val isAttacking = action == HeroActionState.ATTACK || action == HeroActionState.HEAVY_ATTACK

    if (hero == ProtagonistId.NANAY) {
      // Sneakers (white with cyan/blue sole)
      if (action != HeroActionState.SIT) {
        g.rect(10, 26 + bob - (stride.coerceAtLeast(0)), 5, 3, c(0xFFF4F7FC))
        g.rect(17, 26 + bob + (stride.coerceAtMost(0)), 5, 3, c(0xFFF4F7FC))
        g.rect(10, 28 + bob - (stride.coerceAtLeast(0)), 5, 1, c(0xFF4DA3F5))
        g.rect(17, 28 + bob + (stride.coerceAtMost(0)), 5, 1, c(0xFF4DA3F5))
      }

      // Light-blue ripped jeans with knee cutouts
      val legH = if (action == HeroActionState.SIT) 3 else 6
      g.rect(10, 20 + bob, 5, legH, c(0xFF6E9DE3))
      g.rect(17, 20 + bob, 5, legH, c(0xFF6E9DE3))
      g.rect(11, 20 + bob, 3, legH, c(0xFF83B2F2))
      g.rect(18, 20 + bob, 3, legH, c(0xFF83B2F2))
      if (action != HeroActionState.SIT) {
        g.rect(11, 22 + bob, 3, 2, c(0xFFF4CAAB))
        g.rect(18, 23 + bob, 3, 1, c(0xFFF4CAAB))
      }
      g.rect(10, 19 + bob, 12, 2, c(0xFF4B75B8))

      // Red waist bandana sash on left hip
      g.rect(8, 19 + bob, 3, 5, c(0xFFE33646))
      g.rect(9, 23 + bob, 2, 3, c(0xFFB82130))

      // Blue-white striped #1 jersey
      g.rect(9, 12 + bob, 14, 7, c(0xFF3E95F2))
      g.rect(12, 12 + bob, 3, 7, c(0xFFFFFFFF))
      g.rect(17, 12 + bob, 3, 7, c(0xFFFFFFFF))
      if (facingNorth) {
        g.rect(15, 14 + bob, 2, 4, c(0xFF142038))
      }

      // Arms
      val armSwing = if (isAttacking) -4 else if (action == HeroActionState.INTERACT || action == HeroActionState.FISHING) -2 else stride / 2
      g.rect(7, 13 + bob + armSwing, 2, 6, c(0xFFF4CAAB))
      g.rect(23, 13 + bob - armSwing, 2, 6, c(0xFFF4CAAB))

      if (action == HeroActionState.ATTACK) {
        g.rect(24, 9 + bob, 2, 8, c(0xFF3CE5D0))
        g.rect(25, 10 + bob, 2, 5, c(0xFFD8FFFF))
      } else if (action == HeroActionState.HEAVY_ATTACK) {
        g.rect(24, 6 + bob, 3, 12, c(0xFF3CE5D0))
        g.rect(26, 8 + bob, 3, 8, c(0xFFE0FFFF))
        g.rect(4, 11 + bob, 3, 3, c(0xFF68F0FF))
      } else if (action == HeroActionState.FISHING) {
        g.rect(24, 6 + bob, 2, 9, c(0xFFA66B36))
        g.rect(26, 7 + bob, 1, 11, c(0xFFD8FAFF))
      }

      // Head & long dark brown hair
      g.rect(10, 4 + bob, 12, 8, c(0xFFF6CEAC))
      g.rect(8, 2 + bob, 16, 4, c(0xFF3B2219))
      g.rect(9, 3 + bob, 14, 2, c(0xFF573427))
      g.rect(8, 5 + bob, 2, 11, c(0xFF3B2219))
      g.rect(22, 5 + bob, 2, 11, c(0xFF3B2219))
      if (facingNorth) {
        g.rect(9, 4 + bob, 14, 13, c(0xFF3B2219))
        g.rect(11, 5 + bob, 10, 3, c(0xFF523024))
      } else {
        val exL = (12 + sideSkew).coerceIn(10, 14)
        val exR = (18 + sideSkew).coerceIn(16, 20)
        if (!facingEast) {
          g.rect(exL, 7 + bob, 2, 3, c(0xFF1E1418))
          g.set(exL, 7 + bob, c(0xFFFFFFFF))
        }
        if (!facingWest) {
          g.rect(exR, 7 + bob, 2, 3, c(0xFF1E1418))
          g.set(exR, 7 + bob, c(0xFFFFFFFF))
        }
        g.set(exL - 1, 10 + bob, c(0xFFFF8F9B))
        g.set(exR + 2, 10 + bob, c(0xFFFF8F9B))
      }
    } else {
      // DERREX: White sneakers with ember orange sole
      if (action != HeroActionState.SIT) {
        g.rect(10, 26 + bob - (stride.coerceAtLeast(0)), 5, 3, c(0xFFF4F7FC))
        g.rect(17, 26 + bob + (stride.coerceAtMost(0)), 5, 3, c(0xFFF4F7FC))
        g.rect(10, 28 + bob - (stride.coerceAtLeast(0)), 5, 1, c(0xFFFF7A2F))
        g.rect(17, 28 + bob + (stride.coerceAtMost(0)), 5, 1, c(0xFFFF7A2F))
      }

      // Tattooed calves
      val legH = if (action == HeroActionState.SIT) 2 else 3
      g.rect(10, 23 + bob, 5, legH, c(0xFFD6A47E))
      g.rect(17, 23 + bob, 5, legH, c(0xFFD6A47E))
      g.rect(11, 24 + bob, 2, 2, c(0xFF1F2433))
      g.rect(18, 24 + bob, 2, 2, c(0xFF1F2433))

      // Black cargo shorts with red side pocket trim
      g.rect(9, 18 + bob, 14, 5, c(0xFF1C202C))
      g.rect(9, 20 + bob, 2, 2, c(0xFFD93B48))
      g.rect(21, 20 + bob, 2, 2, c(0xFFD93B48))

      // Blue-white striped #10 jersey
      g.rect(9, 11 + bob, 14, 7, c(0xFF3A94F0))
      g.rect(12, 11 + bob, 3, 7, c(0xFFFFFFFF))
      g.rect(17, 11 + bob, 3, 7, c(0xFFFFFFFF))
      if (facingNorth) {
        g.rect(12, 13 + bob, 2, 4, c(0xFF111826))
        g.rect(16, 13 + bob, 3, 4, c(0xFF111826))
        g.set(17, 14 + bob, c(0xFFFFFFFF))
        g.set(17, 15 + bob, c(0xFFFFFFFF))
      }

      // Tattooed arms
      val armSwing = if (isAttacking) -4 else if (action == HeroActionState.INTERACT || action == HeroActionState.FISHING) -2 else stride / 2
      g.rect(6, 12 + bob + armSwing, 3, 7, c(0xFFD6A47E))
      g.rect(23, 12 + bob - armSwing, 3, 7, c(0xFFD6A47E))
      g.rect(6, 14 + bob + armSwing, 2, 3, c(0xFF202533))
      g.rect(24, 14 + bob - armSwing, 2, 3, c(0xFF202533))
      if (action == HeroActionState.ATTACK) {
        g.rect(24, 7 + bob, 3, 10, c(0xFFFF6D24))
        g.rect(25, 8 + bob, 1, 7, c(0xFFFFEA70))
      } else if (action == HeroActionState.HEAVY_ATTACK) {
        g.rect(24, 4 + bob, 4, 14, c(0xFFFF591A))
        g.rect(25, 5 + bob, 2, 11, c(0xFFFFEA70))
        g.rect(2, 10 + bob, 4, 4, c(0xFFFF7A2F))
      } else if (action == HeroActionState.FISHING) {
        g.rect(24, 6 + bob, 2, 9, c(0xFFA66B36))
        g.rect(26, 7 + bob, 1, 11, c(0xFFD8FAFF))
      }

      // Spiky obsidian hair
      g.rect(9, 2 + bob, 3, 3, c(0xFF191924))
      g.rect(14, 1 + bob, 4, 4, c(0xFF191924))
      g.rect(20, 2 + bob, 3, 3, c(0xFF191924))
      g.rect(9, 4 + bob, 14, 5, c(0xFF232432))

      // Black jagged mask with glowing orange fire cracks
      g.rect(10, 6 + bob, 12, 6, c(0xFF161722))
      if (!facingNorth) {
        val fx = (12 + sideSkew).coerceIn(11, 14)
        val fr = (18 + sideSkew).coerceIn(16, 19)
        g.rect(fx, 8 + bob, 3, 2, c(0xFFFF661A))
        g.rect(fr, 8 + bob, 3, 2, c(0xFFFF661A))
        g.set(fx + 1, 8 + bob, c(0xFFFFE159))
        g.set(fr + 1, 8 + bob, c(0xFFFFE159))
        g.rect(15 + sideSkew, 10 + bob, 2, 2, c(0xFFFF852B))
      }
    }

    if (action == HeroActionState.DAMAGE) {
      g.rect(10, 6, 12, 18, c(0x66FF2E4D))
    }

    g.applyOutline()
    return g.toImageBitmap()
  }

  private fun buildProtagonistPortrait48(hero: ProtagonistId, mood: PortraitMood): ImageBitmap {
    val g = PixelGrid(48, 48)
    // Atmospheric gradient portrait backdrop
    for (y in 0 until 48) {
      val rowCol = when (hero) {
        ProtagonistId.NANAY -> if (y < 24) c(0xFF152642) else c(0xFF1C3254)
        ProtagonistId.DERREX -> if (y < 24) c(0xFF261829) else c(0xFF361E24)
      }
      g.rect(0, y, 48, 1, rowCol)
    }

    if (hero == ProtagonistId.NANAY) {
      // Shoulders (#1 sky-white jersey)
      g.rect(10, 35, 28, 13, c(0xFF3E95F0))
      g.rect(16, 35, 5, 13, c(0xFFFFFFFF))
      g.rect(27, 35, 5, 13, c(0xFFFFFFFF))
      // Back dark-brown hair volume
      g.rect(9, 10, 30, 30, c(0xFF361D15))
      // Neck & Face
      g.rect(20, 31, 8, 5, c(0xFFE6BA96))
      g.rect(14, 14, 20, 19, c(0xFFF7D1B2))
      // Forehead bangs
      g.rect(11, 6, 26, 10, c(0xFF361D15))
      g.rect(13, 13, 22, 4, c(0xFF523024))
      g.rect(15, 8, 18, 3, c(0xFF693E2F)) // Hair shine

      // Mood-responsive eyes & mouth
      when (mood) {
        PortraitMood.HAPPY -> {
          g.rect(17, 22, 4, 2, c(0xFF21161A))
          g.rect(27, 22, 4, 2, c(0xFF21161A))
          g.rect(21, 28, 6, 2, c(0xFFD96473))
          g.rect(15, 25, 3, 2, c(0xFFFF8F9B))
          g.rect(30, 25, 3, 2, c(0xFFFF8F9B))
        }
        PortraitMood.ANGRY, PortraitMood.SERIOUS -> {
          g.rect(16, 19, 5, 2, c(0xFF2D1914))
          g.rect(27, 19, 5, 2, c(0xFF2D1914))
          g.rect(17, 21, 4, 4, c(0xFF1F1619))
          g.rect(27, 21, 4, 4, c(0xFF1F1619))
          g.set(18, 22, c(0xFF3CE5D0))
          g.set(28, 22, c(0xFF3CE5D0))
          g.rect(21, 28, 6, 1, c(0xFFA85952))
        }
        PortraitMood.INJURED, PortraitMood.SAD -> {
          g.rect(17, 22, 4, 3, c(0xFF1F1619))
          g.rect(27, 22, 4, 3, c(0xFF1F1619))
          g.rect(22, 29, 4, 1, c(0xFF9E5150))
          if (mood == PortraitMood.INJURED) {
            g.rect(15, 25, 3, 2, c(0xFFE34252))
          } else {
            g.set(17, 26, c(0xFF66C8EB))
          }
        }
        else -> {
          g.rect(17, 21, 4, 5, c(0xFF1E1418))
          g.rect(27, 21, 4, 5, c(0xFF1E1418))
          g.rect(18, 21, 2, 2, c(0xFFFFFFFF))
          g.rect(28, 21, 2, 2, c(0xFFFFFFFF))
          g.rect(15, 26, 2, 2, c(0xFFFF949E))
          g.rect(31, 26, 2, 2, c(0xFFFF949E))
          g.rect(22, 28, 4, 1, c(0xFFD9727B))
        }
      }
    } else {
      // DERREX 48x48 Portrait
      g.rect(10, 35, 28, 13, c(0xFF3A90EB))
      g.rect(16, 35, 5, 13, c(0xFFFFFFFF))
      g.rect(27, 35, 5, 13, c(0xFFFFFFFF))
      g.rect(19, 30, 10, 6, c(0xFFE0B18A))
      // Neck tattoo ink
      g.rect(20, 32, 3, 3, c(0xFF1D2230))
      g.rect(25, 33, 3, 2, c(0xFF1D2230))

      // Spiky black hair
      g.rect(10, 5, 6, 8, c(0xFF191A24))
      g.rect(20, 2, 8, 9, c(0xFF191A24))
      g.rect(32, 5, 6, 8, c(0xFF191A24))
      g.rect(12, 9, 24, 9, c(0xFF242633))

      // Black jagged mask
      g.rect(12, 15, 24, 17, c(0xFF151621))
      g.rect(14, 14, 20, 2, c(0xFF2A2C3D))

      val fireCore = when (mood) {
        PortraitMood.ANGRY -> c(0xFFFF381A)
        PortraitMood.HAPPY -> c(0xFFFFB838)
        PortraitMood.INJURED -> c(0xFFA63E28)
        else -> c(0xFFFF6E1A)
      }
      val fireBright = if (mood == PortraitMood.INJURED) c(0xFFFF8C4D) else c(0xFFFFEB6B)

      g.rect(16, 20, 6, 4, fireCore)
      g.rect(26, 20, 6, 4, fireCore)
      g.rect(18, 21, 3, 2, fireBright)
      g.rect(27, 21, 3, 2, fireBright)
      g.rect(22, 26, 4, 4, fireCore)
      g.rect(23, 27, 2, 2, fireBright)
    }

    // Crisp portrait inner border
    g.rect(0, 0, 48, 1, c(0xFF0E1320))
    g.rect(0, 47, 48, 1, c(0xFF0E1320))
    g.rect(0, 0, 1, 48, c(0xFF0E1320))
    g.rect(47, 0, 1, 48, c(0xFF0E1320))
    return g.toImageBitmap()
  }

  private fun buildCompanionPortrait48(): ImageBitmap {
    val g = PixelGrid(48, 48)
    g.fill(c(0xFF182238))
    g.rect(12, 29, 24, 19, c(0xFF424A59))
    g.rect(16, 35, 16, 13, c(0xFFE3EAF5))
    g.rect(12, 14, 24, 18, c(0xFF566175))
    g.rect(16, 21, 16, 11, c(0xFFEFF4FA))
    g.rect(12, 7, 6, 8, c(0xFF424A59))
    g.rect(30, 7, 6, 8, c(0xFF424A59))
    g.rect(14, 32, 20, 4, c(0xFF2B75DB)) // Blue husky bandana
    g.rect(18, 20, 3, 3, c(0xFF3CE5D0))
    g.rect(27, 20, 3, 3, c(0xFF3CE5D0))
    g.rect(21, 26, 6, 4, c(0xFF242A38))
    return g.toImageBitmap()
  }

  private fun buildVehicleSprite(kind: VehicleKind, dir: Int): ImageBitmap {
    val g = PixelGrid(28, 22)
    when (kind) {
      VehicleKind.HORSE -> {
        g.rect(5, 8, 16, 7, c(0xFF8C5A32))
        g.rect(18, 4, 5, 7, c(0xFFA66E3E))
        g.rect(20, 1, 3, 3, c(0xFF613B1E))
        g.rect(2, 8, 3, 6, c(0xFFE8EDF5))
        g.rect(6, 15, 3, 5, c(0xFF5E391D))
        g.rect(17, 15, 3, 5, c(0xFF5E391D))
        g.rect(10, 7, 5, 2, c(0xFF3CE5D0))
      }
      VehicleKind.DRX_CRUISER -> {
        g.rect(2, 8, 24, 8, c(0xFF1D3566))
        g.rect(6, 4, 16, 5, c(0xFF3158A3))
        g.rect(8, 5, 12, 3, c(0xFF7BE8FF))
        g.rect(3, 10, 3, 2, c(0xFFFF4055))
        g.rect(22, 10, 3, 2, c(0xFFFFE56B))
        g.circle(7, 17, 3, c(0xFF181C26))
        g.circle(20, 17, 3, c(0xFF181C26))
      }
      VehicleKind.ROWBOAT -> {
        g.rect(3, 8, 22, 7, c(0xFF8C582B))
        g.rect(5, 15, 18, 3, c(0xFF6B4120))
        g.rect(6, 10, 16, 3, c(0xFFB57B48))
        g.rect(11, 5, 6, 5, c(0xFF3CE5D0))
      }
      VehicleKind.ROYAL_SHIP -> {
        g.rect(2, 11, 24, 7, c(0xFF7D4B24))
        g.rect(4, 18, 20, 2, c(0xFF522E14))
        g.rect(13, 2, 2, 11, c(0xFFE0A73E))
        g.rect(7, 3, 9, 7, c(0xFFF5EFE4))
        g.rect(10, 5, 3, 4, c(0xFF2B6BD6))
      }
    }
    g.applyOutline()
    return g.toImageBitmap()
  }

  private fun buildNpc(role: NpcRole): ImageBitmap {
    val g = PixelGrid(24, 24)
    if (role == NpcRole.COMPANION) {
      g.rect(4, 11, 13, 7, c(0xFF6B778C))
      g.rect(5, 18, 3, 4, c(0xFF4C5566))
      g.rect(13, 18, 3, 4, c(0xFF4C5566))
      g.rect(14, 7, 6, 6, c(0xFFEAF0FA))
      g.rect(14, 4, 2, 3, c(0xFF576275))
      g.rect(18, 4, 2, 3, c(0xFF576275))
      g.rect(2, 10, 3, 4, c(0xFF576275))
      g.rect(13, 12, 3, 2, c(0xFF2E78E0)) // Blue husky bandana
      g.set(17, 9, c(0xFF3CE5D0))
      g.applyOutline()
      return g.toImageBitmap()
    }
    val robeColor = when (role) {
      NpcRole.ELDER -> c(0xFF5D4B8C)
      NpcRole.MERCHANT -> c(0xFFD98B38)
      NpcRole.BLACKSMITH -> c(0xFF5C3C2E)
      NpcRole.FARMER -> c(0xFF549E48)
      NpcRole.GUARD -> c(0xFF566B8C)
      NpcRole.COMPANION -> c(0xFF8C99AD)
      NpcRole.KING -> c(0xFFD69F3A)
      NpcRole.MECHANIC -> c(0xFF3677B8)
      NpcRole.TRAVELER -> c(0xFF82577A)
    }
    val hairColor = when (role) {
      NpcRole.ELDER -> c(0xFFD8DEE8)
      NpcRole.MERCHANT -> c(0xFF6B3E26)
      NpcRole.BLACKSMITH -> c(0xFF2E221D)
      NpcRole.FARMER -> c(0xFFD6A849)
      NpcRole.GUARD -> c(0xFF8C9BB0)
      NpcRole.COMPANION -> c(0xFF3E2920)
      NpcRole.KING -> c(0xFFFFD86B)
      NpcRole.MECHANIC -> c(0xFF252A38)
      NpcRole.TRAVELER -> c(0xFF7D4933)
    }
    g.rect(8, 17, 3, 4, c(0xFF3A281E))
    g.rect(13, 17, 3, 4, c(0xFF3A281E))
    g.rect(7, 10, 10, 7, robeColor)
    g.rect(8, 4, 8, 6, c(0xFFF2C6A0))
    g.rect(7, 2, 10, 3, hairColor)
    g.set(10, 7, c(0xFF1B1F2C))
    g.set(13, 7, c(0xFF1B1F2C))
    if (role == NpcRole.FARMER) g.rect(5, 2, 14, 2, c(0xFFE0BA58))
    if (role == NpcRole.GUARD) g.rect(18, 5, 2, 14, c(0xFFB5C0D1))
    if (role == NpcRole.KING) g.rect(8, 1, 8, 2, c(0xFFFFE56B))
    g.applyOutline()
    return g.toImageBitmap()
  }

  private fun buildEnemy(kind: EnemyKind): ImageBitmap {
    val g = PixelGrid(24, 24)
    when (kind) {
      EnemyKind.DEER -> {
        g.rect(6, 11, 11, 6, c(0xFFA86F40))
        g.rect(15, 6, 4, 7, c(0xFFA86F40))
        g.rect(7, 17, 2, 4, c(0xFF6E4423))
        g.rect(14, 17, 2, 4, c(0xFF6E4423))
        g.rect(16, 3, 2, 3, c(0xFFE8D5B5))
      }
      EnemyKind.SLIME -> {
        g.circle(12, 14, 7, c(0xFF42C770))
        g.circle(11, 12, 4, c(0xFF82F5A8))
        g.rect(9, 13, 2, 2, c(0xFF102A1B))
        g.rect(14, 13, 2, 2, c(0xFF102A1B))
      }
      EnemyKind.CRAB -> {
        g.rect(6, 11, 12, 7, c(0xFFE05A47))
        g.rect(3, 8, 3, 4, c(0xFFFF826E))
        g.rect(18, 8, 3, 4, c(0xFFFF826E))
        g.rect(9, 13, 2, 2, c(0xFF1F1212))
        g.rect(13, 13, 2, 2, c(0xFF1F1212))
      }
      EnemyKind.SCORPION -> {
        g.rect(6, 13, 10, 6, c(0xFFB86630))
        g.rect(15, 6, 4, 8, c(0xFF8C451C))
        g.rect(12, 4, 4, 3, c(0xFFE84F4F))
        g.rect(8, 15, 2, 2, c(0xFFFFE066))
      }
      EnemyKind.CRYSTAL_BAT -> {
        g.rect(9, 9, 6, 7, c(0xFF7D4CE0))
        g.rect(2, 7, 7, 4, c(0xFFA27BFF))
        g.rect(15, 7, 7, 4, c(0xFFA27BFF))
        g.set(10, 12, c(0xFF42F5E9))
        g.set(13, 12, c(0xFF42F5E9))
      }
      EnemyKind.FROST_WOLF -> {
        g.rect(4, 11, 13, 7, c(0xFF9CC9E0))
        g.rect(15, 7, 6, 6, c(0xFFC2E5F7))
        g.rect(6, 18, 3, 4, c(0xFF6B93AB))
        g.rect(13, 18, 3, 4, c(0xFF6B93AB))
        g.set(18, 9, c(0xFF42E5FF))
      }
      EnemyKind.RUIN_SENTINEL -> {
        g.rect(6, 6, 12, 14, c(0xFF8C8778))
        g.rect(8, 3, 8, 4, c(0xFFB5AE9C))
        g.rect(9, 9, 6, 3, c(0xFF3CE5D0))
      }
      EnemyKind.SHADOW_STALKER -> {
        g.circle(12, 11, 7, c(0xFF28193B))
        g.rect(7, 16, 10, 6, c(0xFF170D24))
        g.rect(9, 10, 2, 2, c(0xFFFF3864))
        g.rect(14, 10, 2, 2, c(0xFFFF3864))
      }
      EnemyKind.BOSS_TREANT -> {
        g.rect(6, 7, 12, 15, c(0xFF573B22))
        g.circle(12, 7, 7, c(0xFF2F7D36))
        g.rect(9, 11, 2, 2, c(0xFFFFB838))
        g.rect(13, 11, 2, 2, c(0xFFFFB838))
      }
      EnemyKind.BOSS_COLOSSUS -> {
        g.rect(4, 5, 16, 17, c(0xFFA86A3E))
        g.rect(7, 3, 10, 5, c(0xFFD99A5B))
        g.rect(9, 8, 6, 3, c(0xFFFF5E3A))
      }
      EnemyKind.BOSS_GOLEM -> {
        g.rect(4, 5, 16, 17, c(0xFF563B80))
        g.rect(7, 2, 10, 5, c(0xFF9B6BFF))
        g.rect(9, 8, 6, 3, c(0xFF48FFE8))
      }
      EnemyKind.BOSS_WYRM -> {
        g.rect(5, 6, 14, 13, c(0xFF4A9EC2))
        g.rect(2, 3, 5, 6, c(0xFF8BE2FF))
        g.rect(17, 3, 5, 6, c(0xFF8BE2FF))
        g.rect(9, 9, 2, 2, c(0xFFFFFFFF))
        g.rect(13, 9, 2, 2, c(0xFFFFFFFF))
      }
      EnemyKind.BOSS_IGNIS_WYRM -> {
        g.rect(4, 6, 16, 13, c(0xFFD93E1C))
        g.rect(2, 3, 5, 6, c(0xFFFF9838))
        g.rect(17, 3, 5, 6, c(0xFFFF9838))
        g.rect(9, 9, 6, 3, c(0xFFFFE56B))
      }
      EnemyKind.VOLCANO_DRAKE -> {
        g.rect(6, 9, 12, 9, c(0xFFB83324))
        g.rect(3, 6, 4, 5, c(0xFFFF7A2E))
        g.rect(17, 6, 4, 5, c(0xFFFF7A2E))
        g.rect(10, 11, 3, 2, c(0xFFFFE56B))
      }
      EnemyKind.BOSS_ARCHON -> {
        g.circle(12, 11, 8, c(0xFF241136))
        g.rect(6, 2, 12, 4, c(0xFFD69F3A))
        g.rect(9, 9, 6, 3, c(0xFFFF2E63))
        g.rect(3, 9, 3, 11, c(0xFF9F4BFF))
        g.rect(18, 9, 3, 11, c(0xFF9F4BFF))
      }
    }
    g.applyOutline()
    return g.toImageBitmap()
  }

  private fun buildItemIcon(key: String): ImageBitmap {
    val g = PixelGrid(16, 16)
    when {
      key.startsWith("sword") -> {
        val blade = when (key) {
          "sword_wood" -> c(0xFFB37D4C)
          "sword_iron" -> c(0xFFC5D0DE)
          "sword_crystal" -> c(0xFFB37BFF)
          "sword_fire" -> c(0xFFFF6B2B)
          else -> c(0xFF3CE5D0)
        }
        for (i in 0..7) g.rect(11 - i, 3 + i, 2, 2, blade)
        g.rect(3, 10, 4, 2, c(0xFFD69F3A))
        g.rect(2, 12, 2, 2, c(0xFF6B4223))
      }
      key == "spear_iron" -> {
        for (i in 0..9) g.set(3 + i, 12 - i, c(0xFF8C582B))
        g.rect(11, 2, 3, 3, c(0xFFD5E0ED))
      }
      key == "bow_wood" || key == "bow_astral" -> {
        val bCol = if (key == "bow_astral") c(0xFF3CE5D0) else c(0xFFA66B36)
        g.rect(5, 2, 2, 12, bCol)
        g.rect(7, 3, 2, 2, bCol)
        g.rect(7, 11, 2, 2, bCol)
        g.rect(4, 3, 1, 10, c(0xFFE8E2D5))
      }
      key == "bouquet" -> {
        g.rect(7, 8, 2, 6, c(0xFF4CD67B))
        g.circle(6, 5, 2, c(0xFFFF5E88))
        g.circle(10, 5, 2, c(0xFFFFD86B))
        g.circle(8, 3, 2, c(0xFF54C4FF))
      }
      key == "ember_core" -> {
        g.circle(8, 8, 4, c(0xFFFF5924))
        g.circle(8, 8, 2, c(0xFFFFE56B))
      }
      key == "staff_arcane" -> {
        for (i in 0..9) g.set(3 + i, 12 - i, c(0xFF6F478C))
        g.circle(11, 4, 3, c(0xFF3CE5D0))
        g.set(11, 4, c(0xFFFFFFFF))
      }
      key.startsWith("armor") -> {
        val tint = when (key) {
          "armor_leather" -> c(0xFFA66B36)
          "armor_iron" -> c(0xFF98A6BA)
          else -> c(0xFF6CC4E8)
        }
        g.rect(3, 3, 10, 10, tint)
        g.rect(6, 3, 4, 3, c(0xFF141B2E))
      }
      key == "potion_red" -> {
        g.rect(6, 2, 4, 3, c(0xFFA66B36))
        g.circle(8, 10, 4, c(0xFFE34252))
        g.set(6, 8, c(0xFFFF9EA8))
      }
      key == "potion_blue" -> {
        g.rect(6, 2, 4, 3, c(0xFFA66B36))
        g.circle(8, 10, 4, c(0xFF428BFF))
        g.set(6, 8, c(0xFFA6D8FF))
      }
      key == "berries" -> {
        g.circle(6, 9, 3, c(0xFFE84152))
        g.circle(10, 10, 3, c(0xFFC92A3D))
        g.rect(7, 4, 3, 2, c(0xFF4CD67B))
      }
      key == "herb" -> {
        g.rect(7, 5, 2, 8, c(0xFF4CD67B))
        g.rect(4, 7, 3, 3, c(0xFF6CF296))
        g.rect(9, 6, 3, 3, c(0xFF6CF296))
      }
      key == "wood" -> {
        g.rect(3, 5, 10, 6, c(0xFF8C562C))
        g.rect(3, 5, 3, 6, c(0xFFC48B56))
      }
      key == "stone" -> {
        g.circle(8, 9, 5, c(0xFF7B8599))
        g.rect(6, 6, 3, 2, c(0xFFB3BFD4))
      }
      key == "ore_iron" -> {
        g.circle(8, 9, 5, c(0xFF5D6575))
        g.rect(6, 7, 3, 3, c(0xFFE89A56))
      }
      key == "crystal_shard" -> {
        g.rect(6, 3, 4, 10, c(0xFF3BA8FF))
        g.rect(7, 4, 2, 6, c(0xFFB8F0FF))
      }
      key.startsWith("fish") -> {
        val fc = when (key) {
          "fish_koi" -> c(0xFFFFB838)
          "fish_eel" -> c(0xFF9B6BFF)
          "fish_cooked" -> c(0xFFD97E38)
          else -> c(0xFF4EB8E8)
        }
        g.rect(4, 6, 7, 4, fc)
        g.rect(11, 5, 3, 6, fc)
        g.set(5, 7, c(0xFF101824))
      }
      key == "seal" -> {
        g.circle(8, 8, 5, c(0xFFD69F3A))
        g.circle(8, 8, 3, c(0xFF3CE5D0))
      }
      else -> {
        g.circle(8, 8, 4, c(0xFFF2B441))
        g.rect(6, 6, 4, 4, c(0xFFFFE58F))
      }
    }
    g.applyOutline()
    return g.toImageBitmap()
  }
}
