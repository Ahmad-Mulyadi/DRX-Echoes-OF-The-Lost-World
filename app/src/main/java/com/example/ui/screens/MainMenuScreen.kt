package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ScreenRotation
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.data.SaveSlotEntity
import com.example.game.model.*
import com.example.game.world.PixelArtAtlas
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private val ELARION_LOADING_TIPS = listOf(
  "Tip: Press Tab or ⇄ anytime to seamlessly switch control between Nanay and DerreX.",
  "Tip: Build Couple Bond to unlock Twin Resonance (DUO) — healing both heroes while blasting enemies.",
  "Tip: Nanay excels with Astral Bows, Staffs, and Swift Dodges; DerreX dominates melee & Inferno skills.",
  "Tip: Attune Ancient Waystones across Elarion's 9 regions for instant map fast travel.",
  "Tip: Visit Royal Capital's Garage & Harbor Dock to ride the DRX GT Cruiser or Royal Brigantine!",
)

@Composable
fun SplashLoadingScreen(
  progress: Float,
  statusText: String,
) {
  var tick by remember { mutableStateOf(0L) }
  LaunchedEffect(Unit) {
    while (true) {
      withFrameNanos { tick++ }
    }
  }
  val animStep = ((tick / 15L) % 2L).toInt()
  val tip = ELARION_LOADING_TIPS[((tick / 140L) % ELARION_LOADING_TIPS.size).toInt()]

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(listOf(ObsidianNight, DeepSlate, ObsidianNight))
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle ambient runes & sparkles
    Canvas(modifier = Modifier.fillMaxSize()) {
      for (i in 0 until 20) {
        val x = (i * 193 + tick * 0.5f) % size.width
        val y = size.height - ((i * 131 + tick * 0.7f) % size.height)
        drawCircle(
          color = if (i % 2 == 0) RunicCyan.copy(alpha = 0.35f) else EmberGold.copy(alpha = 0.3f),
          radius = if (i % 3 == 0) 3.5f else 2.2f,
          center = Offset(x, y),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp),
    ) {
      DrxOfficialLogo(
        modifier = Modifier
          .widthIn(max = 400.dp)
          .fillMaxWidth(0.62f)
          .heightIn(max = 165.dp),
        variant = LogoVariant.FULL,
      )
      Spacer(Modifier.height(10.dp))

      // Walking Duo + Fenrir Showcase
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        Canvas(modifier = Modifier.size(44.dp)) {
          drawImage(
            image = PixelArtAtlas.getHeroFrame(ProtagonistId.NANAY, 3, animStep, HeroActionState.WALK),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
          )
        }
        Canvas(modifier = Modifier.size(44.dp)) {
          drawImage(
            image = PixelArtAtlas.getHeroFrame(ProtagonistId.DERREX, 3, 1 - animStep, HeroActionState.WALK),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
          )
        }
        Canvas(modifier = Modifier.size(34.dp)) {
          drawImage(
            image = PixelArtAtlas.getNpc(NpcRole.COMPANION),
            dstOffset = IntOffset(0, if (animStep == 1) -2 else 0),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
          )
        }
      }

      Spacer(Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .widthIn(max = 360.dp)
          .fillMaxWidth(0.58f)
          .height(13.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(DeepSlate)
          .border(1.5.dp, PanelBorderGold, RoundedCornerShape(4.dp))
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(progress.coerceIn(0f, 1f))
            .background(Brush.horizontalGradient(listOf(RunicCyan, EmberGold)))
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(statusText, style = MaterialTheme.typography.titleMedium, color = EmberGold)
      Spacer(Modifier.height(6.dp))
      Text(
        tip,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedStoneText,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 540.dp),
      )
    }
  }
}

@Composable
fun RotateToLandscapeScreen() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(ObsidianNight, DeepSlate, ObsidianNight)))
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    PixelWindow(
      borderColor = PanelBorderGold,
      modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        DrxOfficialLogo(modifier = Modifier.fillMaxWidth(0.85f).height(110.dp), variant = LogoVariant.FULL)
        Spacer(Modifier.height(16.dp))
        Icon(
          imageVector = Icons.Default.ScreenRotation,
          contentDescription = "Rotate device to landscape",
          tint = RunicCyan,
          modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = "MODE LANDSCAPE 16:9",
          style = MaterialTheme.typography.headlineMedium,
          color = EmberGold,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Putar perangkat Anda ke posisi landscape 16:9 untuk menjelajahi Pulau Elarion dengan HUD terbaik.",
          style = MaterialTheme.typography.bodyMedium,
          color = ParchmentText,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun MainMenuScreen(
  saveSlots: List<SaveSlotEntity>,
  settings: GameSettings,
  saveMessage: String?,
  onContinue: () -> Unit,
  onNewGame: (ProtagonistId) -> Unit,
  onLoadSlot: (Int) -> Unit,
  onDeleteSlot: (Int) -> Unit,
  onImportBackup: (String) -> Boolean,
  onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
  onClearMessage: () -> Unit,
  onExitApp: () -> Unit,
) {
  var showLoadDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var showCreditsDialog by remember { mutableStateOf(false) }
  var showCharactersDialog by remember { mutableStateOf(false) }
  var preferredStartHero by remember { mutableStateOf(ProtagonistId.NANAY) }

  val hasSaves = saveSlots.isNotEmpty()
  var tick by remember { mutableStateOf(0L) }
  LaunchedEffect(Unit) {
    while (true) {
      withFrameNanos { tick++ }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
    val compactLandscape = maxHeight < 430.dp

    // 1. Clean 16:9 Pixel-Art Elarion Valley & Castle Panorama (No baked UI/chars)
    Image(
      painter = painterResource(id = R.drawable.img_menu_elarion_vista),
      contentDescription = "Sunlit Elarion kingdom valley, waterfall, and royal citadel",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
    )

    // 2. Parallax Clouds, Sunbeams, Water Shimmer & Fireflies
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Drifting parallax clouds across top sky
      for (cIdx in 0 until 4) {
        val cx = ((cIdx * 340f + tick * (0.28f + cIdx * 0.06f)) % (size.width + 240f)) - 120f
        val cy = size.height * (0.08f + (cIdx % 3) * 0.055f)
        drawOval(
          color = Color.White.copy(alpha = 0.14f),
          topLeft = Offset(cx, cy),
          size = Size(135f + cIdx * 24f, 34f),
        )
      }

      // Soft waterfall & river crystal sparkle shimmer
      for (w in 0 until 10) {
        val pulse = ((sin(tick * 0.08f + w * 1.1f) + 1f) * 0.5f)
        val wx = size.width * (0.52f + (w % 5) * 0.065f)
        val wy = size.height * (0.58f + (w / 5) * 0.18f)
        drawRect(
          color = Color(0xFFBDF5FF).copy(alpha = 0.25f + pulse * 0.55f),
          topLeft = Offset(wx, wy),
          size = Size(8f, 3f),
        )
      }

      // Drifting golden pollen & runic fireflies
      for (i in 0 until 26) {
        val x = ((i * 211 + tick * 0.65f) % size.width)
        val y = (size.height - ((i * 157 + tick * 0.85f) % size.height))
        drawCircle(
          color = if (i % 3 == 0) RunicCyan.copy(alpha = 0.58f) else EmberGold.copy(alpha = 0.50f),
          radius = if (i % 4 == 0) 4.0f else 2.5f,
          center = Offset(x, y),
        )
      }
    }

    // 3. Edge Scrim for Menu Contrast while keeping Center Vista Vivid
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.horizontalGradient(
            listOf(
              ObsidianNight.copy(alpha = 0.62f),
              ObsidianNight.copy(alpha = 0.12f),
              ObsidianNight.copy(alpha = 0.72f),
            )
          )
        )
    )

    Row(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = if (compactLandscape) 18.dp else 28.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // LEFT/CENTER HERO STAGE: Animated Official DRX Logo + Nanay & DerreX + Fenrir Standing Stage
      Column(
        modifier = Modifier.weight(1.25f).fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start,
      ) {
        DrxOfficialLogo(
          modifier = Modifier
            .widthIn(max = if (compactLandscape) 310.dp else 400.dp)
            .fillMaxWidth(0.88f)
            .heightIn(max = if (compactLandscape) 132.dp else 172.dp),
          variant = LogoVariant.FULL,
        )

        // Foreground Cliff Overlook Character Duo Stage
        val breathe = (sin(tick * 0.08f) * 2.5f).roundToInt()
        val animStep = ((tick / 22L) % 2L).toInt()
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianNight.copy(alpha = 0.72f))
            .border(1.5.dp, PanelBorderGold.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .clickable { showCharactersDialog = true }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          // Nanay #1 (Left)
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(if (compactLandscape) 52.dp else 64.dp)) {
              drawImage(
                image = PixelArtAtlas.getHeroFrame(ProtagonistId.NANAY, 0, animStep, HeroActionState.IDLE),
                dstOffset = IntOffset(0, breathe),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                filterQuality = FilterQuality.None,
              )
            }
            Text("Nanay #1", style = MaterialTheme.typography.labelSmall, color = RunicCyan)
          }

          // Fenrir Husky Companion
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(if (compactLandscape) 36.dp else 44.dp)) {
              drawImage(
                image = PixelArtAtlas.getNpc(NpcRole.COMPANION),
                dstOffset = IntOffset(0, -breathe),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                filterQuality = FilterQuality.None,
              )
            }
            Text("Fenrir", style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
          }

          // DerreX #10 (Right)
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(if (compactLandscape) 52.dp else 64.dp)) {
              drawImage(
                image = PixelArtAtlas.getHeroFrame(ProtagonistId.DERREX, 0, 1 - animStep, HeroActionState.IDLE),
                dstOffset = IntOffset(0, breathe),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                filterQuality = FilterQuality.None,
              )
            }
            Text("DerreX #10", style = MaterialTheme.typography.labelSmall, color = ProtagonistId.DERREX.accentColor)
          }

          Column(modifier = Modifier.padding(start = 6.dp)) {
            Text(
              text = "ELARION • ULTIMATE EDITION",
              style = MaterialTheme.typography.labelSmall,
              color = EmberGold,
            )
            Text(
              text = "Lead Hero: ${preferredStartHero.displayName}",
              style = MaterialTheme.typography.titleMedium,
              color = ParchmentText,
            )
            Text(
              text = "Tap duo to preview & pick leader",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedStoneText,
            )
          }
        }
      }

      Spacer(Modifier.width(18.dp))

      // RIGHT SIDE: Ornate Fantasy Menu Column (Continue, New Game, Load, Characters, Settings, Credits, Exit)
      PixelWindow(
        modifier = Modifier
          .widthIn(min = 250.dp, max = 335.dp)
          .fillMaxWidth(0.38f),
        borderColor = PanelBorderGold,
        contentPadding = 10.dp,
      ) {
        if (hasSaves) {
          val latest = saveSlots.first()
          FantasyMenuButton(
            text = "CONTINUE (Lv.${latest.playerLevel} • D${latest.dayCount})",
            onClick = onContinue,
            accentColor = RunicCyan,
            tag = "continue_button",
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(6.dp))
        }
        FantasyMenuButton(
          text = "NEW GAME (${preferredStartHero.displayName})",
          onClick = { onNewGame(preferredStartHero) },
          accentColor = EmberGold,
          tag = "new_game_button",
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        FantasyMenuButton(
          text = "LOAD GAME & BACKUP",
          onClick = { showLoadDialog = true },
          accentColor = PanelBorderLight,
          tag = "load_game_button",
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FantasyMenuButton(
            text = "CHARACTERS",
            onClick = { showCharactersDialog = true },
            accentColor = RoseCouple,
            tag = "characters_button",
            modifier = Modifier.weight(1f),
          )
          FantasyMenuButton(
            text = "SETTINGS",
            onClick = { showSettingsDialog = true },
            accentColor = PanelBorderLight,
            tag = "settings_button",
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FantasyMenuButton(
            text = "CREDITS",
            onClick = { showCreditsDialog = true },
            accentColor = PanelBorderLight,
            tag = "credits_button",
            modifier = Modifier.weight(1f),
          )
          FantasyMenuButton(
            text = "EXIT",
            onClick = onExitApp,
            accentColor = CrimsonHealth,
            tag = "exit_button",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    AnimatedVisibility(
      visible = saveMessage != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(top = 10.dp),
    ) {
      saveMessage?.let { msg ->
        LaunchedEffect(msg) {
          kotlinx.coroutines.delay(2500)
          onClearMessage()
        }
        Box(
          modifier = Modifier
            .background(TimberPanel, RoundedCornerShape(6.dp))
            .border(1.5.dp, RunicCyan, RoundedCornerShape(6.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Text(msg, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
        }
      }
    }
  }

  if (showCharactersDialog) {
    Dialog(
      onDismissRequest = { showCharactersDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(ObsidianNight.copy(alpha = 0.72f))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        CharacterRosterCard(
          selectedHero = preferredStartHero,
          actionLabel = "SET AS LEAD HERO",
          onSelectHero = {
            preferredStartHero = it
            showCharactersDialog = false
          },
          onStartWithHero = {
            preferredStartHero = it
            showCharactersDialog = false
            onNewGame(it)
          },
          onClose = { showCharactersDialog = false },
        )
      }
    }
  }

  if (showLoadDialog) {
    LoadBackupDialog(
      saveSlots = saveSlots,
      onDismiss = { showLoadDialog = false },
      onLoadSlot = {
        showLoadDialog = false
        onLoadSlot(it)
      },
      onDeleteSlot = onDeleteSlot,
      onImportBackup = {
        if (onImportBackup(it)) showLoadDialog = false
      },
    )
  }

  if (showSettingsDialog) {
    SettingsDialog(
      settings = settings,
      onUpdateSettings = onUpdateSettings,
      onDismiss = { showSettingsDialog = false },
    )
  }

  if (showCreditsDialog) {
    Dialog(onDismissRequest = { showCreditsDialog = false }) {
      PixelWindow(
        borderColor = PanelBorderGold,
        modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
      ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          DrxOfficialLogo(modifier = Modifier.height(92.dp).fillMaxWidth(0.7f), variant = LogoVariant.COMPACT)
        }
        Spacer(Modifier.height(8.dp))
        Text(
          "DRX: Echoes of the Lost World — Ultimate Visual Overhaul Edition. Dual-protagonist open-world 2D pixel-art survival RPG starring Nanay (#1) & DerreX (#10) with Fenrir, 9 Elarion regions, AI partner combat, Couple Bond, vehicles, ships, properties, crafting, farming, and branching endings.",
          style = MaterialTheme.typography.bodyMedium,
          color = ParchmentText,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          "Controls:\n• Touch: Virtual Joystick + Switch (⇄), ATK, NOVA, DUO, DODGE, JUMP, RUN, RIDE & Context Interact.\n• Keyboard (PC): WASD move, Shift sprint, Tab switch hero, J/Enter attack, K special, F Twin Synergy, R jump, Space dodge, V mount vehicle, E interact, P couple, G garage, H property, I bag, C craft, Q quests, M map, 1-6 hotbar.",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedStoneText,
        )
        Spacer(Modifier.height(10.dp))
        PixelActionButton("CLOSE", onClick = { showCreditsDialog = false }, modifier = Modifier.fillMaxWidth())
      }
    }
  }
}

@Composable
fun CharacterRosterCard(
  selectedHero: ProtagonistId,
  actionLabel: String,
  onSelectHero: (ProtagonistId) -> Unit,
  onStartWithHero: ((ProtagonistId) -> Unit)? = null,
  onClose: () -> Unit,
) {
  var previewHero by remember(selectedHero) { mutableStateOf(selectedHero) }
  var previewMood by remember { mutableStateOf(PortraitMood.NORMAL) }
  var previewAction by remember { mutableStateOf(HeroActionState.IDLE) }
  var tick by remember { mutableStateOf(0L) }

  LaunchedEffect(Unit) {
    while (true) {
      withFrameNanos { tick++ }
    }
  }

  val dirCycle = ((tick / 45L) % 4L).toInt()
  val stepCycle = ((tick / 14L) % 2L).toInt()
  val accent = previewHero.accentColor

  PixelWindow(
    modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth().heightIn(max = 375.dp),
    borderColor = accent,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("PROTAGONIST ROSTER • TWIN HEARTS", style = MaterialTheme.typography.headlineMedium, color = EmberGold)
        Text("Both heroes travel together — switch seamlessly anytime", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
      }
      IconButton(onClick = onClose) {
        Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentText)
      }
    }

    Spacer(Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      // Left Column: Hero Switch Cards + Animated Full-Body Pixel Stage
      Column(modifier = Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          ProtagonistId.entries.forEach { hero ->
            val isChosen = previewHero == hero
            Row(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isChosen) hero.accentColor.copy(alpha = 0.22f) else DeepSlate)
                .border(if (isChosen) 2.dp else 1.dp, if (isChosen) hero.accentColor else PanelBorderLight, RoundedCornerShape(6.dp))
                .clickable { previewHero = hero }
                .padding(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PixelPortraitFrame(hero = hero, mood = if (isChosen) previewMood else PortraitMood.NORMAL, size = 34.dp)
              Spacer(Modifier.width(6.dp))
              Column {
                Text(hero.displayName, style = MaterialTheme.typography.titleMedium, color = hero.accentColor, maxLines = 1)
                Text("#${hero.jerseyNumber}", style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
              }
            }
          }
        }

        // Animated 32x32 Pixel Preview Stage
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(ObsidianNight)
            .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PixelPortraitFrame(hero = previewHero, mood = previewMood, size = 68.dp)
          Canvas(modifier = Modifier.size(68.dp)) {
            drawImage(
              image = PixelArtAtlas.getHeroFrame(previewHero, dirCycle, stepCycle, previewAction),
              dstOffset = IntOffset.Zero,
              dstSize = IntSize(size.width.toInt(), size.height.toInt()),
              filterQuality = FilterQuality.None,
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(previewHero.title, style = MaterialTheme.typography.titleMedium, color = accent)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              listOf(HeroActionState.IDLE, HeroActionState.WALK, HeroActionState.ATTACK).forEach { act ->
                Text(
                  act.name,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = if (previewAction == act) ObsidianNight else ParchmentText,
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (previewAction == act) accent else DeepSlate)
                    .clickable { previewAction = act }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              listOf(PortraitMood.NORMAL, PortraitMood.HAPPY, PortraitMood.ANGRY, PortraitMood.INJURED).forEach { m ->
                Text(
                  m.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                  color = if (previewMood == m) ObsidianNight else MutedStoneText,
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (previewMood == m) EmberGold else DeepSlate)
                    .clickable { previewMood = m }
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
      }

      // Right Column: Character Lore, Base Stats, Signature Skills & Confirm Action
      Column(
        modifier = Modifier.weight(1.05f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(previewHero.specialty, style = MaterialTheme.typography.labelSmall, color = EmberGold)
        Text(previewHero.loreBio, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)

        val hpVal = if (previewHero == ProtagonistId.DERREX) 115 else 100
        val mpVal = if (previewHero == ProtagonistId.NANAY) 80 else 65
        val spdVal = if (previewHero == ProtagonistId.NANAY) 92 else 74
        val defVal = if (previewHero == ProtagonistId.DERREX) 88 else 62
        PixelStatBar("BASE HEALTH", hpVal, 120, CrimsonHealth)
        PixelStatBar("ARCANE MANA", mpVal, 100, ArcaneMana)
        PixelStatBar("AGILITY", spdVal, 100, EmeraldStamina)
        PixelStatBar("DEFENSE", defVal, 100, EmberGold)

        Text("SIGNATURE SKILLS", style = MaterialTheme.typography.labelSmall, color = accent)
        previewHero.signatureSkills.forEach { sk ->
          Text("◆ $sk", style = MaterialTheme.typography.bodyMedium, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          PixelActionButton(
            text = actionLabel,
            onClick = { onSelectHero(previewHero) },
            accentColor = accent,
            modifier = Modifier.weight(1f),
          )
          if (onStartWithHero != null) {
            PixelActionButton(
              text = "PLAY NOW",
              onClick = { onStartWithHero(previewHero) },
              accentColor = EmberGold,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun LoadBackupDialog(
  saveSlots: List<SaveSlotEntity>,
  onDismiss: () -> Unit,
  onLoadSlot: (Int) -> Unit,
  onDeleteSlot: (Int) -> Unit,
  onImportBackup: (String) -> Unit,
) {
  var importText by remember { mutableStateOf("") }
  val clipboard = LocalClipboardManager.current
  val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

  Dialog(onDismissRequest = onDismiss) {
    PixelWindow(modifier = Modifier.widthIn(max = 590.dp).fillMaxWidth().heightIn(max = 420.dp), borderColor = RunicCyan) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("LOAD & BACKUP SAVES", style = MaterialTheme.typography.headlineMedium, color = RunicCyan)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentText)
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1.1f)) {
          if (saveSlots.isEmpty()) {
            Text("No saved adventures yet. Start a New Game!", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
          } else {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              items(saveSlots, key = { it.slotId }) { slot ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(DeepSlate)
                    .border(1.dp, PanelBorderLight, RoundedCornerShape(5.dp))
                    .padding(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(slot.slotName, style = MaterialTheme.typography.titleMedium, color = EmberGold)
                    Text(
                      "Lv.${slot.playerLevel} • ${slot.biomeName} • D${slot.dayCount}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = ParchmentText,
                    )
                    Text(fmt.format(Date(slot.updatedAtMillis)), style = MaterialTheme.typography.labelMedium, color = MutedStoneText)
                  }
                  PixelActionButton("LOAD", onClick = { onLoadSlot(slot.slotId) }, accentColor = RunicCyan)
                  IconButton(onClick = { onDeleteSlot(slot.slotId) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete save", tint = CrimsonHealth)
                  }
                }
              }
            }
          }
        }
        Column(modifier = Modifier.weight(0.9f)) {
          Text("RESTORE BACKUP JSON", style = MaterialTheme.typography.titleMedium, color = EmberGold)
          Spacer(Modifier.height(4.dp))
          OutlinedTextField(
            value = importText,
            onValueChange = { importText = it },
            placeholder = { Text("Paste backup save JSON...", color = MutedStoneText) },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PixelActionButton(
              text = "PASTE",
              onClick = {
                val clip = clipboard.getText()?.text ?: ""
                if (clip.isNotBlank()) importText = clip
              },
              accentColor = PanelBorderLight,
              modifier = Modifier.weight(1f),
            )
            PixelActionButton(
              text = "RESTORE",
              onClick = { if (importText.isNotBlank()) onImportBackup(importText) },
              accentColor = EmeraldStamina,
              enabled = importText.isNotBlank(),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SettingsDialog(
  settings: GameSettings,
  onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianNight.copy(alpha = 0.72f))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      PixelWindow(
        borderColor = RunicCyan,
        modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth().heightIn(max = 370.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("SETTINGS • VISUAL, AUDIO & CONTROLS", style = MaterialTheme.typography.headlineMedium, color = RunicCyan)
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentText)
          }
        }
        Spacer(Modifier.height(6.dp))

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Graphics Quality Presets
          Text("GRAPHICS PRESET (${settings.graphicsQuality.label})", style = MaterialTheme.typography.labelSmall, color = EmberGold)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            GraphicsQuality.entries.forEach { q ->
              PixelActionButton(
                text = q.label.uppercase(),
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      graphicsQuality = q,
                      shadowQuality = q.defaultShadowQuality,
                      lightingQuality = q.defaultLightingQuality,
                      ambientOcclusion = q.defaultAo,
                      bloomEnabled = q.defaultBloom,
                      volumetricEnabled = q.defaultVolumetric,
                    )
                  }
                },
                accentColor = if (settings.graphicsQuality == q) RunicCyan else PanelBorderLight,
                modifier = Modifier.weight(1f),
              )
            }
          }

          // Individual Shadow & Lighting Controls
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("DYNAMIC SHADOWS", style = MaterialTheme.typography.labelSmall, color = EmberGold)
              Spacer(Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("BASIC", "SOFT", "SUN-DIR").forEachIndexed { idx, lbl ->
                  PixelActionButton(
                    text = lbl,
                    onClick = { onUpdateSettings { it.copy(shadowQuality = idx) } },
                    accentColor = if (settings.shadowQuality == idx) RunicCyan else PanelBorderLight,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("LIGHTING & GI ENGINE", style = MaterialTheme.typography.labelSmall, color = EmberGold)
              Spacer(Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("FLAT", "DYN", "AAA GI").forEachIndexed { idx, lbl ->
                  PixelActionButton(
                    text = lbl,
                    onClick = { onUpdateSettings { it.copy(lightingQuality = idx) } },
                    accentColor = if (settings.lightingQuality == idx) EmberGold else PanelBorderLight,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }

          // FPS Limit + Control Layout
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("FRAME RATE LIMIT", style = MaterialTheme.typography.labelSmall, color = EmberGold)
              Spacer(Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 60).forEach { fps ->
                  PixelActionButton(
                    text = "$fps FPS",
                    onClick = { onUpdateSettings { it.copy(fpsLimit = fps) } },
                    accentColor = if (settings.fpsLimit == fps) EmeraldStamina else PanelBorderLight,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("HUD CONTROL LAYOUT", style = MaterialTheme.typography.labelSmall, color = EmberGold)
              Spacer(Modifier.height(4.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ControlLayout.entries.forEach { lay ->
                  PixelActionButton(
                    text = lay.label.uppercase(),
                    onClick = { onUpdateSettings { it.copy(controlLayout = lay) } },
                    accentColor = if (settings.controlLayout == lay) RunicCyan else PanelBorderLight,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }

          // Audio Sliders
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Master Volume: ${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
              Slider(value = settings.masterVolume, onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } })
              Text("SFX Volume: ${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.sfxVolume, onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } })
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Soundtrack BGM: ${(settings.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.musicVolume, onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } })
              Text("Camera Zoom: ${(settings.cameraZoom * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.cameraZoom, valueRange = 0.80f..1.35f, onValueChange = { v -> onUpdateSettings { it.copy(cameraZoom = v) } })
            }
          }

          // HUD & Control Sizing Sliders
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("HUD Scale: ${(settings.uiScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.uiScale, valueRange = 0.85f..1.25f, onValueChange = { v -> onUpdateSettings { it.copy(uiScale = v) } })
              Text("HUD Opacity: ${(settings.hudOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.hudOpacity, valueRange = 0.55f..1.0f, onValueChange = { v -> onUpdateSettings { it.copy(hudOpacity = v) } })
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Joystick Size: ${(settings.joystickScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.joystickScale, valueRange = 0.8f..1.35f, onValueChange = { v -> onUpdateSettings { it.copy(joystickScale = v) } })
              Text("Button Size: ${(settings.buttonSizeScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
              Slider(value = settings.buttonSizeScale, valueRange = 0.85f..1.25f, onValueChange = { v -> onUpdateSettings { it.copy(buttonSizeScale = v) } })
            }
          }

          Text("Camera Smoothness: ${(settings.cameraSensitivity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
          Slider(value = settings.cameraSensitivity, valueRange = 0.6f..1.6f, onValueChange = { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } })

          // Visual & Gameplay Toggles
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SettingSwitchRow("Ambient Occlusion", settings.ambientOcclusion, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(ambientOcclusion = v) } }
            SettingSwitchRow("Selective Bloom", settings.bloomEnabled, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(bloomEnabled = v) } }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SettingSwitchRow("Volumetric Sun Rays", settings.volumetricEnabled, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(volumetricEnabled = v) } }
            SettingSwitchRow("Sound & BGM", settings.soundEnabled, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SettingSwitchRow("Vibration", settings.vibrationEnabled, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(vibrationEnabled = v) } }
            SettingSwitchRow("Auto-Save (60s)", settings.autoSaveEnabled, Modifier.weight(1f)) { v -> onUpdateSettings { it.copy(autoSaveEnabled = v) } }
          }
          SettingSwitchRow("Control Hints", settings.showControlHints, Modifier.fillMaxWidth()) { v -> onUpdateSettings { it.copy(showControlHints = v) } }
        }
        Spacer(Modifier.height(6.dp))
        PixelActionButton("SAVE & CLOSE", onClick = onDismiss, accentColor = EmeraldStamina, modifier = Modifier.fillMaxWidth())
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  label: String,
  checked: Boolean,
  modifier: Modifier = Modifier,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(5.dp))
      .background(DeepSlate)
      .border(1.dp, PanelBorderLight.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
      .padding(horizontal = 10.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
