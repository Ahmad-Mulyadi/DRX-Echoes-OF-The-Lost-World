package com.example.game.world

import com.example.game.model.*
import kotlin.math.abs
import kotlin.random.Random

const val WORLD_SIZE = 256
const val CHUNK_SIZE = 16

data class PropInstance(
  val id: String,
  var type: PropType,
  val tileX: Int,
  val tileY: Int,
  var hp: Int = 3,
  var lootItemId: String? = null,
  var lootQty: Int = 1,
  var respawnTimer: Float = 0f,
  var cropStage: Int = 0, // 0..2
  var watered: Boolean = false,
)

data class GeneratedWorld(
  val tiles: Array<Array<TileType>>,
  val biomes: Array<Array<Biome>>,
  val props: MutableMap<Long, PropInstance>,
  val waystones: List<WaystoneInfo>,
  val initialEnemies: List<Triple<EnemyKind, Int, Int>>,
  val homesteadBounds: IntRangePair,
)

data class IntRangePair(val xRange: IntRange, val yRange: IntRange)

object WorldGenerator {

  fun tileKey(x: Int, y: Int): Long = (x.toLong() shl 16) or (y.toLong() and 0xFFFF)

  fun generate(seed: Int = 202607): GeneratedWorld {
    val rng = Random(seed)
    val tiles = Array(WORLD_SIZE) { Array(WORLD_SIZE) { TileType.GRASS } }
    val biomes = Array(WORLD_SIZE) { Array(WORLD_SIZE) { Biome.GREENWOOD } }
    val props = HashMap<Long, PropInstance>()
    val enemySpawns = ArrayList<Triple<EnemyKind, Int, Int>>()

    // 1. Assign 9 Elarion Biomes & Base Terrain
    for (y in 0 until WORLD_SIZE) {
      for (x in 0 until WORLD_SIZE) {
        val edgeDist = minOf(x, y, WORLD_SIZE - 1 - x, WORLD_SIZE - 1 - y)
        val biome = determineBiome(x, y)
        biomes[y][x] = biome

        if (edgeDist < 6) {
          tiles[y][x] = if (edgeDist < 4) TileType.DEEP_WATER else TileType.SHALLOW_WATER
          continue
        }

        val noise = ((x * 374761393 + y * 668265263 + seed) xor (x * y)) and 0xFF
        tiles[y][x] = when (biome) {
          Biome.LOST_COAST -> {
            if (y > 224) TileType.DEEP_WATER
            else if (y > 210) TileType.SHALLOW_WATER
            else if (y > 192 || noise > 190) TileType.SAND
            else TileType.GRASS
          }
          Biome.GREENWOOD -> {
            if (noise > 212) TileType.DARK_GRASS else TileType.GRASS
          }
          Biome.ROYAL_CAPITAL -> {
            if (x in 112..144 && y in 112..144) TileType.ROYAL_PLAZA
            else if (noise > 225) TileType.STONE_FLOOR
            else TileType.GRASS
          }
          Biome.ASHEN_DESERT -> {
            if (noise > 238) TileType.WALL_RUIN else TileType.SAND
          }
          Biome.CRYSTAL_CAVERNS -> {
            if (noise > 236) TileType.WALL_CLIFF else TileType.CAVERN_FLOOR
          }
          Biome.FROSTPEAK -> {
            if (noise > 235) TileType.WALL_CLIFF
            else if (noise > 180) TileType.ICE
            else TileType.SNOW
          }
          Biome.DRAGONS_PEAK -> {
            when {
              noise > 240 -> TileType.LAVA_HAZARD
              noise > 224 -> TileType.WALL_CLIFF
              else -> TileType.VOLCANO_FLOOR
            }
          }
          Biome.FORGOTTEN_KINGDOM -> {
            if (noise > 234) TileType.WALL_RUIN else TileType.STONE_FLOOR
          }
          Biome.SHADOWLANDS -> {
            if (noise > 236) TileType.WALL_CLIFF else TileType.OBSIDIAN_FLOOR
          }
        }
      }
    }

    // 2. Carve Central Rivers & Coastal Harbor Channel
    for (y in 80..215) {
      val rx = 86 + ((y / 9) % 3) - 1
      for (dx in -1..1) {
        tiles[y][rx + dx] = TileType.SHALLOW_WATER
      }
    }
    for (x in 115..165) {
      val ry = 168 + ((x / 10) % 2)
      tiles[ry][x] = TileType.SHALLOW_WATER
      tiles[ry + 1][x] = TileType.SHALLOW_WATER
    }

    // 3. Carve Royal Highways connecting all 9 Regions seamlessly
    carvePath(tiles, 62, 200, 62, 128, TileType.DIRT_PATH) // Lost Coast -> Elderwood Village
    carvePath(tiles, 62, 128, 48, 142, TileType.DIRT_PATH) // Elderwood -> Homestead
    carvePath(tiles, 62, 128, 128, 128, TileType.STONE_FLOOR) // Elderwood -> Royal Capital
    carvePath(tiles, 128, 128, 202, 128, TileType.DIRT_PATH) // Royal Capital -> Ashen Desert
    carvePath(tiles, 128, 128, 126, 52, TileType.STONE_FLOOR) // Royal Capital -> Frostpeak
    carvePath(tiles, 126, 52, 42, 42, TileType.STONE_FLOOR) // Frostpeak -> Shadowlands
    carvePath(tiles, 126, 52, 206, 56, TileType.STONE_FLOOR) // Frostpeak -> Dragon's Peak
    carvePath(tiles, 128, 128, 126, 208, TileType.STONE_FLOOR) // Royal Capital -> Crystal Caverns
    carvePath(tiles, 126, 208, 204, 196, TileType.STONE_FLOOR) // Crystal Caverns -> Forgotten Kingdom
    carvePath(tiles, 42, 42, 34, 24, TileType.OBSIDIAN_FLOOR) // Shadowlands -> Final Altar

    // Bridges over rivers
    for (bx in 84..88) {
      tiles[128][bx] = TileType.WOOD_BRIDGE
      tiles[129][bx] = TileType.WOOD_BRIDGE
      tiles[144][bx] = TileType.WOOD_BRIDGE
      tiles[194][bx] = TileType.WOOD_BRIDGE
    }
    for (by in 167..171) {
      tiles[by][126] = TileType.WOOD_BRIDGE
      tiles[by][127] = TileType.WOOD_BRIDGE
    }

    // 4. Elderwood Village Plaza (around 62, 128)
    for (vy in 119..136) {
      for (vx in 54..72) {
        tiles[vy][vx] = if (vx in 59..66 && vy in 124..132) TileType.STONE_FLOOR else TileType.GRASS
      }
    }
    placeProp(props, "village_elder_house", PropType.VILLAGE_HOUSE, 57, 121)
    placeProp(props, "village_smith", PropType.VILLAGE_HOUSE, 68, 122)
    placeProp(props, "village_market", PropType.VILLAGE_HOUSE, 57, 132)
    placeProp(props, "village_camp", PropType.CAMPFIRE, 62, 128)
    placeProp(props, "village_lantern_1", PropType.LANTERN, 60, 124)
    placeProp(props, "village_lantern_2", PropType.LANTERN, 66, 124)
    placeProp(props, "village_lantern_3", PropType.LANTERN, 60, 132)

    // 5. Royal Capital Grand Citadel & Villa District (around 128, 128)
    for (ry in 116..140) {
      for (rx in 116..140) {
        tiles[ry][rx] = TileType.ROYAL_PLAZA
      }
    }
    placeProp(props, "royal_citadel", PropType.ROYAL_KEEP, 128, 118)
    placeProp(props, "royal_villa", PropType.ROYAL_VILLA, 118, 126)
    placeProp(props, "royal_garage", PropType.VEHICLE_GARAGE, 138, 126)
    placeProp(props, "royal_couple_bench", PropType.COUPLE_BENCH, 128, 135)
    placeProp(props, "royal_lantern_1", PropType.LANTERN, 123, 122)
    placeProp(props, "royal_lantern_2", PropType.LANTERN, 133, 122)
    placeProp(props, "royal_camp", PropType.CAMPFIRE, 124, 132)

    // 6. Player Homestead Plot (42..53, 138..148)
    val homestead = IntRangePair(42..53, 138..148)
    for (hy in homestead.yRange) {
      for (hx in homestead.xRange) {
        tiles[hy][hx] = TileType.GRASS
      }
    }
    placeProp(props, "homestead_campfire", PropType.CAMPFIRE, 46, 141)
    placeProp(props, "homestead_chest", PropType.STORAGE_BOX, 48, 140)
    placeProp(props, "homestead_lantern", PropType.LANTERN, 45, 140)

    // 7. Lost Coast Starter Overlook, Harbor Dock & Scenic Couple Bench
    clearAround(tiles, 62, 200, 3)
    placeProp(props, "coast_couple_bench", PropType.COUPLE_BENCH, 60, 196)
    placeProp(props, "coast_harbor_dock", PropType.VEHICLE_GARAGE, 56, 202)
    for (py in 204..214) tiles[py][66] = TileType.WOOD_BRIDGE
    placeProp(props, "pier_coast", PropType.FISHING_SIGN, 66, 211)
    placeProp(props, "pier_river", PropType.FISHING_SIGN, 84, 136)

    // 8. Waystones (8 fast-travel beacons across Elarion)
    val waystones = listOf(
      WaystoneInfo("ws_coast", "Lost Coast Harbor", Biome.LOST_COAST, 66, 194),
      WaystoneInfo("ws_village", "Elderwood Square", Biome.GREENWOOD, 64, 122),
      WaystoneInfo("ws_royal", "Royal Capital Plaza", Biome.ROYAL_CAPITAL, 128, 128),
      WaystoneInfo("ws_desert", "Ashen Oasis", Biome.ASHEN_DESERT, 202, 128),
      WaystoneInfo("ws_caverns", "Crystal Basin", Biome.CRYSTAL_CAVERNS, 126, 208),
      WaystoneInfo("ws_frost", "Frostpeak Citadel", Biome.FROSTPEAK, 126, 52),
      WaystoneInfo("ws_dragons", "Dragon's Peak Caldera", Biome.DRAGONS_PEAK, 206, 56),
      WaystoneInfo("ws_kingdom", "Forgotten Gate", Biome.FORGOTTEN_KINGDOM, 204, 196),
    )
    for (ws in waystones) {
      clearAround(tiles, ws.tileX, ws.tileY, 2)
      placeProp(props, ws.id, PropType.WAYSTONE, ws.tileX, ws.tileY)
    }

    // 9. Dungeon Portals & Final Altar
    clearAround(tiles, 218, 122, 2)
    placeProp(props, "portal_desert_ruin", PropType.DUNGEON_PORTAL, 218, 122)
    clearAround(tiles, 214, 202, 2)
    placeProp(props, "portal_forgotten_vault", PropType.DUNGEON_PORTAL, 214, 202)
    clearAround(tiles, 42, 42, 2)
    placeProp(props, "portal_shadow_rift", PropType.DUNGEON_PORTAL, 42, 42)
    clearAround(tiles, 34, 24, 3)
    placeProp(props, "final_altar", PropType.FINAL_ALTAR, 34, 24)

    // 10. Key Quest & Treasure Chests
    placeChest(props, tiles, "chest_locket", 78, 206, "mira_locket", 1)
    placeChest(props, tiles, "chest_tablet_1", 210, 146, "ancient_tablet", 1)
    placeChest(props, tiles, "chest_tablet_2", 118, 214, "ancient_tablet", 1)
    placeChest(props, tiles, "chest_coast_bonus", 48, 200, "iron_hoe", 1)
    placeChest(props, tiles, "chest_frost_bonus", 142, 42, "wind_charm", 1)
    placeChest(props, tiles, "chest_kingdom_bonus", 216, 192, "crystal_ring", 1)
    placeChest(props, tiles, "chest_dragon_bonus", 224, 48, "ember_core", 2)

    // 11. Scatter Natural Resources & Landmarks across all 9 Regions
    for (y in 9 until WORLD_SIZE - 9) {
      for (x in 9 until WORLD_SIZE - 9) {
        val k = tileKey(x, y)
        if (props.containsKey(k)) continue
        val tile = tiles[y][x]
        if (!tile.walkable || tile == TileType.DIRT_PATH || tile == TileType.WOOD_BRIDGE ||
          tile == TileType.SHALLOW_WATER || tile == TileType.ROYAL_PLAZA
        ) continue
        if (x in 52..74 && y in 117..138) continue
        if (x in 114..142 && y in 114..142) continue
        if (x in homestead.xRange && y in homestead.yRange) continue
        if (abs(x - 62) <= 6 && abs(y - 200) <= 6) continue

        val roll = rng.nextInt(1000)
        when (biomes[y][x]) {
          Biome.LOST_COAST -> when {
            roll < 16 -> placeProp(props, "p_${x}_${y}", PropType.PALM_TREE, x, y, hp = 3)
            roll < 25 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 3)
            roll < 33 -> placeProp(props, "p_${x}_${y}", PropType.BERRY_BUSH, x, y, hp = 1)
          }
          Biome.GREENWOOD -> when {
            roll < 42 -> placeProp(props, "p_${x}_${y}", PropType.OAK_TREE, x, y, hp = 3)
            roll < 55 -> placeProp(props, "p_${x}_${y}", PropType.BERRY_BUSH, x, y, hp = 1)
            roll < 67 -> placeProp(props, "p_${x}_${y}", PropType.HERB_PATCH, x, y, hp = 1)
            roll < 76 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 3)
            roll < 81 -> placeProp(props, "p_${x}_${y}", PropType.IRON_ORE, x, y, hp = 4)
          }
          Biome.ROYAL_CAPITAL -> when {
            roll < 16 -> placeProp(props, "p_${x}_${y}", PropType.OAK_TREE, x, y, hp = 3)
            roll < 24 -> placeProp(props, "p_${x}_${y}", PropType.HERB_PATCH, x, y, hp = 1)
            roll < 29 -> placeProp(props, "p_${x}_${y}", PropType.LANTERN, x, y, hp = 99)
          }
          Biome.ASHEN_DESERT -> when {
            roll < 24 -> placeProp(props, "p_${x}_${y}", PropType.CACTUS, x, y, hp = 2)
            roll < 36 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 3)
            roll < 43 -> placeProp(props, "p_${x}_${y}", PropType.IRON_ORE, x, y, hp = 4)
          }
          Biome.CRYSTAL_CAVERNS -> when {
            roll < 30 -> placeProp(props, "p_${x}_${y}", PropType.CRYSTAL_ORE, x, y, hp = 4)
            roll < 45 -> placeProp(props, "p_${x}_${y}", PropType.IRON_ORE, x, y, hp = 4)
            roll < 55 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 3)
          }
          Biome.FROSTPEAK -> when {
            roll < 34 -> placeProp(props, "p_${x}_${y}", PropType.PINE_TREE, x, y, hp = 3)
            roll < 44 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 4)
            roll < 50 -> placeProp(props, "p_${x}_${y}", PropType.IRON_ORE, x, y, hp = 4)
          }
          Biome.DRAGONS_PEAK -> when {
            roll < 22 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 4)
            roll < 32 -> placeProp(props, "p_${x}_${y}", PropType.IRON_ORE, x, y, hp = 4)
            roll < 38 -> placeProp(props, "p_${x}_${y}", PropType.CRYSTAL_ORE, x, y, hp = 5)
          }
          Biome.FORGOTTEN_KINGDOM -> when {
            roll < 18 -> placeProp(props, "p_${x}_${y}", PropType.ROCK, x, y, hp = 4)
            roll < 26 -> placeProp(props, "p_${x}_${y}", PropType.CRYSTAL_ORE, x, y, hp = 4)
            roll < 30 -> placeProp(props, "p_${x}_${y}", PropType.LANTERN, x, y, hp = 99)
          }
          Biome.SHADOWLANDS -> when {
            roll < 28 -> placeProp(props, "p_${x}_${y}", PropType.DEAD_TREE, x, y, hp = 4)
            roll < 38 -> placeProp(props, "p_${x}_${y}", PropType.CRYSTAL_ORE, x, y, hp = 5)
          }
        }
      }
    }

    // 12. Spawn Regional Wildlife, Monsters, and 6 Region Guardians
    for (i in 0 until 90) {
      val sx = rng.nextInt(14, WORLD_SIZE - 14)
      val sy = rng.nextInt(14, WORLD_SIZE - 14)
      if (!tiles[sy][sx].walkable || props.containsKey(tileKey(sx, sy))) continue
      if (sx in 50..76 && sy in 115..142) continue
      if (sx in 110..146 && sy in 110..146) continue
      if (abs(sx - 62) < 9 && abs(sy - 200) < 9) continue
      val kind = when (biomes[sy][sx]) {
        Biome.LOST_COAST -> EnemyKind.CRAB
        Biome.GREENWOOD -> if (i % 3 == 0) EnemyKind.DEER else EnemyKind.SLIME
        Biome.ROYAL_CAPITAL -> EnemyKind.DEER
        Biome.ASHEN_DESERT -> EnemyKind.SCORPION
        Biome.CRYSTAL_CAVERNS -> EnemyKind.CRYSTAL_BAT
        Biome.FROSTPEAK -> EnemyKind.FROST_WOLF
        Biome.DRAGONS_PEAK -> EnemyKind.VOLCANO_DRAKE
        Biome.FORGOTTEN_KINGDOM -> EnemyKind.RUIN_SENTINEL
        Biome.SHADOWLANDS -> EnemyKind.SHADOW_STALKER
      }
      enemySpawns.add(Triple(kind, sx, sy))
    }

    // Region Guardians (Overworld Bosses across Elarion)
    val bossSpots = listOf(
      Triple(EnemyKind.BOSS_TREANT, 32, 104),
      Triple(EnemyKind.BOSS_COLOSSUS, 220, 146),
      Triple(EnemyKind.BOSS_GOLEM, 128, 224),
      Triple(EnemyKind.BOSS_WYRM, 128, 30),
      Triple(EnemyKind.BOSS_IGNIS_WYRM, 216, 30),
      Triple(EnemyKind.BOSS_ARCHON, 42, 34),
    )
    for ((kind, bx, by) in bossSpots) {
      clearAround(tiles, bx, by, 3)
      props.remove(tileKey(bx, by))
      enemySpawns.add(Triple(kind, bx, by))
    }

    return GeneratedWorld(tiles, biomes, props, waystones, enemySpawns, homestead)
  }

  fun determineBiome(x: Int, y: Int): Biome {
    return when {
      y < 85 && x < 85 -> Biome.SHADOWLANDS
      y < 85 && x in 85..170 -> Biome.FROSTPEAK
      y < 85 && x > 170 -> Biome.DRAGONS_PEAK
      y in 85..170 && x < 85 -> Biome.GREENWOOD
      y in 85..170 && x in 85..170 -> Biome.ROYAL_CAPITAL
      y in 85..170 && x > 170 -> Biome.ASHEN_DESERT
      y > 170 && x < 85 -> Biome.LOST_COAST
      y > 170 && x in 85..170 -> Biome.CRYSTAL_CAVERNS
      else -> Biome.FORGOTTEN_KINGDOM
    }
  }

  private fun carvePath(
    tiles: Array<Array<TileType>>,
    x0: Int,
    y0: Int,
    x1: Int,
    y1: Int,
    pathTile: TileType,
  ) {
    var cx = x0
    var cy = y0
    while (cx != x1 || cy != y1) {
      for (dy in -1..1) {
        for (dx in -1..1) {
          val tx = (cx + dx).coerceIn(7, WORLD_SIZE - 8)
          val ty = (cy + dy).coerceIn(7, WORLD_SIZE - 8)
          if (tiles[ty][tx] != TileType.SHALLOW_WATER && tiles[ty][tx] != TileType.WOOD_BRIDGE) {
            tiles[ty][tx] = pathTile
          }
        }
      }
      if (cx != x1) cx += if (x1 > cx) 1 else -1
      if (cy != y1) cy += if (y1 > cy) 1 else -1
    }
  }

  private fun clearAround(tiles: Array<Array<TileType>>, cx: Int, cy: Int, r: Int) {
    for (y in (cy - r)..(cy + r)) {
      for (x in (cx - r)..(cx + r)) {
        if (x in 6 until WORLD_SIZE - 6 && y in 6 until WORLD_SIZE - 6) {
          if (!tiles[y][x].walkable) {
            tiles[y][x] = TileType.STONE_FLOOR
          }
        }
      }
    }
  }

  private fun placeProp(
    props: MutableMap<Long, PropInstance>,
    id: String,
    type: PropType,
    x: Int,
    y: Int,
    hp: Int = 3,
  ) {
    props[tileKey(x, y)] = PropInstance(id = id, type = type, tileX = x, tileY = y, hp = hp)
  }

  private fun placeChest(
    props: MutableMap<Long, PropInstance>,
    tiles: Array<Array<TileType>>,
    id: String,
    x: Int,
    y: Int,
    lootId: String,
    qty: Int,
  ) {
    clearAround(tiles, x, y, 1)
    props[tileKey(x, y)] = PropInstance(
      id = id,
      type = PropType.CHEST,
      tileX = x,
      tileY = y,
      hp = 1,
      lootItemId = lootId,
      lootQty = qty,
    )
  }
}
