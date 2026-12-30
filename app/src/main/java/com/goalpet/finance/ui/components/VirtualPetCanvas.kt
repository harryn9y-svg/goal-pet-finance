package com.goalpet.finance.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goalpet.finance.R
import com.goalpet.finance.data.local.PetSpecies
import kotlinx.coroutines.launch

/**
 * Returns the illustrated WebP drawable resource for the Hamster's evolution stage (0..4).
 */
@DrawableRes
fun hamsterStageDrawableRes(stage: Int): Int = when (stage.coerceIn(0, 4)) {
    0 -> R.drawable.pet_hamster_stage_0
    1 -> R.drawable.pet_hamster_stage_1
    2 -> R.drawable.pet_hamster_stage_2
    3 -> R.drawable.pet_hamster_stage_3
    else -> R.drawable.pet_hamster_stage_4
}

/**
 * Illustrated 5-Stage Evolution Hamster Avatar:
 * Stage 0 (0%):   Glowing Mint Acorn Crystal Egg with sleeping baby hamster inside
 * Stage 1 (25%):  Baby Hamster with glossy eyes holding a sunflower seed
 * Stage 2 (50%):  Chubby Hamster with warm amber scarf & golden star coin
 * Stage 3 (75%):  Floating Guardian Hamster with pastel wings, star hairclip & mint-gold aura
 * Stage 4 (100%): Crowned Royal Hamster resting proudly on a fluffy mint-gold cushion with confetti
 */
@Composable
fun VirtualPetAvatar(
    species: PetSpecies = PetSpecies.MOCHI,
    stage: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    isSilhouette: Boolean = false,
    interactive: Boolean = false,
    onTap: (() -> Unit)? = null
) {
    val safeStage = stage.coerceIn(0, 4)
    val drawableRes = hamsterStageDrawableRes(safeStage)

    val infinite = rememberInfiniteTransition(label = "hamster_idle")
    val floatFactor by infinite.animateFloat(
        initialValue = -0.025f,
        targetValue = 0.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura"
    )

    val jumpOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val bgBrush = when {
        isSilhouette -> Brush.linearGradient(
            listOf(Color(0xFFEBF0EE), Color(0xFFDCE5E2))
        )
        safeStage == 4 -> Brush.linearGradient(
            listOf(Color(0xFFFFF5D6), Color(0xFFDDF6EA))
        )
        safeStage == 3 -> Brush.linearGradient(
            listOf(Color(0xFFEBFBF3), Color(0xFFFFF7E2))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFFFFF8E8), Color(0xFFE6F7EF))
        )
    }

    val boxModifier = modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.28f))
        .background(bgBrush)
        .then(
            if (interactive || onTap != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    scope.launch {
                        jumpOffset.snapTo(0f)
                        jumpOffset.animateTo(-0.14f, animationSpec = tween(115))
                        jumpOffset.animateTo(
                            0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    onTap?.invoke()
                }
            } else Modifier
        )

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        // Subtle radial aura behind higher evolution stages
        if (!isSilhouette && safeStage >= 3) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val auraColor = if (safeStage == 4) {
                    Color(0xFFF6C65B).copy(alpha = 0.26f)
                } else {
                    Color(0xFF56C999).copy(alpha = 0.24f)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor, Color.Transparent),
                        radius = this.size.minDimension * 0.48f * auraPulse
                    ),
                    radius = this.size.minDimension * 0.48f * auraPulse
                )
            }
        }

        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "Hamster Stage $safeStage",
            contentScale = ContentScale.Fit,
            colorFilter = if (isSilhouette) {
                ColorFilter.tint(Color(0xFF2B3E38).copy(alpha = 0.72f), BlendMode.SrcIn)
            } else null,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.04f)
                .graphicsLayer {
                    val verticalBob = if (isSilhouette) 0f else (floatFactor + jumpOffset.value) * this.size.height
                    translationY = verticalBob
                    if (!isSilhouette) {
                        scaleX = breatheScale
                        scaleY = breatheScale
                    }
                }
        )
    }
}
