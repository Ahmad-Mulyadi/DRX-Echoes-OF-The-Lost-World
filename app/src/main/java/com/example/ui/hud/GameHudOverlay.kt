package com.example.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.*
import com.example.game.model.*
import com.example.game.world.CHUNK_SIZE
import com.example.game.world.PixelArtAtlas
import com.example.game.world.WORLD_SIZE
import com.example.ui.components.PixelItemSprite
import com.example.ui.components.PixelPortraitFrame
import com.example.ui.components.PixelStatBar
import com.example.ui.theme.*
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameHudOverlay(
  hud: HudUiState,
  engine: GameEngine,
  settings: GameSettings,
  onJoystickMove: (Float, Float) -> Unit,
  onAttack: () -> Unit,
  onHeavyAttack: () -> Unit,
  onSpecial: () -> Unit,
  onCoupleSynergy: () -> Unit,
  onDodge: () -> Unit,
  onJump: () -> Unit,
  onToggleSprint: () -> Unit,
  onToggleMount: () -> Unit,
  onSwitchHero: () -> Unit,
  onInteract: () -> Unit,
  onSelectHotbar: (Int) -> Unit,
  onOpenModal: (ActiveModal) -> Unit,
) {
  if (hud.activeModal != ActiveModal.NONE) return

  var questExpanded by remember { mutableStateOf(true) }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 10.dp, vertical = 6.dp)
  ) {
    val baseScale = minOf(maxWidth.value / 840f, maxHeight.value / 420f).coerceIn(0.76f, 1.18f)
    val compactFactor = if (settings.controlLayout == ControlLayout.COMPACT) 0.90f else 1.0f
    val uiScale = (baseScale * settings.uiScale * compactFactor).coerceIn(0.74f, 1.24f)
    val btnScale = (uiScale * settings.buttonSizeScale.coerceIn(0.85f, 1.25f)).coerceIn(0.72f, 1.38f)
    val hudAlpha = settings.hudOpacity.coerceIn(0.55f, 1.0f)

    // TOP-LEFT: Dual Protagonist Cards + Secondary Vitals + Status Effects + Collapsible Quest Tracker
    Column(
      modifier = Modifier.align(Alignment.TopStart),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HeroMiniCard(
          profile = hud.nanayProfile,
          mood = if (hud.activeHero == ProtagonistId.NANAY) hud.activeMood else hud.partnerMood,
          isActive = hud.activeHero == ProtagonistId.NANAY,
          companionBadge = hud.companionRecruited && hud.activeHero == ProtagonistId.NANAY,
          stanceLabel = if (hud.activeHero != ProtagonistId.NANAY) hud.partnerStance.label else null,
          uiScale = uiScale,
          hudAlpha = hudAlpha,
          onClick = {
            if (hud.activeHero == ProtagonistId.NANAY) onOpenModal(ActiveModal.CHARACTER_SELECT)
            else onSwitchHero()
          },
        )

        Box(
          modifier = Modifier
            .size((34 * uiScale).dp)
            .testTag("switch_hero_button")
            .clip(RoundedCornerShape(7.dp))
            .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
            .border(1.5.dp, EmberGold, RoundedCornerShape(7.dp))
            .clickable(onClick = onSwitchHero),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Hero", tint = EmberGold, modifier = Modifier.size(19.dp))
        }

        HeroMiniCard(
          profile = hud.derrexProfile,
          mood = if (hud.activeHero == ProtagonistId.DERREX) hud.activeMood else hud.partnerMood,
          isActive = hud.activeHero == ProtagonistId.DERREX,
          companionBadge = hud.companionRecruited && hud.activeHero == ProtagonistId.DERREX,
          stanceLabel = if (hud.activeHero != ProtagonistId.DERREX) hud.partnerStance.label else null,
          uiScale = uiScale,
          hudAlpha = hudAlpha,
          onClick = {
            if (hud.activeHero == ProtagonistId.DERREX) onOpenModal(ActiveModal.CHARACTER_SELECT)
            else onSwitchHero()
          },
        )
      }

      // Secondary Vitals + Couple Bond Pill + Status Effect Chips
      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier
            .widthIn(max = (242 * uiScale).dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.84f * hudAlpha))
            .border(1.dp, PanelBorderLight.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PixelStatBar("STM", hud.stamina, hud.maxStamina, EmeraldStamina, compact = true, modifier = Modifier.weight(1f))
          PixelStatBar("FD", hud.hunger, 100, HungerAmber, compact = true, modifier = Modifier.weight(1f))
          PixelStatBar("EXP", hud.exp, hud.expToNext, EmberGold, compact = true, modifier = Modifier.weight(1f))
          Text("${hud.gold}G", style = MaterialTheme.typography.labelMedium, color = EmberGold)
        }

        Row(
          modifier = Modifier
            .testTag("hud_couple_btn")
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
            .border(1.dp, RoseCouple, RoundedCornerShape(6.dp))
            .clickable { onOpenModal(ActiveModal.COUPLE_BOND) }
            .padding(horizontal = 7.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Default.Favorite, contentDescription = "Couple Bond", tint = RoseCouple, modifier = Modifier.size(13.dp))
          Spacer(Modifier.width(3.dp))
          Text("Lv.${hud.coupleBondLevel} (${hud.coupleProgressPct}%)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB2CC))
        }
      }

      if (hud.statusEffects.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          hud.statusEffects.take(3).forEach { eff ->
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianNight.copy(alpha = 0.78f * hudAlpha))
                .border(1.dp, RunicCyan.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
              Text(eff, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = RunicCyan)
            }
          }
        }
      }

      // MID-LEFT: Collapsible Quest Tracker with Progress Bar & Distance
      if (hud.activeQuests.isNotEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(min = (182 * uiScale).dp, max = (242 * uiScale).dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.80f * hudAlpha))
            .border(1.dp, PanelBorderGold.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().clickable { questExpanded = !questExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("QUEST TRACKER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = EmberGold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (hud.objectiveDistanceMeters != null) {
                Text("${hud.objectiveDistanceMeters}m", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = EmeraldStamina)
              }
              Icon(
                if (questExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = "Toggle quest tracker",
                tint = MutedStoneText,
                modifier = Modifier.size(14.dp),
              )
            }
          }
          if (questExpanded) {
            hud.activeQuests.take(2).forEach { prog ->
              val q = GameRegistry.quests[prog.questId] ?: return@forEach
              val ratio = (prog.progress.toFloat() / q.objective.requiredCount.coerceAtLeast(1)).coerceIn(0f, 1f)
              Column(
                modifier = Modifier.fillMaxWidth().clickable { onOpenModal(ActiveModal.QUESTS) },
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "${if (q.isMainQuest) "◆" else "◇"} ${q.title}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (q.isMainQuest) EmberGold else RunicCyan,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${q.objective.description} (${prog.progress}/${q.objective.requiredCount})",
                  style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                  color = ParchmentText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                  progress = { ratio },
                  modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                  color = if (q.isMainQuest) EmberGold else RunicCyan,
                  trackColor = DeepSlate,
                )
              }
            }
          }
        }
      }
    }

    // TOP-CENTER: Dramatic Boss Health Bar + Non-Blocking Toast Notifications Stack
    Column(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (hud.activeBossName != null) {
        val bossRatio by animateFloatAsState(
          targetValue = (hud.activeBossHp.toFloat() / hud.activeBossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f),
          animationSpec = tween(180),
          label = "bossHpAnim",
        )
        Column(
          modifier = Modifier
            .widthIn(min = 210.dp, max = 330.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.90f * hudAlpha))
            .border(1.5.dp, CrimsonHealth, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(hud.activeBossName, style = MaterialTheme.typography.labelSmall, color = EmberGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${hud.activeBossHp}/${hud.activeBossMaxHp}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ParchmentText)
          }
          Spacer(Modifier.height(3.dp))
          Box(
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F1218)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(bossRatio)
                .background(Brush.horizontalGradient(listOf(CrimsonHealth, Color(0xFFFF7A2F)))),
            )
          }
        }
      }

      if (hud.notifications.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          hud.notifications.takeLast(3).forEach { note ->
            val accent = Color(note.kind.accentHex)
            Row(
              modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
                .border(1.2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
              Column {
                Text(note.title, style = MaterialTheme.typography.labelSmall, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note.subtitle.isNotBlank()) {
                  Text(note.subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent, maxLines = 1)
                }
              }
            }
          }
        }
      } else {
        AnimatedVisibility(visible = hud.statusBanner != null, enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut()) {
          hud.statusBanner?.let { msg ->
            Box(
              modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
                .border(1.5.dp, EmberGold, RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
              Text(msg, style = MaterialTheme.typography.bodyMedium, color = ParchmentText, maxLines = 2)
            }
          }
        }
      }
    }

    // TOP-RIGHT: World Status + Quick Menu Row + Minimap
    Column(
      modifier = Modifier.align(Alignment.TopEnd),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ObsidianNight.copy(alpha = 0.86f * hudAlpha))
            .border(1.5.dp, PanelBorderLight.copy(alpha = 0.85f), RoundedCornerShape(7.dp))
            .padding(6.dp),
          horizontalAlignment = Alignment.End,
        ) {
          val timeText = String.format("%02d:%02d", hud.hour, hud.minute)
          Text("$timeText • Day ${hud.dayCount}", style = MaterialTheme.typography.labelMedium, color = EmberGold)
          Text(
            "${hud.weather.displayName} • ${if (hud.inDungeon) hud.dungeonTitle else hud.currentBiome.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = if (hud.inDungeon) VioletMagic else RunicCyan,
            maxLines = 1,
          )
          Spacer(Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MiniHudIcon(Icons.Default.Group, "Roster", "hud_roster_btn") { onOpenModal(ActiveModal.CHARACTER_SELECT) }
            MiniHudIcon(Icons.Default.DirectionsCar, "Garage", "hud_garage_btn") { onOpenModal(ActiveModal.GARAGE) }
            MiniHudIcon(Icons.Default.Home, "Property", "hud_property_btn") { onOpenModal(ActiveModal.PROPERTY) }
            MiniHudIcon(Icons.Default.Build, "Craft", "hud_craft_btn") { onOpenModal(ActiveModal.CRAFTING) }
            MiniHudIcon(Icons.Default.MenuBook, "Quests", "hud_quest_btn") { onOpenModal(ActiveModal.QUESTS) }
            MiniHudIcon(
              Icons.Default.AutoAwesome,
              "Skills",
              "hud_skills_btn",
              badge = if (hud.skillPoints > 0) "${hud.skillPoints}" else null,
            ) { onOpenModal(ActiveModal.SKILLS) }
            MiniHudIcon(Icons.Default.EmojiEvents, "Codex", "hud_codex_btn") { onOpenModal(ActiveModal.CODEX_ACHIEVEMENTS) }
            MiniHudIcon(Icons.Default.Pause, "Pause", "hud_pause_btn") { onOpenModal(ActiveModal.PAUSE_SAVE) }
          }
        }

        Box(
          modifier = Modifier
            .size((78 * uiScale).dp)
            .testTag("hud_map_btn")
            .clip(RoundedCornerShape(7.dp))
            .background(ObsidianNight.copy(alpha = hudAlpha))
            .border(1.5.dp, PanelBorderGold, RoundedCornerShape(7.dp))
            .clickable { onOpenModal(ActiveModal.MAP) }
        ) {
          MinimapBox(engine = engine, hud = hud)
          Text(
            "N",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = EmberGold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 1.dp),
          )
        }
      }
    }

    // BOTTOM-LEFT: Virtual Joystick
    VirtualJoystick(
      scale = settings.joystickScale * uiScale,
      hudAlpha = hudAlpha,
      onMove = onJoystickMove,
      modifier = Modifier.align(Alignment.BottomStart).padding(2.dp),
    )

    // BOTTOM-CENTER: 6-Slot Hotbar + Active Item Pill
    Column(
      modifier = Modifier.align(Alignment.BottomCenter),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      val selectedItem = hud.hotbar.getOrNull(hud.selectedHotbarIndex)?.let { GameRegistry.items[it] }
      if (selectedItem != null) {
        Text(
          selectedItem.name,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          color = selectedItem.rarity.color,
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianNight.copy(alpha = 0.78f * hudAlpha))
            .padding(horizontal = 7.dp, vertical = 1.dp),
        )
      }
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(7.dp))
          .background(ObsidianNight.copy(alpha = 0.90f * hudAlpha))
          .border(1.5.dp, PanelBorderGold, RoundedCornerShape(7.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        hud.hotbar.forEachIndexed { idx, itemId ->
          val selected = idx == hud.selectedHotbarIndex
          val def = GameRegistry.items[itemId]
          val qty = if (itemId != null) hud.inventory.firstOrNull { it.itemId == itemId }?.quantity ?: 0 else 0
          Box(
            modifier = Modifier
              .size((40 * uiScale).dp)
              .testTag("hotbar_slot_$idx")
              .clip(RoundedCornerShape(5.dp))
              .background(if (selected) RunicCyan.copy(alpha = 0.28f) else DeepSlate)
              .border(
                if (selected) 2.dp else 1.dp,
                if (selected) EmberGold else (def?.rarity?.color?.copy(alpha = 0.6f) ?: PanelBorderLight),
                RoundedCornerShape(5.dp),
              )
              .clickable { onSelectHotbar(idx) },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              "${idx + 1}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
              color = MutedStoneText,
              modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
            )
            if (def != null && qty > 0) {
              PixelItemSprite(def.iconKey, size = (25 * uiScale).dp)
              if (qty > 1) {
                Text(
                  "$qty",
                  style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                  color = EmberGold,
                  modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                )
              }
            }
          }
        }
      }
    }

    // BOTTOM-RIGHT: Context Interact + Ride/Exit + Sprint/Bag + Jump/Dodge + Duo/Heavy + Nova/ATK
    Column(
      modifier = Modifier.align(Alignment.BottomEnd),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (hud.activeVehicle != null && !hud.inDungeon) {
          Row(
            modifier = Modifier
              .testTag("vehicle_mount_btn")
              .defaultMinSize(minHeight = 40.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(if (hud.mountedVehicle != null) Color(0xCCFF7A2F) else ObsidianNight.copy(alpha = 0.90f * hudAlpha))
              .border(1.5.dp, if (hud.mountedVehicle != null) ParchmentText else RunicCyan, RoundedCornerShape(20.dp))
              .clickable(onClick = onToggleMount)
              .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Default.DirectionsCar,
              contentDescription = "Ride or exit vehicle",
              tint = if (hud.mountedVehicle != null) ObsidianNight else RunicCyan,
              modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              if (hud.mountedVehicle != null) "EXIT" else "RIDE",
              style = MaterialTheme.typography.labelSmall,
              color = if (hud.mountedVehicle != null) ObsidianNight else RunicCyan,
            )
          }
        }

        if (hud.interactPrompt != null) {
          Row(
            modifier = Modifier
              .testTag("interact_button")
              .defaultMinSize(minHeight = 42.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(Brush.horizontalGradient(listOf(EmberGold, Color(0xFFFFD86B))))
              .border(2.dp, ParchmentText, RoundedCornerShape(22.dp))
              .clickable(onClick = onInteract)
              .padding(horizontal = 13.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.TouchApp, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(hud.interactPrompt, style = MaterialTheme.typography.titleMedium.copy(fontSize = 11.sp), color = ObsidianNight)
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton(
            label = if (hud.sprinting) "RUN*" else "RUN",
            color = if (hud.sprinting) EmberGold else PanelBorderLight,
            sizeDp = (38 * btnScale).toInt().coerceAtLeast(36),
            tag = "sprint_button",
            hudAlpha = hudAlpha,
            onClick = onToggleSprint,
          )
          CircleIconActionButton(
            icon = Icons.Default.Backpack,
            desc = "Inventory",
            color = EmberGold,
            sizeDp = (44 * btnScale).toInt().coerceAtLeast(42),
            tag = "hud_inventory_btn",
            hudAlpha = hudAlpha,
            onClick = { onOpenModal(ActiveModal.INVENTORY) },
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton("JUMP", RunicCyan, (38 * btnScale).toInt().coerceAtLeast(36), "jump_button", hudAlpha, onJump)
          CircleActionButton(
            label = if (hud.dodgeCooldown > 0.1f) "${(hud.dodgeCooldown * 10).toInt()}" else "DODGE",
            color = if (hud.dodgeCooldown > 0.1f) PanelBorderLight else EmeraldStamina,
            sizeDp = (45 * btnScale).toInt().coerceAtLeast(42),
            tag = "dodge_button",
            hudAlpha = hudAlpha,
            onClick = onDodge,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton(
            label = if (hud.synergyCooldown > 0f) "${hud.synergyCooldown.toInt()}s" else "DUO",
            color = if (hud.synergyCooldown > 0f) PanelBorderLight else RoseCouple,
            sizeDp = (40 * btnScale).toInt().coerceAtLeast(38),
            tag = "synergy_button",
            hudAlpha = hudAlpha,
            onClick = onCoupleSynergy,
          )
          CircleActionButton(
            label = if (hud.heavyCooldown > 0f) "${hud.heavyCooldown.toInt()}s" else "HEAVY",
            color = if (hud.heavyCooldown > 0f) PanelBorderLight else Color(0xFFFF8F38),
            sizeDp = (45 * btnScale).toInt().coerceAtLeast(42),
            tag = "heavy_attack_button",
            hudAlpha = hudAlpha,
            onClick = onHeavyAttack,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton(
            label = if (hud.specialCooldown > 0f) "${hud.specialCooldown.toInt()}s" else "NOVA",
            color = if (hud.specialCooldown > 0f) PanelBorderLight else VioletMagic,
            sizeDp = (44 * btnScale).toInt().coerceAtLeast(42),
            tag = "special_button",
            hudAlpha = hudAlpha,
            onClick = onSpecial,
          )
          CircleActionButton(
            label = "ATK",
            color = CrimsonHealth,
            sizeDp = (58 * btnScale).toInt().coerceAtLeast(52),
            tag = "attack_button",
            hudAlpha = hudAlpha,
            onClick = onAttack,
          )
        }
      }
    }
  }
}

@Composable
private fun HeroMiniCard(
  profile: HeroProfile,
  mood: PortraitMood,
  isActive: Boolean,
  companionBadge: Boolean,
  stanceLabel: String?,
  uiScale: Float,
  hudAlpha: Float,
  onClick: () -> Unit,
) {
  val accent = profile.heroId.accentColor
  Row(
    modifier = Modifier
      .widthIn(min = (140 * uiScale).dp, max = (172 * uiScale).dp)
      .testTag("hero_card_${profile.heroId.name.lowercase()}")
      .clip(RoundedCornerShape(7.dp))
      .background(ObsidianNight.copy(alpha = (if (isActive) 0.92f else 0.74f) * hudAlpha))
      .border(if (isActive) 2.dp else 1.dp, if (isActive) accent else PanelBorderLight.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
      .clickable(onClick = onClick)
      .padding(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = Modifier.size((40 * uiScale).dp)) {
      PixelPortraitFrame(
        hero = profile.heroId,
        mood = mood,
        size = (40 * uiScale).dp,
        borderColor = accent,
      )
      if (companionBadge) {
        val wolf = remember { PixelArtAtlas.getCompanionPortrait() }
        Canvas(
          modifier = Modifier
            .size(16.dp)
            .align(Alignment.BottomEnd)
            .clip(RoundedCornerShape(3.dp))
            .border(1.dp, RunicCyan, RoundedCornerShape(3.dp))
        ) {
          drawImage(
            image = wolf,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
          )
        }
      }
    }
    Spacer(Modifier.width(5.dp))
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
          profile.heroId.displayName,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = if (isActive) accent else ParchmentText,
          maxLines = 1,
        )
        Text(
          if (stanceLabel != null) stanceLabel.take(6) else "Lv.${profile.level}",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
          color = if (stanceLabel != null) RunicCyan else EmberGold,
          maxLines = 1,
        )
      }
      PixelStatBar("HP", profile.hp, profile.maxHp, CrimsonHealth, compact = true)
      PixelStatBar("MP", profile.mp, profile.maxMp, ArcaneMana, compact = true)
    }
  }
}

@Composable
private fun MinimapBox(engine: GameEngine, hud: HudUiState) {
  Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
    if (hud.inDungeon) {
      drawRect(Color(0xFF282D3C))
      val px = (hud.playerTileX / 32f) * size.width
      val py = (hud.playerTileY / 32f) * size.height
      drawCircle(RunicCyan, radius = 4f, center = Offset(px, py))
      return@Canvas
    }
    val step = 6
    val cellW = size.width / (WORLD_SIZE / step)
    val cellH = size.height / (WORLD_SIZE / step)
    for (y in 0 until WORLD_SIZE step step) {
      for (x in 0 until WORLD_SIZE step step) {
        val chunkIdx = (y / CHUNK_SIZE) * 32 + (x / CHUNK_SIZE)
        if (chunkIdx !in engine.discoveredChunks) continue
        val col = engine.world.biomes[y][x].ambientColor
        drawRect(
          color = col.copy(alpha = 0.85f),
          topLeft = Offset((x / step) * cellW, (y / step) * cellH),
          size = Size(cellW + 1f, cellH + 1f),
        )
      }
    }
    val nx = (hud.nanayProfile.tileX.toFloat() / WORLD_SIZE) * size.width
    val ny = (hud.nanayProfile.tileY.toFloat() / WORLD_SIZE) * size.height
    val dx = (hud.derrexProfile.tileX.toFloat() / WORLD_SIZE) * size.width
    val dy = (hud.derrexProfile.tileY.toFloat() / WORLD_SIZE) * size.height
    drawCircle(Color(0xFFFF7A2F), radius = 3.5f, center = Offset(dx, dy))
    drawCircle(Color(0xFF3CE5D0), radius = 3.5f, center = Offset(nx, ny))
  }
}

@Composable
private fun MiniHudIcon(
  icon: ImageVector,
  desc: String,
  tag: String,
  badge: String? = null,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(30.dp)
      .testTag(tag)
      .clip(RoundedCornerShape(5.dp))
      .background(DeepSlate)
      .border(1.dp, PanelBorderLight, RoundedCornerShape(5.dp))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = desc, tint = ParchmentText, modifier = Modifier.size(15.dp))
    if (badge != null) {
      Text(
        badge,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = ObsidianNight,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .background(EmberGold, CircleShape)
          .padding(horizontal = 3.dp),
      )
    }
  }
}

@Composable
private fun CircleActionButton(
  label: String,
  color: Color,
  sizeDp: Int,
  tag: String,
  hudAlpha: Float,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.90f else 1f, tween(80), label = "btnScale")
  Box(
    modifier = Modifier
      .scale(scale)
      .size(sizeDp.dp)
      .testTag(tag)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
      .border(2.2.dp, color, CircleShape)
      .clickable(interactionSource = interactionSource, indication = ripple(bounded = true), onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ParchmentText, maxLines = 1)
  }
}

@Composable
private fun CircleIconActionButton(
  icon: ImageVector,
  desc: String,
  color: Color,
  sizeDp: Int,
  tag: String,
  hudAlpha: Float,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.90f else 1f, tween(80), label = "iconBtnScale")
  Box(
    modifier = Modifier
      .scale(scale)
      .size(sizeDp.dp)
      .testTag(tag)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.88f * hudAlpha))
      .border(2.dp, color, CircleShape)
      .clickable(interactionSource = interactionSource, indication = ripple(bounded = true), onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = desc, tint = color, modifier = Modifier.size(19.dp))
  }
}

@Composable
private fun VirtualJoystick(
  scale: Float,
  hudAlpha: Float,
  onMove: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val baseSize = (100 * scale).dp
  var knobOffset by remember { mutableStateOf(Offset.Zero) }

  Box(
    modifier = modifier
      .size(baseSize)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.62f * hudAlpha))
      .border(2.dp, PanelBorderLight.copy(alpha = 0.85f), CircleShape)
      .pointerInput(scale) {
        val maxRadius = size.width * 0.36f
        val center = Offset(size.width / 2f, size.height / 2f)
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          var currentPos = down.position
          while (true) {
            val delta = currentPos - center
            val dist = hypot(delta.x, delta.y).coerceAtLeast(0.001f)
            val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
            knobOffset = clamped
            onMove((clamped.x / maxRadius).coerceIn(-1f, 1f), (clamped.y / maxRadius).coerceIn(-1f, 1f))
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            currentPos = change.position
          }
          knobOffset = Offset.Zero
          onMove(0f, 0f)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
        .size((40 * scale).dp)
        .clip(CircleShape)
        .background(RunicCyan.copy(alpha = 0.45f))
        .border(2.dp, RunicCyan, CircleShape)
    )
  }
}
