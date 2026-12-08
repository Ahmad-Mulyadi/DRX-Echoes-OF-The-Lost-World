package com.example.game.engine

import com.example.game.model.*

class HeroRuntimeState(
  val heroId: ProtagonistId,
  var x: Float,
  var y: Float,
  var dir: Int = 0,
  var walkStepTimer: Float = 0f,
  var walkStepFrame: Int = 0,
  var hp: Int = 100,
  var stamina: Float = 100f,
  var mana: Float = 60f,
  var hunger: Float = 100f,
  var level: Int = 1,
  var exp: Int = 0,
  var skillPoints: Int = 1,
  var equippedWeaponId: String? = null,
  var equippedArmorId: String? = null,
  var equippedAccessoryId: String? = null,
  val hotbar: MutableList<String?> = MutableList(6) { null },
  var selectedHotbarIndex: Int = 0,
  val inventory: LinkedHashMap<String, Int> = LinkedHashMap(),
  val skillRanks: HashMap<String, Int> = HashMap(),
  var actionCooldown: Float = 0f,
  var healCooldown: Float = 0f,
) {
  fun maxHp(): Int {
    val base = if (heroId == ProtagonistId.DERREX) 115 else 100
    val vit = (skillRanks["survival_vitality"] ?: 0) * 20
    val aegis = (skillRanks["derrex_aegis"] ?: 0) * 25
    return base + (level - 1) * 12 + vit + aegis
  }

  fun maxStamina(): Int {
    val acc = GameRegistry.items[equippedAccessoryId]?.staminaBonus ?: 0
    val base = if (heroId == ProtagonistId.NANAY) 110 else 100
    return base + acc + (level - 1) * 3
  }

  fun maxMana(): Int {
    val base = if (heroId == ProtagonistId.NANAY) 80 else 65
    return base + (skillRanks["magic_arcana"] ?: 0) * 15 + (level - 1) * 4
  }

  fun expToNext(): Int = 50 + (level - 1) * 35

  fun toProfile(): HeroProfile = HeroProfile(
    heroId = heroId,
    level = level,
    exp = exp,
    expToNext = expToNext(),
    hp = hp,
    maxHp = maxHp(),
    mp = mana.toInt(),
    maxMp = maxMana(),
    stamina = stamina.toInt(),
    maxStamina = maxStamina(),
    hunger = hunger.toInt(),
    skillPoints = skillPoints,
    equippedWeaponId = equippedWeaponId,
    equippedArmorId = equippedArmorId,
    equippedAccessoryId = equippedAccessoryId,
    tileX = x.toInt(),
    tileY = y.toInt(),
  )
}

class CoupleState {
  var trust: Int = 38
  var affection: Int = 42
  var cooperation: Int = 34
  var bondLevel: Int = 1
  val memories = ArrayList<CoupleMemory>()
  val unlockedMilestones = LinkedHashSet<CoupleMilestone>()

  fun resetDefaults() {
    trust = 38
    affection = 42
    cooperation = 34
    bondLevel = 1
    memories.clear()
    unlockedMilestones.clear()
    unlockedMilestones.add(CoupleMilestone.FIRST_MEETING)
    memories.add(
      CoupleMemory(
        id = "mem_awakening",
        title = "Lost Coast Dawn",
        caption = "Nanay & DerreX awoke together beside the tides of Elarion.",
        biomeName = Biome.LOST_COAST.displayName,
        day = 1,
      )
    )
  }

  fun overallProgressPct(): Int {
    val avg = (trust + affection + cooperation) / 3f
    return avg.toInt().coerceIn(0, 100)
  }

  fun applyDelta(trustDelta: Int = 0, affectionDelta: Int = 0, coopDelta: Int = 0): Boolean {
    trust = (trust + trustDelta).coerceIn(0, 100)
    affection = (affection + affectionDelta).coerceIn(0, 100)
    cooperation = (cooperation + coopDelta).coerceIn(0, 100)
    val prevBond = bondLevel
    val targetBond = (1 + ((trust + affection + cooperation) / 30)).coerceIn(1, 10)
    if (targetBond > bondLevel) {
      bondLevel = targetBond
    }
    return bondLevel > prevBond
  }

  fun addMemory(title: String, caption: String, biomeName: String, day: Int): CoupleMemory {
    val mem = CoupleMemory(
      id = "mem_${day}_${memories.size + 1}",
      title = title,
      caption = caption,
      biomeName = biomeName,
      day = day,
    )
    memories.add(0, mem)
    if (memories.size > 24) memories.removeLastOrNull()
    return mem
  }
}

class VehicleGarageState {
  val ownedVehicles = LinkedHashSet<VehicleKind>()
  var activeVehicle: VehicleKind? = VehicleKind.HORSE
  var mountedVehicle: VehicleKind? = null
  val durability = HashMap<VehicleKind, Int>()

  fun resetDefaults() {
    ownedVehicles.clear()
    ownedVehicles.add(VehicleKind.HORSE)
    activeVehicle = VehicleKind.HORSE
    mountedVehicle = null
    durability.clear()
    durability[VehicleKind.HORSE] = VehicleKind.HORSE.maxDurability
  }

  fun repairAll() {
    for (v in ownedVehicles) {
      durability[v] = v.maxDurability
    }
  }
}

class PropertyPortfolioState {
  val ownedProperties = LinkedHashSet<PropertyId>()
  var activeHome: PropertyId = PropertyId.ELDERWOOD_HOMESTEAD
  var homesteadTier: Int = 1
  var royalVillaTier: Int = 0

  fun resetDefaults() {
    ownedProperties.clear()
    ownedProperties.add(PropertyId.ELDERWOOD_HOMESTEAD)
    activeHome = PropertyId.ELDERWOOD_HOMESTEAD
    homesteadTier = 1
    royalVillaTier = 0
  }
}
