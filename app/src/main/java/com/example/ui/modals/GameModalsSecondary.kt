package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.engine.ActiveModal
import com.example.game.engine.GameEngine
import com.example.game.engine.HudUiState
import com.example.game.model.*
import com.example.game.world.PixelArtAtlas
import com.example.ui.components.*
import com.example.ui.screens.SettingsDialog
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun DialogueModal(hud: HudUiState, engine: GameEngine) {
  val node = hud.activeDialogue ?: return
  var revealedChars by remember(node.id, node.text) { mutableIntStateOf(0) }

  LaunchedEffect(node.id, node.text) {
    revealedChars = 0
    while (revealedChars < node.text.length) {
      delay(14)
      revealedChars = (revealedChars + 2).coerceAtMost(node.text.length)
    }
  }

  val speakerLower = node.speaker.lowercase()
  val speakerHero = when {
    "nanay" in speakerLower -> ProtagonistId.NANAY
    "derrex" in speakerLower -> ProtagonistId.DERREX
    else -> null
  }
  val isFenrir = "fenrir" in speakerLower

  PixelWindow(
    modifier = Modifier
      .widthIn(max = 650.dp)
      .fillMaxWidth()
      .heightIn(max = 365.dp)
      .verticalScroll(rememberScrollState()),
    borderColor = speakerHero?.accentColor ?: EmberGold,
  ) {
    ModalHeader(node.speaker, "Couple Bond Lv.${hud.coupleBondLevel} • Tap text to reveal faster", onClose = { engine.closeModal() })
    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { revealedChars = node.text.length },
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      // Dynamic Mood Portrait Showcase
      when {
        speakerHero != null -> {
          PixelPortraitFrame(
            hero = speakerHero,
            mood = if (speakerHero == hud.activeHero) hud.activeMood else hud.partnerMood,
            size = 64.dp,
          )
        }
        isFenrir -> {
          val bmp = remember { PixelArtAtlas.getCompanionPortrait() }
          Canvas(
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(ObsidianNight)
              .border(1.5.dp, RunicCyan, RoundedCornerShape(6.dp))
          ) {
            drawImage(bmp, IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
          }
        }
        else -> {
          // Active Protagonist mood portrait + Role icon
          val npcRole = when {
            "elder" in speakerLower -> NpcRole.ELDER
            "smith" in speakerLower || "forger" in speakerLower -> NpcRole.BLACKSMITH
            "king" in speakerLower || "regent" in speakerLower -> NpcRole.KING
            "farmer" in speakerLower -> NpcRole.FARMER
            "merchant" in speakerLower || "mira" in speakerLower -> NpcRole.MERCHANT
            "mechanic" in speakerLower || "garage" in speakerLower -> NpcRole.MECHANIC
            else -> NpcRole.ELDER
          }
          val npcBmp = remember(npcRole) { PixelArtAtlas.getNpc(npcRole) }
          Canvas(
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(ObsidianNight)
              .border(1.5.dp, EmberGold, RoundedCornerShape(6.dp))
          ) {
            drawImage(npcBmp, IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
          }
        }
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(6.dp))
          .background(DeepSlate)
          .border(1.dp, PanelBorderLight.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
          .padding(10.dp),
      ) {
        Text(
          text = node.text.take(revealedChars),
          style = MaterialTheme.typography.bodyLarge,
          color = ParchmentText,
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      node.options.forEach { opt ->
        PixelActionButton(
          text = opt.label,
          onClick = { engine.chooseDialogueOption(opt) },
          accentColor = if (opt.actionTag != null) RunicCyan else PanelBorderLight,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
fun ShopModal(hud: HudUiState, engine: GameEngine) {
  var tab by remember { mutableStateOf(0) } // 0=Buy, 1=Sell
  PixelWindow(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = 355.dp), borderColor = EmberGold) {
    ModalHeader("MIRA'S HARBOR STALL", "Your Gold: ${hud.gold} G", onClose = { engine.closeModal() })
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton("BUY", onClick = { tab = 0 }, accentColor = if (tab == 0) EmberGold else PanelBorderLight, modifier = Modifier.weight(1f))
      PixelActionButton("SELL", onClick = { tab = 1 }, accentColor = if (tab == 1) EmberGold else PanelBorderLight, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      if (tab == 0) {
        items(GameRegistry.merchantStock) { (id, price) ->
          val def = GameRegistry.items[id] ?: return@items
          ItemChipRow(
            item = def,
            quantity = 1,
            badgeText = "$price G",
            actionLabel = "BUY",
            onAction = { engine.buyItem(id, price) },
          )
        }
      } else {
        val sellable = hud.inventory.filter { (GameRegistry.items[it.itemId]?.valueGold ?: 0) > 0 }
        items(sellable, key = { it.itemId }) { slot ->
          val def = GameRegistry.items[slot.itemId] ?: return@items
          ItemChipRow(
            item = def,
            quantity = slot.quantity,
            badgeText = "+${def.valueGold} G",
            actionLabel = "SELL",
            onAction = { engine.sellItem(def.id) },
          )
        }
      }
    }
  }
}

@Composable
fun StorageModal(hud: HudUiState, engine: GameEngine) {
  PixelWindow(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth().heightIn(max = 355.dp), borderColor = PanelBorderGold) {
    ModalHeader("HOMESTEAD STORAGE CHEST", "Store extra gear & materials safely", onClose = { engine.closeModal() })
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Column(modifier = Modifier.weight(1f)) {
        Text("IN CHEST (${hud.storage.size})", style = MaterialTheme.typography.labelSmall, color = RunicCyan)
        Spacer(Modifier.height(4.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(hud.storage, key = { "s_${it.itemId}" }) { slot ->
            val def = GameRegistry.items[slot.itemId] ?: return@items
            ItemChipRow(def, slot.quantity, actionLabel = "TAKE", onAction = { engine.withdrawFromStorage(def.id) })
          }
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text("IN PACK", style = MaterialTheme.typography.labelSmall, color = EmberGold)
        Spacer(Modifier.height(4.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(hud.inventory, key = { "i_${it.itemId}" }) { slot ->
            val def = GameRegistry.items[slot.itemId] ?: return@items
            ItemChipRow(def, slot.quantity, actionLabel = "STORE", onAction = { engine.depositToStorage(def.id) })
          }
        }
      }
    }
  }
}

@Composable
fun FishingModal(hud: HudUiState, engine: GameEngine) {
  val f = hud.fishingState
  PixelWindow(
    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(max = 320.dp),
    borderColor = RunicCyan,
  ) {
    ModalHeader("FISHING", "Tap REEL when the bobber enters the glowing zone!", onClose = { engine.closeModal() })
    Spacer(Modifier.height(12.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(34.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(ObsidianNight)
        .border(2.dp, PanelBorderLight, RoundedCornerShape(6.dp))
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.weight(f.targetStart.coerceAtLeast(0.01f)))
        Box(modifier = Modifier.weight((f.targetEnd - f.targetStart).coerceAtLeast(0.05f)).fillMaxHeight().background(RunicCyan.copy(alpha = 0.38f)))
        Spacer(Modifier.weight((1f - f.targetEnd).coerceAtLeast(0.01f)))
      }
      Row(modifier = Modifier.fillMaxSize()) {
        if (f.cursor > 0.01f) Spacer(Modifier.weight(f.cursor))
        Box(modifier = Modifier.width(8.dp).fillMaxHeight().background(EmberGold))
        if (1f - f.cursor > 0.01f) Spacer(Modifier.weight((1f - f.cursor).coerceAtLeast(0.01f)))
      }
    }
    Spacer(Modifier.height(14.dp))
    PixelActionButton("REEL IN!", onClick = { engine.reelFish() }, accentColor = RunicCyan, modifier = Modifier.fillMaxWidth())
  }
}

@Composable
fun CodexModal(hud: HudUiState, engine: GameEngine) {
  PixelWindow(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = 355.dp), borderColor = EmberGold) {
    ModalHeader(
      "ELARION CODEX & ACHIEVEMENTS",
      "Monsters: ${hud.monstersDefeated} • Fish: ${hud.fishCaught} • Guardians: ${hud.bossesDefeatedCount}/6",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(6.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(GameRegistry.achievements, key = { it.id }) { ach ->
        val unlocked = ach.id in hud.unlockedAchievements
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(DeepSlate)
            .border(1.5.dp, if (unlocked) EmberGold else PanelBorderLight.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) EmberGold else MutedStoneText)
            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
          }
          Text(if (unlocked) "UNLOCKED" else "LOCKED", style = MaterialTheme.typography.labelSmall, color = if (unlocked) EmeraldStamina else MutedStoneText)
        }
      }
    }
  }
}

@Composable
fun PauseSaveModal(
  hud: HudUiState,
  engine: GameEngine,
  settings: GameSettings,
  onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
  onSaveSlot: (Int) -> Unit,
  onExportBackup: () -> String,
  onReturnToMenu: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var copiedNote by remember { mutableStateOf(false) }
  var showSettings by remember { mutableStateOf(false) }

  PixelWindow(
    modifier = Modifier
      .widthIn(max = 600.dp)
      .fillMaxWidth()
      .heightIn(max = 375.dp)
      .verticalScroll(rememberScrollState()),
    borderColor = PanelBorderGold,
  ) {
    ModalHeader("PAUSE & ADVENTURE MENU", "Day ${hud.dayCount} • ${hud.activeHero.displayName} Lv.${hud.level} • ${hud.currentBiome.displayName}", onClose = { engine.closeModal() })
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
      DrxOfficialLogo(modifier = Modifier.height(54.dp).fillMaxWidth(0.5f), variant = LogoVariant.COMPACT, animateGlow = false)
    }
    Spacer(Modifier.height(6.dp))

    // Quick Menu Navigation Row
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton("INVENTORY", { engine.openModal(ActiveModal.INVENTORY) }, accentColor = EmberGold, modifier = Modifier.weight(1f))
      PixelActionButton("CHARACTER", { engine.openModal(ActiveModal.CHARACTER_SELECT) }, accentColor = RunicCyan, modifier = Modifier.weight(1f))
      PixelActionButton("WORLD MAP", { engine.openModal(ActiveModal.MAP) }, accentColor = RunicCyan, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton("QUESTS", { engine.openModal(ActiveModal.QUESTS) }, accentColor = PanelBorderLight, modifier = Modifier.weight(1f))
      PixelActionButton("COUPLE", { engine.openModal(ActiveModal.COUPLE_BOND) }, accentColor = RoseCouple, modifier = Modifier.weight(1f))
      PixelActionButton("SETTINGS", { showSettings = true }, accentColor = PanelBorderLight, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))

    // Save Slots & Backup
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      for (slot in 1..3) {
        PixelActionButton(
          text = "SAVE $slot",
          onClick = { onSaveSlot(slot) },
          accentColor = RunicCyan,
          modifier = Modifier.weight(1f),
        )
      }
      PixelActionButton(
        text = if (copiedNote) "COPIED!" else "BACKUP JSON",
        onClick = {
          val json = onExportBackup()
          clipboard.setText(AnnotatedString(json))
          copiedNote = true
        },
        accentColor = EmberGold,
        modifier = Modifier.weight(1.2f),
      )
    }
    Spacer(Modifier.height(8.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton("RESUME GAME", onClick = { engine.closeModal() }, accentColor = EmeraldStamina, modifier = Modifier.weight(1f))
      PixelActionButton("MAIN MENU", onClick = onReturnToMenu, accentColor = CrimsonHealth, modifier = Modifier.weight(1f))
    }
  }

  if (showSettings) {
    SettingsDialog(
      settings = settings,
      onUpdateSettings = onUpdateSettings,
      onDismiss = { showSettings = false },
    )
  }
}

@Composable
fun EndingEpilogueModal(hud: HudUiState, engine: GameEngine) {
  val ending = hud.chosenEnding ?: return
  PixelWindow(
    modifier = Modifier
      .widthIn(max = 600.dp)
      .fillMaxWidth()
      .heightIn(max = 355.dp)
      .verticalScroll(rememberScrollState()),
    borderColor = EmberGold,
  ) {
    ModalHeader("FINAL REVELATION", ending.title, onClose = { engine.closeModal() })
    Spacer(Modifier.height(8.dp))
    Text(ending.summary, style = MaterialTheme.typography.bodyLarge, color = ParchmentText)
    Spacer(Modifier.height(8.dp))
    Text(
      "Couple Bond Lv.${hud.coupleBondLevel} • ${hud.discoveredBiomes.size}/9 Biomes • ${hud.bossesDefeatedCount}/6 Guardians Defeated",
      style = MaterialTheme.typography.bodyMedium,
      color = RunicCyan,
    )
    Spacer(Modifier.height(12.dp))
    PixelActionButton("CONTINUE EXPLORING ELARION", onClick = { engine.closeModal() }, accentColor = EmberGold, modifier = Modifier.fillMaxWidth())
  }
}
