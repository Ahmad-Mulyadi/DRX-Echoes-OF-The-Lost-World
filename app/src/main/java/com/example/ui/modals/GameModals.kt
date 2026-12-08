package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.engine.ActiveModal
import com.example.game.engine.GameEngine
import com.example.game.engine.HudUiState
import com.example.game.model.*
import com.example.game.world.CHUNK_SIZE
import com.example.game.world.WORLD_SIZE
import com.example.ui.components.*
import com.example.ui.screens.CharacterRosterCard
import com.example.ui.theme.*

@Composable
fun ModalDispatcher(
  hud: HudUiState,
  engine: GameEngine,
  settings: GameSettings,
  onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
  onSaveSlot: (Int) -> Unit,
  onExportBackup: () -> String,
  onReturnToMenu: () -> Unit,
) {
  if (hud.activeModal == ActiveModal.NONE) return

  Dialog(
    onDismissRequest = { engine.closeModal() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianNight.copy(alpha = 0.68f))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(14.dp),
      contentAlignment = Alignment.Center,
    ) {
      when (hud.activeModal) {
        ActiveModal.INVENTORY -> InventoryModal(hud, engine)
        ActiveModal.CRAFTING -> CraftingModal(hud, engine)
        ActiveModal.QUESTS -> QuestsModal(hud, engine)
        ActiveModal.SKILLS -> SkillsModal(hud, engine)
        ActiveModal.MAP -> WorldMapModal(hud, engine)
        ActiveModal.DIALOGUE -> DialogueModal(hud, engine)
        ActiveModal.SHOP -> ShopModal(hud, engine)
        ActiveModal.STORAGE -> StorageModal(hud, engine)
        ActiveModal.FISHING -> FishingModal(hud, engine)
        ActiveModal.CODEX_ACHIEVEMENTS -> CodexModal(hud, engine)
        ActiveModal.PAUSE_SAVE -> PauseSaveModal(
          hud = hud,
          engine = engine,
          settings = settings,
          onUpdateSettings = onUpdateSettings,
          onSaveSlot = onSaveSlot,
          onExportBackup = onExportBackup,
          onReturnToMenu = onReturnToMenu,
        )
        ActiveModal.ENDING_EPILOGUE -> EndingEpilogueModal(hud, engine)
        ActiveModal.COUPLE_BOND -> CoupleBondModal(hud, engine)
        ActiveModal.GARAGE -> GarageModal(hud, engine)
        ActiveModal.PROPERTY -> PropertyModal(hud, engine)
        ActiveModal.CHARACTER_SELECT -> CharacterRosterCard(
          selectedHero = hud.activeHero,
          actionLabel = "SWITCH LEADER",
          onSelectHero = { hero ->
            engine.selectProtagonist(hero)
            engine.closeModal()
          },
          onClose = { engine.closeModal() },
        )
        ActiveModal.NONE -> Unit
      }
    }
  }
}

@Composable
fun ModalHeader(title: String, subtitle: String? = null, onClose: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.headlineMedium, color = EmberGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (subtitle != null) {
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedStoneText, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
    IconButton(onClick = onClose) {
      Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentText)
    }
  }
}

@Composable
private fun InventoryModal(hud: HudUiState, engine: GameEngine) {
  var catTab by remember { mutableStateOf(0) } // 0=All, 1=Gear, 2=Use, 3=Materials
  val filtered = remember(hud.inventory, catTab) {
    hud.inventory.filter { slot ->
      val def = GameRegistry.items[slot.itemId] ?: return@filter false
      when (catTab) {
        1 -> def.category == ItemCategory.WEAPON || def.category == ItemCategory.ARMOR || def.category == ItemCategory.ACCESSORY || def.category == ItemCategory.TOOL
        2 -> def.category == ItemCategory.CONSUMABLE || def.category == ItemCategory.GIFT
        3 -> def.category == ItemCategory.MATERIAL || def.category == ItemCategory.SEED || def.category == ItemCategory.FISH || def.category == ItemCategory.KEY_RELIC || def.category == ItemCategory.PLACEABLE
        else -> true
      }
    }
  }
  var selectedId by remember(hud.activeHero) {
    mutableStateOf(filtered.firstOrNull()?.itemId ?: hud.inventory.firstOrNull()?.itemId)
  }
  val selectedSlot = hud.inventory.firstOrNull { it.itemId == selectedId } ?: filtered.firstOrNull()
  val selectedDef = selectedSlot?.let { GameRegistry.items[it.itemId] }

  PixelWindow(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth().heightIn(max = 375.dp), borderColor = PanelBorderGold) {
    ModalHeader(
      "${hud.activeHero.displayName.uppercase()}'S PACK & GEAR",
      "Gold: ${hud.gold} G • Lv.${hud.level} • ${hud.inventory.size} unique items",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      EquipSlotBox("Weapon", hud.equippedWeaponId, Modifier.weight(1f))
      EquipSlotBox("Armor", hud.equippedArmorId, Modifier.weight(1f))
      EquipSlotBox("Charm", hud.equippedAccessoryId, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
      listOf("ALL", "GEAR", "USE & GIFTS", "MATERIALS").forEachIndexed { idx, label ->
        PixelActionButton(
          text = label,
          onClick = { catTab = idx },
          accentColor = if (catTab == idx) EmberGold else PanelBorderLight,
          modifier = Modifier.weight(1f),
        )
      }
    }
    Spacer(Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 165.dp, max = 220.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      // Left: Item Grid
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 62.dp),
        modifier = Modifier.weight(1.15f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(filtered, key = { it.itemId }) { slot ->
          val def = GameRegistry.items[slot.itemId] ?: return@items
          val isEq = slot.itemId == hud.equippedWeaponId || slot.itemId == hud.equippedArmorId || slot.itemId == hud.equippedAccessoryId
          val isSel = slot.itemId == selectedDef?.id
          Box(
            modifier = Modifier
              .size(62.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(if (isSel) def.rarity.color.copy(alpha = 0.22f) else DeepSlate)
              .border(if (isSel) 2.dp else 1.2.dp, if (isSel) EmberGold else def.rarity.color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
              .clickable { selectedId = def.id }
              .padding(4.dp),
            contentAlignment = Alignment.Center,
          ) {
            PixelItemSprite(def.iconKey, size = 34.dp)
            if (slot.quantity > 1) {
              Text(
                "x${slot.quantity}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = EmberGold,
                modifier = Modifier.align(Alignment.BottomEnd),
              )
            }
            if (isEq) {
              Text(
                "EQ",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = RunicCyan,
                modifier = Modifier.align(Alignment.TopStart),
              )
            }
          }
        }
      }

      // Right: Item Detail Inspector / Tooltip Panel
      Column(
        modifier = Modifier
          .weight(0.95f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(6.dp))
          .background(DeepSlate)
          .border(1.5.dp, selectedDef?.rarity?.color ?: PanelBorderLight, RoundedCornerShape(6.dp))
          .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        if (selectedDef != null && selectedSlot != null) {
          val isEq = selectedDef.id == hud.equippedWeaponId || selectedDef.id == hud.equippedArmorId || selectedDef.id == hud.equippedAccessoryId
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(5.dp))
                  .background(ObsidianNight)
                  .border(1.5.dp, selectedDef.rarity.color, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
              ) {
                PixelItemSprite(selectedDef.iconKey, size = 34.dp)
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(selectedDef.name, style = MaterialTheme.typography.titleMedium, color = selectedDef.rarity.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${selectedDef.rarity.label} • Qty: ${selectedSlot.quantity}", style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
              }
            }
            Text(selectedDef.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            val stats = buildList {
              if (selectedDef.attackBonus > 0) add("+${selectedDef.attackBonus} ATK")
              if (selectedDef.defenseBonus > 0) add("+${selectedDef.defenseBonus} DEF")
              if (selectedDef.magicBonus > 0) add("+${selectedDef.magicBonus} MAG")
              if (selectedDef.staminaBonus > 0) add("+${selectedDef.staminaBonus} STM")
              if (selectedDef.healHp > 0) add("+${selectedDef.healHp} HP")
              if (selectedDef.restoreMana > 0) add("+${selectedDef.restoreMana} MP")
              if (selectedDef.restoreHunger > 0) add("+${selectedDef.restoreHunger} Food")
              if (selectedDef.category == ItemCategory.GIFT) add("+${selectedDef.affectionBonus} ♥ Affection")
              add("Value: ${selectedDef.valueGold}G")
            }
            Text(stats.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = RunicCyan)
          }
          val actionLabel = when (selectedDef.category) {
            ItemCategory.WEAPON, ItemCategory.ARMOR, ItemCategory.ACCESSORY -> if (isEq) "EQUIPPED" else "EQUIP"
            ItemCategory.CONSUMABLE -> "USE"
            ItemCategory.GIFT -> "GIFT ♥"
            ItemCategory.PLACEABLE -> "PLACE"
            else -> "ASSIGN HOTBAR"
          }
          PixelActionButton(
            text = actionLabel,
            onClick = { engine.useOrEquipItem(selectedDef.id) },
            enabled = !isEq,
            accentColor = EmberGold,
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          Text("Select an item to inspect its stats & actions.", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
        }
      }
    }
  }
}

@Composable
private fun EquipSlotBox(label: String, itemId: String?, modifier: Modifier) {
  val def = GameRegistry.items[itemId]
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(5.dp))
      .background(DeepSlate)
      .border(1.dp, def?.rarity?.color ?: PanelBorderLight, RoundedCornerShape(5.dp))
      .padding(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (def != null) {
      PixelItemSprite(def.iconKey, size = 24.dp)
      Spacer(Modifier.width(6.dp))
    }
    Column {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
      Text(def?.name ?: "Empty", style = MaterialTheme.typography.bodyMedium, color = def?.rarity?.color ?: MutedStoneText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun CraftingModal(hud: HudUiState, engine: GameEngine) {
  val invMap = remember(hud.inventory) { hud.inventory.associate { it.itemId to it.quantity } }
  val available = GameRegistry.recipes.filter { it.id in hud.unlockedRecipes }

  PixelWindow(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth().heightIn(max = 365.dp), borderColor = RunicCyan) {
    ModalHeader("CRAFTING FORGE (${hud.activeHero.displayName})", "Forge blades, bows, couple gifts & kits", onClose = { engine.closeModal() })
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(available, key = { it.id }) { recipe ->
        val out = GameRegistry.items[recipe.outputItemId] ?: return@items
        val canCraft = recipe.ingredients.all { (id, req) -> (invMap[id] ?: 0) >= req }
        val reqText = recipe.ingredients.joinToString(" • ") { (id, req) ->
          val have = invMap[id] ?: 0
          val name = GameRegistry.items[id]?.name ?: id
          "$name $have/$req"
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(DeepSlate)
            .border(1.5.dp, if (canCraft) RunicCyan else PanelBorderLight.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
            .padding(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PixelItemSprite(out.iconKey, size = 32.dp)
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("${out.name} x${recipe.outputQty}", style = MaterialTheme.typography.titleMedium, color = out.rarity.color)
            Text(reqText, style = MaterialTheme.typography.bodyMedium, color = if (canCraft) EmeraldStamina else MutedStoneText)
          }
          PixelActionButton(
            text = "CRAFT",
            onClick = { engine.craftRecipe(recipe.id) },
            enabled = canCraft,
            accentColor = RunicCyan,
          )
        }
      }
    }
  }
}

@Composable
private fun QuestsModal(hud: HudUiState, engine: GameEngine) {
  PixelWindow(modifier = Modifier.widthIn(max = 650.dp).fillMaxWidth().heightIn(max = 365.dp), borderColor = EmberGold) {
    ModalHeader("QUEST JOURNAL", "Completed: ${hud.completedQuests.size}/${GameRegistry.quests.size}", onClose = { engine.closeModal() })
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (hud.activeQuests.isEmpty()) {
        item {
          Text("Talk to Elderwood & Royal Capital villagers to accept new quests!", style = MaterialTheme.typography.bodyLarge, color = MutedStoneText)
        }
      } else {
        items(hud.activeQuests, key = { it.questId }) { prog ->
          val def = GameRegistry.quests[prog.questId] ?: return@items
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(5.dp))
              .background(DeepSlate)
              .border(1.5.dp, if (def.isMainQuest) EmberGold else RunicCyan, RoundedCornerShape(5.dp))
              .padding(10.dp)
          ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(def.title, style = MaterialTheme.typography.titleMedium, color = if (def.isMainQuest) EmberGold else RunicCyan)
              val badge = buildString {
                append(if (def.isMainQuest) "MAIN" else "SIDE")
                def.preferredHero?.let { append(" • ${it.displayName}") }
              }
              Text(badge, style = MaterialTheme.typography.labelSmall, color = ParchmentText)
            }
            Spacer(Modifier.height(4.dp))
            Text(def.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            Spacer(Modifier.height(6.dp))
            PixelStatBar(def.objective.description, prog.progress, def.objective.requiredCount, EmeraldStamina)
          }
        }
      }
      if (hud.completedQuests.isNotEmpty()) {
        item {
          Spacer(Modifier.height(6.dp))
          Text("COMPLETED CHRONICLES", style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
        }
        items(hud.completedQuests.toList()) { qid ->
          val def = GameRegistry.quests[qid] ?: return@items
          Text("✓ ${def.title}", style = MaterialTheme.typography.bodyMedium, color = EmeraldStamina)
        }
      }
    }
  }
}

@Composable
private fun SkillsModal(hud: HudUiState, engine: GameEngine) {
  val visibleNodes = GameRegistry.skillNodes.filter { it.heroFilter == null || it.heroFilter == hud.activeHero }
  PixelWindow(modifier = Modifier.widthIn(max = 650.dp).fillMaxWidth().heightIn(max = 365.dp), borderColor = VioletMagic) {
    ModalHeader(
      "${hud.activeHero.displayName.uppercase()} SKILL TREE",
      "Skill Points: ${hud.skillPoints} • Switch heroes to upgrade partner skills",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(visibleNodes, key = { it.id }) { node ->
        val rank = hud.skillRanks[node.id] ?: 0
        val canUp = hud.skillPoints >= node.costPerRank && rank < node.maxRank
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(DeepSlate)
            .border(1.5.dp, node.branch.color.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            val scope = node.heroFilter?.displayName?.uppercase() ?: "SHARED"
            Text("$scope • ${node.name}", style = MaterialTheme.typography.titleMedium, color = node.branch.color)
            Text(node.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            Text("Rank $rank / ${node.maxRank}", style = MaterialTheme.typography.labelMedium, color = EmberGold)
          }
          PixelActionButton(
            text = if (rank >= node.maxRank) "MAX" else "UPGRADE",
            onClick = { engine.upgradeSkill(node.id) },
            enabled = canUp,
            accentColor = node.branch.color,
          )
        }
      }
    }
  }
}

@Composable
private fun WorldMapModal(hud: HudUiState, engine: GameEngine) {
  var mapZoom by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var selectedRegion by remember { mutableStateOf(hud.currentBiome) }
  var rightTab by remember { mutableStateOf(0) } // 0=Region Inspector, 1=Waystones

  PixelWindow(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().heightIn(max = 375.dp), borderColor = RunicCyan) {
    ModalHeader(
      "ATLAS OF ELARION (9 REGIONS)",
      "Explored: ${hud.discoveredBiomes.size}/9 • Tap region to inspect • Cyan: Nanay • Orange: DerreX",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(6.dp))

    Row(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 185.dp, max = 230.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF101D33))
            .border(1.5.dp, PanelBorderGold, RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
              detectTransformGestures { _, pan, zoom, _ ->
                mapZoom = (mapZoom * zoom).coerceIn(1f, 2.8f)
                panOffset = if (mapZoom <= 1.02f) Offset.Zero else Offset(
                  (panOffset.x + pan.x).coerceIn(-130f, 130f),
                  (panOffset.y + pan.y).coerceIn(-110f, 110f),
                )
              }
            }
            .pointerInput(Unit) {
              detectTapGestures { pos ->
                val nx = (pos.x / size.width).coerceIn(0f, 0.99f)
                val ny = (pos.y / size.height).coerceIn(0f, 0.99f)
                val tx = (nx * WORLD_SIZE).toInt()
                val ty = (ny * WORLD_SIZE).toInt()
                selectedRegion = engine.world.biomes[ty][tx]
              }
            }
        ) {
          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer(
                scaleX = mapZoom,
                scaleY = mapZoom,
                translationX = panOffset.x,
                translationY = panOffset.y,
              )
          ) {
            // Illustrated Base Topography & Region Tint
            val step = 4
            val cw = size.width / (WORLD_SIZE / step)
            val ch = size.height / (WORLD_SIZE / step)
            for (y in 0 until WORLD_SIZE step step) {
              for (x in 0 until WORLD_SIZE step step) {
                val b = engine.world.biomes[y][x]
                val cIdx = (y / CHUNK_SIZE) * 32 + (x / CHUNK_SIZE)
                val discovered = cIdx in engine.discoveredChunks
                val tile = engine.world.tiles[y][x]
                val baseCol = when (tile) {
                  TileType.DEEP_WATER, TileType.SHALLOW_WATER -> Color(0xFF1C5C8A)
                  TileType.DIRT_PATH, TileType.STONE_FLOOR -> Color(0xFFD6B985)
                  else -> b.ambientColor
                }
                drawRect(
                  color = baseCol.copy(alpha = if (discovered) 0.92f else 0.24f),
                  topLeft = Offset((x / step) * cw, (y / step) * ch),
                  size = Size(cw + 1f, ch + 1f),
                )
              }
            }

            // Region 3x3 Parchment Grid Borders & Selected Region Highlight
            val colW = size.width / 3f
            val rowH = size.height / 3f
            drawLine(PanelBorderGold.copy(alpha = 0.45f), Offset(colW, 0f), Offset(colW, size.height), strokeWidth = 2f)
            drawLine(PanelBorderGold.copy(alpha = 0.45f), Offset(colW * 2f, 0f), Offset(colW * 2f, size.height), strokeWidth = 2f)
            drawLine(PanelBorderGold.copy(alpha = 0.45f), Offset(0f, rowH), Offset(size.width, rowH), strokeWidth = 2f)
            drawLine(PanelBorderGold.copy(alpha = 0.45f), Offset(0f, rowH * 2f), Offset(size.width, rowH * 2f), strokeWidth = 2f)

            val selLeft = when {
              selectedRegion.mapCenterX < 0.33f -> 0f
              selectedRegion.mapCenterX < 0.66f -> colW
              else -> colW * 2f
            }
            val selTop = when {
              selectedRegion.mapCenterY < 0.33f -> 0f
              selectedRegion.mapCenterY < 0.66f -> rowH
              else -> rowH * 2f
            }
            drawRect(
              color = EmberGold.copy(alpha = 0.95f),
              topLeft = Offset(selLeft, selTop),
              size = Size(colW, rowH),
              style = Stroke(width = 4f),
            )

            // Waystones
            for (ws in engine.world.waystones) {
              val wx = (ws.tileX.toFloat() / WORLD_SIZE) * size.width
              val wy = (ws.tileY.toFloat() / WORLD_SIZE) * size.height
              val attuned = ws.id in hud.attunedWaystones
              drawCircle(if (attuned) RunicCyan else MutedStoneText, radius = 6.5f, center = Offset(wx, wy))
            }
            // Active Hero & Partner Pins
            val nx = (hud.nanayProfile.tileX.toFloat() / WORLD_SIZE) * size.width
            val ny = (hud.nanayProfile.tileY.toFloat() / WORLD_SIZE) * size.height
            val dx = (hud.derrexProfile.tileX.toFloat() / WORLD_SIZE) * size.width
            val dy = (hud.derrexProfile.tileY.toFloat() / WORLD_SIZE) * size.height
            drawCircle(Color(0xFFFF7A2F), radius = 6.5f, center = Offset(dx, dy))
            drawCircle(Color(0xFF3CE5D0), radius = 6.5f, center = Offset(nx, ny))
          }
          // Compass Rose Stamp
          Text(
            "N ▲",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = EmberGold,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(6.dp)
              .background(ObsidianNight.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
              .padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          PixelActionButton("ZOOM +", { mapZoom = (mapZoom + 0.45f).coerceAtMost(2.8f) }, accentColor = RunicCyan, modifier = Modifier.weight(1f))
          PixelActionButton("ZOOM -", {
            mapZoom = (mapZoom - 0.45f).coerceAtLeast(1f)
            if (mapZoom <= 1.02f) panOffset = Offset.Zero
          }, accentColor = PanelBorderLight, modifier = Modifier.weight(1f))
        }
      }

      Column(modifier = Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          PixelActionButton("REGION INFO", { rightTab = 0 }, accentColor = if (rightTab == 0) EmberGold else PanelBorderLight, modifier = Modifier.weight(1f))
          PixelActionButton("WAYSTONES (${hud.attunedWaystones.size})", { rightTab = 1 }, accentColor = if (rightTab == 1) RunicCyan else PanelBorderLight, modifier = Modifier.weight(1f))
        }

        if (rightTab == 0) {
          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .clip(RoundedCornerShape(6.dp))
              .background(DeepSlate)
              .border(1.5.dp, selectedRegion.ambientColor, RoundedCornerShape(6.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            val isExplored = selectedRegion in hud.discoveredBiomes
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(selectedRegion.displayName, style = MaterialTheme.typography.titleMedium, color = selectedRegion.ambientColor)
              Text(
                if (isExplored) "EXPLORED" else "UNCHARTED",
                style = MaterialTheme.typography.labelSmall,
                color = if (isExplored) EmeraldStamina else MutedStoneText,
              )
            }
            Text(selectedRegion.subtitle, style = MaterialTheme.typography.labelMedium, color = EmberGold)
            Text(
              "Danger: ${"★".repeat(selectedRegion.dangerLevel)} • Recommended: ${selectedRegion.recommendedLevel}",
              style = MaterialTheme.typography.labelSmall,
              color = CrimsonHealth,
            )
            Text(selectedRegion.loreDescription, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            Text("Resources: ${selectedRegion.keyResources}", style = MaterialTheme.typography.bodyMedium, color = RunicCyan)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Biome.entries.forEach { b ->
              Text(
                b.displayName.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selectedRegion == b) ObsidianNight else ParchmentText,
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(if (selectedRegion == b) b.ambientColor else DeepSlate)
                  .border(1.dp, b.ambientColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                  .clickable { selectedRegion = b }
                  .padding(horizontal = 7.dp, vertical = 4.dp),
              )
            }
          }
        } else {
          LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(engine.world.waystones, key = { it.id }) { ws ->
              val attuned = ws.id in hud.attunedWaystones
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(5.dp))
                  .background(DeepSlate)
                  .padding(7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(ws.name, style = MaterialTheme.typography.bodyLarge, color = if (attuned) RunicCyan else MutedStoneText)
                  Text(ws.biome.displayName, style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
                }
                PixelActionButton(
                  text = if (attuned) "WARP" else "LOCKED",
                  onClick = { engine.teleportToWaystone(ws.id) },
                  enabled = attuned,
                  accentColor = RunicCyan,
                )
              }
            }
          }
        }
      }
    }
  }
}
