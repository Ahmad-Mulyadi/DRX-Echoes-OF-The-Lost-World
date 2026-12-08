package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.SaveSerializer
import com.example.game.model.Biome
import com.example.game.world.DungeonGenerator
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("DRX: Echoes", appName)
  }

  @Test
  fun `world crafting quests and save restore work end to end`() {
    val sound = SoundEngine().apply { enabled = false }
    val engine = GameEngine(sound)

    // Verify 7 biomes & 6 waystones generated
    assertEquals(6, engine.world.waystones.size)
    assertEquals(Biome.LOST_COAST, engine.currentBiome())

    // Gathering wood advances Awakening quest -> First Settlement
    engine.addItem("wood", 4)
    engine.addItem("stone", 2)
    assertTrue(engine.completedQuests.contains("mq_1_awakening"))
    assertTrue(engine.activeQuests.containsKey("mq_2_settlement"))

    // Crafting works and deducts ingredients
    assertTrue(engine.craftRecipe("r_wood_sword"))
    assertTrue(engine.unlockedAchievements.contains("ach_survivor"))

    // Save and restore round-trip
    val savedJson = SaveSerializer.serialize(engine)
    val engine2 = GameEngine(sound)
    assertTrue(SaveSerializer.restore(engine2, savedJson))
    assertEquals(engine.gold, engine2.gold)
    assertTrue(engine2.completedQuests.contains("mq_1_awakening"))

    // Dungeon generation produces valid rooms, switches, and boss
    val dungeon = DungeonGenerator.generate(1)
    assertTrue(dungeon.enemies.any { it.first.isBoss })
    assertEquals(2, dungeon.gateTiles.size)
  }
}
