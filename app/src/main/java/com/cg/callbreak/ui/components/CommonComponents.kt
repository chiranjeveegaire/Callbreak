package com.cg.callbreak.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import com.cg.callbreak.domain.model.Suit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.cg.callbreak.R
import java.io.File
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cg.callbreak.domain.model.AvatarOption
import com.cg.callbreak.ui.theme.ChampagneGold
import com.cg.callbreak.ui.theme.EmeraldBorder
import com.cg.callbreak.ui.theme.EmeraldElevated
import com.cg.callbreak.ui.theme.EmeraldSurface
import com.cg.callbreak.ui.theme.GoldBright
import com.cg.callbreak.ui.theme.IvoryMuted
import com.cg.callbreak.ui.theme.IvoryText
import com.cg.callbreak.ui.theme.LocalTablePalette
import com.cg.callbreak.ui.theme.OnGold
import com.cg.callbreak.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun CallbreakTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = LocalTablePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = palette.textPrimary
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "gold_button"
) {
    val palette = LocalTablePalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = OnGold,
            disabledContainerColor = palette.accent.copy(alpha = 0.35f),
            disabledContentColor = OnGold.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmeraldSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "emerald_button"
) {
    val palette = LocalTablePalette.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.panel.copy(alpha = if (palette.isLight) 0.72f else 0.65f),
            contentColor = palette.textPrimary
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = LocalTablePalette.current
    val shape = RoundedCornerShape(18.dp)
    val glassBorder = if (highlighted) {
        Brush.linearGradient(
            listOf(
                palette.accentBright.copy(alpha = 0.85f),
                palette.accent.copy(alpha = 0.42f),
                palette.glassBorder
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                palette.glassBorder,
                palette.accent.copy(alpha = 0.18f),
                palette.glassBorder.copy(alpha = 0.35f)
            )
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(width = if (highlighted) 1.35.dp else 1.dp, brush = glassBorder),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassHighlight,
                        palette.panel.copy(alpha = if (palette.isLight) 0.82f else 0.72f),
                        palette.panel.copy(alpha = if (palette.isLight) 0.92f else 0.88f)
                    )
                )
            )
        ) {
            content()
        }
    }
}

@Composable
fun PlayerAvatar(
    avatarId: String,
    size: Dp = 44.dp,
    highlighted: Boolean = false
) {
    val option = AvatarOption.entries.firstOrNull { it.id == avatarId } ?: AvatarOption.SPADE_GOLD
    val gradient = when (option) {
        AvatarOption.SPADE_GOLD -> listOf(Color(0xFF1F6E54), Color(0xFF0A3225))
        AvatarOption.CROWN -> listOf(Color(0xFF8C6A1D), Color(0xFF423007))
        AvatarOption.DIAMOND_ACE -> listOf(Color(0xFF1F4F82), Color(0xFF0C223B))
        AvatarOption.HEART_ROYAL -> listOf(Color(0xFF8C2131), Color(0xFF420C15))
        AvatarOption.CLUB_MASTER -> listOf(Color(0xFF2E5C45), Color(0xFF132E20))
        AvatarOption.LOTUS -> listOf(Color(0xFF6B3E75), Color(0xFF2F1836))
        AvatarOption.TRIDENT -> listOf(Color(0xFF165B6B), Color(0xFF082933))
        AvatarOption.SUN -> listOf(Color(0xFF9C5E14), Color(0xFF472706))
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(gradient))
            .border(
                width = if (highlighted) 2.5.dp else 1.4.dp,
                color = if (highlighted) GoldBright else ChampagneGold.copy(alpha = 0.7f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.badgeSymbol,
            color = GoldBright,
            fontSize = (size.value * 0.46f).sp,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun UserPhotoAvatar(
    @Suppress("UNUSED_PARAMETER") photoPath: String?,
    fallbackAvatarId: String,
    size: Dp = 44.dp,
    highlighted: Boolean = false
) {
    PlayerAvatar(
        avatarId = fallbackAvatarId,
        size = size,
        highlighted = highlighted
    )
}

@Composable
fun BrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_callbreak_mark),
        contentDescription = "Callbreak Ace of Spades logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun ConfettiBurstOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiProgress"
    )
    val particles = remember {
        val rng = Random(101)
        val palette = listOf(
            Color(0xFFF0CF65),
            Color(0xFFD4AF37),
            Color(0xFF4ADE80),
            Color(0xFFFAF8F2),
            Color(0xFFFF6B6B)
        )
        List(48) { idx ->
            ConfettiParticle(
                xRatio = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.6f,
                offset = rng.nextFloat(),
                size = 6f + rng.nextFloat() * 8f,
                color = palette[idx % palette.size]
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        for (p in particles) {
            val cycle = (progress * p.speed + p.offset) % 1f
            val x = (p.xRatio * size.width) + sin(cycle * 12f) * 20f
            val y = cycle * size.height
            drawRect(
                color = p.color.copy(alpha = (1f - cycle * 0.5f).coerceIn(0f, 0.9f)),
                topLeft = Offset(x, y),
                size = Size(p.size, p.size * 0.55f)
            )
        }
    }
}

private data class ConfettiParticle(
    val xRatio: Float,
    val speed: Float,
    val offset: Float,
    val size: Float,
    val color: Color
)
