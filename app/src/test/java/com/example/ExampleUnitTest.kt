package com.example

import com.example.game.ai.EnemyEntity
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.world.DungeonGenerator
import com.example.game.world.WORLD_SIZE
import com.example.game.world.WorldGenerator
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `world generates 9 regions and 8 waystones cleanly`() {
    val sound = SoundEngine().apply { enabled = false }
    val engine = GameEngine(sound)

    assertEquals(256, WORLD_SIZE)
    assertEquals(8, engine.world.waystones.size)
    assertEquals(Biome.LOST_COAST, engine.currentBiome())

    val foundBiomes = HashSet<Biome>()
    for (y in 20 until WORLD_SIZE - 20 step 25) {
      for (x in 20 until WORLD_SIZE - 20 step 25) {
        foundBiomes.add(WorldGenerator.determineBiome(x, y))
      }
    }
    assertEquals(Biome.entries.toSet(), foundBiomes)
  }

  @Test
  fun `dual protagonist switching preserves independent state and partner AI fights`() {
    val sound = SoundEngine().apply { enabled = false }
    val engine = GameEngine(sound)

    assertEquals(ProtagonistId.NANAY, engine.activeHero)
    engine.hp = 68
    engine.addItem("crystal_shard", 3)

    // Switch to DerreX
    engine.switchProtagonist()
    assertEquals(ProtagonistId.DERREX, engine.activeHero)
    assertNotEquals(68, engine.hp)
    assertNull(engine.inventory["crystal_shard"])

    // Switch back to Nanay -> preserves HP & inventory
    engine.switchProtagonist()
    assertEquals(ProtagonistId.NANAY, engine.activeHero)
    assertEquals(68, engine.hp)
    assertEquals(3, engine.inventory["crystal_shard"])

    // Partner AI engages nearby enemy when active hero is injured
    engine.enemies.clear()
    val slime = EnemyEntity("test_slime", EnemyKind.SLIME, 62f, 198f, 62f, 198f, 36, 36)
    engine.enemies.add(slime)
    engine.hp = 30
    repeat(30) { engine.step(0.05f) }
    assertTrue(engine.hp > 30 || slime.hp < 36 || engine.coupleState.unlockedMilestones.contains(CoupleMilestone.FIRST_ADVENTURE))
  }

  @Test
  fun `couple bond gifts photos synergy vehicles properties quests and dungeons work end to end`() {
    val sound = SoundEngine().apply { enabled = false }
    val engine = GameEngine(sound)

    // Quests & Crafting
    engine.addItem("wood", 4)
    engine.addItem("stone", 2)
    assertTrue(engine.completedQuests.contains("mq_1_awakening"))
    assertTrue(engine.activeQuests.containsKey("mq_2_settlement"))
    assertTrue(engine.craftRecipe("r_wood_sword"))
    assertTrue(engine.unlockedAchievements.contains("ach_survivor"))

    // Couple Bond: Gift, Photo, Rest, Synergy
    val initialTrust = engine.coupleState.trust
    val initialAffection = engine.coupleState.affection
    assertTrue(engine.giveGiftToPartner("couple_bouquet"))
    assertTrue(engine.coupleState.affection > initialAffection)
    engine.takeCouplePhoto()
    assertTrue(engine.coupleState.memories.size >= 2)
    assertTrue(engine.coupleState.trust > initialTrust)
    engine.performCoupleSynergy()
    assertTrue(engine.synergyCooldown > 0f)

    // Vehicles & Garage
    engine.gold = 600
    assertTrue(engine.buyVehicle(VehicleKind.DRX_CRUISER))
    assertTrue(VehicleKind.DRX_CRUISER in engine.garageState.ownedVehicles)
    engine.toggleMountVehicle()
    assertEquals(VehicleKind.DRX_CRUISER, engine.garageState.mountedVehicle)
    engine.toggleMountVehicle()
    assertNull(engine.garageState.mountedVehicle)

    // Properties
    engine.gold = 1000
    assertTrue(engine.buyProperty(PropertyId.ROYAL_VILLA))
    assertTrue(PropertyId.ROYAL_VILLA in engine.propertyState.ownedProperties)
    assertTrue(engine.upgradeProperty(PropertyId.ROYAL_VILLA))
    assertEquals(2, engine.propertyState.royalVillaTier)

    // Dungeon generation
    val dungeon = DungeonGenerator.generate(1)
    assertTrue(dungeon.enemies.any { it.first.isBoss })
    assertEquals(2, dungeon.gateTiles.size)
  }

  @Test
  fun `heavy attack camera shake and boss HUD tracking work for both protagonists`() {
    val sound = SoundEngine().apply { enabled = false }
    val engine = GameEngine(sound)

    // Nanay Astral Volley (spawns 3 projectiles + triggers cooldown & shake)
    engine.projectiles.clear()
    engine.performHeavyAttack()
    assertEquals(3, engine.projectiles.size)
    assertTrue(engine.heavyCooldown > 0f)
    assertTrue(engine.cameraShakeTimer > 0f)

    // Switch to DerreX & test Ember Cleave + boss HUD state
    engine.switchProtagonist()
    engine.heavyCooldown = 0f
    engine.enemies.clear()
    val boss = EnemyEntity("test_boss", EnemyKind.BOSS_TREANT, 62.5f, 200.5f, 62.5f, 200.5f, 320, 320)
    engine.enemies.add(boss)
    engine.performHeavyAttack()
    repeat(4) { engine.step(0.05f) }
    assertTrue(boss.hp < 320)
    assertTrue(engine.heavyCooldown > 0f)
    assertEquals(EnemyKind.BOSS_TREANT.displayName, engine.hudState.value.activeBossName)
    assertEquals(boss.hp, engine.hudState.value.activeBossHp)
  }
}
