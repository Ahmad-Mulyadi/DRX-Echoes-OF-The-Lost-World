package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.engine.GameEngine
import com.example.game.engine.HudUiState
import com.example.game.model.*
import com.example.ui.components.ItemChipRow
import com.example.ui.components.PixelActionButton
import com.example.ui.components.PixelPortraitFrame
import com.example.ui.components.PixelStatBar
import com.example.ui.components.PixelWindow
import com.example.ui.theme.*

@Composable
fun CoupleBondModal(hud: HudUiState, engine: GameEngine) {
  var tab by remember { mutableStateOf(0) } // 0=Bond & Actions, 1=Gifts, 2=Memories & Milestones
  PixelWindow(
    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().heightIn(max = 365.dp),
    borderColor = Color(0xFFFF6E9E),
  ) {
    ModalHeader(
      title = "NANAY & DERREX • COUPLE BOND LV.${hud.coupleBondLevel}",
      subtitle = "Relationship Sync ${hud.coupleProgressPct}% • Twin Resonance Synergy Ready",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton("BOND & AI", { tab = 0 }, accentColor = if (tab == 0) Color(0xFFFF6E9E) else PanelBorderLight, modifier = Modifier.weight(1f))
      PixelActionButton("SEND GIFT", { tab = 1 }, accentColor = if (tab == 1) EmberGold else PanelBorderLight, modifier = Modifier.weight(1f))
      PixelActionButton("MEMORIES (${hud.coupleMemories.size})", { tab = 2 }, accentColor = if (tab == 2) RunicCyan else PanelBorderLight, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))

    when (tab) {
      0 -> {
        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(6.dp))
              .background(DeepSlate)
              .border(1.dp, RoseCouple.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelPortraitFrame(
              hero = ProtagonistId.NANAY,
              mood = if (hud.activeHero == ProtagonistId.NANAY) hud.activeMood else hud.partnerMood,
              size = 46.dp,
            )
            Text("♥", style = MaterialTheme.typography.headlineMedium, color = RoseCouple)
            PixelPortraitFrame(
              hero = ProtagonistId.DERREX,
              mood = if (hud.activeHero == ProtagonistId.DERREX) hud.activeMood else hud.partnerMood,
              size = 46.dp,
            )
            Spacer(Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
              PixelStatBar("TRUST", hud.coupleTrust, 100, RunicCyan, modifier = Modifier.weight(1f))
              PixelStatBar("AFFECTION", hud.coupleAffection, 100, RoseCouple, modifier = Modifier.weight(1f))
              PixelStatBar("COOP", hud.coupleCooperation, 100, EmberGold, modifier = Modifier.weight(1f))
            }
          }

          Text("PARTNER AI STANCE (${if (hud.activeHero == ProtagonistId.NANAY) "DerreX" else "Nanay"})", style = MaterialTheme.typography.labelSmall, color = EmberGold)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PartnerStance.entries.forEach { st ->
              PixelActionButton(
                text = st.label.uppercase(),
                onClick = { engine.changePartnerStance(st) },
                accentColor = if (hud.partnerStance == st) RunicCyan else PanelBorderLight,
                modifier = Modifier.weight(1f),
              )
            }
          }

          Text("COUPLE INTERACTIONS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF6E9E))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PixelActionButton("TALK TOGETHER", { engine.talkToPartner() }, accentColor = RunicCyan, modifier = Modifier.weight(1f))
            PixelActionButton("TAKE PHOTO", { engine.takeCouplePhoto() }, accentColor = EmberGold, modifier = Modifier.weight(1f))
            PixelActionButton("REST TOGETHER", { engine.restTogether() }, accentColor = EmeraldStamina, modifier = Modifier.weight(1f))
          }
          PixelActionButton(
            text = "SWITCH ACTIVE HERO (${hud.activeHero.displayName} ⇄ ${if (hud.activeHero == ProtagonistId.NANAY) "DerreX" else "Nanay"})",
            onClick = { engine.switchProtagonist() },
            accentColor = VioletMagic,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      1 -> {
        val gifts = hud.inventory.filter {
          val cat = GameRegistry.items[it.itemId]?.category
          cat == ItemCategory.GIFT || it.itemId == "moonberry" || it.itemId == "berries"
        }
        if (gifts.isEmpty()) {
          Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
              "No gifts in pack. Craft or buy a Sunblossom Bouquet or Twin Crystal Locket!",
              style = MaterialTheme.typography.bodyLarge,
              color = MutedStoneText,
            )
          }
        } else {
          LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(gifts, key = { it.itemId }) { slot ->
              val def = GameRegistry.items[slot.itemId] ?: return@items
              ItemChipRow(
                item = def,
                quantity = slot.quantity,
                badgeText = "+${def.affectionBonus} ♥",
                actionLabel = "GIFT",
                onAction = { engine.giveGiftToPartner(def.id) },
              )
            }
          }
        }
      }

      2 -> {
        LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            Text("COUPLE MILESTONES (${hud.unlockedMilestones.size}/${CoupleMilestone.entries.size})", style = MaterialTheme.typography.labelSmall, color = EmberGold)
          }
          items(CoupleMilestone.entries) { m ->
            val ok = m in hud.unlockedMilestones
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(DeepSlate)
                .border(1.dp, if (ok) EmberGold else PanelBorderLight.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                .padding(8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(m.title, style = MaterialTheme.typography.titleMedium, color = if (ok) EmberGold else MutedStoneText)
                Text(m.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
              }
              Text(if (ok) "UNLOCKED" else "LOCKED", style = MaterialTheme.typography.labelSmall, color = if (ok) EmeraldStamina else MutedStoneText)
            }
          }
          item {
            Spacer(Modifier.height(4.dp))
            Text("PHOTO MEMORIES", style = MaterialTheme.typography.labelSmall, color = RunicCyan)
          }
          items(hud.coupleMemories, key = { it.id }) { mem ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(DeepSlate)
                .border(1.dp, RunicCyan.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                .padding(8.dp),
            ) {
              Text("${mem.title} • ${mem.biomeName} (Day ${mem.day})", style = MaterialTheme.typography.titleMedium, color = RunicCyan)
              Text(mem.caption, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            }
          }
        }
      }
    }
  }
}

@Composable
fun GarageModal(hud: HudUiState, engine: GameEngine) {
  PixelWindow(
    modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth().heightIn(max = 365.dp),
    borderColor = RunicCyan,
  ) {
    ModalHeader(
      title = "ELARION GARAGE, STABLES & SHIPYARD",
      subtitle = "Gold: ${hud.gold} G • Vehicles carry both Nanay & DerreX",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      PixelActionButton(
        text = if (hud.mountedVehicle != null) "DISMOUNT (${hud.mountedVehicle.displayName})" else "RIDE SELECTED",
        onClick = {
          engine.closeModal()
          engine.toggleMountVehicle()
        },
        accentColor = EmeraldStamina,
        enabled = hud.activeVehicle != null,
        modifier = Modifier.weight(1.3f),
      )
      PixelActionButton(
        text = "REPAIR ALL (20G)",
        onClick = { engine.repairAllVehicles() },
        accentColor = EmberGold,
        enabled = hud.gold >= 20,
        modifier = Modifier.weight(1f),
      )
    }
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(VehicleKind.entries) { kind ->
        val owned = kind in hud.ownedVehicles
        val selected = hud.activeVehicle == kind
        val dur = hud.vehicleDurability[kind] ?: kind.maxDurability
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(DeepSlate)
            .border(1.5.dp, if (selected) EmberGold else PanelBorderLight, RoundedCornerShape(5.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "${kind.displayName} (${String.format("%.1fx", kind.speedMult)} Speed • ${if (kind.canCrossWater) "Water" else "Land"})",
              style = MaterialTheme.typography.titleMedium,
              color = if (owned) RunicCyan else EmberGold,
            )
            Text(kind.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            if (owned) {
              Text("Durability: $dur / ${kind.maxDurability}", style = MaterialTheme.typography.labelMedium, color = EmeraldStamina)
            }
          }
          Spacer(Modifier.width(8.dp))
          if (owned) {
            PixelActionButton(
              text = if (selected) "SELECTED" else "SELECT",
              onClick = { engine.selectVehicle(kind) },
              accentColor = if (selected) EmberGold else RunicCyan,
              enabled = !selected,
            )
          } else {
            PixelActionButton(
              text = "BUY ${kind.priceGold}G",
              onClick = { engine.buyVehicle(kind) },
              accentColor = EmberGold,
              enabled = hud.gold >= kind.priceGold,
            )
          }
        }
      }
    }
  }
}

@Composable
fun PropertyModal(hud: HudUiState, engine: GameEngine) {
  PixelWindow(
    modifier = Modifier.widthIn(max = 650.dp).fillMaxWidth().heightIn(max = 355.dp),
    borderColor = EmberGold,
  ) {
    ModalHeader(
      title = "PROPERTIES & COUPLE HOMES",
      subtitle = "Gold: ${hud.gold} G • Active Home: ${hud.activeHome.displayName}",
      onClose = { engine.closeModal() },
    )
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(PropertyId.entries) { prop ->
        val owned = prop in hud.ownedProperties
        val tier = if (prop == PropertyId.ELDERWOOD_HOMESTEAD) hud.homesteadTier else hud.royalVillaTier
        val isPrimary = hud.activeHome == prop
        val upgradeCost = prop.upgradePriceGold * tier.coerceAtLeast(1)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(DeepSlate)
            .border(1.5.dp, if (isPrimary) EmberGold else PanelBorderLight, RoundedCornerShape(6.dp))
            .padding(10.dp),
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${prop.displayName} (${prop.locationName})", style = MaterialTheme.typography.titleMedium, color = EmberGold)
              Text(
                if (owned) "Owned • Tier $tier/3 • Rest & Storage Ready" else "Unowned Luxury Estate • Purchase for ${prop.buyPriceGold} G",
                style = MaterialTheme.typography.bodyMedium,
                color = if (owned) EmeraldStamina else ParchmentText,
              )
            }
            if (isPrimary) {
              Text("PRIMARY HOME", style = MaterialTheme.typography.labelSmall, color = RunicCyan)
            }
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (!owned) {
              PixelActionButton(
                text = "BUY (${prop.buyPriceGold}G)",
                onClick = { engine.buyProperty(prop) },
                accentColor = EmberGold,
                enabled = hud.gold >= prop.buyPriceGold,
                modifier = Modifier.weight(1f),
              )
            } else {
              PixelActionButton(
                text = if (tier >= 3) "MAX TIER" else "UPGRADE (${upgradeCost}G)",
                onClick = { engine.upgradeProperty(prop) },
                accentColor = VioletMagic,
                enabled = tier < 3 && hud.gold >= upgradeCost,
                modifier = Modifier.weight(1f),
              )
              PixelActionButton(
                text = "SET HOME",
                onClick = { engine.setPrimaryHome(prop) },
                accentColor = RunicCyan,
                enabled = !isPrimary,
                modifier = Modifier.weight(1f),
              )
              PixelActionButton(
                text = "VISIT HOME",
                onClick = { engine.warpToProperty(prop) },
                accentColor = EmeraldStamina,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}
