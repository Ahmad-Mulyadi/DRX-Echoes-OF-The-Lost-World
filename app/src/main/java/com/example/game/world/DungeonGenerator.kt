package com.example.game.world

import com.example.game.model.EnemyKind
import com.example.game.model.PropType
import com.example.game.model.TileType
import kotlin.random.Random

const val DUNGEON_SIZE = 32

data class GeneratedDungeon(
  val name: String,
  val tiles: Array<Array<TileType>>,
  val props: MutableMap<Long, PropInstance>,
  val enemies: List<Triple<EnemyKind, Int, Int>>,
  val spawnX: Int,
  val spawnY: Int,
  val gateTiles: List<Pair<Int, Int>>,
)

object DungeonGenerator {

  fun generate(floor: Int, seed: Int = System.currentTimeMillis().toInt()): GeneratedDungeon {
    val rng = Random(seed + floor * 97)
    val tiles = Array(DUNGEON_SIZE) { Array(DUNGEON_SIZE) { TileType.DUNGEON_WALL } }
    val props = HashMap<Long, PropInstance>()
    val enemies = ArrayList<Triple<EnemyKind, Int, Int>>()

    // 4 interconnected chambers: Entry (South), West Puzzle Room, East Treasure Room, North Boss Sanctum
    carveRoom(tiles, 12..19, 23..28) // Entry
    carveRoom(tiles, 4..10, 12..19) // West Rune Chamber
    carveRoom(tiles, 21..27, 12..19) // East Vault Chamber
    carveRoom(tiles, 10..21, 3..10) // Boss Sanctum

    // Corridors
    carveRoom(tiles, 14..17, 15..23) // Central hub corridor
    carveRoom(tiles, 10..21, 14..16) // West-East bridge
    carveRoom(tiles, 15..16, 10..14) // Boss Gate hallway

    // Locked Boss Gate at y=11, x=15..16 (unlocked by stepping/activating both Rune Switches!)
    val gateTiles = listOf(15 to 11, 16 to 11)
    for ((gx, gy) in gateTiles) {
      tiles[gy][gx] = TileType.DUNGEON_GATE_LOCKED
    }

    // Exit Portal at Entry
    props[WorldGenerator.tileKey(15, 27)] =
      PropInstance("dungeon_exit", PropType.DUNGEON_EXIT, 15, 27)

    // 2 Rune Switches (puzzle mechanic)
    props[WorldGenerator.tileKey(6, 15)] =
      PropInstance("rune_switch_w", PropType.RUNE_SWITCH, 6, 15)
    props[WorldGenerator.tileKey(25, 15)] =
      PropInstance("rune_switch_e", PropType.RUNE_SWITCH, 25, 15)

    // Spike Traps
    val trapSpots = listOf(14 to 19, 17 to 19, 8 to 15, 23 to 15)
    trapSpots.forEachIndexed { idx, (tx, ty) ->
      props[WorldGenerator.tileKey(tx, ty)] =
        PropInstance("trap_$idx", PropType.SPIKE_TRAP, tx, ty)
    }

    // Treasure Chests
    val lootTable = listOf("crystal_shard", "ancient_tablet", "health_potion", "iron_ore", "mana_elixir")
    props[WorldGenerator.tileKey(25, 13)] = PropInstance(
      "d_chest_1", PropType.CHEST, 25, 13,
      lootItemId = lootTable[rng.nextInt(lootTable.size)],
      lootQty = 2,
    )
    props[WorldGenerator.tileKey(6, 13)] = PropInstance(
      "d_chest_2", PropType.CHEST, 6, 13,
      lootItemId = "health_potion",
      lootQty = 2,
    )
    props[WorldGenerator.tileKey(15, 4)] = PropInstance(
      "d_chest_boss", PropType.CHEST, 15, 4,
      lootItemId = if (floor >= 2) "ancient_core" else "ancient_tablet",
      lootQty = 2,
    )

    // Dungeon Mobs
    val mobKind = when {
      floor >= 3 -> EnemyKind.SHADOW_STALKER
      floor == 2 -> EnemyKind.RUIN_SENTINEL
      else -> EnemyKind.CRYSTAL_BAT
    }
    enemies.add(Triple(mobKind, 7, 17))
    enemies.add(Triple(mobKind, 24, 17))
    enemies.add(Triple(mobKind, 15, 18))

    // Dungeon Boss
    val bossKind = when {
      floor >= 3 -> EnemyKind.BOSS_ARCHON
      floor == 2 -> EnemyKind.BOSS_GOLEM
      else -> EnemyKind.BOSS_COLOSSUS
    }
    enemies.add(Triple(bossKind, 15, 6))

    val title = when (floor) {
      1 -> "Sunken Vault (Floor I)"
      2 -> "Forgotten Catacombs (Floor II)"
      else -> "Abyssal Rift (Floor $floor)"
    }

    return GeneratedDungeon(
      name = title,
      tiles = tiles,
      props = props,
      enemies = enemies,
      spawnX = 15,
      spawnY = 25,
      gateTiles = gateTiles,
    )
  }

  private fun carveRoom(tiles: Array<Array<TileType>>, xs: IntRange, ys: IntRange) {
    for (y in ys) {
      for (x in xs) {
        if (x in 1 until DUNGEON_SIZE - 1 && y in 1 until DUNGEON_SIZE - 1) {
          tiles[y][x] = TileType.DUNGEON_FLOOR
        }
      }
    }
  }
}
