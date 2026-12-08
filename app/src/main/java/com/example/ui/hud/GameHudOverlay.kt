package com.example.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import com.example.game.engine.ActiveModal
import com.example.game.engine.GameEngine
import com.example.game.engine.HeroProfile
import com.example.game.engine.HudUiState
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

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 10.dp, vertical = 6.dp)
  ) {
    val baseScale = minOf(maxWidth.value / 840f, maxHeight.value / 420f).coerceIn(0.78f, 1.18f)
    val compactFactor = if (settings.controlLayout == ControlLayout.COMPACT) 0.90f else 1.0f
    val uiScale = (baseScale * settings.uiScale * compactFactor).coerceIn(0.75f, 1.24f)

    // TOP-LEFT: Dual Protagonist Cards (Nanay P1 + Switch + DerreX P2) + Secondary Vitals + Couple Pill + Quest Tracker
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
          onClick = {
            if (hud.activeHero == ProtagonistId.NANAY) onOpenModal(ActiveModal.CHARACTER_SELECT)
            else onSwitchHero()
          },
        )

        // Instant Hero Switch Button (⇄)
        Box(
          modifier = Modifier
            .size((34 * uiScale).dp)
            .testTag("switch_hero_button")
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.88f))
            .border(1.5.dp, EmberGold, RoundedCornerShape(6.dp))
            .clickable(onClick = onSwitchHero),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.SwapHoriz,
            contentDescription = "Switch Hero",
            tint = EmberGold,
            modifier = Modifier.size(20.dp),
          )
        }

        HeroMiniCard(
          profile = hud.derrexProfile,
          mood = if (hud.activeHero == ProtagonistId.DERREX) hud.activeMood else hud.partnerMood,
          isActive = hud.activeHero == ProtagonistId.DERREX,
          companionBadge = hud.companionRecruited && hud.activeHero == ProtagonistId.DERREX,
          stanceLabel = if (hud.activeHero != ProtagonistId.DERREX) hud.partnerStance.label else null,
          uiScale = uiScale,
          onClick = {
            if (hud.activeHero == ProtagonistId.DERREX) onOpenModal(ActiveModal.CHARACTER_SELECT)
            else onSwitchHero()
          },
        )
      }

      // Secondary Vitals (STM, FD, EXP) + Gold + Couple Bond Badge
      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier
            .widthIn(max = (240 * uiScale).dp)
            .clip(RoundedCornerShape(5.dp))
            .background(ObsidianNight.copy(alpha = 0.84f))
            .border(1.dp, PanelBorderLight, RoundedCornerShape(5.dp))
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
            .clip(RoundedCornerShape(5.dp))
            .background(ObsidianNight.copy(alpha = 0.88f))
            .border(1.dp, RoseCouple, RoundedCornerShape(5.dp))
            .clickable { onOpenModal(ActiveModal.COUPLE_BOND) }
            .padding(horizontal = 7.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Default.Favorite, contentDescription = "Couple Bond", tint = RoseCouple, modifier = Modifier.size(13.dp))
          Spacer(Modifier.width(3.dp))
          Text("Lv.${hud.coupleBondLevel} (${hud.coupleProgressPct}%)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB2CC))
        }
      }

      // MID-LEFT: Live Quest Tracker with Distance Indicator
      if (hud.activeQuests.isNotEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(min = (185 * uiScale).dp, max = (242 * uiScale).dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.80f))
            .border(1.dp, PanelBorderGold.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .clickable { onOpenModal(ActiveModal.QUESTS) }
            .padding(horizontal = 8.dp, vertical = 5.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          hud.activeQuests.take(2).forEachIndexed { idx, prog ->
            val q = GameRegistry.quests[prog.questId] ?: return@forEachIndexed
            val tagColor = if (q.isMainQuest) EmberGold else RunicCyan
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${if (q.isMainQuest) "◆" else "◇"} ${q.title}",
                style = MaterialTheme.typography.labelSmall,
                color = tagColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (idx == 0 && hud.objectiveDistanceMeters != null) {
                Text(
                  text = "${hud.objectiveDistanceMeters}m",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = EmeraldStamina,
                )
              }
            }
            Text(
              text = "  ${q.objective.description} (${prog.progress}/${q.objective.requiredCount})",
              style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
              color = ParchmentText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // TOP-CENTER: Discovery / Achievement / Quest Toast Banner
    AnimatedVisibility(
      visible = hud.statusBanner != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
    ) {
      hud.statusBanner?.let { msg ->
        Box(
          modifier = Modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.90f))
            .border(1.5.dp, EmberGold, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
          Text(msg, style = MaterialTheme.typography.bodyMedium, color = ParchmentText, maxLines = 2)
        }
      }
    }

    // TOP-RIGHT: Minimap + Clock/Weather/Biome Card + Quick Menu Bar
    Column(
      modifier = Modifier.align(Alignment.TopEnd),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight.copy(alpha = 0.86f))
            .border(1.5.dp, PanelBorderLight, RoundedCornerShape(6.dp))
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
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight)
            .border(1.5.dp, PanelBorderGold, RoundedCornerShape(6.dp))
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
      onMove = onJoystickMove,
      modifier = Modifier.align(Alignment.BottomStart).padding(2.dp),
    )

    // BOTTOM-CENTER: 6-Slot Hotbar
    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .clip(RoundedCornerShape(6.dp))
        .background(ObsidianNight.copy(alpha = 0.90f))
        .border(1.5.dp, PanelBorderGold, RoundedCornerShape(6.dp))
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
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) RunicCyan.copy(alpha = 0.26f) else DeepSlate)
            .border(
              if (selected) 2.dp else 1.dp,
              if (selected) EmberGold else (def?.rarity?.color?.copy(alpha = 0.6f) ?: PanelBorderLight),
              RoundedCornerShape(4.dp),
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

    // BOTTOM-RIGHT: Context Interact + Ride/Exit + Sprint/Jump + Bag + Dodge/Nova/Synergy/ATK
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
              .background(if (hud.mountedVehicle != null) Color(0xCCFF7A2F) else ObsidianNight.copy(alpha = 0.90f))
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

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton(
            label = if (hud.sprinting) "RUN*" else "RUN",
            color = if (hud.sprinting) EmberGold else PanelBorderLight,
            sizeDp = (40 * uiScale).toInt(),
            tag = "sprint_button",
            onClick = onToggleSprint,
          )
          CircleIconActionButton(
            icon = Icons.Default.Backpack,
            desc = "Inventory",
            color = EmberGold,
            sizeDp = (44 * uiScale).toInt(),
            tag = "hud_inventory_btn",
            onClick = { onOpenModal(ActiveModal.INVENTORY) },
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton("JUMP", RunicCyan, (40 * uiScale).toInt(), "jump_button", onJump)
          CircleActionButton(
            label = if (hud.dodgeCooldown > 0.1f) "${(hud.dodgeCooldown * 10).toInt()}" else "DODGE",
            color = if (hud.dodgeCooldown > 0.1f) PanelBorderLight else EmeraldStamina,
            sizeDp = (46 * uiScale).toInt(),
            tag = "dodge_button",
            onClick = onDodge,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          CircleActionButton(
            label = if (hud.synergyCooldown > 0f) "${hud.synergyCooldown.toInt()}s" else "DUO",
            color = if (hud.synergyCooldown > 0f) PanelBorderLight else RoseCouple,
            sizeDp = (42 * uiScale).toInt(),
            tag = "synergy_button",
            onClick = onCoupleSynergy,
          )
          CircleActionButton(
            label = if (hud.specialCooldown > 0f) "${hud.specialCooldown.toInt()}s" else "NOVA",
            color = if (hud.specialCooldown > 0f) PanelBorderLight else VioletMagic,
            sizeDp = (46 * uiScale).toInt(),
            tag = "special_button",
            onClick = onSpecial,
          )
        }
        CircleActionButton("ATK", CrimsonHealth, (62 * uiScale).toInt(), "attack_button", onAttack)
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
  onClick: () -> Unit,
) {
  val accent = profile.heroId.accentColor
  Row(
    modifier = Modifier
      .widthIn(min = (142 * uiScale).dp, max = (172 * uiScale).dp)
      .testTag("hero_card_${profile.heroId.name.lowercase()}")
      .clip(RoundedCornerShape(6.dp))
      .background(ObsidianNight.copy(alpha = if (isActive) 0.92f else 0.74f))
      .border(if (isActive) 2.dp else 1.dp, if (isActive) accent else PanelBorderLight.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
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
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .testTag(tag)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.88f))
      .border(2.5.dp, color, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ParchmentText)
  }
}

@Composable
private fun CircleIconActionButton(
  icon: ImageVector,
  desc: String,
  color: Color,
  sizeDp: Int,
  tag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .testTag(tag)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.88f))
      .border(2.dp, color, CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = desc, tint = color, modifier = Modifier.size(19.dp))
  }
}

@Composable
private fun VirtualJoystick(
  scale: Float,
  onMove: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val baseSize = (100 * scale).dp
  var knobOffset by remember { mutableStateOf(Offset.Zero) }

  Box(
    modifier = modifier
      .size(baseSize)
      .clip(CircleShape)
      .background(ObsidianNight.copy(alpha = 0.60f))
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
