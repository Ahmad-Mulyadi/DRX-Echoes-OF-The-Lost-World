package com.example.game.engine

import com.example.game.ai.*
import com.example.game.audio.SfxType
import com.example.game.audio.SoundEngine
import com.example.game.model.*
import com.example.game.world.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.*
import kotlin.random.Random

class GameEngine(private val sound: SoundEngine) {

  var world: GeneratedWorld = WorldGenerator.generate()
  var activeDungeon: GeneratedDungeon? = null
  var dungeonFloor: Int = 1
  var returnOverworldX: Float = 62f
  var returnOverworldY: Float = 200f

  // Dual Protagonist Runtime States
  var activeHero: ProtagonistId = ProtagonistId.NANAY
  val heroStates: Map<ProtagonistId, HeroRuntimeState> = mapOf(
    ProtagonistId.NANAY to HeroRuntimeState(ProtagonistId.NANAY, 62f, 200f),
    ProtagonistId.DERREX to HeroRuntimeState(ProtagonistId.DERREX, 60.5f, 200.5f),
  )
  val activeState: HeroRuntimeState get() = heroStates.getValue(activeHero)
  val partnerHero: ProtagonistId get() = if (activeHero == ProtagonistId.NANAY) ProtagonistId.DERREX else ProtagonistId.NANAY
  val partnerState: HeroRuntimeState get() = heroStates.getValue(partnerHero)
  var partnerStance: PartnerStance = PartnerStance.FOLLOW

  // Delegated Active Hero Accessors (preserves all engine mechanics for active hero)
  var playerX: Float
    get() = activeState.x
    set(v) { activeState.x = v }
  var playerY: Float
    get() = activeState.y
    set(v) { activeState.y = v }
  var playerDir: Int
    get() = activeState.dir
    set(v) { activeState.dir = v }
  var walkStepTimer: Float
    get() = activeState.walkStepTimer
    set(v) { activeState.walkStepTimer = v }
  var walkStepFrame: Int
    get() = activeState.walkStepFrame
    set(v) { activeState.walkStepFrame = v }
  var hp: Int
    get() = activeState.hp
    set(v) { activeState.hp = v }
  var stamina: Float
    get() = activeState.stamina
    set(v) { activeState.stamina = v }
  var mana: Float
    get() = activeState.mana
    set(v) { activeState.mana = v }
  var hunger: Float
    get() = activeState.hunger
    set(v) { activeState.hunger = v }
  var level: Int
    get() = activeState.level
    set(v) { activeState.level = v }
  var exp: Int
    get() = activeState.exp
    set(v) { activeState.exp = v }
  var skillPoints: Int
    get() = activeState.skillPoints
    set(v) { activeState.skillPoints = v }
  var equippedWeaponId: String?
    get() = activeState.equippedWeaponId
    set(v) { activeState.equippedWeaponId = v }
  var equippedArmorId: String?
    get() = activeState.equippedArmorId
    set(v) { activeState.equippedArmorId = v }
  var equippedAccessoryId: String?
    get() = activeState.equippedAccessoryId
    set(v) { activeState.equippedAccessoryId = v }
  val hotbar: MutableList<String?> get() = activeState.hotbar
  var selectedHotbarIndex: Int
    get() = activeState.selectedHotbarIndex
    set(v) { activeState.selectedHotbarIndex = v }
  val inventory: LinkedHashMap<String, Int> get() = activeState.inventory
  val skillRanks: HashMap<String, Int> get() = activeState.skillRanks

  // Shared Couple, Vehicle & Property Systems
  val coupleState = CoupleState()
  val garageState = VehicleGarageState()
  val propertyState = PropertyPortfolioState()

  // Combat, Sprint, Jump, Camera Feedback & Synergy Timers
  var gold: Int = 45
  var attackCooldown: Float = 0f
  var attackAnimTimer: Float = 0f
  var heavyCooldown: Float = 0f
  var heavyAnimTimer: Float = 0f
  var specialCooldown: Float = 0f
  var synergyCooldown: Float = 0f
  var synergyNovaTimer: Float = 0f
  var switchFlashTimer: Float = 0f
  var dodgeTimer: Float = 0f
  var dodgeCooldown: Float = 0f
  var dodgeDx: Float = 0f
  var dodgeDy: Float = 0f
  var invulnTimer: Float = 0f
  var isSprinting: Boolean = false
  var jumpTimer: Float = 0f
  var inputMoveX: Float = 0f
  var inputMoveY: Float = 0f
  var cameraShakeTimer: Float = 0f
  var cameraShakeStrength: Float = 0f
  var areaTransitionAlpha: Float = 0f
  private var footstepSfxTimer: Float = 0f

  // World & Time
  var dayCount: Int = 1
  var timeOfDayHours: Float = 8.0f
  var weather: WeatherType = WeatherType.CLEAR
  var weatherTimer: Float = 75f
  var playTimeSeconds: Double = 0.0
  var monstersDefeated: Int = 0
  var fishCaught: Int = 0

  // Shared World & Campaign Progression
  val storage = LinkedHashMap<String, Int>()
  val unlockedRecipes = HashSet<String>()
  val activeQuests = LinkedHashMap<String, Int>()
  val completedQuests = HashSet<String>()
  val unlockedAchievements = HashSet<String>()
  val discoveredBiomes = HashSet<Biome>()
  val attunedWaystones = HashSet<String>()
  val discoveredChunks = HashSet<Int>()
  val defeatedBossKinds = HashSet<EnemyKind>()
  val openedChestIds = HashSet<String>()
  var companionRecruited: Boolean = true
  var chosenEnding: EndingChoice? = null
  var dailySparDay: Int = -1

  // Live Entities
  val npcs = ArrayList<NpcEntity>()
  val enemies = ArrayList<EnemyEntity>()
  val projectiles = ArrayList<Projectile>()
  val floatingTexts = ArrayList<FloatingText>()
  val drops = ArrayList<WorldDrop>()

  // UI & Modal state
  var activeModal: ActiveModal = ActiveModal.NONE
  var activeDialogue: DialogueNode? = null
  var activeDialogueNpcId: String? = null
  var fishingState: FishingMiniState = FishingMiniState()
  private var bannerText: String? = null
  private var bannerTimer: Float = 0f
  private val activeNotifications = ArrayList<Pair<GameNotification, Float>>()
  private var hudSyncTimer: Float = 0f
  private var regenTimer: Float = 0f
  private var nextUid: Int = 1

  private val _hudState = MutableStateFlow(HudUiState())
  val hudState: StateFlow<HudUiState> = _hudState.asStateFlow()

  private val _frameTick = MutableStateFlow(0L)
  val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

  init {
    resetToNewWorld()
  }

  fun resetToNewWorld(skipStarterInit: Boolean = false) {
    world = WorldGenerator.generate()
    activeDungeon = null
    dungeonFloor = 1
    activeHero = ProtagonistId.NANAY
    partnerStance = PartnerStance.FOLLOW

    gold = 45
    dayCount = 1
    timeOfDayHours = 8.0f
    weather = WeatherType.CLEAR
    playTimeSeconds = 0.0
    monstersDefeated = 0
    fishCaught = 0
    companionRecruited = true
    chosenEnding = null
    dailySparDay = -1
    isSprinting = false
    jumpTimer = 0f
    heavyCooldown = 0f
    heavyAnimTimer = 0f
    synergyCooldown = 0f
    synergyNovaTimer = 0f
    switchFlashTimer = 0f
    cameraShakeTimer = 0f
    cameraShakeStrength = 0f
    areaTransitionAlpha = 0.65f
    activeNotifications.clear()

    storage.clear()
    activeQuests.clear()
    completedQuests.clear()
    unlockedAchievements.clear()
    discoveredBiomes.clear()
    attunedWaystones.clear()
    discoveredChunks.clear()
    defeatedBossKinds.clear()
    openedChestIds.clear()
    unlockedRecipes.clear()
    GameRegistry.recipes.filter { it.unlockedByDefault }.forEach { unlockedRecipes.add(it.id) }

    coupleState.resetDefaults()
    garageState.resetDefaults()
    propertyState.resetDefaults()

    heroStates.values.forEach { h ->
      h.x = if (h.heroId == ProtagonistId.NANAY) 62f else 60.5f
      h.y = if (h.heroId == ProtagonistId.NANAY) 200f else 200.5f
      h.dir = 0
      h.level = 1
      h.exp = 0
      h.skillPoints = 1
      h.inventory.clear()
      h.skillRanks.clear()
      for (i in 0 until 6) h.hotbar[i] = null
      h.selectedHotbarIndex = 0
      h.equippedWeaponId = null
      h.equippedArmorId = null
      h.equippedAccessoryId = null
      h.hp = h.maxHp()
      h.stamina = h.maxStamina().toFloat()
      h.mana = h.maxMana().toFloat()
      h.hunger = 100f
      h.actionCooldown = 0f
      h.healCooldown = 0f
    }

    npcs.clear()
    npcs.addAll(NpcAndEnemyBrain.createVillageNpcs())

    enemies.clear()
    world.initialEnemies.forEach { (kind, tx, ty) ->
      enemies.add(
        EnemyEntity(
          id = "e_${nextUid++}",
          kind = kind,
          x = tx + 0.5f,
          y = ty + 0.5f,
          spawnX = tx + 0.5f,
          spawnY = ty + 0.5f,
          hp = kind.maxHp,
          maxHp = kind.maxHp,
        )
      )
    }
    projectiles.clear()
    floatingTexts.clear()
    drops.clear()

    if (!skipStarterInit) {
      // Nanay (Player 1) — Ranged / Magic / Agility Starter Kit
      heroStates.getValue(ProtagonistId.NANAY).apply {
        equippedWeaponId = "elven_bow"
        inventory["elven_bow"] = 1
        inventory["arcane_staff"] = 1
        inventory["berries"] = 4
        inventory["campfire_kit"] = 1
        inventory["fishing_rod"] = 1
        inventory["iron_hoe"] = 1
        inventory["wheat_seed"] = 3
        inventory["couple_bouquet"] = 1
        hotbar[0] = "elven_bow"
        hotbar[1] = "arcane_staff"
        hotbar[2] = "berries"
        hotbar[3] = "campfire_kit"
        hotbar[4] = "fishing_rod"
        hotbar[5] = "couple_bouquet"
      }
      // DerreX (Player 2) — Heavy Melee / Defense / Survival Starter Kit
      heroStates.getValue(ProtagonistId.DERREX).apply {
        equippedWeaponId = "wooden_sword"
        equippedArmorId = "leather_tunic"
        inventory["wooden_sword"] = 1
        inventory["leather_tunic"] = 1
        inventory["berries"] = 4
        inventory["health_potion"] = 1
        inventory["campfire_kit"] = 1
        inventory["couple_bouquet"] = 1
        hotbar[0] = "wooden_sword"
        hotbar[1] = "berries"
        hotbar[2] = "health_potion"
        hotbar[3] = "campfire_kit"
        hotbar[4] = "couple_bouquet"
      }

      activeQuests["mq_1_awakening"] = 0
      revealChunksAroundPlayer()
      showBanner("Nanay & DerreX awaken on Lost Coast! Switch heroes anytime with Tab / ⇄.")
    }
    syncHud(force = true)
  }

  fun maxHp(): Int = activeState.maxHp()
  fun maxStamina(): Int = activeState.maxStamina()
  fun maxMana(): Int = activeState.maxMana()
  fun expToNext(): Int = activeState.expToNext()

  private fun playerAttackPower(): Int {
    val weap = GameRegistry.items[equippedWeaponId]?.attackBonus ?: 4
    val skill = (skillRanks["combat_might"] ?: 0) * 4
    val baseBonus = if (activeHero == ProtagonistId.DERREX) 5 else 1
    return weap + skill + baseBonus + (level - 1) * 2
  }

  private fun playerMagicPower(): Int {
    val weap = GameRegistry.items[equippedWeaponId]?.magicBonus ?: 0
    val acc = GameRegistry.items[equippedAccessoryId]?.magicBonus ?: 0
    val armor = GameRegistry.items[equippedArmorId]?.magicBonus ?: 0
    val skill = (skillRanks["magic_arcana"] ?: 0) * 5
    val heroMagic = if (activeHero == ProtagonistId.NANAY) 8 else 2
    return 12 + heroMagic + weap + acc + armor + skill
  }

  private fun playerDefense(): Int {
    val armor = GameRegistry.items[equippedArmorId]?.defenseBonus ?: 0
    val acc = GameRegistry.items[equippedAccessoryId]?.defenseBonus ?: 0
    val aegis = (skillRanks["derrex_aegis"] ?: 0) * 5
    val heroDef = if (activeHero == ProtagonistId.DERREX) 4 else 1
    return armor + acc + aegis + heroDef + (level / 3)
  }

  fun switchProtagonist() {
    if (activeModal != ActiveModal.NONE && activeModal != ActiveModal.DIALOGUE) return
    val oldMounted = garageState.mountedVehicle
    val prevX = activeState.x
    val prevY = activeState.y
    activeHero = partnerHero
    if (oldMounted != null) {
      // Keep mounted vehicle seamlessly with the newly controlled partner
      activeState.x = prevX
      activeState.y = prevY
    }
    dodgeTimer = 0f
    switchFlashTimer = 0.45f
    sound.play(SfxType.LEVEL_UP)
    revealChunksAroundPlayer()
    showBanner("Control switched to ${activeHero.displayName} (${activeHero.title})")
    syncHud(force = true)
  }

  fun selectProtagonist(hero: ProtagonistId) {
    if (activeHero != hero) {
      val prevX = activeState.x
      val prevY = activeState.y
      activeHero = hero
      if (garageState.mountedVehicle != null) {
        activeState.x = prevX
        activeState.y = prevY
      }
      switchFlashTimer = 0.45f
      sound.play(SfxType.LEVEL_UP)
    }
    syncHud(force = true)
  }

  fun toggleSprint() {
    isSprinting = !isSprinting
    syncHud(force = true)
  }

  fun performJump() {
    if (activeModal != ActiveModal.NONE || jumpTimer > 0f) return
    if (stamina < 8f) return
    stamina -= 8f
    jumpTimer = 0.36f
    sound.play(SfxType.DODGE)
  }

  fun step(dtRaw: Float) {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    if (activeModal != ActiveModal.NONE) {
      if (activeModal == ActiveModal.FISHING && fishingState.active) {
        updateFishingBar(dt)
      }
      return
    }

    playTimeSeconds += dt
    attackCooldown = (attackCooldown - dt).coerceAtLeast(0f)
    attackAnimTimer = (attackAnimTimer - dt).coerceAtLeast(0f)
    heavyCooldown = (heavyCooldown - dt).coerceAtLeast(0f)
    heavyAnimTimer = (heavyAnimTimer - dt).coerceAtLeast(0f)
    specialCooldown = (specialCooldown - dt).coerceAtLeast(0f)
    synergyCooldown = (synergyCooldown - dt).coerceAtLeast(0f)
    synergyNovaTimer = (synergyNovaTimer - dt).coerceAtLeast(0f)
    switchFlashTimer = (switchFlashTimer - dt).coerceAtLeast(0f)
    dodgeCooldown = (dodgeCooldown - dt).coerceAtLeast(0f)
    invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
    jumpTimer = (jumpTimer - dt).coerceAtLeast(0f)
    cameraShakeTimer = (cameraShakeTimer - dt).coerceAtLeast(0f)
    areaTransitionAlpha = (areaTransitionAlpha - dt * 1.65f).coerceAtLeast(0f)

    if (bannerTimer > 0f) {
      bannerTimer -= dt
      if (bannerTimer <= 0f) bannerText = null
    }
    if (activeNotifications.isNotEmpty()) {
      for (i in activeNotifications.lastIndex downTo 0) {
        val (note, timer) = activeNotifications[i]
        val rem = timer - dt
        if (rem <= 0f) activeNotifications.removeAt(i)
        else activeNotifications[i] = note to rem
      }
    }

    // Time of Day (1 real second = 2 in-game minutes)
    val prevHour = timeOfDayHours.toInt()
    timeOfDayHours += dt * (2f / 60f)
    if (timeOfDayHours >= 24f) {
      timeOfDayHours -= 24f
      dayCount++
      advanceCropsOneDay()
      showBanner("Dawn of Day $dayCount across Elarion")
    } else if (timeOfDayHours.toInt() != prevHour && timeOfDayHours.toInt() == 19) {
      showBanner("Dusk falls across Elarion...")
    }

    // Weather transitions
    weatherTimer -= dt
    if (weatherTimer <= 0f) {
      weatherTimer = Random.nextInt(55, 110).toFloat()
      val biome = currentBiome()
      weather = when {
        biome == Biome.FROSTPEAK && Random.nextFloat() < 0.6f -> WeatherType.SNOWFALL
        biome == Biome.ASHEN_DESERT || biome == Biome.DRAGONS_PEAK -> {
          if (Random.nextFloat() < 0.8f) WeatherType.CLEAR else WeatherType.MIST
        }
        else -> WeatherType.entries[Random.nextInt(WeatherType.entries.size - 1)]
      }
    }

    // Movement & Dodge
    updatePlayerMovement(dt)

    // Survival Decay & Passive Regen for BOTH heroes
    hunger = (hunger - dt * 0.20f).coerceAtLeast(0f)
    val regenMult = 1f + (skillRanks["magic_regen"] ?: 0) * 0.35f
    val stamCostWeather = if (weather == WeatherType.STORM) 0.78f else 1f
    val moving = hypot(inputMoveX, inputMoveY) > 0.1f
    if (isSprinting && moving && garageState.mountedVehicle == null) {
      stamina = (stamina - dt * 13f).coerceAtLeast(0f)
      if (stamina <= 0.5f) isSprinting = false
    } else if (dodgeTimer <= 0f) {
      stamina = (stamina + dt * 16f * regenMult * stamCostWeather).coerceAtMost(maxStamina().toFloat())
    }
    mana = (mana + dt * 5.0f * regenMult).coerceAtMost(maxMana().toFloat())

    // Gentle passive regen for AI partner too
    val ps = partnerState
    ps.mana = (ps.mana + dt * 4.5f).coerceAtMost(ps.maxMana().toFloat())
    ps.stamina = (ps.stamina + dt * 12f).coerceAtMost(ps.maxStamina().toFloat())

    regenTimer += dt
    if (regenTimer >= 1.5f) {
      regenTimer = 0f
      if (hunger > 55f && hp < maxHp()) {
        hp = (hp + 2).coerceAtMost(maxHp())
      } else if (hunger <= 0f && hp > 1) {
        hp = (hp - 1).coerceAtLeast(1)
      }
      if (ps.hp < ps.maxHp()) {
        ps.hp = (ps.hp + 2).coerceAtMost(ps.maxHp())
      }
    }

    // Spike traps in Dungeon
    activeDungeon?.let { d ->
      val pKey = WorldGenerator.tileKey(playerX.toInt(), playerY.toInt())
      val prop = d.props[pKey]
      if (prop?.type == PropType.SPIKE_TRAP && invulnTimer <= 0f && jumpTimer <= 0f) {
        damagePlayer(10, "Spike Trap!")
      } else if (prop?.type == PropType.RUNE_SWITCH) {
        activateRuneSwitch(prop)
      }
    }

    // Partner Protagonist Behavior Tree AI (when not riding together on same vehicle)
    if (garageState.mountedVehicle == null) {
      val (nextAc, nextHc) = NpcAndEnemyBrain.updatePartnerProtagonist(
        partnerId = partnerHero,
        stance = partnerStance,
        partnerX = ps.x,
        partnerY = ps.y,
        partnerHp = ps.hp,
        partnerMaxHp = ps.maxHp(),
        activeX = playerX,
        activeY = playerY,
        activeHp = hp,
        activeMaxHp = maxHp(),
        bondLevel = coupleState.bondLevel,
        actionCooldown = ps.actionCooldown,
        healCooldown = ps.healCooldown,
        dt = dt,
        enemies = enemies,
        drops = drops,
        canWalk = { nx, ny -> isWalkable(nx, ny) },
        onMove = { nx, ny, dir, frame ->
          ps.x = nx
          ps.y = ny
          ps.dir = dir
          ps.walkStepFrame = frame
        },
        onMeleeStrike = { enemy, dmg, who ->
          damageEnemy(enemy, dmg + ps.level * 2, isCrit = false, sourceLabel = who)
          onPartnerCombatAssist()
        },
        onFireMagicBolt = { sx, sy, enemy, dmg ->
          val dx = enemy.x - sx
          val dy = enemy.y - sy
          val d = hypot(dx, dy).coerceAtLeast(0.01f)
          val spd = 11.5f * (1f + (ps.skillRanks["nanay_blossom"] ?: 0) * 0.15f)
          projectiles.add(
            Projectile(
              id = "pp_${nextUid++}",
              fromPlayer = true,
              x = sx,
              y = sy,
              vx = (dx / d) * spd,
              vy = (dy / d) * spd,
              damage = dmg + ps.level * 2,
              life = 0.85f,
              colorHex = 0xFF3CE5D0,
            )
          )
          onPartnerCombatAssist()
        },
        onHealActive = { amount, msg ->
          val extra = (ps.skillRanks["nanay_blossom"] ?: 0) * 12
          val total = amount + extra
          hp = (hp + total).coerceAtMost(maxHp())
          spawnFloatingText(playerX, playerY - 0.6f, "+$total HP", 0xFF3CE5D0)
          showBanner(msg)
          coupleState.applyDelta(trustDelta = 1, coopDelta = 2)
        },
        onPickupDrop = { drop ->
          addItem(drop.itemId, drop.quantity)
          sound.play(SfxType.PICKUP)
          spawnFloatingText(ps.x, ps.y - 0.5f, "+${drop.quantity}", 0xFF3CE5D0)
        },
      )
      ps.actionCooldown = nextAc
      ps.healCooldown = nextHc
    } else {
      // Passenger rides right alongside active hero inside vehicle
      ps.x = playerX - 0.45f
      ps.y = playerY + 0.1f
      ps.dir = playerDir
    }

    // NPCs & Husky Companion (Fenrir)
    val hour = timeOfDayHours.toInt()
    val inDung = activeDungeon != null
    for (npc in npcs) {
      NpcAndEnemyBrain.updateNpc(
        npc = npc,
        dt = dt,
        hour = hour,
        playerX = playerX,
        playerY = playerY,
        playerHp = hp,
        playerMaxHp = maxHp(),
        companionRecruited = companionRecruited,
        inDungeon = inDung,
        enemies = enemies,
        drops = drops,
        canWalk = { nx, ny -> isWalkable(nx, ny) },
        onAttackEnemy = { enemy, dmg, who ->
          damageEnemy(enemy, dmg, isCrit = false, sourceLabel = who)
        },
        onHealPlayer = { amount, msg ->
          hp = (hp + amount).coerceAtMost(maxHp())
          spawnFloatingText(playerX, playerY - 0.5f, "+$amount HP", 0xFF4CD67B)
          showBanner(msg)
        },
        onPickupDrop = { drop ->
          addItem(drop.itemId, drop.quantity)
          sound.play(SfxType.PICKUP)
        },
      )
    }

    updateEnemies(dt)
    updateProjectiles(dt)
    updateDropsAndTexts(dt)

    if (activeDungeon == null) {
      for (prop in world.props.values) {
        if (prop.respawnTimer > 0f) prop.respawnTimer -= dt
      }
    }

    hudSyncTimer += dt
    if (hudSyncTimer >= 0.12f) {
      hudSyncTimer = 0f
      syncHud()
    }
    _frameTick.value = _frameTick.value + 1L
  }

  private fun onPartnerCombatAssist() {
    if (coupleState.unlockedMilestones.add(CoupleMilestone.FIRST_ADVENTURE)) {
      coupleState.applyDelta(trustDelta = 3, affectionDelta = 2, coopDelta = 5)
      showBanner("Couple Milestone: First Shared Battle!")
    }
  }

  private fun updatePlayerMovement(dt: Float) {
    val speedMult = 1f + (skillRanks["explore_stride"] ?: 0) * 0.08f
    val sprintMult = if (isSprinting && garageState.mountedVehicle == null) 1.45f else 1f
    val vehicleMult = garageState.mountedVehicle?.speedMult ?: 1f
    val tile = tileAt(playerX.toInt(), playerY.toInt())
    val terrainMult = when {
      garageState.mountedVehicle?.canCrossWater == true && (tile == TileType.SHALLOW_WATER || tile == TileType.DEEP_WATER) -> 1.05f
      tile == TileType.SHALLOW_WATER -> 0.58f
      weather == WeatherType.STORM -> 0.90f
      else -> 1f
    }

    if (dodgeTimer > 0f) {
      dodgeTimer -= dt
      val step = 10.8f * dt
      tryMovePlayer(dodgeDx * step, dodgeDy * step)
      return
    }

    val mag = hypot(inputMoveX, inputMoveY)
    if (mag > 0.08f) {
      val nx = inputMoveX / mag
      val ny = inputMoveY / mag
      playerDir = when {
        ny > 0.4f && nx < -0.4f -> 4 // SW
        ny > 0.4f && nx > 0.4f -> 5 // SE
        ny < -0.4f && nx < -0.4f -> 6 // NW
        ny < -0.4f && nx > 0.4f -> 7 // NE
        abs(nx) > abs(ny) -> if (nx < 0f) 2 else 3
        ny < 0f -> 1
        else -> 0
      }
      val speed = 4.6f * speedMult * sprintMult * vehicleMult * terrainMult
      tryMovePlayer(nx * speed * dt, ny * speed * dt)
      walkStepTimer += dt
      if (walkStepTimer >= 0.14f) {
        walkStepTimer = 0f
        walkStepFrame = 1 - walkStepFrame
      }
      if (garageState.mountedVehicle == null && jumpTimer <= 0f) {
        footstepSfxTimer -= dt
        if (footstepSfxTimer <= 0f) {
          footstepSfxTimer = if (isSprinting) 0.22f else 0.31f
          val sfx = when (tile) {
            TileType.SHALLOW_WATER, TileType.DEEP_WATER -> SfxType.SPLASH
            TileType.SAND -> SfxType.STEP_SAND
            TileType.SNOW, TileType.ICE -> SfxType.STEP_SNOW
            TileType.STONE_FLOOR, TileType.ROYAL_PLAZA, TileType.DUNGEON_FLOOR, TileType.CAVERN_FLOOR -> SfxType.STEP_STONE
            else -> SfxType.STEP_GRASS
          }
          sound.play(sfx)
        }
      }
      revealChunksAroundPlayer()
    } else {
      walkStepFrame = 0
      footstepSfxTimer = 0.05f
    }
  }

  private fun tryMovePlayer(dx: Float, dy: Float) {
    val nx = playerX + dx
    val ny = playerY + dy
    val canTraverseWater = garageState.mountedVehicle?.canCrossWater == true
    val boatOnlyWater = garageState.mountedVehicle?.let { it.canCrossWater && !it.canDriveLand } == true

    fun canActiveStep(wx: Float, wy: Float): Boolean {
      if (boatOnlyWater) {
        val t = tileAt(wx.toInt(), wy.toInt())
        return t == TileType.DEEP_WATER || t == TileType.SHALLOW_WATER || t == TileType.SAND || t == TileType.WOOD_BRIDGE
      }
      return isWalkable(wx, wy, allowDeepWater = canTraverseWater)
    }

    if (canActiveStep(nx, playerY)) playerX = nx
    if (canActiveStep(playerX, ny)) playerY = ny
  }

  fun isWalkable(wx: Float, wy: Float, allowDeepWater: Boolean = false): Boolean {
    val tx = wx.toInt()
    val ty = wy.toInt()
    val dung = activeDungeon
    if (dung != null) {
      if (tx !in 1 until DUNGEON_SIZE - 1 || ty !in 1 until DUNGEON_SIZE - 1) return false
      if (!dung.tiles[ty][tx].walkable) return false
      val prop = dung.props[WorldGenerator.tileKey(tx, ty)]
      return prop == null || !prop.type.solid
    }
    if (tx !in 1 until WORLD_SIZE - 1 || ty !in 1 until WORLD_SIZE - 1) return false
    val tile = world.tiles[ty][tx]
    if (!tile.walkable && !(allowDeepWater && tile == TileType.DEEP_WATER)) return false
    val prop = world.props[WorldGenerator.tileKey(tx, ty)]
    return prop == null || !prop.type.solid
  }

  fun tileAt(tx: Int, ty: Int): TileType {
    val dung = activeDungeon
    if (dung != null) {
      return if (tx in 0 until DUNGEON_SIZE && ty in 0 until DUNGEON_SIZE) dung.tiles[ty][tx] else TileType.DUNGEON_WALL
    }
    return if (tx in 0 until WORLD_SIZE && ty in 0 until WORLD_SIZE) world.tiles[ty][tx] else TileType.DEEP_WATER
  }

  fun currentBiome(): Biome {
    if (activeDungeon != null) return Biome.FORGOTTEN_KINGDOM
    val tx = playerX.toInt().coerceIn(0, WORLD_SIZE - 1)
    val ty = playerY.toInt().coerceIn(0, WORLD_SIZE - 1)
    return world.biomes[ty][tx]
  }

  private fun revealChunksAroundPlayer() {
    if (activeDungeon != null) return
    val cx = playerX.toInt() / CHUNK_SIZE
    val cy = playerY.toInt() / CHUNK_SIZE
    for (dy in -1..1) {
      for (dx in -1..1) {
        val nx = cx + dx
        val ny = cy + dy
        if (nx in 0 until (WORLD_SIZE / CHUNK_SIZE) && ny in 0 until (WORLD_SIZE / CHUNK_SIZE)) {
          discoveredChunks.add(ny * 32 + nx)
        }
      }
    }
    val b = currentBiome()
    if (discoveredBiomes.add(b)) {
      pushNotification("New Region Discovered", b.displayName, NotificationKind.DISCOVERY)
      showBanner("Discovered Region: ${b.displayName}")
      gainExp(18)
      if (discoveredBiomes.size >= 5) {
        unlockAchievement("ach_explorer")
        if (coupleState.unlockedMilestones.add(CoupleMilestone.BIOME_JOURNEY)) {
          coupleState.applyDelta(trustDelta = 5, affectionDelta = 6, coopDelta = 5)
          pushNotification("Couple Milestone", "Journey Across Realms!", NotificationKind.COUPLE)
          showBanner("Couple Milestone: Journey Across Realms!")
        }
      }
      if (discoveredBiomes.size >= Biome.entries.size) {
        unlockAchievement("ach_all_realms")
      }
    }
  }

  fun performDodge() {
    if (activeModal != ActiveModal.NONE || dodgeCooldown > 0f) return
    val swiftBonus = (skillRanks["nanay_swift"] ?: 0) * 0.15f
    val cost = (18f - (skillRanks["explore_stride"] ?: 0) * 2f).coerceAtLeast(10f)
    if (stamina < cost) {
      spawnFloatingText(playerX, playerY - 0.5f, "Low Stamina", 0xFFF2B441)
      return
    }
    stamina -= cost
    val mag = hypot(inputMoveX, inputMoveY)
    if (mag > 0.1f) {
      dodgeDx = inputMoveX / mag
      dodgeDy = inputMoveY / mag
    } else {
      val (fx, fy) = dirVector()
      dodgeDx = fx
      dodgeDy = fy
    }
    dodgeTimer = 0.22f
    dodgeCooldown = (0.65f * (1f - swiftBonus)).coerceAtLeast(0.30f)
    invulnTimer = 0.30f
    sound.play(SfxType.DODGE)
  }

  fun performAttack() {
    if (activeModal != ActiveModal.NONE || attackCooldown > 0f) return
    val weap = GameRegistry.items[equippedWeaponId]
    val style = weap?.weaponStyle ?: WeaponStyle.SWORD
    attackCooldown = when (style) {
      WeaponStyle.BOW, WeaponStyle.MAGIC_STAFF -> 0.40f
      WeaponStyle.SPEAR -> 0.44f
      WeaponStyle.SWORD -> 0.34f
    }
    attackAnimTimer = 0.22f
    sound.play(SfxType.ATTACK)

    val (fx, fy) = dirVector()
    if (style == WeaponStyle.BOW || style == WeaponStyle.MAGIC_STAFF) {
      val isMagic = style == WeaponStyle.MAGIC_STAFF
      if (isMagic && mana >= 8f) {
        mana -= 8f
      } else if (isMagic) {
        spawnFloatingText(playerX, playerY - 0.5f, "Low Mana", 0xFF5D9BFF)
        return
      }
      val dmg = if (isMagic) playerMagicPower() else playerAttackPower()
      val spd = if (activeHero == ProtagonistId.NANAY) 12.2f else 10.5f
      projectiles.add(
        Projectile(
          id = "p_${nextUid++}",
          fromPlayer = true,
          x = playerX + fx * 0.5f,
          y = playerY + fy * 0.5f,
          vx = fx * spd,
          vy = fy * spd,
          damage = dmg,
          life = 0.85f,
          colorHex = if (isMagic || equippedWeaponId == "astral_bow") 0xFF3CE5D0 else 0xFFF2B441,
        )
      )
      return
    }

    val reach = if (style == WeaponStyle.SPEAR) 2.25f else 1.68f
    var hitSomething = false
    for (enemy in enemies.toList()) {
      if (enemy.hp <= 0) continue
      val d = hypot(enemy.x - playerX, enemy.y - playerY)
      if (d <= reach) {
        val critChance = 0.10f + (skillRanks["combat_crit"] ?: 0) * 0.06f + (skillRanks["nanay_swift"] ?: 0) * 0.08f
        val isCrit = Random.nextFloat() < critChance
        val dmg = (playerAttackPower() * if (isCrit) 1.65f else 1f).toInt()
        damageEnemy(enemy, dmg, isCrit, activeHero.displayName)
        hitSomething = true
      }
    }

    if (!hitSomething) {
      val tx = (playerX + fx * 0.95f).toInt()
      val ty = (playerY + fy * 0.95f).toInt()
      tryHarvestPropAt(tx, ty)
    }
  }

  fun performHeavyAttack() {
    if (activeModal != ActiveModal.NONE || heavyCooldown > 0f) return
    if (stamina < 16f) {
      spawnFloatingText(playerX, playerY - 0.5f, "Need 16 Stamina", 0xFFF2B441)
      return
    }
    stamina -= 16f
    heavyCooldown = 2.6f
    heavyAnimTimer = 0.34f
    attackAnimTimer = 0.32f
    triggerCameraShake(0.22f, 0.24f)

    if (activeHero == ProtagonistId.NANAY) {
      sound.play(SfxType.MAGIC_CAST)
      val (fx, fy) = dirVector()
      val baseAngle = atan2(fy, fx)
      val dmg = (playerAttackPower() * 0.85f + playerMagicPower() * 0.95f).toInt()
      for (offset in listOf(-0.24f, 0f, 0.24f)) {
        val ang = baseAngle + offset
        projectiles.add(
          Projectile(
            id = "hp_${nextUid++}",
            fromPlayer = true,
            x = playerX + cos(ang) * 0.45f,
            y = playerY + sin(ang) * 0.45f,
            vx = cos(ang) * 13.5f,
            vy = sin(ang) * 13.5f,
            damage = dmg,
            life = 0.95f,
            colorHex = 0xFF3CE5D0,
          )
        )
      }
      spawnFloatingText(playerX, playerY - 0.65f, "Astral Volley!", 0xFF3CE5D0)
    } else {
      sound.play(SfxType.HEAVY_ATTACK)
      val reach = 2.55f
      val dmg = (playerAttackPower() * 1.85f).toInt()
      var hitAny = false
      for (enemy in enemies.toList()) {
        if (enemy.hp > 0 && hypot(enemy.x - playerX, enemy.y - playerY) <= reach) {
          damageEnemy(enemy, dmg, isCrit = true, sourceLabel = "Ember Cleave")
          hitAny = true
        }
      }
      spawnFloatingText(playerX, playerY - 0.65f, if (hitAny) "Ember Cleave!" else "Heavy Slash", 0xFFFF7A2F)
    }
  }

  fun performSpecialSkill() {
    if (activeModal != ActiveModal.NONE || specialCooldown > 0f) return
    if (mana < 18f) {
      spawnFloatingText(playerX, playerY - 0.5f, "Need 18 Mana", 0xFF5D9BFF)
      return
    }
    mana -= 18f
    specialCooldown = 3.2f
    attackAnimTimer = 0.35f
    triggerCameraShake(0.24f, 0.26f)
    sound.play(if (activeHero == ProtagonistId.DERREX) SfxType.FIRE_CAST else SfxType.MAGIC_CAST)

    val radius = 3.0f
    val fireBonus = 1f + (skillRanks["derrex_inferno"] ?: 0) * 0.14f
    val dmg = ((playerAttackPower() * 1.3f + playerMagicPower() * 0.7f) * fireBonus).toInt()
    var hits = 0
    for (enemy in enemies.toList()) {
      if (enemy.hp > 0 && hypot(enemy.x - playerX, enemy.y - playerY) <= radius) {
        damageEnemy(enemy, dmg, isCrit = true, sourceLabel = if (activeHero == ProtagonistId.DERREX) "Inferno" else "Astral Nova")
        hits++
      }
    }
    val label = if (activeHero == ProtagonistId.DERREX) "Ember Whirlwind!" else "Astral Tempest!"
    spawnFloatingText(playerX, playerY - 0.7f, if (hits > 0) label else "Rune Burst", if (activeHero == ProtagonistId.DERREX) 0xFFFF7A2F else 0xFF3CE5D0)
  }

  fun performCoupleSynergy() {
    if (activeModal != ActiveModal.NONE || synergyCooldown > 0f) return
    if (mana < 22f) {
      spawnFloatingText(playerX, playerY - 0.5f, "Need 22 Mana", 0xFF5D9BFF)
      return
    }
    mana -= 22f
    synergyCooldown = 9.0f
    synergyNovaTimer = 0.6f
    attackAnimTimer = 0.4f
    triggerCameraShake(0.32f, 0.34f)
    sound.play(SfxType.QUEST_DONE)

    val radius = 4.4f
    val bondBonus = 1f + coupleState.bondLevel * 0.12f
    val dmg = ((playerAttackPower() * 1.6f + playerMagicPower() * 1.5f) * bondBonus).toInt()
    var hits = 0
    for (enemy in enemies.toList()) {
      if (enemy.hp > 0 && hypot(enemy.x - playerX, enemy.y - playerY) <= radius) {
        damageEnemy(enemy, dmg, isCrit = true, sourceLabel = "Twin Resonance")
        hits++
      }
    }
    val healBoth = 16 + coupleState.bondLevel * 3
    hp = (hp + healBoth).coerceAtMost(maxHp())
    partnerState.hp = (partnerState.hp + healBoth).coerceAtMost(partnerState.maxHp())
    applyCoupleDelta(trustDelta = 2, affectionDelta = 3, coopDelta = 5)
    spawnFloatingText(playerX, playerY - 0.85f, "Twin Resonance!", 0xFFFFB84D)
    pushNotification("Twin Resonance", "$dmg synergy DMG • +$healBoth HP", NotificationKind.COUPLE)
    showBanner("Twin Resonance! Dealt $dmg synergy damage ($hits hits) & healed +$healBoth HP.")
    syncHud(force = true)
  }

  fun performInteract() {
    if (activeModal != ActiveModal.NONE) return

    // 1. Nearby NPC
    val nearNpc = npcs.firstOrNull { hypot(it.x - playerX, it.y - playerY) < 2.2f }
    if (nearNpc != null) {
      openNpcDialogue(nearNpc)
      return
    }

    // 2. Nearby Dropped Item
    val nearDrop = drops.firstOrNull { hypot(it.x - playerX, it.y - playerY) < 1.8f }
    if (nearDrop != null) {
      drops.remove(nearDrop)
      addItem(nearDrop.itemId, nearDrop.quantity)
      sound.play(SfxType.PICKUP)
      syncHud(force = true)
      return
    }

    // 3. Nearby Prop
    val prop = findNearestInteractableProp()
    if (prop != null) {
      interactWithProp(prop)
      return
    }

    // 4. Farming / Watering / Fishing
    val tx = playerX.toInt()
    val ty = playerY.toInt()
    val selectedId = hotbar[selectedHotbarIndex]
    val item = GameRegistry.items[selectedId]
    if (activeDungeon == null && item != null) {
      val tile = tileAt(tx, ty)
      if (item.id == "iron_hoe" && tile == TileType.GRASS && tx in world.homesteadBounds.xRange && ty in world.homesteadBounds.yRange) {
        world.tiles[ty][tx] = TileType.TILLED_SOIL
        sound.play(SfxType.CRAFT)
        spawnFloatingText(playerX, playerY - 0.4f, "Soil Tilled", 0xFFE6BA49)
        syncHud(force = true)
        return
      }
      if (item.category == ItemCategory.SEED && (tile == TileType.TILLED_SOIL || tile == TileType.WATERED_SOIL)) {
        val cropType = when (item.id) {
          "moonberry_seed" -> PropType.CROP_MOONBERRY
          "sunroot_seed" -> PropType.CROP_SUNROOT
          else -> PropType.CROP_WHEAT
        }
        if (consumeItem(item.id, 1)) {
          world.props[WorldGenerator.tileKey(tx, ty)] = PropInstance(
            id = "crop_${tx}_${ty}",
            type = cropType,
            tileX = tx,
            tileY = ty,
            cropStage = 0,
            watered = tile == TileType.WATERED_SOIL,
          )
          sound.play(SfxType.PICKUP)
          showBanner("Planted ${item.name}!")
          syncHud(force = true)
          return
        }
      }
      if (item.id == "watering_can" && tile == TileType.TILLED_SOIL) {
        world.tiles[ty][tx] = TileType.WATERED_SOIL
        world.props[WorldGenerator.tileKey(tx, ty)]?.watered = true
        sound.play(SfxType.SPLASH)
        spawnFloatingText(playerX, playerY - 0.4f, "Watered!", 0xFF4DA6FF)
        syncHud(force = true)
        return
      }
      if (item.id == "fishing_rod" && isNearWater()) {
        startFishing()
        return
      }
    }

    // 5. Fallback: Talk to Partner Protagonist when close!
    if (hypot(partnerState.x - playerX, partnerState.y - playerY) < 2.4f) {
      talkToPartner()
    }
  }

  private fun findNearestInteractableProp(): PropInstance? {
    val map = activeDungeon?.props ?: world.props
    val px = playerX.toInt()
    val py = playerY.toInt()
    var best: PropInstance? = null
    var bestDist = 99f
    for (dy in -1..1) {
      for (dx in -1..1) {
        val prop = map[WorldGenerator.tileKey(px + dx, py + dy)] ?: continue
        if (prop.respawnTimer > 0f) continue
        if (prop.type.interactLabel != null || prop.type.harvestable) {
          val d = hypot(prop.tileX + 0.5f - playerX, prop.tileY + 0.5f - playerY)
          if (d < 2.2f && d < bestDist) {
            best = prop
            bestDist = d
          }
        }
      }
    }
    return best
  }

  private fun interactWithProp(prop: PropInstance) {
    when (prop.type) {
      PropType.WAYSTONE -> {
        attunedWaystones.add(prop.id)
        hp = maxHp()
        mana = maxMana().toFloat()
        partnerState.hp = partnerState.maxHp()
        sound.play(SfxType.QUEST_DONE)
        showBanner("Waystone Attuned! Open World Map to fast-travel.")
        if (attunedWaystones.size >= 3) unlockAchievement("ach_waystone")
      }
      PropType.CHEST -> {
        prop.type = PropType.CHEST_OPEN
        openedChestIds.add(prop.id)
        val itemId = prop.lootItemId ?: "health_potion"
        addItem(itemId, prop.lootQty)
        gold += 25
        sound.play(SfxType.QUEST_DONE)
        val name = GameRegistry.items[itemId]?.name ?: itemId
        showBanner("Opened Chest: +${prop.lootQty} $name & +25 Gold!")
      }
      PropType.CAMPFIRE, PropType.PLAYER_CABIN -> {
        restTogether(advanceDay = prop.type == PropType.PLAYER_CABIN, openCraftOnCampfire = prop.type == PropType.CAMPFIRE)
      }
      PropType.ROYAL_KEEP -> {
        npcs.firstOrNull { it.id == "npc_king" }?.let { openNpcDialogue(it) } ?: openModal(ActiveModal.PROPERTY)
      }
      PropType.ROYAL_VILLA -> {
        openModal(ActiveModal.PROPERTY)
      }
      PropType.VEHICLE_GARAGE -> {
        openModal(ActiveModal.GARAGE)
      }
      PropType.COUPLE_BENCH -> {
        restTogether(advanceDay = false, openCraftOnCampfire = false)
        takeCouplePhoto()
      }
      PropType.STORAGE_BOX -> {
        activeModal = ActiveModal.STORAGE
      }
      PropType.FISHING_SIGN -> {
        if ((inventory["fishing_rod"] ?: 0) > 0 || (partnerState.inventory["fishing_rod"] ?: 0) > 0) startFishing()
        else showBanner("Craft or buy a Bamboo Fishing Rod first!")
      }
      PropType.DUNGEON_PORTAL -> {
        enterDungeon(floor = when (prop.id) {
          "portal_forgotten_vault" -> 2
          "portal_shadow_rift" -> 3
          else -> 1
        })
      }
      PropType.DUNGEON_EXIT -> {
        exitDungeon(cleared = enemies.none { it.kind.isBoss && it.hp > 0 })
      }
      PropType.RUNE_SWITCH -> activateRuneSwitch(prop)
      PropType.FINAL_ALTAR -> {
        activeDialogue = NpcDialogueBank.buildAltarDialogue(
          guardiansDefeated = defeatedBossKinds.size,
          trustSum = npcs.sumOf { it.trust },
          coupleBondLevel = coupleState.bondLevel,
        )
        activeDialogueNpcId = null
        activeModal = ActiveModal.DIALOGUE
      }
      PropType.VILLAGE_HOUSE -> {
        hp = maxHp()
        partnerState.hp = partnerState.maxHp()
        showBanner("Rested together briefly at Elderwood Cottage.")
      }
      PropType.CROP_WHEAT, PropType.CROP_MOONBERRY, PropType.CROP_SUNROOT -> {
        if (prop.cropStage >= 2) {
          val itemId = when (prop.type) {
            PropType.CROP_MOONBERRY -> "moonberry"
            PropType.CROP_SUNROOT -> "sunroot"
            else -> "wheat"
          }
          addItem(itemId, 2)
          world.props.remove(WorldGenerator.tileKey(prop.tileX, prop.tileY))
          sound.play(SfxType.PICKUP)
          showBanner("Harvested 2x ${GameRegistry.items[itemId]?.name}!")
        } else {
          world.tiles[prop.tileY][prop.tileX] = TileType.WATERED_SOIL
          prop.watered = true
          sound.play(SfxType.SPLASH)
          showBanner("Watered crop (Stage ${prop.cropStage + 1}/3)")
        }
      }
      else -> if (prop.type.harvestable) tryHarvestPropAt(prop.tileX, prop.tileY)
    }
    syncHud(force = true)
  }

  private fun activateRuneSwitch(prop: PropInstance) {
    val dung = activeDungeon ?: return
    if (prop.cropStage == 1) return
    prop.cropStage = 1
    sound.play(SfxType.QUEST_DONE)
    val allActive = dung.props.values.filter { it.type == PropType.RUNE_SWITCH }.all { it.cropStage == 1 }
    if (allActive) {
      for ((gx, gy) in dung.gateTiles) {
        dung.tiles[gy][gx] = TileType.DUNGEON_FLOOR
      }
      showBanner("Both Runes Lit — The Boss Gate Unlocked!")
    } else {
      showBanner("Rune Switch Activated! Find the second rune.")
    }
  }

  private fun tryHarvestPropAt(tx: Int, ty: Int) {
    val map = activeDungeon?.props ?: world.props
    val prop = map[WorldGenerator.tileKey(tx, ty)] ?: return
    if (!prop.type.harvestable || prop.respawnTimer > 0f) return
    prop.hp -= 1
    sound.play(SfxType.HIT)
    spawnFloatingText(tx + 0.5f, ty.toFloat(), "Chop!", 0xFFF2B441)
    if (prop.hp <= 0) {
      val bonus = if (Random.nextFloat() < (skillRanks["survival_forager"] ?: 0) * 0.25f) 1 else 0
      val (dropId, qty) = when (prop.type) {
        PropType.OAK_TREE, PropType.PINE_TREE, PropType.PALM_TREE, PropType.DEAD_TREE -> "wood" to (3 + bonus)
        PropType.ROCK -> "stone" to (3 + bonus)
        PropType.IRON_ORE -> "iron_ore" to (2 + bonus)
        PropType.CRYSTAL_ORE -> "crystal_shard" to (2 + bonus)
        PropType.BERRY_BUSH -> "berries" to (2 + bonus)
        PropType.HERB_PATCH -> "herb" to (2 + bonus)
        PropType.CACTUS -> "herb" to (1 + bonus)
        else -> "wood" to 1
      }
      addItem(dropId, qty)
      gainExp(8)
      prop.hp = 3
      prop.respawnTimer = 45f
      sound.play(SfxType.PICKUP)
      spawnFloatingText(tx + 0.5f, ty - 0.3f, "+$qty ${GameRegistry.items[dropId]?.name}", 0xFF4CD67B)
    }
    syncHud(force = true)
  }

  private fun enterDungeon(floor: Int) {
    returnOverworldX = playerX
    returnOverworldY = playerY
    garageState.mountedVehicle = null
    dungeonFloor = floor
    val dung = DungeonGenerator.generate(floor)
    activeDungeon = dung
    playerX = dung.spawnX + 0.5f
    playerY = dung.spawnY + 0.5f
    partnerState.x = playerX - 1f
    partnerState.y = playerY + 0.5f
    enemies.clear()
    dung.enemies.forEach { (kind, tx, ty) ->
      enemies.add(
        EnemyEntity("de_${nextUid++}", kind, tx + 0.5f, ty + 0.5f, tx + 0.5f, ty + 0.5f, kind.maxHp, kind.maxHp)
      )
    }
    projectiles.clear()
    areaTransitionAlpha = 0.9f
    sound.play(SfxType.LEVEL_UP)
    pushNotification("Entered Dungeon", dung.name, NotificationKind.DISCOVERY)
    showBanner("Entered ${dung.name} — Activate both Rune Switches together!")
    syncHud(force = true)
  }

  private fun exitDungeon(cleared: Boolean) {
    activeDungeon = null
    playerX = returnOverworldX
    playerY = returnOverworldY + 1.2f
    partnerState.x = playerX - 1.2f
    partnerState.y = playerY + 0.4f
    enemies.clear()
    world.initialEnemies.filter { it.first !in defeatedBossKinds }.forEach { (kind, tx, ty) ->
      enemies.add(
        EnemyEntity("e_${nextUid++}", kind, tx + 0.5f, ty + 0.5f, tx + 0.5f, ty + 0.5f, kind.maxHp, kind.maxHp)
      )
    }
    projectiles.clear()
    areaTransitionAlpha = 0.85f
    if (cleared) {
      updateQuestProgress("dungeon_clear", 1)
      applyCoupleDelta(trustDelta = 3, affectionDelta = 3, coopDelta = 5)
      pushNotification("Dungeon Cleared!", "Returned safely together", NotificationKind.QUEST)
      showBanner("Dungeon Cleared Together! Returned to Elarion.")
    } else {
      showBanner("Returned to Elarion.")
    }
    syncHud(force = true)
  }

  private fun updateEnemies(dt: Float) {
    for (enemy in enemies.toList()) {
      if (enemy.hp <= 0) continue
      enemy.attackCooldown = (enemy.attackCooldown - dt).coerceAtLeast(0f)
      enemy.hitFlash = (enemy.hitFlash - dt).coerceAtLeast(0f)

      val dist = hypot(playerX - enemy.x, playerY - enemy.y)
      if (dist > 28f) continue

      if (enemy.kind.isPassive) {
        if (dist < 4.5f) {
          val dx = enemy.x - playerX
          val dy = enemy.y - playerY
          val m = hypot(dx, dy).coerceAtLeast(0.01f)
          moveEnemy(enemy, (dx / m) * enemy.kind.speed * dt, (dy / m) * enemy.kind.speed * dt)
        }
        continue
      }

      if (enemy.kind.isBoss && dist < 9f) {
        enemy.specialCooldown -= dt
        if (enemy.specialCooldown <= 0.7f && enemy.telegraphTimer <= 0f) {
          enemy.telegraphTimer = 0.7f
          spawnFloatingText(enemy.x, enemy.y - 0.8f, "!", 0xFFFF3864)
        }
        if (enemy.specialCooldown <= 0f) {
          enemy.specialCooldown = 4.2f
          enemy.telegraphTimer = 0f
          val count = 6
          for (i in 0 until count) {
            val ang = (2.0 * PI * i) / count
            projectiles.add(
              Projectile(
                id = "bp_${nextUid++}",
                fromPlayer = false,
                x = enemy.x,
                y = enemy.y,
                vx = cos(ang).toFloat() * 5.5f,
                vy = sin(ang).toFloat() * 5.5f,
                damage = (enemy.kind.attack * 0.85f).toInt(),
                life = 1.6f,
                colorHex = 0xFFFF4060,
              )
            )
          }
        }
      }

      val aggroRange = if (enemy.kind.isBoss) 9.5f else 6.5f
      if (dist <= aggroRange) {
        if (dist > 1.05f) {
          val dx = (playerX - enemy.x) / dist
          val dy = (playerY - enemy.y) / dist
          moveEnemy(enemy, dx * enemy.kind.speed * dt, dy * enemy.kind.speed * dt)
        } else if (enemy.attackCooldown <= 0f) {
          enemy.attackCooldown = 1.15f
          damagePlayer(enemy.kind.attack, enemy.kind.displayName)
        }
      } else {
        enemy.wanderTimer -= dt
        if (enemy.wanderTimer <= 0f) {
          enemy.wanderTimer = Random.nextFloat() * 2.5f + 1.5f
          enemy.wanderDx = Random.nextFloat() * 2f - 1f
          enemy.wanderDy = Random.nextFloat() * 2f - 1f
        }
        if (hypot(enemy.x - enemy.spawnX, enemy.y - enemy.spawnY) < 4f) {
          moveEnemy(enemy, enemy.wanderDx * 0.9f * dt, enemy.wanderDy * 0.9f * dt)
        }
      }
    }
  }

  private fun moveEnemy(e: EnemyEntity, dx: Float, dy: Float) {
    if (isWalkable(e.x + dx, e.y)) e.x += dx
    if (isWalkable(e.x, e.y + dy)) e.y += dy
  }

  private fun updateProjectiles(dt: Float) {
    val iter = projectiles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.life -= dt
      p.x += p.vx * dt
      p.y += p.vy * dt
      if (p.life <= 0f || !isWalkable(p.x, p.y, allowDeepWater = true)) {
        iter.remove()
        continue
      }
      if (p.fromPlayer) {
        val hit = enemies.firstOrNull { it.hp > 0 && hypot(it.x - p.x, it.y - p.y) < 0.85f }
        if (hit != null) {
          damageEnemy(hit, p.damage, isCrit = false, sourceLabel = "Ranged")
          iter.remove()
        }
      } else {
        if (hypot(playerX - p.x, playerY - p.y) < 0.7f && jumpTimer <= 0f) {
          damagePlayer(p.damage, "Boss Projectile")
          iter.remove()
        }
      }
    }
  }

  private fun updateDropsAndTexts(dt: Float) {
    val dIter = drops.iterator()
    while (dIter.hasNext()) {
      val d = dIter.next()
      if (hypot(d.x - playerX, d.y - playerY) < 1.1f) {
        addItem(d.itemId, d.quantity)
        sound.play(SfxType.PICKUP)
        spawnFloatingText(playerX, playerY - 0.5f, "+${d.quantity}", 0xFF4CD67B)
        dIter.remove()
      }
    }
    val fIter = floatingTexts.iterator()
    while (fIter.hasNext()) {
      val ft = fIter.next()
      ft.life -= dt
      ft.y -= dt * 0.8f
      if (ft.life <= 0f) fIter.remove()
    }
  }

  private fun damageEnemy(enemy: EnemyEntity, rawDmg: Int, isCrit: Boolean, sourceLabel: String) {
    if (enemy.hp <= 0) return
    enemy.hp = (enemy.hp - rawDmg).coerceAtLeast(0)
    enemy.hitFlash = 0.16f
    sound.play(SfxType.HIT)
    if (isCrit || enemy.kind.isBoss) {
      triggerCameraShake(0.14f, if (enemy.kind.isBoss) 0.18f else 0.12f)
    }
    spawnFloatingText(
      enemy.x,
      enemy.y - 0.5f,
      if (isCrit) "$rawDmg!" else "$rawDmg",
      if (isCrit) 0xFFF2B441 else 0xFFFFFFFF,
    )
    if (enemy.hp == 0) {
      monstersDefeated++
      val luckBonus = 1f + (skillRanks["explore_luck"] ?: 0) * 0.1f
      val goldGain = (enemy.kind.goldReward * luckBonus).toInt()
      gold += goldGain
      gainExp(enemy.kind.expReward)
      drops.add(WorldDrop("drop_${nextUid++}", enemy.kind.dropItemId, 1, enemy.x, enemy.y))
      updateQuestProgress("kill:${enemy.kind.name}", 1)

      if (enemy.kind.isBoss) {
        defeatedBossKinds.add(enemy.kind)
        updateQuestProgress("boss_defeat", 1)
        unlockAchievement("ach_guardian")
        applyCoupleDelta(trustDelta = 4, affectionDelta = 4, coopDelta = 6)
        triggerCameraShake(0.38f, 0.36f)
        pushNotification("Guardian Defeated!", enemy.kind.displayName, NotificationKind.ACHIEVEMENT)
        showBanner("Guardian Defeated: ${enemy.kind.displayName}!")
      }
      if (monstersDefeated >= 25) unlockAchievement("ach_slayer")
      enemies.remove(enemy)
      syncHud(force = true)
    }
  }

  private fun damagePlayer(rawDmg: Int, source: String) {
    if (invulnTimer > 0f) return
    val reduced = (rawDmg - playerDefense()).coerceAtLeast(2)
    hp = (hp - reduced).coerceAtLeast(0)
    invulnTimer = 0.55f
    triggerCameraShake(0.20f, 0.22f)
    sound.play(SfxType.HIT)
    spawnFloatingText(playerX, playerY - 0.5f, "-$reduced", 0xFFE35252)
    if (hp == 0) {
      // Safe respawn at active primary home or Elderwood Square
      activeDungeon = null
      garageState.mountedVehicle = null
      val respawnPos = if (propertyState.activeHome == PropertyId.ROYAL_VILLA && PropertyId.ROYAL_VILLA in propertyState.ownedProperties) {
        122f to 129f
      } else {
        62f to 128f
      }
      playerX = respawnPos.first
      playerY = respawnPos.second
      partnerState.x = respawnPos.first - 1.2f
      partnerState.y = respawnPos.second + 0.5f
      hp = (maxHp() * 0.70f).toInt()
      stamina = maxStamina().toFloat()
      hunger = hunger.coerceAtLeast(45f)
      showBanner("Defeated by $source — Rescued by ${partnerHero.displayName} to ${propertyState.activeHome.displayName}.")
    }
    syncHud(force = true)
  }

  private fun spawnFloatingText(x: Float, y: Float, text: String, colorHex: Long) {
    floatingTexts.add(FloatingText("ft_${nextUid++}", x, y, text, colorHex))
  }

  fun gainExp(amount: Int) {
    // Active hero gets full EXP, Partner gets 70% shared adventure EXP!
    exp += amount
    while (exp >= expToNext() && level < 100) {
      exp -= expToNext()
      level++
      skillPoints++
      hp = maxHp()
      mana = maxMana().toFloat()
      sound.play(SfxType.LEVEL_UP)
      pushNotification("Level Up! Lv.$level", "${activeHero.displayName} (+1 Skill Pt)", NotificationKind.LEVEL_UP)
      showBanner("${activeHero.displayName} reached Level $level (+1 Skill Point)")
    }
    val partnerExp = (amount * 0.7f).toInt().coerceAtLeast(1)
    partnerState.exp += partnerExp
    while (partnerState.exp >= partnerState.expToNext() && partnerState.level < 100) {
      partnerState.exp -= partnerState.expToNext()
      partnerState.level++
      partnerState.skillPoints++
      partnerState.hp = partnerState.maxHp()
      partnerState.mana = partnerState.maxMana().toFloat()
    }
  }

  fun totalItemCount(itemId: String): Int =
    (heroStates.getValue(ProtagonistId.NANAY).inventory[itemId] ?: 0) +
      (heroStates.getValue(ProtagonistId.DERREX).inventory[itemId] ?: 0)

  fun addItem(itemId: String, qty: Int) {
    if (qty <= 0) return
    inventory[itemId] = (inventory[itemId] ?: 0) + qty
    GameRegistry.items[itemId]?.let { def ->
      pushNotification("+$qty ${def.name}", def.rarity.label, NotificationKind.ITEM)
    }
    updateQuestProgress("item:$itemId", totalItemCount(itemId), absolute = true)
  }

  fun consumeItem(itemId: String, qty: Int): Boolean {
    val cur = inventory[itemId] ?: 0
    if (cur < qty) return false
    val rem = cur - qty
    if (rem <= 0) inventory.remove(itemId) else inventory[itemId] = rem
    return true
  }

  fun useOrEquipItem(itemId: String) {
    val item = GameRegistry.items[itemId] ?: return
    if ((inventory[itemId] ?: 0) <= 0) return
    when (item.category) {
      ItemCategory.WEAPON -> {
        equippedWeaponId = item.id
        hotbar[0] = item.id
        sound.play(SfxType.UI_CLICK)
        showBanner("${activeHero.displayName} equipped ${item.name}")
      }
      ItemCategory.ARMOR -> {
        equippedArmorId = item.id
        sound.play(SfxType.UI_CLICK)
        showBanner("${activeHero.displayName} equipped ${item.name}")
      }
      ItemCategory.ACCESSORY -> {
        equippedAccessoryId = item.id
        sound.play(SfxType.UI_CLICK)
        showBanner("${activeHero.displayName} equipped ${item.name}")
      }
      ItemCategory.GIFT -> {
        giveGiftToPartner(item.id)
        return
      }
      ItemCategory.CONSUMABLE -> {
        if (consumeItem(item.id, 1)) {
          hp = (hp + item.healHp).coerceAtMost(maxHp())
          hunger = (hunger + item.restoreHunger).coerceAtMost(100f)
          mana = (mana + item.restoreMana).coerceAtMost(maxMana().toFloat())
          stamina = (stamina + item.restoreStamina).coerceAtMost(maxStamina().toFloat())
          sound.play(SfxType.PICKUP)
          spawnFloatingText(playerX, playerY - 0.5f, "Used ${item.name}", 0xFF4CD67B)
        }
      }
      ItemCategory.PLACEABLE -> {
        val (fx, fy) = dirVector()
        val tx = (playerX + fx * 1.1f).toInt().coerceIn(6, WORLD_SIZE - 7)
        val ty = (playerY + fy * 1.1f).toInt().coerceIn(6, WORLD_SIZE - 7)
        val propType = when (item.id) {
          "campfire_kit" -> PropType.CAMPFIRE
          "lantern_kit" -> PropType.LANTERN
          "storage_kit" -> PropType.STORAGE_BOX
          "cabin_deed" -> PropType.PLAYER_CABIN
          else -> PropType.CAMPFIRE
        }
        val key = WorldGenerator.tileKey(tx, ty)
        if (activeDungeon == null && world.tiles[ty][tx].walkable && !world.props.containsKey(key)) {
          if (consumeItem(item.id, 1)) {
            world.props[key] = PropInstance("placed_${nextUid++}", propType, tx, ty, hp = 5)
            sound.play(SfxType.CRAFT)
            showBanner("Placed ${item.name}!")
            if (propType == PropType.PLAYER_CABIN) unlockAchievement("ach_homestead")
            activeModal = ActiveModal.NONE
          }
        } else {
          showBanner("Cannot place there — clear flat ground in overworld required.")
        }
      }
      else -> {
        hotbar[selectedHotbarIndex] = item.id
        showBanner("${item.name} assigned to Hotbar ${selectedHotbarIndex + 1}")
      }
    }
    syncHud(force = true)
  }

  fun selectOrUseHotbar(index: Int) {
    if (index !in 0..5) return
    val id = hotbar[index]
    if (selectedHotbarIndex == index && id != null) {
      val item = GameRegistry.items[id]
      if (item != null && (item.category == ItemCategory.CONSUMABLE || item.category == ItemCategory.PLACEABLE || item.category == ItemCategory.GIFT)) {
        useOrEquipItem(id)
        return
      }
    }
    selectedHotbarIndex = index
    if (id != null && GameRegistry.items[id]?.category == ItemCategory.WEAPON) {
      equippedWeaponId = id
    }
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun craftRecipe(recipeId: String): Boolean {
    val recipe = GameRegistry.recipes.firstOrNull { it.id == recipeId } ?: return false
    for ((matId, req) in recipe.ingredients) {
      if ((inventory[matId] ?: 0) < req) return false
    }
    for ((matId, req) in recipe.ingredients) consumeItem(matId, req)
    addItem(recipe.outputItemId, recipe.outputQty)
    gainExp(12)
    sound.play(SfxType.CRAFT)
    unlockAchievement("ach_survivor")
    val outName = GameRegistry.items[recipe.outputItemId]?.name ?: recipe.outputItemId
    showBanner("Crafted ${recipe.outputQty}x $outName!")
    syncHud(force = true)
    return true
  }

  fun buyItem(itemId: String, price: Int): Boolean {
    val trustDiscount = if ((npcs.firstOrNull { it.id == "npc_merchant" }?.trust ?: 0) >= 5) 0.85f else 1f
    val finalPrice = (price * trustDiscount).toInt().coerceAtLeast(1)
    if (gold < finalPrice) return false
    gold -= finalPrice
    addItem(itemId, 1)
    sound.play(SfxType.PICKUP)
    syncHud(force = true)
    return true
  }

  fun sellItem(itemId: String) {
    val def = GameRegistry.items[itemId] ?: return
    if (def.valueGold <= 0 || !consumeItem(itemId, 1)) return
    gold += def.valueGold
    sound.play(SfxType.PICKUP)
    syncHud(force = true)
  }

  fun upgradeSkill(skillId: String): Boolean {
    val node = GameRegistry.skillNodes.firstOrNull { it.id == skillId } ?: return false
    if (node.heroFilter != null && node.heroFilter != activeHero) return false
    val cur = skillRanks[skillId] ?: 0
    if (cur >= node.maxRank || skillPoints < node.costPerRank) return false
    skillPoints -= node.costPerRank
    skillRanks[skillId] = cur + 1
    hp = hp.coerceAtMost(maxHp())
    sound.play(SfxType.LEVEL_UP)
    syncHud(force = true)
    return true
  }

  fun teleportToWaystone(wsId: String) {
    val ws = world.waystones.firstOrNull { it.id == wsId } ?: return
    if (wsId !in attunedWaystones) return
    activeDungeon = null
    garageState.mountedVehicle = null
    playerX = ws.tileX + 0.5f
    playerY = ws.tileY + 1.3f
    partnerState.x = playerX - 1.2f
    partnerState.y = playerY + 0.3f
    activeModal = ActiveModal.NONE
    areaTransitionAlpha = 0.85f
    revealChunksAroundPlayer()
    sound.play(SfxType.LEVEL_UP)
    pushNotification("Fast Travel", ws.name, NotificationKind.DISCOVERY)
    showBanner("Teleported together to ${ws.name}")
    syncHud(force = true)
  }

  // ---- COUPLE SYSTEM ACTIONS ----

  fun talkToPartner() {
    activeDialogue = NpcDialogueBank.buildCoupleDialogue(
      activeHero = activeHero,
      partnerHero = partnerHero,
      biome = currentBiome(),
      hour = timeOfDayHours.toInt(),
      bondLevel = coupleState.bondLevel,
      trust = coupleState.trust,
      affection = coupleState.affection,
    )
    activeDialogueNpcId = null
    activeModal = ActiveModal.DIALOGUE
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun changePartnerStance(stance: PartnerStance) {
    partnerStance = stance
    sound.play(SfxType.UI_CLICK)
    showBanner("${partnerHero.displayName} stance: ${stance.label}")
    syncHud(force = true)
  }

  fun giveGiftToPartner(itemId: String): Boolean {
    val def = GameRegistry.items[itemId] ?: return false
    if (!consumeItem(itemId, 1)) return false
    val bonus = if (def.category == ItemCategory.GIFT) def.affectionBonus else 5
    applyCoupleDelta(trustDelta = 3, affectionDelta = bonus, coopDelta = 2)
    sound.play(SfxType.QUEST_DONE)
    spawnFloatingText(partnerState.x, partnerState.y - 0.6f, "+$bonus ♥", 0xFFFF6E9E)
    showBanner("Gave ${def.name} to ${partnerHero.displayName}! (+$bonus Affection)")
    syncHud(force = true)
    return true
  }

  fun takeCouplePhoto() {
    val b = currentBiome()
    val mem = coupleState.addMemory(
      title = "${b.displayName} Snapshot",
      caption = "${activeHero.displayName} & ${partnerHero.displayName} captured a memory in ${b.displayName}.",
      biomeName = b.displayName,
      day = dayCount,
    )
    applyCoupleDelta(trustDelta = 4, affectionDelta = 6, coopDelta = 3)
    coupleState.unlockedMilestones.add(CoupleMilestone.ANNIVERSARY_OATH)
    sound.play(SfxType.QUEST_DONE)
    showBanner("Saved Couple Memory: ${mem.title}!")
    syncHud(force = true)
  }

  fun restTogether(advanceDay: Boolean = false, openCraftOnCampfire: Boolean = false) {
    heroStates.values.forEach { h ->
      h.hp = h.maxHp()
      h.stamina = h.maxStamina().toFloat()
      h.mana = h.maxMana().toFloat()
      h.hunger = (h.hunger + 35f).coerceAtMost(100f)
    }
    if (advanceDay) {
      timeOfDayHours = 7.0f
      dayCount++
      advanceCropsOneDay()
      showBanner("Slept together in ${propertyState.activeHome.displayName}! Day $dayCount begins.")
    } else if (openCraftOnCampfire) {
      activeModal = ActiveModal.CRAFTING
      showBanner("Warmed together by Campfire — Both heroes restored!")
    } else {
      showBanner("Rested together — Bond & Vitals restored!")
    }
    coupleState.unlockedMilestones.add(CoupleMilestone.ELDERWOOD_HEARTH)
    applyCoupleDelta(trustDelta = 3, affectionDelta = 5, coopDelta = 2)
    sound.play(SfxType.LEVEL_UP)
    syncHud(force = true)
  }

  private fun applyCoupleDelta(trustDelta: Int = 0, affectionDelta: Int = 0, coopDelta: Int = 0) {
    val leveledUp = coupleState.applyDelta(trustDelta, affectionDelta, coopDelta)
    if (coupleState.bondLevel >= 3) unlockAchievement("ach_couple_bond")
    if (coupleState.bondLevel >= 4 && coupleState.trust >= 65) {
      if (coupleState.unlockedMilestones.add(CoupleMilestone.TRUST_CHALLENGE)) {
        showBanner("Couple Milestone: Unbreakable Trust!")
      }
    }
    if (leveledUp) {
      sound.play(SfxType.LEVEL_UP)
      showBanner("Couple Bond Level Up! Now Bond Level ${coupleState.bondLevel}!")
    }
  }

  // ---- VEHICLES & GARAGE ACTIONS ----

  fun buyVehicle(kind: VehicleKind): Boolean {
    if (kind in garageState.ownedVehicles) {
      selectVehicle(kind)
      return true
    }
    if (gold < kind.priceGold) return false
    gold -= kind.priceGold
    garageState.ownedVehicles.add(kind)
    garageState.activeVehicle = kind
    garageState.durability[kind] = kind.maxDurability
    unlockAchievement("ach_cruiser")
    sound.play(SfxType.QUEST_DONE)
    showBanner("Acquired ${kind.displayName}! Press V or Ride to mount.")
    syncHud(force = true)
    return true
  }

  fun selectVehicle(kind: VehicleKind) {
    if (kind !in garageState.ownedVehicles) return
    garageState.activeVehicle = kind
    if (garageState.mountedVehicle != null) garageState.mountedVehicle = kind
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun toggleMountVehicle() {
    if (activeModal != ActiveModal.NONE || activeDungeon != null) return
    if (garageState.mountedVehicle != null) {
      // Dismount onto safest walkable tile
      val wasBoat = garageState.mountedVehicle!!.canCrossWater
      garageState.mountedVehicle = null
      if (wasBoat && tileAt(playerX.toInt(), playerY.toInt()) == TileType.DEEP_WATER) {
        val land = findNearestWalkableLand(playerX.toInt(), playerY.toInt())
        playerX = land.first + 0.5f
        playerY = land.second + 0.5f
      }
      partnerState.x = playerX - 1.2f
      partnerState.y = playerY + 0.4f
      sound.play(SfxType.UI_CLICK)
      showBanner("Dismounted vehicle.")
      syncHud(force = true)
      return
    }
    val chosen = garageState.activeVehicle ?: garageState.ownedVehicles.firstOrNull()
    if (chosen == null) {
      showBanner("No vehicle owned yet. Visit Garage & Harbor Dock!")
      return
    }
    if (chosen.canCrossWater && !chosen.canDriveLand) {
      // If standing next to water, move onto shallow water automatically
      val waterPos = findNearestWaterTile(playerX.toInt(), playerY.toInt())
      if (waterPos == null && tileAt(playerX.toInt(), playerY.toInt()) != TileType.SHALLOW_WATER) {
        showBanner("Head near Lost Coast or a river bank to launch ${chosen.displayName}!")
        return
      }
      if (waterPos != null && tileAt(playerX.toInt(), playerY.toInt()) != TileType.SHALLOW_WATER) {
        playerX = waterPos.first + 0.5f
        playerY = waterPos.second + 0.5f
      }
    }
    garageState.mountedVehicle = chosen
    isSprinting = false
    sound.play(SfxType.PICKUP)
    showBanner("${activeHero.displayName} & ${partnerHero.displayName} boarded ${chosen.displayName}!")
    syncHud(force = true)
  }

  fun repairAllVehicles() {
    val cost = 20
    if (gold < cost) return
    gold -= cost
    garageState.repairAll()
    sound.play(SfxType.CRAFT)
    showBanner("All Garage vehicles & ships tuned to 100%!")
    syncHud(force = true)
  }

  private fun findNearestWaterTile(px: Int, py: Int): Pair<Int, Int>? {
    for (r in 0..4) {
      for (dy in -r..r) {
        for (dx in -r..r) {
          val t = tileAt(px + dx, py + dy)
          if (t == TileType.SHALLOW_WATER || t == TileType.DEEP_WATER) return (px + dx) to (py + dy)
        }
      }
    }
    return null
  }

  private fun findNearestWalkableLand(px: Int, py: Int): Pair<Int, Int> {
    for (r in 1..6) {
      for (dy in -r..r) {
        for (dx in -r..r) {
          val tx = (px + dx).coerceIn(6, WORLD_SIZE - 7)
          val ty = (py + dy).coerceIn(6, WORLD_SIZE - 7)
          if (world.tiles[ty][tx].walkable && world.tiles[ty][tx] != TileType.SHALLOW_WATER) return tx to ty
        }
      }
    }
    return 62 to 200
  }

  // ---- PROPERTY & HOME MANAGEMENT ----

  fun buyProperty(id: PropertyId): Boolean {
    if (id in propertyState.ownedProperties) return false
    if (gold < id.buyPriceGold) return false
    gold -= id.buyPriceGold
    propertyState.ownedProperties.add(id)
    if (id == PropertyId.ROYAL_VILLA) propertyState.royalVillaTier = 1
    propertyState.activeHome = id
    unlockAchievement("ach_homestead")
    applyCoupleDelta(trustDelta = 6, affectionDelta = 8, coopDelta = 4)
    sound.play(SfxType.QUEST_DONE)
    showBanner("Purchased ${id.displayName} together!")
    syncHud(force = true)
    return true
  }

  fun upgradeProperty(id: PropertyId): Boolean {
    if (id !in propertyState.ownedProperties) return false
    val curTier = if (id == PropertyId.ELDERWOOD_HOMESTEAD) propertyState.homesteadTier else propertyState.royalVillaTier
    if (curTier >= 3) return false
    val cost = id.upgradePriceGold * curTier
    if (gold < cost) return false
    gold -= cost
    if (id == PropertyId.ELDERWOOD_HOMESTEAD) propertyState.homesteadTier++ else propertyState.royalVillaTier++
    applyCoupleDelta(trustDelta = 4, affectionDelta = 6, coopDelta = 3)
    sound.play(SfxType.LEVEL_UP)
    showBanner("Upgraded ${id.displayName} to Tier ${curTier + 1}!")
    syncHud(force = true)
    return true
  }

  fun setPrimaryHome(id: PropertyId) {
    if (id !in propertyState.ownedProperties) return
    propertyState.activeHome = id
    sound.play(SfxType.UI_CLICK)
    showBanner("Primary Couple Home set to ${id.displayName}.")
    syncHud(force = true)
  }

  fun warpToProperty(id: PropertyId) {
    if (id !in propertyState.ownedProperties) return
    activeDungeon = null
    garageState.mountedVehicle = null
    if (id == PropertyId.ROYAL_VILLA) {
      playerX = 119.5f
      playerY = 128.5f
    } else {
      playerX = 48f
      playerY = 143f
    }
    partnerState.x = playerX - 1.2f
    partnerState.y = playerY + 0.4f
    activeModal = ActiveModal.NONE
    revealChunksAroundPlayer()
    sound.play(SfxType.LEVEL_UP)
    showBanner("Arrived at ${id.displayName}.")
    syncHud(force = true)
  }

  fun depositToStorage(itemId: String) {
    if (consumeItem(itemId, 1)) {
      storage[itemId] = (storage[itemId] ?: 0) + 1
      sound.play(SfxType.UI_CLICK)
      syncHud(force = true)
    }
  }

  fun withdrawFromStorage(itemId: String) {
    val cur = storage[itemId] ?: 0
    if (cur <= 0) return
    if (cur == 1) storage.remove(itemId) else storage[itemId] = cur - 1
    addItem(itemId, 1)
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  private fun openNpcDialogue(npc: NpcEntity) {
    updateQuestProgress("talk:${npc.id}", 1)
    activeDialogueNpcId = npc.id
    activeDialogue = NpcDialogueBank.buildDialogue(
      npc.id,
      NpcDialogueContext(
        trust = npc.trust,
        activeQuestIds = activeQuests.keys.toSet(),
        completedQuestIds = completedQuests.toSet(),
        companionRecruited = companionRecruited,
        hour = timeOfDayHours.toInt(),
        guardiansDefeated = defeatedBossKinds.size,
        itemCounts = GameRegistry.items.keys.associateWith { totalItemCount(it) }.filterValues { it > 0 },
        activeHero = activeHero,
        coupleBondLevel = coupleState.bondLevel,
      ),
    )
    activeModal = ActiveModal.DIALOGUE
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun chooseDialogueOption(option: DialogueOption) {
    val npc = npcs.firstOrNull { it.id == activeDialogueNpcId }
    if (npc != null && option.trustDelta != 0) {
      npc.trust = (npc.trust + option.trustDelta).coerceAtLeast(0)
    }
    val tag = option.actionTag
    when {
      tag == null -> activeModal = ActiveModal.NONE
      tag.startsWith("accept_quest:") -> {
        val qid = tag.removePrefix("accept_quest:")
        if (!activeQuests.containsKey(qid) && !completedQuests.contains(qid)) {
          activeQuests[qid] = 0
          GameRegistry.quests[qid]?.let { q ->
            if (q.objective.targetKey.startsWith("item:")) {
              val itemId = q.objective.targetKey.removePrefix("item:")
              updateQuestProgress(q.objective.targetKey, totalItemCount(itemId), absolute = true)
            }
          }
          showBanner("Quest Accepted: ${GameRegistry.quests[qid]?.title}")
        }
        activeModal = ActiveModal.NONE
      }
      tag == "open_shop" -> activeModal = ActiveModal.SHOP
      tag == "open_craft" -> activeModal = ActiveModal.CRAFTING
      tag == "open_garage" -> activeModal = ActiveModal.GARAGE
      tag == "open_property" -> activeModal = ActiveModal.PROPERTY
      tag == "rest_free" -> {
        restTogether(advanceDay = false, openCraftOnCampfire = false)
        activeModal = ActiveModal.NONE
      }
      tag == "couple_reassure" -> {
        applyCoupleDelta(trustDelta = 4, affectionDelta = 5, coopDelta = 2)
        activeModal = ActiveModal.NONE
        showBanner("${activeHero.displayName} & ${partnerHero.displayName}: Bond deepened!")
      }
      tag == "couple_tactics" -> {
        applyCoupleDelta(trustDelta = 2, affectionDelta = 2, coopDelta = 6)
        activeModal = ActiveModal.NONE
        showBanner("Combat tactics synced! (+6 Cooperation)")
      }
      tag == "couple_photo" -> {
        activeModal = ActiveModal.NONE
        takeCouplePhoto()
      }
      tag == "switch_hero" -> {
        activeModal = ActiveModal.NONE
        switchProtagonist()
      }
      tag == "unlock_recipes" -> {
        unlockedRecipes.add("r_wind_charm")
        unlockedRecipes.add("r_crystal_ring")
        activeModal = ActiveModal.NONE
        showBanner("Learned Wind Charm & Echo Prism Ring blueprints!")
      }
      tag == "gift_seeds" -> {
        addItem("wheat_seed", 3)
        activeModal = ActiveModal.NONE
        showBanner("Talia gave you 3 Wheat Seeds!")
      }
      tag == "guard_spar" -> {
        if (dailySparDay != dayCount) {
          dailySparDay = dayCount
          gainExp(25)
          showBanner("Trained with Captain Thorne (+25 EXP)!")
        } else {
          showBanner("You already sparred with Thorne today.")
        }
        activeModal = ActiveModal.NONE
      }
      tag == "toggle_companion" -> {
        companionRecruited = !companionRecruited
        activeModal = ActiveModal.NONE
        showBanner(if (companionRecruited) "Fenrir joined Nanay & DerreX!" else "Fenrir is guarding Homestead.")
      }
      tag == "companion_heal" -> {
        hp = (hp + 35).coerceAtMost(maxHp())
        partnerState.hp = (partnerState.hp + 25).coerceAtMost(partnerState.maxHp())
        activeModal = ActiveModal.NONE
        showBanner("Fenrir cheered you both on (+35 HP)!")
      }
      tag == "lore_tip" -> {
        showBanner("Tip: Defeat Guardians in Greenwood, Desert, Caverns, Frostpeak, Dragon's Peak & Shadowlands.")
        activeModal = ActiveModal.NONE
      }
      tag.startsWith("ending:") -> {
        val choice = EndingChoice.valueOf(tag.removePrefix("ending:"))
        chosenEnding = choice
        coupleState.unlockedMilestones.add(CoupleMilestone.FINAL_BOND)
        updateQuestProgress("final_ending", 1)
        unlockAchievement("ach_fate")
        activeModal = ActiveModal.ENDING_EPILOGUE
      }
    }
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  private fun updateQuestProgress(targetKey: String, deltaOrVal: Int, absolute: Boolean = false) {
    for (qid in activeQuests.keys.toList()) {
      val def = GameRegistry.quests[qid] ?: continue
      if (def.objective.targetKey == targetKey) {
        val next = if (absolute) deltaOrVal else (activeQuests[qid] ?: 0) + deltaOrVal
        activeQuests[qid] = next.coerceAtMost(def.objective.requiredCount)
        if (activeQuests[qid]!! >= def.objective.requiredCount) {
          completeQuest(qid)
        }
      }
    }
  }

  private fun completeQuest(qid: String) {
    val def = GameRegistry.quests[qid] ?: return
    activeQuests.remove(qid)
    completedQuests.add(qid)
    gainExp(def.rewardExp)
    gold += def.rewardGold
    def.rewardItemId?.let { addItem(it, 1) }
    sound.play(SfxType.QUEST_DONE)
    pushNotification("Quest Complete!", "${def.title} (+${def.rewardGold}G)", NotificationKind.QUEST)
    showBanner("Quest Complete: ${def.title} (+${def.rewardGold}G)")
    def.nextQuestId?.let { nextId ->
      if (!completedQuests.contains(nextId) && !activeQuests.containsKey(nextId)) {
        activeQuests[nextId] = 0
      }
    }
  }

  private fun startFishing() {
    fishingState = FishingMiniState(
      active = true,
      cursor = 0.2f,
      direction = 1f,
      targetStart = 0.37f,
      targetEnd = 0.63f,
      inCoastalWater = currentBiome() == Biome.LOST_COAST,
    )
    activeModal = ActiveModal.FISHING
    sound.play(SfxType.SPLASH)
    syncHud(force = true)
  }

  private fun updateFishingBar(dt: Float) {
    var next = fishingState.cursor + fishingState.direction * dt * 1.15f
    var dir = fishingState.direction
    if (next >= 1f) { next = 1f; dir = -1f }
    if (next <= 0f) { next = 0f; dir = 1f }
    fishingState = fishingState.copy(cursor = next, direction = dir)
    syncHud()
  }

  fun reelFish() {
    if (!fishingState.active) return
    val hit = fishingState.cursor in fishingState.targetStart..fishingState.targetEnd
    activeModal = ActiveModal.NONE
    fishingState = FishingMiniState(active = false)
    if (hit) {
      val roll = Random.nextInt(100)
      val fishId = when {
        roll < 15 -> "golden_koi"
        roll < 30 && fishingState.inCoastalWater -> "abyssal_eel"
        fishingState.inCoastalWater -> "coast_snapper"
        else -> "river_carp"
      }
      addItem(fishId, 1)
      fishCaught++
      gainExp(18)
      sound.play(SfxType.QUEST_DONE)
      if (fishCaught >= 5) unlockAchievement("ach_angler")
      showBanner("Caught ${GameRegistry.items[fishId]?.name}!")
    } else {
      sound.play(SfxType.SPLASH)
      showBanner("The fish slipped off the hook!")
    }
    syncHud(force = true)
  }

  private fun advanceCropsOneDay() {
    for (prop in world.props.values) {
      if (prop.type == PropType.CROP_WHEAT || prop.type == PropType.CROP_MOONBERRY || prop.type == PropType.CROP_SUNROOT) {
        if (prop.watered && prop.cropStage < 2) prop.cropStage++
        prop.watered = false
        if (world.tiles[prop.tileY][prop.tileX] == TileType.WATERED_SOIL) {
          world.tiles[prop.tileY][prop.tileX] = TileType.TILLED_SOIL
        }
      }
    }
  }

  private fun isNearWater(): Boolean {
    val px = playerX.toInt()
    val py = playerY.toInt()
    for (dy in -2..2) {
      for (dx in -2..2) {
        val t = tileAt(px + dx, py + dy)
        if (t == TileType.SHALLOW_WATER || t == TileType.DEEP_WATER) return true
      }
    }
    return false
  }

  private fun unlockAchievement(id: String) {
    if (unlockedAchievements.add(id)) {
      val ach = GameRegistry.achievements.firstOrNull { it.id == id }
      if (ach != null) {
        pushNotification("Achievement Unlocked!", ach.title, NotificationKind.ACHIEVEMENT)
        showBanner("Achievement Unlocked: ${ach.title}!")
      }
    }
  }

  private fun dirVector(): Pair<Float, Float> = when (playerDir) {
    1 -> 0f to -1f
    2 -> -1f to 0f
    3 -> 1f to 0f
    4 -> -0.707f to 0.707f
    5 -> 0.707f to 0.707f
    6 -> -0.707f to -0.707f
    7 -> 0.707f to -0.707f
    else -> 0f to 1f
  }

  fun activeHeroActionState(): HeroActionState = when {
    garageState.mountedVehicle != null -> HeroActionState.RIDE
    invulnTimer > 0.15f && dodgeTimer <= 0f -> HeroActionState.DAMAGE
    dodgeTimer > 0f -> HeroActionState.DODGE
    heavyAnimTimer > 0f -> HeroActionState.HEAVY_ATTACK
    attackAnimTimer > 0f -> HeroActionState.ATTACK
    jumpTimer > 0f -> HeroActionState.JUMP
    activeModal == ActiveModal.FISHING -> HeroActionState.FISHING
    hypot(inputMoveX, inputMoveY) > 0.1f && isSprinting -> HeroActionState.SPRINT
    hypot(inputMoveX, inputMoveY) > 0.1f -> HeroActionState.WALK
    else -> HeroActionState.IDLE
  }

  fun partnerActionState(): HeroActionState = when {
    garageState.mountedVehicle != null -> HeroActionState.RIDE
    partnerState.actionCooldown > 0.45f -> HeroActionState.ATTACK
    partnerState.walkStepFrame != 0 -> HeroActionState.WALK
    else -> HeroActionState.IDLE
  }

  private fun computeHeroMood(hero: ProtagonistId): PortraitMood {
    val st = heroStates.getValue(hero)
    val hpRatio = st.hp.toFloat() / st.maxHp().coerceAtLeast(1)
    return when {
      hpRatio < 0.28f -> PortraitMood.INJURED
      hero == activeHero && (attackAnimTimer > 0.02f || heavyAnimTimer > 0.02f) -> PortraitMood.ANGRY
      hero == activeHero && dodgeTimer > 0.02f -> PortraitMood.SERIOUS
      synergyNovaTimer > 0.02f -> PortraitMood.HAPPY
      st.hunger < 25f -> PortraitMood.SAD
      activeDialogue != null -> PortraitMood.HAPPY
      else -> PortraitMood.NORMAL
    }
  }

  private fun computeNearestObjectiveInfo(): Pair<String?, Int?> {
    if (activeDungeon != null || activeQuests.isEmpty()) return null to null
    val firstQ = activeQuests.keys.firstOrNull()?.let { GameRegistry.quests[it] } ?: return null to null
    val targetNpc = npcs.firstOrNull { it.id == firstQ.giverNpcId }
    val targetPos = if (targetNpc != null) {
      targetNpc.name to (targetNpc.x to targetNpc.y)
    } else {
      val ws = world.waystones.firstOrNull { it.id !in attunedWaystones }
      if (ws != null) ws.name to (ws.tileX.toFloat() to ws.tileY.toFloat()) else null
    } ?: return null to null
    val dist = hypot(targetPos.second.first - playerX, targetPos.second.second - playerY).toInt().coerceAtLeast(1)
    return targetPos.first to dist
  }

  fun triggerCameraShake(duration: Float, strength: Float) {
    cameraShakeTimer = maxOf(cameraShakeTimer, duration)
    cameraShakeStrength = maxOf(cameraShakeStrength, strength)
  }

  fun pushNotification(title: String, subtitle: String = "", kind: NotificationKind = NotificationKind.SYSTEM) {
    if (activeNotifications.size >= 3) {
      activeNotifications.removeAt(0)
    }
    activeNotifications.add(GameNotification(nextUid++, title, subtitle, kind) to 3.4f)
  }

  fun showBanner(msg: String) {
    bannerText = msg
    bannerTimer = 3.6f
  }

  fun openModal(modal: ActiveModal) {
    activeModal = modal
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun closeModal() {
    activeModal = ActiveModal.NONE
    fishingState = FishingMiniState(active = false)
    sound.play(SfxType.UI_CLICK)
    syncHud(force = true)
  }

  fun syncHud(force: Boolean = false) {
    val nearNpc = npcs.firstOrNull { hypot(it.x - playerX, it.y - playerY) < 2.2f }
    val nearProp = findNearestInteractableProp()
    val nearPartner = hypot(partnerState.x - playerX, partnerState.y - playerY) < 2.4f
    val prompt = when {
      nearNpc != null -> "Talk: ${nearNpc.name}"
      nearProp?.type?.interactLabel != null -> nearProp.type.interactLabel
      nearProp?.type?.harvestable == true -> "Gather"
      hotbar[selectedHotbarIndex] == "fishing_rod" && isNearWater() -> "Cast Line"
      hotbar[selectedHotbarIndex] == "iron_hoe" &&
        playerX.toInt() in world.homesteadBounds.xRange &&
        playerY.toInt() in world.homesteadBounds.yRange -> "Till Soil"
      nearPartner -> "Talk: ${partnerHero.displayName}"
      else -> null
    }
    val hrs = timeOfDayHours.toInt() % 24
    val mins = ((timeOfDayHours - hrs) * 60f).toInt().coerceIn(0, 59)

    val nearBoss = enemies.firstOrNull {
      it.kind.isBoss && it.hp > 0 && hypot(it.x - playerX, it.y - playerY) < 12.5f
    }

    val effects = buildList {
      if (isSprinting && garageState.mountedVehicle == null) add("Sprint")
      if (garageState.mountedVehicle != null) add(garageState.mountedVehicle!!.displayName)
      if (coupleState.bondLevel >= 2 && hypot(partnerState.x - playerX, partnerState.y - playerY) < 5.5f) {
        add("Twin Bond Lv.${coupleState.bondLevel}")
      }
      if (invulnTimer > 0f) add("Evading")
      if (hunger < 25f) add("Hungry")
    }

    _hudState.value = HudUiState(
      activeHero = activeHero,
      nanayProfile = heroStates.getValue(ProtagonistId.NANAY).toProfile(),
      derrexProfile = heroStates.getValue(ProtagonistId.DERREX).toProfile(),
      partnerStance = partnerStance,
      hp = hp,
      maxHp = maxHp(),
      stamina = stamina.toInt(),
      maxStamina = maxStamina(),
      mana = mana.toInt(),
      maxMana = maxMana(),
      hunger = hunger.toInt(),
      level = level,
      exp = exp,
      expToNext = expToNext(),
      gold = gold,
      skillPoints = skillPoints,
      dayCount = dayCount,
      hour = hrs,
      minute = mins,
      weather = weather,
      currentBiome = currentBiome(),
      inDungeon = activeDungeon != null,
      dungeonTitle = activeDungeon?.name ?: "",
      dungeonFloor = dungeonFloor,
      playerTileX = playerX.toInt(),
      playerTileY = playerY.toInt(),
      partnerTileX = partnerState.x.toInt(),
      partnerTileY = partnerState.y.toInt(),
      equippedWeaponId = equippedWeaponId,
      equippedArmorId = equippedArmorId,
      equippedAccessoryId = equippedAccessoryId,
      hotbar = hotbar.toList(),
      selectedHotbarIndex = selectedHotbarIndex,
      inventory = inventory.entries.map { InventorySlot(it.key, it.value) },
      storage = storage.entries.map { InventorySlot(it.key, it.value) },
      unlockedRecipes = unlockedRecipes.toSet(),
      skillRanks = skillRanks.toMap(),
      activeQuests = activeQuests.entries.map { ActiveQuestProgress(it.key, it.value) },
      completedQuests = completedQuests.toSet(),
      unlockedAchievements = unlockedAchievements.toSet(),
      discoveredBiomes = discoveredBiomes.toSet(),
      attunedWaystones = attunedWaystones.toSet(),
      companionRecruited = companionRecruited,
      npcTrust = npcs.associate { it.id to it.trust },
      interactPrompt = prompt,
      activeDialogue = activeDialogue,
      activeModal = activeModal,
      fishingState = fishingState,
      statusBanner = bannerText,
      notifications = activeNotifications.map { it.first },
      chosenEnding = chosenEnding,
      playTimeSeconds = playTimeSeconds.toLong(),
      monstersDefeated = monstersDefeated,
      fishCaught = fishCaught,
      bossesDefeatedCount = defeatedBossKinds.size,
      coupleBondLevel = coupleState.bondLevel,
      coupleTrust = coupleState.trust,
      coupleAffection = coupleState.affection,
      coupleCooperation = coupleState.cooperation,
      coupleProgressPct = coupleState.overallProgressPct(),
      coupleMemories = coupleState.memories.toList(),
      unlockedMilestones = coupleState.unlockedMilestones.toSet(),
      ownedVehicles = garageState.ownedVehicles.toSet(),
      activeVehicle = garageState.activeVehicle,
      mountedVehicle = garageState.mountedVehicle,
      vehicleDurability = garageState.durability.toMap(),
      ownedProperties = propertyState.ownedProperties.toSet(),
      activeHome = propertyState.activeHome,
      homesteadTier = propertyState.homesteadTier,
      royalVillaTier = propertyState.royalVillaTier,
      sprinting = isSprinting,
      heavyCooldown = heavyCooldown,
      synergyCooldown = synergyCooldown,
      specialCooldown = specialCooldown,
      dodgeCooldown = dodgeCooldown,
      activeMood = computeHeroMood(activeHero),
      partnerMood = computeHeroMood(partnerHero),
      objectiveDistanceMeters = computeNearestObjectiveInfo().second,
      objectiveHintName = computeNearestObjectiveInfo().first,
      activeBossName = nearBoss?.kind?.displayName,
      activeBossHp = nearBoss?.hp ?: 0,
      activeBossMaxHp = nearBoss?.maxHp ?: 1,
      statusEffects = effects,
    )
  }
}
