package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class ProtagonistId(
  val displayName: String,
  val title: String,
  val jerseyNumber: String,
  val specialty: String,
  val loreBio: String,
  val signatureSkills: List<String>,
  val accentColor: Color,
) {
  NANAY(
    displayName = "Nanay",
    title = "Astral Striker #1",
    jerseyNumber = "1",
    specialty = "Magic • Ranged • Quick Dodge • Healing Support",
    loreBio = "A nimble arcane markswoman clad in #1 sky-and-white stripes, ripped denim, and her crimson bandana. Commands astral bows, blossom magic, and swift evasive steps.",
    signatureSkills = listOf("Astral Tempest (AoE Nova)", "Swift Blossom Dodge", "Twin Healing Support"),
    accentColor = Color(0xFF3CE5D0),
  ),
  DERREX(
    displayName = "DerreX",
    title = "Inferno Vanguard #10",
    jerseyNumber = "10",
    specialty = "Heavy Melee • Fire Skills • High Defense",
    loreBio = "A fierce frontline protector wearing #10 stripes, inked sleeves, and a jagged obsidian ember mask. Unleashes blazing whirlwinds and unyielding shield defense.",
    signatureSkills = listOf("Ember Whirlwind", "Aegis Vanguard Guard", "Twin Inferno Resonance"),
    accentColor = Color(0xFFFF7A2F),
  ),
}

enum class PortraitMood(val label: String) {
  NORMAL("Normal"),
  HAPPY("Happy"),
  SAD("Sad"),
  ANGRY("Fierce"),
  SURPRISED("Alert"),
  SERIOUS("Focused"),
  INJURED("Injured"),
}

enum class HeroActionState {
  IDLE,
  WALK,
  SPRINT,
  JUMP,
  ATTACK,
  HEAVY_ATTACK,
  DODGE,
  DAMAGE,
  INTERACT,
  SIT,
  FISHING,
  RIDE,
}


enum class PartnerStance(val label: String) {
  FOLLOW("Follow"),
  ASSIST("Assist Attack"),
  DEFEND("Guard & Heal"),
  STAY("Hold Position"),
}

data class CoupleMemory(
  val id: String,
  val title: String,
  val caption: String,
  val biomeName: String,
  val day: Int,
  val unlocked: Boolean = true,
)

enum class CoupleMilestone(
  val id: String,
  val title: String,
  val description: String,
) {
  FIRST_MEETING("cm_first_meeting", "First Awakening", "DerreX and Nanay awaken side-by-side on Lost Coast."),
  FIRST_ADVENTURE("cm_first_adventure", "First Shared Battle", "Fought together to defend each other across Elarion."),
  ELDERWOOD_HEARTH("cm_hearth", "Elderwood Hearth", "Found warmth, rest, and a shared home in Greenwood."),
  BIOME_JOURNEY("cm_journey", "Journey Across Realms", "Explored at least 5 of Elarion's 9 regions side by side."),
  TRUST_CHALLENGE("cm_trust", "Unbreakable Trust", "Reached Bond Level 4 & Trust 65 through loyalty and teamwork."),
  ANNIVERSARY_OATH("cm_anniversary", "Starlit Oath", "Captured memories and unlocked Twin Resonance Ultimate."),
  FINAL_BOND("cm_final_bond", "Echoes United", "Faced Elarion's ancient truth together as true partners."),
}

enum class VehicleKind(
  val displayName: String,
  val description: String,
  val speedMult: Float,
  val maxDurability: Int,
  val priceGold: Int,
  val canCrossWater: Boolean,
  val canDriveLand: Boolean,
) {
  HORSE(
    displayName = "Elarion Steed",
    description = "Swift silver-maned horse ideal for open roads and wilderness trails.",
    speedMult = 1.65f,
    maxDurability = 120,
    priceGold = 90,
    canCrossWater = false,
    canDriveLand = true,
  ),
  DRX_CRUISER(
    displayName = "DRX GT Cruiser",
    description = "Sleek midnight-blue overland roadster built for high-speed Elarion highways.",
    speedMult = 2.15f,
    maxDurability = 200,
    priceGold = 240,
    canCrossWater = false,
    canDriveLand = true,
  ),
  ROWBOAT(
    displayName = "Harbor Skiff",
    description = "Light wooden boat for crossing deep rivers, Lost Coast coves, and islands.",
    speedMult = 1.55f,
    maxDurability = 100,
    priceGold = 75,
    canCrossWater = true,
    canDriveLand = false,
  ),
  ROYAL_SHIP(
    displayName = "Royal Brigantine",
    description = "Reinforced sea vessel capable of rapid ocean voyages around Elarion.",
    speedMult = 2.05f,
    maxDurability = 260,
    priceGold = 280,
    canCrossWater = true,
    canDriveLand = false,
  ),
}

enum class PropertyId(
  val displayName: String,
  val locationName: String,
  val buyPriceGold: Int,
  val upgradePriceGold: Int,
) {
  ELDERWOOD_HOMESTEAD("Elderwood Homestead", "Greenwood Forest", 0, 120),
  ROYAL_VILLA("Royal Capital Villa", "Royal Capital", 260, 220),
}

enum class Biome(
  val displayName: String,
  val subtitle: String,
  val dangerLevel: Int,
  val ambientColor: Color,
  val recommendedLevel: String,
  val keyResources: String,
  val loreDescription: String,
  val mapCenterX: Float,
  val mapCenterY: Float,
) {
  LOST_COAST(
    "Lost Coast",
    "Wrecked Shores, Harbor & Tidal Coves",
    1,
    Color(0xFF4CA8B8),
    "Lv. 1–4",
    "Coastal Fish, Shells, Driftwood, Harbor Dock",
    "Sunlit tidepools and wooden piers where Nanay and DerreX first awakened beside Fenrir.",
    0.17f,
    0.83f,
  ),
  GREENWOOD(
    "Greenwood Forest",
    "Ancient Canopy, Farms & Elderwood Village",
    1,
    Color(0xFF4BA85C),
    "Lv. 2–6",
    "Oak Timber, Wild Herbs, Berries, Elderwood Homestead",
    "Emerald woodland sheltering Elderwood Village, fertile farmlands, and the Elder Treant shrine.",
    0.17f,
    0.50f,
  ),
  ROYAL_CAPITAL(
    "Royal Capital",
    "Citadel Trade Hub, Villas & Hero Guild",
    1,
    Color(0xFFE0B45A),
    "Lv. 1–8",
    "Grand Guild, Royal Villa, GT Garage, Merchants",
    "The marble heart of Elarion crowned by blue-spired towers, bustling stalls, and sunlit plazas.",
    0.50f,
    0.50f,
  ),
  ASHEN_DESERT(
    "Ashen Desert",
    "Sun-Bleached Dunes, Oasis & Pyramids",
    2,
    Color(0xFFD99A4E),
    "Lv. 6–11",
    "Sunroot, Chitin Shards, Sunken Pyramid Relics",
    "Golden sand seas hiding sandstone obelisks, oasis palms, and the patrolling Ashen Colossus.",
    0.83f,
    0.50f,
  ),
  CRYSTAL_CAVERNS(
    "Crystal Caverns",
    "Luminous Depths & Arcane Ore Veins",
    3,
    Color(0xFF9C6BFF),
    "Lv. 9–14",
    "Crystal Shards, Moonberry, Arcane Veins",
    "Subterranean grottos lit by resonating azure spires and guarded by the Amethyst Golem.",
    0.50f,
    0.83f,
  ),
  FROSTPEAK(
    "Frostpeak",
    "Glacial Citadel, Frozen Lakes & Wolves",
    4,
    Color(0xFF7CD3F0),
    "Lv. 12–17",
    "Wolf Pelts, Ice Shards, Northern Pines",
    "Crisp alpine ridges and frozen mirrors overlooked by the soaring Frostpeak Wyrm.",
    0.50f,
    0.17f,
  ),
  DRAGONS_PEAK(
    "Dragon's Peak",
    "Volcanic Caldera, Lava Ridges & Wyrm Shrine",
    5,
    Color(0xFFFF6B3D),
    "Lv. 15–20",
    "Ember Cores, Basalt Iron, Volcanic Relics",
    "Molten basalt cliffs pulsing with magma rivers where the Ignis Sovereign slumbers.",
    0.83f,
    0.17f,
  ),
  FORGOTTEN_KINGDOM(
    "Forgotten Kingdom",
    "Shattered Marble & Guardian Vaults",
    5,
    Color(0xFFC4B68C),
    "Lv. 16–22",
    "Ancient Cores, Sealed Chests, Ruin Sentinels",
    "Overgrown colonnades of Elarion's lost dynasty, echoing with sentinel footsteps.",
    0.83f,
    0.83f,
  ),
  SHADOWLANDS(
    "Shadowlands",
    "Obsidian Fortress & Final Rift Altar",
    6,
    Color(0xFFA044D6),
    "Lv. 20+",
    "Shadow Essence, Heart of Elarion Altar",
    "A violet twilight bastion crowned by the Heart of Elarion and Shadow Archon Malakor.",
    0.17f,
    0.17f,
  ),
}

enum class TileType(val walkable: Boolean, val swimmable: Boolean = false) {
  DEEP_WATER(walkable = false, swimmable = false),
  SHALLOW_WATER(walkable = true, swimmable = true),
  SAND(walkable = true),
  GRASS(walkable = true),
  DARK_GRASS(walkable = true),
  DIRT_PATH(walkable = true),
  STONE_FLOOR(walkable = true),
  ROYAL_PLAZA(walkable = true),
  SNOW(walkable = true),
  ICE(walkable = true),
  CAVERN_FLOOR(walkable = true),
  VOLCANO_FLOOR(walkable = true),
  LAVA_HAZARD(walkable = false),
  OBSIDIAN_FLOOR(walkable = true),
  WOOD_BRIDGE(walkable = true),
  WOOD_FLOOR(walkable = true),
  TILLED_SOIL(walkable = true),
  WATERED_SOIL(walkable = true),
  WALL_CLIFF(walkable = false),
  WALL_RUIN(walkable = false),
  DUNGEON_FLOOR(walkable = true),
  DUNGEON_WALL(walkable = false),
  DUNGEON_GATE_LOCKED(walkable = false),
}

enum class PropType(
  val displayName: String,
  val solid: Boolean,
  val harvestable: Boolean = false,
  val interactLabel: String? = null,
) {
  OAK_TREE("Oak Tree", solid = true, harvestable = true),
  PINE_TREE("Pine Tree", solid = true, harvestable = true),
  PALM_TREE("Palm Tree", solid = true, harvestable = true),
  DEAD_TREE("Shadow Tree", solid = true, harvestable = true),
  ROCK("Stone Boulder", solid = true, harvestable = true),
  IRON_ORE("Iron Vein", solid = true, harvestable = true),
  CRYSTAL_ORE("Crystal Cluster", solid = true, harvestable = true),
  BERRY_BUSH("Berry Bush", solid = false, harvestable = true, interactLabel = "Forage"),
  HERB_PATCH("Wild Herbs", solid = false, harvestable = true, interactLabel = "Gather"),
  CACTUS("Desert Cactus", solid = true, harvestable = true),
  CAMPFIRE("Campfire", solid = true, interactLabel = "Cook / Rest Together"),
  WAYSTONE("Ancient Waystone", solid = true, interactLabel = "Attune Waystone"),
  CHEST("Treasure Chest", solid = true, interactLabel = "Open Chest"),
  CHEST_OPEN("Opened Chest", solid = true),
  DUNGEON_PORTAL("Dungeon Portal", solid = false, interactLabel = "Enter Dungeon"),
  DUNGEON_EXIT("Exit Portal", solid = false, interactLabel = "Return to Elarion"),
  VILLAGE_HOUSE("Village Cottage", solid = true, interactLabel = "Rest / Notice"),
  ROYAL_KEEP("Royal Citadel", solid = true, interactLabel = "Visit Citadel"),
  ROYAL_VILLA("Royal Capital Villa", solid = true, interactLabel = "Property & Decor"),
  VEHICLE_GARAGE("Garage & Harbor Dock", solid = true, interactLabel = "Garage & Vehicles"),
  COUPLE_BENCH("Scenic Lookout Bench", solid = false, interactLabel = "Sit & Photo Together"),
  PLAYER_CABIN("Homestead Cabin", solid = true, interactLabel = "Sleep & Property"),
  STORAGE_BOX("Homestead Chest", solid = true, interactLabel = "Store / Withdraw"),
  LANTERN("Lantern Post", solid = true),
  FISHING_SIGN("Fishing Pier", solid = false, interactLabel = "Fish"),
  SPIKE_TRAP("Spike Trap", solid = false),
  RUNE_SWITCH("Rune Pressure Plate", solid = false, interactLabel = "Activate Rune"),
  FINAL_ALTAR("Heart of Elarion", solid = true, interactLabel = "Decide Fate Together"),
  CROP_WHEAT("Wheat Crop", solid = false, interactLabel = "Tend Crop"),
  CROP_MOONBERRY("Moonberry Crop", solid = false, interactLabel = "Tend Crop"),
  CROP_SUNROOT("Sunroot Crop", solid = false, interactLabel = "Tend Crop"),
}

enum class WeatherType(val displayName: String) {
  CLEAR("Clear"),
  RAIN("Rain"),
  STORM("Storm"),
  MIST("Mist"),
  SNOWFALL("Snowfall"),
}

enum class Rarity(val label: String, val color: Color, val powerMult: Float) {
  COMMON("Common", RarityCommon, 1.0f),
  UNCOMMON("Uncommon", RarityUncommon, 1.25f),
  RARE("Rare", RarityRare, 1.55f),
  EPIC("Epic", RarityEpic, 1.9f),
  LEGENDARY("Legendary", RarityLegendary, 2.35f),
}

enum class ItemCategory {
  WEAPON,
  ARMOR,
  ACCESSORY,
  TOOL,
  CONSUMABLE,
  MATERIAL,
  SEED,
  FISH,
  KEY_RELIC,
  PLACEABLE,
  GIFT,
}

enum class WeaponStyle {
  SWORD,
  SPEAR,
  BOW,
  MAGIC_STAFF,
}

data class ItemDef(
  val id: String,
  val name: String,
  val description: String,
  val category: ItemCategory,
  val rarity: Rarity = Rarity.COMMON,
  val iconKey: String,
  val maxStack: Int = 99,
  val valueGold: Int = 5,
  val attackBonus: Int = 0,
  val defenseBonus: Int = 0,
  val magicBonus: Int = 0,
  val staminaBonus: Int = 0,
  val weaponStyle: WeaponStyle? = null,
  val healHp: Int = 0,
  val restoreHunger: Int = 0,
  val restoreMana: Int = 0,
  val restoreStamina: Int = 0,
  val affectionBonus: Int = 6,
)

data class InventorySlot(val itemId: String, val quantity: Int)

data class CraftingRecipe(
  val id: String,
  val outputItemId: String,
  val outputQty: Int = 1,
  val ingredients: List<Pair<String, Int>>,
  val requiresCampfire: Boolean = false,
  val requiresAnvil: Boolean = false,
  val unlockedByDefault: Boolean = true,
)

enum class SkillBranch(val title: String, val color: Color) {
  COMBAT("Combat", CrimsonHealth),
  SURVIVAL("Survival", EmeraldStamina),
  EXPLORATION("Exploration", EmberGold),
  MAGIC("Magic", VioletMagic),
}

data class SkillNode(
  val id: String,
  val name: String,
  val description: String,
  val branch: SkillBranch,
  val maxRank: Int,
  val costPerRank: Int = 1,
  val heroFilter: ProtagonistId? = null,
)

enum class NpcRole(val label: String) {
  ELDER("Elder"),
  MERCHANT("Merchant"),
  BLACKSMITH("Blacksmith"),
  FARMER("Farmer"),
  GUARD("Guard"),
  COMPANION("Companion"),
  KING("Royal Regent"),
  MECHANIC("Garage Master"),
  TRAVELER("Traveler"),
}

enum class NpcAiState {
  IDLE,
  WORKING,
  PATROLLING,
  RETURNING_HOME,
  FOLLOWING_PLAYER,
  ENGAGING_ENEMY,
  HEALING_PLAYER,
}

enum class EnemyKind(
  val displayName: String,
  val maxHp: Int,
  val attack: Int,
  val speed: Float,
  val expReward: Int,
  val goldReward: Int,
  val isBoss: Boolean = false,
  val isPassive: Boolean = false,
  val dropItemId: String,
) {
  DEER("Forest Deer", 28, 0, 2.3f, 8, 2, isPassive = true, dropItemId = "raw_meat"),
  SLIME("Moss Slime", 36, 7, 1.8f, 18, 6, dropItemId = "slime_gel"),
  CRAB("Tidal Crab", 32, 6, 2.0f, 16, 7, dropItemId = "crab_shell"),
  SCORPION("Sand Scorpion", 62, 13, 2.5f, 34, 14, dropItemId = "chitin_shard"),
  CRYSTAL_BAT("Crystal Bat", 78, 16, 3.0f, 45, 18, dropItemId = "crystal_shard"),
  FROST_WOLF("Frost Wolf", 105, 22, 3.3f, 65, 24, dropItemId = "wolf_pelt"),
  VOLCANO_DRAKE("Ember Drake", 145, 28, 2.9f, 95, 36, dropItemId = "ember_core"),
  RUIN_SENTINEL("Ruin Sentinel", 135, 26, 2.1f, 85, 32, dropItemId = "ancient_core"),
  SHADOW_STALKER("Shadow Stalker", 170, 32, 3.4f, 120, 45, dropItemId = "shadow_essence"),
  BOSS_TREANT("Elder Treant Guardian", 320, 24, 1.7f, 260, 120, isBoss = true, dropItemId = "guardian_seal_1"),
  BOSS_COLOSSUS("Ashen Colossus", 440, 30, 1.9f, 360, 160, isBoss = true, dropItemId = "guardian_seal_2"),
  BOSS_GOLEM("Amethyst Golem", 540, 34, 2.0f, 450, 200, isBoss = true, dropItemId = "guardian_seal_3"),
  BOSS_WYRM("Frostpeak Wyrm", 680, 40, 2.6f, 580, 260, isBoss = true, dropItemId = "guardian_seal_4"),
  BOSS_IGNIS_WYRM("Volcanic Ignis Sovereign", 820, 44, 2.7f, 740, 340, isBoss = true, dropItemId = "ember_core"),
  BOSS_ARCHON("Shadow Archon Malakor", 960, 48, 2.8f, 950, 480, isBoss = true, dropItemId = "guardian_seal_5"),
}

data class QuestObjective(
  val description: String,
  val targetKey: String,
  val requiredCount: Int,
)

data class QuestDef(
  val id: String,
  val title: String,
  val description: String,
  val giverNpcId: String,
  val isMainQuest: Boolean,
  val objective: QuestObjective,
  val rewardExp: Int,
  val rewardGold: Int,
  val rewardItemId: String? = null,
  val nextQuestId: String? = null,
  val preferredHero: ProtagonistId? = null,
)

data class DialogueOption(
  val label: String,
  val trustDelta: Int = 0,
  val nextNodeId: String? = null,
  val actionTag: String? = null,
)

data class DialogueNode(
  val id: String,
  val speaker: String,
  val text: String,
  val options: List<DialogueOption>,
)

data class WaystoneInfo(
  val id: String,
  val name: String,
  val biome: Biome,
  val tileX: Int,
  val tileY: Int,
)

data class AchievementDef(
  val id: String,
  val title: String,
  val description: String,
  val iconKey: String,
)

enum class EndingChoice(val title: String, val summary: String) {
  RESTORE_SEAL(
    "Restore the Ancient Seal",
    "DerreX and Nanay mend the broken obelisks together, sealing the Shadow Rift forever and bringing quiet peace to Elarion's kingdoms.",
  ),
  EMBRACE_RIFT(
    "Ascend with the Astral Rift",
    "Channeling magic and flame as one, Nanay and DerreX reshape Elarion into a luminous haven of arcane mastery.",
  ),
  UNITE_ISLAND(
    "Twin Hearts of Elarion",
    "Through unwavering couple trust and alliances across all 9 regions, villagers, spirits, and guardians forge a golden new era.",
  ),
}

enum class GraphicsQuality(
  val label: String,
  val particleCap: Int,
  val lightingPasses: Int,
  val weatherDensity: Float,
  val defaultShadowQuality: Int,
  val defaultLightingQuality: Int,
  val defaultAo: Boolean,
  val defaultBloom: Boolean,
  val defaultVolumetric: Boolean,
) {
  LOW("Low", 28, 1, 0.45f, 0, 0, false, false, false),
  MEDIUM("Medium", 56, 1, 0.72f, 1, 1, true, false, false),
  HIGH("High", 96, 2, 1.0f, 2, 2, true, true, true),
  ULTRA("Ultra", 150, 3, 1.35f, 2, 2, true, true, true),
}

enum class ControlLayout(val label: String) {
  STANDARD("Standard"),
  COMPACT("Compact"),
}

data class GameSettings(
  val soundEnabled: Boolean = true,
  val masterVolume: Float = 0.75f,
  val musicVolume: Float = 0.65f,
  val sfxVolume: Float = 0.80f,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val shadowQuality: Int = 2, // 0=Basic, 1=Standard, 2=Dynamic Directional
  val lightingQuality: Int = 2, // 0=Basic, 1=Dynamic, 2=Dynamic + GI + Rays
  val ambientOcclusion: Boolean = true,
  val bloomEnabled: Boolean = true,
  val volumetricEnabled: Boolean = true,
  val cameraZoom: Float = 1.0f,
  val hudOpacity: Float = 0.90f,
  val buttonSizeScale: Float = 1.0f,
  val uiScale: Float = 1.0f,
  val joystickScale: Float = 1.0f,
  val fpsLimit: Int = 60,
  val cameraSensitivity: Float = 1.0f,
  val vibrationEnabled: Boolean = true,
  val controlLayout: ControlLayout = ControlLayout.STANDARD,
  val showControlHints: Boolean = true,
  val autoSaveEnabled: Boolean = true,
)

