package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.ItemDef
import com.example.game.model.PortraitMood
import com.example.game.model.ProtagonistId
import com.example.game.world.PixelArtAtlas
import com.example.ui.theme.*
import kotlin.math.sin

enum class LogoVariant {
  FULL,
  COMPACT,
  MONOCHROME,
}

@Composable
fun DrxOfficialLogo(
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit,
  variant: LogoVariant = LogoVariant.FULL,
  animateGlow: Boolean = true,
) {
  val inf = rememberInfiniteTransition(label = "drxLogo")
  val pulse by inf.animateFloat(
    initialValue = 0f,
    targetValue = 6.283f,
    animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
    label = "crystalGlow",
  )
  val glowAlpha = if (animateGlow && variant == LogoVariant.FULL) (0.16f + 0.12f * sin(pulse)) else 0f

  Box(
    modifier = modifier.drawBehind {
      if (glowAlpha > 0.01f) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(RunicCyan.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.42f),
            radius = size.maxDimension * 0.55f,
          ),
          radius = size.maxDimension * 0.55f,
          center = Offset(size.width * 0.5f, size.height * 0.42f),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(EmberGold.copy(alpha = glowAlpha * 0.7f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.maxDimension * 0.48f,
          ),
          radius = size.maxDimension * 0.48f,
          center = Offset(size.width * 0.5f, size.height * 0.55f),
        )
      }
    },
    contentAlignment = Alignment.Center,
  ) {
    val colorFilter = if (variant == LogoVariant.MONOCHROME) {
      ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    } else null
    Image(
      painter = painterResource(id = R.drawable.ic_drx_emblem),
      contentDescription = "DRX Echoes of the Lost World Official Logo",
      modifier = Modifier
        .fillMaxSize()
        .alpha(if (variant == LogoVariant.MONOCHROME) 0.55f else 1f),
      contentScale = contentScale,
      colorFilter = colorFilter,
    )
  }
}

@Composable
fun PixelWindow(
  modifier: Modifier = Modifier,
  borderColor: Color = PanelBorderGold,
  backgroundColor: Color = TimberPanel,
  contentPadding: Dp = 12.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(7.dp))
      .background(
        Brush.verticalGradient(
          listOf(backgroundColor.copy(alpha = 0.96f), DeepSlate.copy(alpha = 0.98f), ObsidianNight.copy(alpha = 0.99f))
        )
      )
      .border(2.dp, borderColor, RoundedCornerShape(7.dp))
      .drawBehind {
        // Inner bevel top highlight & corner fantasy filigree rivets
        drawRect(
          color = Color.White.copy(alpha = 0.08f),
          topLeft = Offset(3f, 3f),
          size = Size(size.width - 6f, 3f),
        )
        val rivetCol = borderColor.copy(alpha = 0.92f)
        val rSz = 7f
        drawRect(rivetCol, Offset(5f, 5f), Size(rSz, rSz))
        drawRect(rivetCol, Offset(size.width - 5f - rSz, 5f), Size(rSz, rSz))
        drawRect(rivetCol, Offset(5f, size.height - 5f - rSz), Size(rSz, rSz))
        drawRect(rivetCol, Offset(size.width - 5f - rSz, size.height - 5f - rSz), Size(rSz, rSz))
      }
      .padding(3.dp)
      .border(1.dp, PanelInnerShadow, RoundedCornerShape(4.dp))
      .padding(contentPadding),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

@Composable
fun FantasyMenuButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = EmberGold,
  enabled: Boolean = true,
  tag: String = "",
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val hovered by interaction.collectIsHoveredAsState()
  val scale by animateFloatAsState(
    targetValue = when {
      !enabled -> 1f
      pressed -> 0.96f
      hovered -> 1.03f
      else -> 1f
    },
    animationSpec = spring(stiffness = 680f),
    label = "btnScale",
  )

  val topBg = when {
    !enabled -> DeepSlate.copy(alpha = 0.65f)
    pressed -> accentColor.copy(alpha = 0.42f)
    hovered -> accentColor.copy(alpha = 0.34f)
    else -> accentColor.copy(alpha = 0.22f)
  }
  val botBg = DeepSlate.copy(alpha = 0.94f)
  val border = if (enabled) accentColor else PanelBorderLight.copy(alpha = 0.38f)

  Box(
    modifier = modifier
      .scale(scale)
      .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
      .defaultMinSize(minHeight = 44.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(Brush.verticalGradient(listOf(topBg, botBg)))
      .border(2.dp, border, RoundedCornerShape(6.dp))
      .drawBehind {
        if (enabled) {
          drawRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset(4f, 3f),
            size = Size(size.width - 8f, 2.5f),
          )
        }
      }
      .hoverable(interactionSource = interaction)
      .clickable(
        interactionSource = interaction,
        indication = LocalIndication.current,
        enabled = enabled,
        onClick = onClick,
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
      color = if (enabled) ParchmentText else MutedStoneText.copy(alpha = 0.6f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun PixelActionButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = RunicCyan,
  enabled: Boolean = true,
  tag: String = "",
) {
  FantasyMenuButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    accentColor = accentColor,
    enabled = enabled,
    tag = tag,
  )
}

@Composable
fun PixelStatBar(
  label: String,
  current: Int,
  max: Int,
  barColor: Color,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val frac = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
  Column(modifier = modifier) {
    if (!compact) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentText)
        Text("$current/$max", style = MaterialTheme.typography.labelMedium, color = MutedStoneText)
      }
      Spacer(Modifier.height(2.dp))
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(if (compact) 7.dp else 10.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(ObsidianNight)
        .border(1.dp, PanelBorderLight.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
    ) {
      if (frac > 0f) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(frac)
            .background(
              Brush.verticalGradient(listOf(barColor.copy(alpha = 1f), barColor.copy(alpha = 0.72f)))
            )
            .drawBehind {
              drawRect(Color.White.copy(alpha = 0.28f), Offset.Zero, Size(size.width, 2f))
            }
        )
      }
    }
  }
}

@Composable
fun PixelPortraitFrame(
  hero: ProtagonistId,
  mood: PortraitMood = PortraitMood.NORMAL,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
  borderColor: Color = hero.accentColor,
) {
  val bmp = remember(hero, mood) { PixelArtAtlas.getProtagonistPortrait(hero, mood) }
  Canvas(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(5.dp))
      .background(ObsidianNight)
      .border(1.5.dp, borderColor, RoundedCornerShape(5.dp))
  ) {
    drawImage(
      image = bmp,
      dstOffset = IntOffset.Zero,
      dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
      filterQuality = FilterQuality.None,
    )
  }
}

@Composable
fun PixelItemSprite(
  iconKey: String,
  size: Dp = 28.dp,
  modifier: Modifier = Modifier,
) {
  val bmp = PixelArtAtlas.getItemIcon(iconKey)
  Canvas(modifier = modifier.size(size)) {
    drawImage(
      image = bmp,
      dstOffset = IntOffset.Zero,
      dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
      filterQuality = FilterQuality.None,
    )
  }
}

@Composable
fun ItemChipRow(
  item: ItemDef,
  quantity: Int,
  badgeText: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  onClick: () -> Unit = {},
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(5.dp))
      .background(DeepSlate)
      .border(1.5.dp, item.rarity.color.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
      .clickable(onClick = onClick)
      .padding(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(ObsidianNight)
        .border(1.dp, item.rarity.color, RoundedCornerShape(4.dp)),
      contentAlignment = Alignment.Center,
    ) {
      PixelItemSprite(item.iconKey, size = 30.dp)
    }
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
          color = item.rarity.color,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (quantity > 1) {
          Spacer(Modifier.width(6.dp))
          Text("x$quantity", style = MaterialTheme.typography.labelMedium, color = EmberGold)
        }
        if (badgeText != null) {
          Spacer(Modifier.width(6.dp))
          Text(
            badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = RunicCyan,
            modifier = Modifier
              .background(RunicCyan.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
              .padding(horizontal = 4.dp, vertical = 1.dp),
          )
        }
      }
      Text(
        text = item.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedStoneText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (actionLabel != null && onAction != null) {
      Spacer(Modifier.width(8.dp))
      PixelActionButton(
        text = actionLabel,
        onClick = onAction,
        accentColor = EmberGold,
        modifier = Modifier.defaultMinSize(minWidth = 72.dp),
      )
    }
  }
}

