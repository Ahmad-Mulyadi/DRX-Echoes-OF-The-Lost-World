package com.example.game.engine

import com.example.game.model.*
import com.example.game.world.PropInstance
import com.example.game.world.WORLD_SIZE
import com.example.game.world.WorldGenerator
import org.json.JSONArray
import org.json.JSONObject

object SaveSerializer {
  private const val SAVE_VERSION = 2

  fun serialize(engine: GameEngine): String {
    val root = JSONObject()
    root.put("version", SAVE_VERSION)
    root.put("activeHero", engine.activeHero.name)
    root.put("partnerStance", engine.partnerStance.name)
    root.put("gold", engine.gold)
    root.put("dayCount", engine.dayCount)
    root.put("timeOfDayHours", engine.timeOfDayHours.toDouble())
    root.put("weather", engine.weather.name)
    root.put("playTimeSeconds", engine.playTimeSeconds.toLong())
    root.put("monstersDefeated", engine.monstersDefeated)
    root.put("fishCaught", engine.fishCaught)
    root.put("companionRecruited", engine.companionRecruited)
    root.put("chosenEnding", engine.chosenEnding?.name ?: "")

    // Serialize Both Protagonists
    val heroesObj = JSONObject()
    engine.heroStates.forEach { (id, h) ->
      heroesObj.put(id.name, serializeHero(h))
    }
    root.put("heroes", heroesObj)

    // Serialize Couple Relationship System
    val coupleObj = JSONObject()
    coupleObj.put("trust", engine.coupleState.trust)
    coupleObj.put("affection", engine.coupleState.affection)
    coupleObj.put("cooperation", engine.coupleState.cooperation)
    coupleObj.put("bondLevel", engine.coupleState.bondLevel)
    val memArr = JSONArray()
    engine.coupleState.memories.forEach { m ->
      memArr.put(
        JSONObject()
          .put("id", m.id)
          .put("title", m.title)
          .put("caption", m.caption)
          .put("biome", m.biomeName)
          .put("day", m.day)
      )
    }
    coupleObj.put("memories", memArr)
    coupleObj.put("milestones", JSONArray(engine.coupleState.unlockedMilestones.map { it.name }))
    root.put("couple", coupleObj)

    // Serialize Garage & Vehicles
    val garageObj = JSONObject()
    garageObj.put("owned", JSONArray(engine.garageState.ownedVehicles.map { it.name }))
    garageObj.put("active", engine.garageState.activeVehicle?.name ?: "")
    garageObj.put("mounted", engine.garageState.mountedVehicle?.name ?: "")
    val durObj = JSONObject()
    engine.garageState.durability.forEach { (k, v) -> durObj.put(k.name, v) }
    garageObj.put("durability", durObj)
    root.put("garage", garageObj)

    // Serialize Property Portfolio
    val propObj = JSONObject()
    propObj.put("owned", JSONArray(engine.propertyState.ownedProperties.map { it.name }))
    propObj.put("activeHome", engine.propertyState.activeHome.name)
    propObj.put("homesteadTier", engine.propertyState.homesteadTier)
    propObj.put("royalVillaTier", engine.propertyState.royalVillaTier)
    root.put("properties", propObj)

    // Shared Storage & World Progression
    val storArr = JSONArray()
    engine.storage.forEach { (id, qty) ->
      if (qty > 0) storArr.put(JSONObject().put("id", id).put("q", qty))
    }
    root.put("storage", storArr)

    root.put("unlockedRecipes", JSONArray(engine.unlockedRecipes.toList()))
    root.put("completedQuests", JSONArray(engine.completedQuests.toList()))
    root.put("unlockedAchievements", JSONArray(engine.unlockedAchievements.toList()))
    root.put("discoveredBiomes", JSONArray(engine.discoveredBiomes.map { it.name }))
    root.put("attunedWaystones", JSONArray(engine.attunedWaystones.toList()))
    root.put("discoveredChunks", JSONArray(engine.discoveredChunks.toList()))
    root.put("defeatedBossIds", JSONArray(engine.defeatedBossKinds.map { it.name }))
    root.put("openedChestIds", JSONArray(engine.openedChestIds.toList()))

    val trustObj = JSONObject()
    engine.npcs.forEach { trustObj.put(it.id, it.trust) }
    root.put("npcTrust", trustObj)

    val questsArr = JSONArray()
    engine.activeQuests.forEach { (id, prog) ->
      questsArr.put(JSONObject().put("id", id).put("p", prog))
    }
    root.put("activeQuests", questsArr)

    val tilledArr = JSONArray()
    val cropsArr = JSONArray()
    val placedArr = JSONArray()
    for (y in 0 until WORLD_SIZE) {
      for (x in 0 until WORLD_SIZE) {
        val tile = engine.world.tiles[y][x]
        if (tile == TileType.TILLED_SOIL || tile == TileType.WATERED_SOIL) {
          tilledArr.put(JSONObject().put("x", x).put("y", y).put("w", tile == TileType.WATERED_SOIL))
        }
      }
    }
    engine.world.props.values.forEach { prop ->
      when {
        prop.type == PropType.CROP_WHEAT || prop.type == PropType.CROP_MOONBERRY || prop.type == PropType.CROP_SUNROOT -> {
          cropsArr.put(
            JSONObject()
              .put("id", prop.id)
              .put("t", prop.type.name)
              .put("x", prop.tileX)
              .put("y", prop.tileY)
              .put("s", prop.cropStage)
              .put("w", prop.watered)
          )
        }
        prop.id.startsWith("placed_") -> {
          placedArr.put(
            JSONObject()
              .put("id", prop.id)
              .put("t", prop.type.name)
              .put("x", prop.tileX)
              .put("y", prop.tileY)
          )
        }
      }
    }
    root.put("tilled", tilledArr)
    root.put("crops", cropsArr)
    root.put("placedProps", placedArr)

    return root.toString()
  }

  private fun serializeHero(h: HeroRuntimeState): JSONObject {
    val obj = JSONObject()
    obj.put("px", h.x.toDouble())
    obj.put("py", h.y.toDouble())
    obj.put("dir", h.dir)
    obj.put("hp", h.hp)
    obj.put("stamina", h.stamina.toDouble())
    obj.put("mana", h.mana.toDouble())
    obj.put("hunger", h.hunger.toDouble())
    obj.put("level", h.level)
    obj.put("exp", h.exp)
    obj.put("skillPoints", h.skillPoints)
    obj.put("equippedWeaponId", h.equippedWeaponId ?: "")
    obj.put("equippedArmorId", h.equippedArmorId ?: "")
    obj.put("equippedAccessoryId", h.equippedAccessoryId ?: "")
    obj.put("selectedHotbar", h.selectedHotbarIndex)

    val hb = JSONArray()
    h.hotbar.forEach { hb.put(it ?: "") }
    obj.put("hotbar", hb)

    val invArr = JSONArray()
    h.inventory.forEach { (id, qty) ->
      if (qty > 0) invArr.put(JSONObject().put("id", id).put("q", qty))
    }
    obj.put("inventory", invArr)

    val skillsObj = JSONObject()
    h.skillRanks.forEach { (k, v) -> skillsObj.put(k, v) }
    obj.put("skillRanks", skillsObj)
    return obj
  }

  fun restore(engine: GameEngine, jsonStr: String): Boolean {
    return runCatching {
      val root = JSONObject(jsonStr)
      val version = root.optInt("version", 1)
      engine.resetToNewWorld(skipStarterInit = true)

      engine.gold = root.optInt("gold", 45)
      engine.dayCount = root.optInt("dayCount", 1)
      engine.timeOfDayHours = root.optDouble("timeOfDayHours", 8.0).toFloat()
      engine.weather = WeatherType.entries.firstOrNull { it.name == root.optString("weather") } ?: WeatherType.CLEAR
      engine.playTimeSeconds = root.optLong("playTimeSeconds", 0L).toDouble()
      engine.monstersDefeated = root.optInt("monstersDefeated", 0)
      engine.fishCaught = root.optInt("fishCaught", 0)
      engine.companionRecruited = root.optBoolean("companionRecruited", true)
      val endName = root.optString("chosenEnding")
      engine.chosenEnding = EndingChoice.entries.firstOrNull { it.name == endName }

      if (version >= 2 && root.has("heroes")) {
        engine.activeHero = ProtagonistId.entries.firstOrNull { it.name == root.optString("activeHero") } ?: ProtagonistId.NANAY
        engine.partnerStance = PartnerStance.entries.firstOrNull { it.name == root.optString("partnerStance") } ?: PartnerStance.FOLLOW
        val heroesObj = root.getJSONObject("heroes")
        ProtagonistId.entries.forEach { id ->
          val h = engine.heroStates.getValue(id)
          if (heroesObj.has(id.name)) {
            restoreHero(h, heroesObj.getJSONObject(id.name))
          }
        }
      } else {
        // v1 -> v2 Seamless Migration: Migrate v1 hero into DerreX and place Nanay alongside him
        engine.activeHero = ProtagonistId.DERREX
        engine.partnerStance = PartnerStance.FOLLOW
        val derrex = engine.heroStates.getValue(ProtagonistId.DERREX)
        restoreHero(derrex, root)
        derrex.x = derrex.x.coerceIn(7f, (WORLD_SIZE - 8).toFloat())
        derrex.y = derrex.y.coerceIn(7f, (WORLD_SIZE - 8).toFloat())

        val nanay = engine.heroStates.getValue(ProtagonistId.NANAY)
        nanay.x = (derrex.x - 1.2f).coerceIn(7f, (WORLD_SIZE - 8).toFloat())
        nanay.y = (derrex.y + 0.5f).coerceIn(7f, (WORLD_SIZE - 8).toFloat())
        nanay.level = derrex.level
        nanay.equippedWeaponId = "elven_bow"
        nanay.inventory["elven_bow"] = 1
        nanay.inventory["berries"] = 4
        nanay.hotbar[0] = "elven_bow"
        nanay.hotbar[1] = "berries"
        nanay.hp = nanay.maxHp()
        nanay.mana = nanay.maxMana().toFloat()
      }

      // Restore Couple System
      root.optJSONObject("couple")?.let { cObj ->
        engine.coupleState.trust = cObj.optInt("trust", 38).coerceIn(0, 100)
        engine.coupleState.affection = cObj.optInt("affection", 42).coerceIn(0, 100)
        engine.coupleState.cooperation = cObj.optInt("cooperation", 34).coerceIn(0, 100)
        engine.coupleState.bondLevel = cObj.optInt("bondLevel", 1).coerceIn(1, 10)
        cObj.optJSONArray("memories")?.let { arr ->
          engine.coupleState.memories.clear()
          for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            engine.coupleState.memories.add(
              CoupleMemory(
                id = m.getString("id"),
                title = m.getString("title"),
                caption = m.getString("caption"),
                biomeName = m.optString("biome", Biome.LOST_COAST.displayName),
                day = m.optInt("day", 1),
              )
            )
          }
        }
        cObj.optJSONArray("milestones")?.let { arr ->
          engine.coupleState.unlockedMilestones.clear()
          for (i in 0 until arr.length()) {
            CoupleMilestone.entries.firstOrNull { it.name == arr.getString(i) }?.let {
              engine.coupleState.unlockedMilestones.add(it)
            }
          }
        }
      }

      // Restore Garage & Vehicles
      root.optJSONObject("garage")?.let { gObj ->
        engine.garageState.ownedVehicles.clear()
        gObj.optJSONArray("owned")?.let { arr ->
          for (i in 0 until arr.length()) {
            VehicleKind.entries.firstOrNull { it.name == arr.getString(i) }?.let {
              engine.garageState.ownedVehicles.add(it)
            }
          }
        }
        if (engine.garageState.ownedVehicles.isEmpty()) engine.garageState.ownedVehicles.add(VehicleKind.HORSE)
        engine.garageState.activeVehicle = VehicleKind.entries.firstOrNull { it.name == gObj.optString("active") }
          ?: engine.garageState.ownedVehicles.firstOrNull()
        engine.garageState.mountedVehicle = VehicleKind.entries.firstOrNull { it.name == gObj.optString("mounted") }
        gObj.optJSONObject("durability")?.let { dObj ->
          dObj.keys().forEach { k ->
            VehicleKind.entries.firstOrNull { it.name == k }?.let { vk ->
              engine.garageState.durability[vk] = dObj.getInt(k)
            }
          }
        }
      }

      // Restore Properties
      root.optJSONObject("properties")?.let { pObj ->
        engine.propertyState.ownedProperties.clear()
        pObj.optJSONArray("owned")?.let { arr ->
          for (i in 0 until arr.length()) {
            PropertyId.entries.firstOrNull { it.name == arr.getString(i) }?.let {
              engine.propertyState.ownedProperties.add(it)
            }
          }
        }
        if (engine.propertyState.ownedProperties.isEmpty()) {
          engine.propertyState.ownedProperties.add(PropertyId.ELDERWOOD_HOMESTEAD)
        }
        engine.propertyState.activeHome = PropertyId.entries.firstOrNull { it.name == pObj.optString("activeHome") }
          ?: PropertyId.ELDERWOOD_HOMESTEAD
        engine.propertyState.homesteadTier = pObj.optInt("homesteadTier", 1).coerceIn(1, 3)
        engine.propertyState.royalVillaTier = pObj.optInt("royalVillaTier", 0).coerceIn(0, 3)
      }

      // Restore Shared Storage, Quests, World State
      engine.storage.clear()
      root.optJSONArray("storage")?.let { storArr ->
        for (i in 0 until storArr.length()) {
          val o = storArr.getJSONObject(i)
          engine.storage[o.getString("id")] = o.getInt("q")
        }
      }

      root.optJSONArray("unlockedRecipes")?.let { arr ->
        for (i in 0 until arr.length()) engine.unlockedRecipes.add(arr.getString(i))
      }
      engine.completedQuests.clear()
      root.optJSONArray("completedQuests")?.let { arr ->
        for (i in 0 until arr.length()) engine.completedQuests.add(arr.getString(i))
      }
      engine.unlockedAchievements.clear()
      root.optJSONArray("unlockedAchievements")?.let { arr ->
        for (i in 0 until arr.length()) engine.unlockedAchievements.add(arr.getString(i))
      }
      engine.discoveredBiomes.clear()
      root.optJSONArray("discoveredBiomes")?.let { arr ->
        for (i in 0 until arr.length()) {
          Biome.entries.firstOrNull { it.name == arr.getString(i) }?.let { engine.discoveredBiomes.add(it) }
        }
      }
      engine.attunedWaystones.clear()
      root.optJSONArray("attunedWaystones")?.let { arr ->
        for (i in 0 until arr.length()) engine.attunedWaystones.add(arr.getString(i))
      }
      engine.discoveredChunks.clear()
      root.optJSONArray("discoveredChunks")?.let { arr ->
        for (i in 0 until arr.length()) engine.discoveredChunks.add(arr.getInt(i))
      }
      engine.defeatedBossKinds.clear()
      root.optJSONArray("defeatedBossIds")?.let { arr ->
        for (i in 0 until arr.length()) {
          EnemyKind.entries.firstOrNull { it.name == arr.getString(i) }?.let { engine.defeatedBossKinds.add(it) }
        }
      }
      engine.enemies.removeAll { it.kind in engine.defeatedBossKinds }

      engine.openedChestIds.clear()
      root.optJSONArray("openedChestIds")?.let { arr ->
        for (i in 0 until arr.length()) {
          val cid = arr.getString(i)
          engine.openedChestIds.add(cid)
          engine.world.props.values.firstOrNull { it.id == cid }?.type = PropType.CHEST_OPEN
        }
      }

      root.optJSONObject("npcTrust")?.let { obj ->
        engine.npcs.forEach { npc -> if (obj.has(npc.id)) npc.trust = obj.getInt(npc.id) }
      }

      engine.activeQuests.clear()
      root.optJSONArray("activeQuests")?.let { arr ->
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          engine.activeQuests[o.getString("id")] = o.getInt("p")
        }
      }

      root.optJSONArray("tilled")?.let { arr ->
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val tx = o.getInt("x").coerceIn(0, WORLD_SIZE - 1)
          val ty = o.getInt("y").coerceIn(0, WORLD_SIZE - 1)
          val watered = o.getBoolean("w")
          engine.world.tiles[ty][tx] = if (watered) TileType.WATERED_SOIL else TileType.TILLED_SOIL
        }
      }
      root.optJSONArray("crops")?.let { arr ->
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val type = PropType.valueOf(o.getString("t"))
          val tx = o.getInt("x").coerceIn(0, WORLD_SIZE - 1)
          val ty = o.getInt("y").coerceIn(0, WORLD_SIZE - 1)
          engine.world.props[WorldGenerator.tileKey(tx, ty)] = PropInstance(
            id = o.getString("id"),
            type = type,
            tileX = tx,
            tileY = ty,
            cropStage = o.getInt("s"),
            watered = o.getBoolean("w"),
          )
        }
      }
      root.optJSONArray("placedProps")?.let { arr ->
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val type = PropType.valueOf(o.getString("t"))
          val tx = o.getInt("x").coerceIn(0, WORLD_SIZE - 1)
          val ty = o.getInt("y").coerceIn(0, WORLD_SIZE - 1)
          engine.world.props[WorldGenerator.tileKey(tx, ty)] = PropInstance(
            id = o.getString("id"),
            type = type,
            tileX = tx,
            tileY = ty,
            hp = 4,
          )
        }
      }
      engine.syncHud(force = true)
      true
    }.getOrDefault(false)
  }

  private fun restoreHero(h: HeroRuntimeState, obj: JSONObject) {
    h.x = obj.optDouble("px", 62.0).toFloat().coerceIn(7f, (WORLD_SIZE - 8).toFloat())
    h.y = obj.optDouble("py", 200.0).toFloat().coerceIn(7f, (WORLD_SIZE - 8).toFloat())
    h.dir = obj.optInt("dir", 0).coerceIn(0, 3)
    h.hp = obj.optInt("hp", 100)
    h.stamina = obj.optDouble("stamina", 100.0).toFloat()
    h.mana = obj.optDouble("mana", 60.0).toFloat()
    h.hunger = obj.optDouble("hunger", 100.0).toFloat()
    h.level = obj.optInt("level", 1).coerceIn(1, 100)
    h.exp = obj.optInt("exp", 0).coerceAtLeast(0)
    h.skillPoints = obj.optInt("skillPoints", 1).coerceAtLeast(0)
    h.equippedWeaponId = obj.optString("equippedWeaponId").ifBlank { null }
    h.equippedArmorId = obj.optString("equippedArmorId").ifBlank { null }
    h.equippedAccessoryId = obj.optString("equippedAccessoryId").ifBlank { null }
    h.selectedHotbarIndex = obj.optInt("selectedHotbar", 0).coerceIn(0, 5)

    obj.optJSONArray("hotbar")?.let { hotbarArr ->
      for (i in 0 until minOf(6, hotbarArr.length())) {
        h.hotbar[i] = hotbarArr.optString(i).ifBlank { null }
      }
    }

    h.inventory.clear()
    obj.optJSONArray("inventory")?.let { invArr ->
      for (i in 0 until invArr.length()) {
        val o = invArr.getJSONObject(i)
        h.inventory[o.getString("id")] = o.getInt("q")
      }
    }

    h.skillRanks.clear()
    obj.optJSONObject("skillRanks")?.let { sObj ->
      sObj.keys().forEach { k -> h.skillRanks[k] = sObj.getInt(k) }
    }
    h.hp = h.hp.coerceIn(1, h.maxHp())
  }
}
