package com.example.game.ai

import com.example.game.model.*

data class NpcDialogueContext(
  val trust: Int,
  val activeQuestIds: Set<String>,
  val completedQuestIds: Set<String>,
  val companionRecruited: Boolean,
  val hour: Int,
  val guardiansDefeated: Int,
  val itemCounts: Map<String, Int>,
  val activeHero: ProtagonistId = ProtagonistId.NANAY,
  val coupleBondLevel: Int = 1,
)

object NpcDialogueBank {

  fun buildDialogue(npcId: String, ctx: NpcDialogueContext): DialogueNode {
    return when (npcId) {
      "npc_elder" -> buildElderDialogue(ctx)
      "npc_merchant", "npc_royal_merchant" -> buildMerchantDialogue(ctx, npcId == "npc_royal_merchant")
      "npc_blacksmith" -> buildBlacksmithDialogue(ctx)
      "npc_farmer" -> buildFarmerDialogue(ctx)
      "npc_guard" -> buildGuardDialogue(ctx)
      "npc_companion" -> buildCompanionDialogue(ctx)
      "npc_king" -> buildKingDialogue(ctx)
      "npc_mechanic" -> buildMechanicDialogue(ctx)
      "npc_traveler" -> buildTravelerDialogue(ctx)
      else -> DialogueNode(
        id = "generic",
        speaker = "Traveler",
        text = "May the runes of Elarion guide you and your partner.",
        options = listOf(DialogueOption("Farewell")),
      )
    }
  }

  fun buildCoupleDialogue(
    activeHero: ProtagonistId,
    partnerHero: ProtagonistId,
    biome: Biome,
    hour: Int,
    bondLevel: Int,
    trust: Int,
    affection: Int,
  ): DialogueNode {
    val line = when {
      hour >= 20 || hour < 5 -> "${partnerHero.displayName}: \"The night sky over ${biome.displayName} feels peaceful when we stay close. Watch my back out here, okay?\""
      biome == Biome.ROYAL_CAPITAL -> "${partnerHero.displayName}: \"Look at the Royal Citadel! Maybe one day we'll save up enough to buy that Villa overlooking the square.\""
      biome == Biome.DRAGONS_PEAK -> "${partnerHero.displayName}: \"Feel that volcanic heat? Stick together and keep our synergy ready if an Ember Drake ambushes us!\""
      biome == Biome.LOST_COAST -> "${partnerHero.displayName}: \"Standing by the Lost Coast breeze reminds me how far we've come since we washed ashore.\""
      bondLevel >= 4 -> "${partnerHero.displayName}: \"Bond Level $bondLevel! Whatever awaits in Elarion, we face it side-by-side.\""
      else -> "${partnerHero.displayName}: \"Ready for anything with you, ${activeHero.displayName}. Trust $trust • Affection $affection.\""
    }
    return DialogueNode(
      id = "couple_chat",
      speaker = "${partnerHero.displayName} (${partnerHero.title})",
      text = line,
      options = listOf(
        DialogueOption("Hold hands & reassure (+Trust, +Affection)", trustDelta = 1, actionTag = "couple_reassure"),
        DialogueOption("Plan combat synergy tactics (+Cooperation)", actionTag = "couple_tactics"),
        DialogueOption("Take a couple memory photo here!", actionTag = "couple_photo"),
        DialogueOption("Switch control to ${partnerHero.displayName}", actionTag = "switch_hero"),
        DialogueOption("Keep exploring together"),
      ),
    )
  }

  fun buildAltarDialogue(guardiansDefeated: Int, trustSum: Int, coupleBondLevel: Int = 1): DialogueNode {
    val canUnite = trustSum >= 12 || coupleBondLevel >= 4
    val options = mutableListOf(
      DialogueOption("Restore the Ancient Seal (Peaceful Preservation)", actionTag = "ending:RESTORE_SEAL"),
      DialogueOption("Absorb the Astral Rift (Arcane Ascension)", actionTag = "ending:EMBRACE_RIFT"),
    )
    if (canUnite) {
      options.add(
        DialogueOption("Twin Hearts of Elarion (True Couple & World Ending)", actionTag = "ending:UNITE_ISLAND")
      )
    }
    options.add(DialogueOption("Step back for now"))

    val desc = if (guardiansDefeated < 3) {
      "The Heart of Elarion hums with fractured power. $guardiansDefeated Guardians have fallen, and your shared bond resonates at Level $coupleBondLevel."
    } else {
      "The Heart of Elarion blazes with twin cyan and amber light for Nanay & DerreX. Choose the fate of Elarion together."
    }
    return DialogueNode(
      id = "final_altar",
      speaker = "Heart of Elarion",
      text = desc,
      options = options,
    )
  }

  private fun buildKingDialogue(ctx: NpcDialogueContext): DialogueNode {
    val options = mutableListOf<DialogueOption>()
    if (!ctx.activeQuestIds.contains("sq_royal_audience") && !ctx.completedQuestIds.contains("sq_royal_audience")) {
      options.add(DialogueOption("Accept Royal Citadel Charter", trustDelta = 2, actionTag = "accept_quest:sq_royal_audience"))
    }
    if (!ctx.activeQuestIds.contains("sq_dragon_ignis") && !ctx.completedQuestIds.contains("sq_dragon_ignis")) {
      options.add(DialogueOption("Volunteer for Dragon's Peak Expedition", trustDelta = 2, actionTag = "accept_quest:sq_dragon_ignis"))
    }
    options.add(DialogueOption("Inspect Royal Property & Housing", actionTag = "open_property"))
    options.add(DialogueOption("Your Majesty"))
    return DialogueNode(
      id = "king_root",
      speaker = "King Aldric of Royal Capital",
      text = "Welcome to Royal Capital, ${ctx.activeHero.displayName}! The courage of you and your partner shines across all nine realms.",
      options = options,
    )
  }

  private fun buildMechanicDialogue(ctx: NpcDialogueContext): DialogueNode {
    return DialogueNode(
      id = "mechanic_root",
      speaker = "Vance (Royal Garage & Harbor)",
      text = "Need wheels for Elarion's highways or a vessel for Lost Coast seas? Both Nanay and DerreX can ride together!",
      options = listOf(
        DialogueOption("Open Garage, Stables & Shipyard", actionTag = "open_garage"),
        DialogueOption("Catch you later"),
      ),
    )
  }

  private fun buildTravelerDialogue(ctx: NpcDialogueContext): DialogueNode {
    return DialogueNode(
      id = "traveler_root",
      speaker = "Bard Celine",
      text = "Songs of Nanay and DerreX already echo from Lost Coast to Dragon's Peak! Bond Level ${ctx.coupleBondLevel} suits you both well.",
      options = listOf(
        DialogueOption("Share travel stories (+Couple Bond)", trustDelta = 1, actionTag = "couple_reassure"),
        DialogueOption("Safe travels"),
      ),
    )
  }

  private fun buildElderDialogue(ctx: NpcDialogueContext): DialogueNode {
    val greeting = if (ctx.hour in 20..23 || ctx.hour in 0..5) {
      "The night lantern burns low, ${ctx.activeHero.displayName}. Elarion's ruins whisper louder after dusk."
    } else {
      "Welcome back to Elderwood Square. Your trust with us stands at ${ctx.trust}."
    }

    val options = mutableListOf<DialogueOption>()
    if (!ctx.completedQuestIds.contains("mq_3_mystery") && !ctx.activeQuestIds.contains("mq_3_mystery")) {
      options.add(DialogueOption("Ask about the vanished civilization", trustDelta = 2, actionTag = "accept_quest:mq_3_mystery"))
    }
    options.add(DialogueOption("Ask for advice on the Guardians", trustDelta = 1, actionTag = "lore_tip"))
    options.add(DialogueOption("Rest at Elderwood Hearth (Restore HP & Hunger)", actionTag = "rest_free"))
    options.add(DialogueOption("Leave"))

    return DialogueNode(
      id = "elder_root",
      speaker = "Elder Rowan",
      text = "$greeting Ancient seals across the nine realms still keep the Shadowlands bound.",
      options = options,
    )
  }

  private fun buildMerchantDialogue(ctx: NpcDialogueContext, isRoyal: Boolean): DialogueNode {
    val options = mutableListOf(
      DialogueOption("Open Merchant Stall (Buy / Sell)", actionTag = "open_shop"),
    )
    if (!ctx.activeQuestIds.contains("sq_mira_locket") && !ctx.completedQuestIds.contains("sq_mira_locket")) {
      options.add(DialogueOption("Help Mira find her lost silver locket", trustDelta = 1, actionTag = "accept_quest:sq_mira_locket"))
    }
    if (!ctx.activeQuestIds.contains("sq_golden_koi") && !ctx.completedQuestIds.contains("sq_golden_koi")) {
      options.add(DialogueOption("Ask about rare fish in Elarion", trustDelta = 1, actionTag = "accept_quest:sq_golden_koi"))
    }
    options.add(DialogueOption("Maybe later"))

    val discountNote = if (ctx.trust >= 5) " (Friend discount active!)" else ""
    return DialogueNode(
      id = "merchant_root",
      speaker = if (isRoyal) "Guildmaster Lyra" else "Merchant Mira",
      text = "Fresh potions, couple bouquets, seeds, and gear right from the trade guild!$discountNote",
      options = options,
    )
  }

  private fun buildBlacksmithDialogue(ctx: NpcDialogueContext): DialogueNode {
    val options = mutableListOf(
      DialogueOption("Use Anvil & Crafting Forge", actionTag = "open_craft"),
    )
    if (!ctx.activeQuestIds.contains("sq_garrick_iron") && !ctx.completedQuestIds.contains("sq_garrick_iron")) {
      options.add(DialogueOption("Offer to mine Iron Ore for Garrick", trustDelta = 1, actionTag = "accept_quest:sq_garrick_iron"))
    }
    if (!ctx.activeQuestIds.contains("sq_frost_pelts") && !ctx.completedQuestIds.contains("sq_frost_pelts")) {
      options.add(DialogueOption("Ask about Frostpeak armor blueprints", trustDelta = 1, actionTag = "accept_quest:sq_frost_pelts"))
    }
    if (ctx.trust >= 3) {
      options.add(DialogueOption("Learn Accessory Blueprints (Wind Charm & Prism Ring)", actionTag = "unlock_recipes"))
    }
    options.add(DialogueOption("Catch you later"))
    return DialogueNode(
      id = "smith_root",
      speaker = "Blacksmith Garrick",
      text = "Steel remembers the hand that tempers it. Bring me ore or ember cores and I'll forge blades worthy of Nanay and DerreX.",
      options = options,
    )
  }

  private fun buildFarmerDialogue(ctx: NpcDialogueContext): DialogueNode {
    val options = mutableListOf<DialogueOption>()
    if (!ctx.activeQuestIds.contains("sq_talia_harvest") && !ctx.completedQuestIds.contains("sq_talia_harvest")) {
      options.add(DialogueOption("Ask how to farm on your Homestead plot", trustDelta = 1, actionTag = "accept_quest:sq_talia_harvest"))
    }
    options.add(DialogueOption("Claim starter Wheat Seeds (Free gift)", trustDelta = 1, actionTag = "gift_seeds"))
    options.add(DialogueOption("Goodbye"))
    return DialogueNode(
      id = "farmer_root",
      speaker = "Farmer Talia",
      text = "Your Homestead meadow lies just south-west of Elderwood! Use a Hoe to till soil, plant seeds, and water them daily.",
      options = options,
    )
  }

  private fun buildGuardDialogue(ctx: NpcDialogueContext): DialogueNode {
    val options = mutableListOf<DialogueOption>()
    if (!ctx.activeQuestIds.contains("sq_thorne_slimes") && !ctx.completedQuestIds.contains("sq_thorne_slimes")) {
      options.add(DialogueOption("Volunteer for perimeter slime watch", trustDelta = 1, actionTag = "accept_quest:sq_thorne_slimes"))
    }
    options.add(DialogueOption("Train stance (+20 EXP once per day)", trustDelta = 1, actionTag = "guard_spar"))
    options.add(DialogueOption("Stay sharp"))
    return DialogueNode(
      id = "guard_root",
      speaker = "Captain Thorne",
      text = "I patrol Elderwood's roads day and night. Stay sharp near Dragon's Peak and the Shadowlands!",
      options = options,
    )
  }

  private fun buildCompanionDialogue(ctx: NpcDialogueContext): DialogueNode {
    val options = mutableListOf<DialogueOption>()
    if (!ctx.companionRecruited) {
      options.add(DialogueOption("Call Fenrir (Husky) to travel with you both", trustDelta = 2, actionTag = "toggle_companion"))
    } else {
      options.add(DialogueOption("Have Fenrir guard your Homestead for now", actionTag = "toggle_companion"))
    }
    options.add(DialogueOption("Pet Fenrir (+Trust)", trustDelta = 1, actionTag = "companion_heal"))
    options.add(DialogueOption("Good boy!"))
    return DialogueNode(
      id = "companion_root",
      speaker = "Fenrir (Loyal Husky)",
      text = "*Woof!* Fenrir wags his tail beside ${ctx.activeHero.displayName}, ready to scout and protect you both.",
      options = options,
    )
  }
}
