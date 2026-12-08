package com.example.game.ai

import com.example.game.model.*
import kotlin.math.hypot
import kotlin.math.sign

data class NpcEntity(
  val id: String,
  val name: String,
  val role: NpcRole,
  var x: Float,
  var y: Float,
  val homeX: Float,
  val homeY: Float,
  val workX: Float,
  val workY: Float,
  var aiState: NpcAiState = NpcAiState.IDLE,
  var trust: Int = 1,
  var actionCooldown: Float = 0f,
  var healCooldown: Float = 0f,
  var patrolIndex: Int = 0,
)

data class EnemyEntity(
  val id: String,
  val kind: EnemyKind,
  var x: Float,
  var y: Float,
  val spawnX: Float,
  val spawnY: Float,
  var hp: Int,
  var maxHp: Int,
  var attackCooldown: Float = 0f,
  var specialCooldown: Float = 3.5f,
  var telegraphTimer: Float = 0f,
  var hitFlash: Float = 0f,
  var wanderDx: Float = 0f,
  var wanderDy: Float = 0f,
  var wanderTimer: Float = 0f,
)

data class Projectile(
  val id: String,
  val fromPlayer: Boolean,
  var x: Float,
  var y: Float,
  val vx: Float,
  val vy: Float,
  val damage: Int,
  var life: Float,
  val colorHex: Long,
)

data class FloatingText(
  val id: String,
  var x: Float,
  var y: Float,
  val text: String,
  val colorHex: Long,
  var life: Float = 0.9f,
)

data class WorldDrop(
  val id: String,
  val itemId: String,
  val quantity: Int,
  val x: Float,
  val y: Float,
)

object NpcAndEnemyBrain {

  fun createVillageNpcs(): List<NpcEntity> = listOf(
    // Elderwood Village NPCs (around 62, 128)
    NpcEntity("npc_elder", "Elder Rowan", NpcRole.ELDER, 61.5f, 125.5f, 57.5f, 123.5f, 61.5f, 125.5f, trust = 2),
    NpcEntity("npc_merchant", "Mira", NpcRole.MERCHANT, 58.5f, 130.5f, 57.5f, 133.5f, 58.5f, 130.0f, trust = 1),
    NpcEntity("npc_blacksmith", "Garrick", NpcRole.BLACKSMITH, 67.0f, 125.5f, 68.5f, 124.0f, 67.0f, 125.5f, trust = 1),
    NpcEntity("npc_farmer", "Talia", NpcRole.FARMER, 53.5f, 135.0f, 55.5f, 132.5f, 52.5f, 137.5f, trust = 1),
    NpcEntity("npc_guard", "Cpt. Thorne", NpcRole.GUARD, 65.0f, 130.5f, 64.0f, 128.0f, 68.0f, 130.5f, trust = 1),
    NpcEntity("npc_companion", "Fenrir", NpcRole.COMPANION, 61.0f, 198.5f, 47.0f, 142.0f, 61.0f, 198.5f, trust = 3),

    // Royal Capital NPCs (around 128, 128)
    NpcEntity("npc_king", "King Aldric", NpcRole.KING, 128.0f, 121.0f, 128.0f, 119.5f, 128.0f, 121.0f, trust = 2),
    NpcEntity("npc_mechanic", "Vance (Garage)", NpcRole.MECHANIC, 137.0f, 128.5f, 138.0f, 127.0f, 137.0f, 128.5f, trust = 1),
    NpcEntity("npc_royal_merchant", "Guildmaster Lyra", NpcRole.MERCHANT, 123.5f, 130.5f, 122.0f, 132.0f, 123.5f, 130.5f, trust = 2),
    NpcEntity("npc_traveler", "Bard Celine", NpcRole.TRAVELER, 131.5f, 134.0f, 129.0f, 135.5f, 131.5f, 134.0f, trust = 2),
  )

  /**
   * Behavior Tree AI for the inactive Partner Protagonist (Nanay or DerreX).
   */
  fun updatePartnerProtagonist(
    partnerId: ProtagonistId,
    stance: PartnerStance,
    partnerX: Float,
    partnerY: Float,
    partnerHp: Int,
    partnerMaxHp: Int,
    activeX: Float,
    activeY: Float,
    activeHp: Int,
    activeMaxHp: Int,
    bondLevel: Int,
    actionCooldown: Float,
    healCooldown: Float,
    dt: Float,
    enemies: List<EnemyEntity>,
    drops: MutableList<WorldDrop>,
    canWalk: (Float, Float) -> Boolean,
    onMove: (Float, Float, Int, Int) -> Unit, // newX, newY, dir, stepFrame
    onMeleeStrike: (EnemyEntity, Int, String) -> Unit,
    onFireMagicBolt: (Float, Float, EnemyEntity, Int) -> Unit,
    onHealActive: (Int, String) -> Unit,
    onPickupDrop: (WorldDrop) -> Unit,
  ): Pair<Float, Float> { // updated actionCooldown, healCooldown
    var nextActionCd = (actionCooldown - dt).coerceAtLeast(0f)
    var nextHealCd = (healCooldown - dt).coerceAtLeast(0f)
    val distActive = hypot(activeX - partnerX, activeY - partnerY)

    // 1. Auto-teleport closer if separated across fast-travel or far obstacles (except STAY stance)
    if (stance != PartnerStance.STAY && distActive > 15f) {
      onMove(activeX - 1.3f, activeY + 0.6f, 0, 0)
      return nextActionCd to nextHealCd
    }

    // 2. Retreat & Self-care / Support Heal (Nanay prioritizes Healing Support!)
    if (stance != PartnerStance.STAY && activeHp < activeMaxHp * 0.48f && nextHealCd <= 0f && distActive < 6f) {
      val healAmt = if (partnerId == ProtagonistId.NANAY) 26 + bondLevel * 4 else 14 + bondLevel * 2
      nextHealCd = if (partnerId == ProtagonistId.NANAY) 11f else 18f
      onHealActive(healAmt, "${partnerId.displayName} supported you (+$healAmt HP)!")
    }

    // 3. Combat Engagement based on Stance & Hero Specialization
    if (stance != PartnerStance.STAY) {
      val searchRadius = if (stance == PartnerStance.ASSIST) 9.5f else 6.8f
      val nearestEnemy = enemies
        .filter { !it.kind.isPassive && it.hp > 0 && hypot(it.x - activeX, it.y - activeY) < searchRadius }
        .minByOrNull { hypot(it.x - partnerX, it.y - partnerY) }

      if (nearestEnemy != null) {
        val eDist = hypot(nearestEnemy.x - partnerX, nearestEnemy.y - partnerY)
        if (partnerId == ProtagonistId.NANAY) {
          // Nanay uses Ranged Magic Bolts & Quick Dodge kiting
          if (eDist > 4.8f) {
            stepToward(partnerX, partnerY, nearestEnemy.x, nearestEnemy.y, dt * 3.8f, canWalk, onMove)
          } else if (eDist < 1.8f && partnerHp < partnerMaxHp * 0.4f) {
            // Retreat step away from enemy
            val awayX = partnerX - (nearestEnemy.x - partnerX)
            val awayY = partnerY - (nearestEnemy.y - partnerY)
            stepToward(partnerX, partnerY, awayX, awayY, dt * 3.8f, canWalk, onMove)
          } else if (nextActionCd <= 0f) {
            nextActionCd = 0.72f
            onFireMagicBolt(partnerX, partnerY, nearestEnemy, 16 + bondLevel * 3)
          }
        } else {
          // DerreX charges in with Heavy Melee & Fire Strikes
          if (eDist > 1.45f) {
            stepToward(partnerX, partnerY, nearestEnemy.x, nearestEnemy.y, dt * 3.6f, canWalk, onMove)
          } else if (nextActionCd <= 0f) {
            nextActionCd = 0.78f
            onMeleeStrike(nearestEnemy, 20 + bondLevel * 4, "DerreX Flame")
          }
        }
        return nextActionCd to nextHealCd
      }
    }

    // 4. Loot Assistance when safe
    if (stance == PartnerStance.FOLLOW || stance == PartnerStance.ASSIST) {
      val nearDrop = drops.firstOrNull { hypot(it.x - partnerX, it.y - partnerY) < 4.5f }
      if (nearDrop != null) {
        val dDist = hypot(nearDrop.x - partnerX, nearDrop.y - partnerY)
        if (dDist > 0.75f) {
          stepToward(partnerX, partnerY, nearDrop.x, nearDrop.y, dt * 3.4f, canWalk, onMove)
        } else {
          drops.remove(nearDrop)
          onPickupDrop(nearDrop)
        }
        return nextActionCd to nextHealCd
      }
    }

    // 5. Follow side-by-side calmly without bumping into active protagonist
    if (stance != PartnerStance.STAY && distActive > 1.85f) {
      val targetX = activeX - 1.25f
      val targetY = activeY + 0.35f
      stepToward(partnerX, partnerY, targetX, targetY, dt * 3.9f, canWalk, onMove)
    }

    return nextActionCd to nextHealCd
  }

  private fun stepToward(
    curX: Float,
    curY: Float,
    tx: Float,
    ty: Float,
    step: Float,
    canWalk: (Float, Float) -> Boolean,
    onMove: (Float, Float, Int, Int) -> Unit,
  ) {
    val dx = tx - curX
    val dy = ty - curY
    val dist = hypot(dx, dy).coerceAtLeast(0.001f)
    var nx = curX
    var ny = curY
    val candX = curX + (dx / dist) * step
    val candY = curY + (dy / dist) * step
    if (canWalk(candX, curY)) nx = candX
    if (canWalk(nx, candY)) ny = candY
    if (nx == curX && ny == curY) {
      val slide = sign(dy) * step * 0.65f
      if (canWalk(curX + slide, curY)) nx = curX + slide
    }
    val dir = when {
      kotlin.math.abs(dx) > kotlin.math.abs(dy) -> if (dx < 0f) 2 else 3
      dy < 0f -> 1
      else -> 0
    }
    val frame = ((System.currentTimeMillis() / 160L) % 2L).toInt()
    onMove(nx, ny, dir, frame)
  }

  fun updateNpc(
    npc: NpcEntity,
    dt: Float,
    hour: Int,
    playerX: Float,
    playerY: Float,
    playerHp: Int,
    playerMaxHp: Int,
    companionRecruited: Boolean,
    inDungeon: Boolean,
    enemies: List<EnemyEntity>,
    drops: MutableList<WorldDrop>,
    canWalk: (Float, Float) -> Boolean,
    onAttackEnemy: (EnemyEntity, Int, String) -> Unit,
    onHealPlayer: (Int, String) -> Unit,
    onPickupDrop: (WorldDrop) -> Unit,
  ) {
    npc.actionCooldown = (npc.actionCooldown - dt).coerceAtLeast(0f)
    npc.healCooldown = (npc.healCooldown - dt).coerceAtLeast(0f)

    // Husky Companion Utility AI
    if (npc.id == "npc_companion" && companionRecruited) {
      val distPlayer = hypot(playerX - npc.x, playerY - npc.y)
      if (distPlayer > 14f) {
        npc.x = playerX + 1.2f
        npc.y = playerY + 0.5f
      }

      val nearestEnemy = enemies
        .filter { !it.kind.isPassive && it.hp > 0 && hypot(it.x - playerX, it.y - playerY) < 7.5f }
        .minByOrNull { hypot(it.x - npc.x, it.y - npc.y) }

      if (nearestEnemy != null) {
        npc.aiState = NpcAiState.ENGAGING_ENEMY
        val edist = hypot(nearestEnemy.x - npc.x, nearestEnemy.y - npc.y)
        if (edist > 1.35f) {
          moveToward(npc, nearestEnemy.x, nearestEnemy.y, dt * 3.3f, canWalk)
        } else if (npc.actionCooldown <= 0f) {
          npc.actionCooldown = 0.9f
          onAttackEnemy(nearestEnemy, 10 + npc.trust * 2, "Fenrir")
        }
        return
      }

      npc.aiState = NpcAiState.FOLLOWING_PLAYER
      if (distPlayer > 2.2f) {
        moveToward(npc, playerX + 1.15f, playerY - 0.7f, dt * 3.5f, canWalk)
      }
      return
    }

    if (inDungeon) return

    // Guard protects Elderwood Village & Royal Plaza
    if (npc.role == NpcRole.GUARD) {
      val threat = enemies
        .filter { !it.kind.isPassive && it.hp > 0 && hypot(it.x - npc.workX, it.y - npc.workY) < 9f }
        .minByOrNull { hypot(it.x - npc.x, it.y - npc.y) }
      if (threat != null) {
        npc.aiState = NpcAiState.ENGAGING_ENEMY
        val td = hypot(threat.x - npc.x, threat.y - npc.y)
        if (td > 1.2f) {
          moveToward(npc, threat.x, threat.y, dt * 2.5f, canWalk)
        } else if (npc.actionCooldown <= 0f) {
          npc.actionCooldown = 1.0f
          onAttackEnemy(threat, 14, "Thorne")
        }
        return
      }
    }

    val target: Pair<Float, Float> = when {
      hour >= 21 || hour < 6 -> {
        npc.aiState = NpcAiState.RETURNING_HOME
        npc.homeX to npc.homeY
      }
      hour in 18..20 -> {
        npc.aiState = NpcAiState.IDLE
        npc.workX + ((npc.id.hashCode() % 3) - 1) * 1.2f to npc.workY + 0.6f
      }
      npc.role == NpcRole.GUARD -> {
        npc.aiState = NpcAiState.PATROLLING
        val pts = listOf(58f to 126f, 68f to 126f, 68f to 132f, 58f to 132f)
        val p = pts[npc.patrolIndex % pts.size]
        if (hypot(p.first - npc.x, p.second - npc.y) < 0.5f) {
          npc.patrolIndex = (npc.patrolIndex + 1) % pts.size
        }
        p
      }
      else -> {
        npc.aiState = NpcAiState.WORKING
        npc.workX to npc.workY
      }
    }

    if (hypot(target.first - npc.x, target.second - npc.y) > 0.35f) {
      moveToward(npc, target.first, target.second, dt * 1.6f, canWalk)
    }
  }

  private fun moveToward(
    npc: NpcEntity,
    tx: Float,
    ty: Float,
    step: Float,
    canWalk: (Float, Float) -> Boolean,
  ) {
    val dx = tx - npc.x
    val dy = ty - npc.y
    val dist = hypot(dx, dy).coerceAtLeast(0.001f)
    val nx = npc.x + (dx / dist) * step
    val ny = npc.y + (dy / dist) * step
    if (canWalk(nx, npc.y)) npc.x = nx
    if (canWalk(npc.x, ny)) npc.y = ny
    if (!canWalk(nx, ny)) {
      val sx = sign(dy) * step * 0.6f
      if (canWalk(npc.x + sx, npc.y)) npc.x += sx
    }
  }
}
