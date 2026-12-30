package com.goalpet.finance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.PetSpecies
import kotlinx.coroutines.launch

/**
 * Signature 5-Stage Evolution Hamster drawn with pure Jetpack Compose Canvas (0 KB image bloat, 60fps).
 * Stage 0 (0%):   Glowing Mint Acorn Crystal Egg with sleeping baby hamster silhouette inside
 * Stage 1 (25%):  Baby Hamster with glossy eyes holding a sunflower seed
 * Stage 2 (50%):  Chubby Hamster with puffy cheeks, warm amber scarf & golden star coin
 * Stage 3 (75%):  Floating Guardian Hamster with pastel wings, star hairclip & emerald-gold aura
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

    val infinite = rememberInfiniteTransition(label = "hamster_idle")
    val floatOffset by infinite.animateFloat(
        initialValue = -0.024f,
        targetValue = 0.024f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    val cheekPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cheek"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura"
    )
    val blinkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val isBlinking = !isSilhouette && blinkPhase in 0.93f..0.98f

    val jumpOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val bgBrush = if (isSilhouette) {
        Brush.linearGradient(listOf(Color(0xFFEBF0EE), Color(0xFFE0E8E5)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFFFF4DC), Color(0xFFE4F7EE)))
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
                        jumpOffset.animateTo(-0.14f, tween(130))
                        jumpOffset.animateTo(
                            0f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    onTap?.invoke()
                }
            } else {
                Modifier
            }
        )

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val dy = if (isSilhouette) 0f else (floatOffset + jumpOffset.value) * h
            val strokeW = (w * 0.018f).coerceAtLeast(1.4f)

            val furColor = if (isSilhouette) Color(0xFF334740).copy(alpha = 0.45f) else Color(0xFFF3BC7E)
            val earColor = if (isSilhouette) Color(0xFF334740).copy(alpha = 0.45f) else Color(0xFFE59F5B)
            val strokeColor = if (isSilhouette) Color(0xFF263731).copy(alpha = 0.5f) else Color(0xFF8C4E1F)
            val creamColor = if (isSilhouette) Color(0xFF334740).copy(alpha = 0.35f) else Color(0xFFFFFDF7)

            // Radiant Aura for Stage 3+
            if (safeStage >= 3 && !isSilhouette) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6EE7B7).copy(alpha = 0.48f), Color(0xFFFDE68A).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cx, h * 0.52f),
                        radius = w * 0.45f * auraPulse
                    ),
                    radius = w * 0.45f * auraPulse,
                    center = Offset(cx, h * 0.52f)
                )
            }

            // Ground Shadow or Fluffy Mint-Gold Royal Cushion (Stage 4)
            if (safeStage >= 4 && !isSilhouette) {
                drawOval(
                    color = Color(0xFF86D9C0),
                    topLeft = Offset(w * 0.17f, h * 0.72f),
                    size = Size(w * 0.66f, h * 0.16f)
                )
                drawOval(
                    color = Color(0xFF1F7A5C),
                    topLeft = Offset(w * 0.17f, h * 0.72f),
                    size = Size(w * 0.66f, h * 0.16f),
                    style = Stroke(width = strokeW)
                )
                // Golden tassels
                drawCircle(Color(0xFFFBBF24), w * 0.032f, Offset(w * 0.18f, h * 0.81f))
                drawCircle(Color(0xFFFBBF24), w * 0.032f, Offset(w * 0.82f, h * 0.81f))
                drawCircle(Color(0xFFFBBF24), w * 0.03f, Offset(cx, h * 0.88f))
            } else {
                drawOval(
                    color = Color.Black.copy(alpha = 0.08f),
                    topLeft = Offset(w * 0.28f, h * 0.81f),
                    size = Size(w * 0.44f, h * 0.07f)
                )
            }

            if (safeStage == 0) {
                drawAcornEggStage(w, h, dy, strokeW, isSilhouette)
            } else {
                val stageScale = when (safeStage) {
                    1 -> 0.84f
                    2 -> 0.94f
                    3 -> 0.98f
                    else -> 1.0f
                }
                withTransform({
                    translate(top = dy)
                    scale(stageScale, stageScale, pivot = Offset(cx, h * 0.72f))
                }) {
                    drawEvolutionHamster(
                        stage = safeStage,
                        w = w,
                        h = h,
                        furColor = furColor,
                        earColor = earColor,
                        creamColor = creamColor,
                        strokeColor = strokeColor,
                        strokeW = strokeW,
                        cheekPulse = if (isSilhouette) 1f else cheekPulse,
                        isSilhouette = isSilhouette,
                        isBlinking = isBlinking
                    )
                }
            }

            // Sparkles & Confetti
            if (!isSilhouette) {
                drawHamsterSparkle(Offset(w * 0.18f, h * 0.24f - dy * 0.4f), w * 0.042f, Color(0xFFF59E0B))
                drawHamsterSparkle(Offset(w * 0.82f, h * 0.26f + dy * 0.4f), w * 0.036f, Color(0xFF34D399))
                if (safeStage >= 4) {
                    drawCircle(Color(0xFFFB7185), w * 0.02f, Offset(w * 0.22f, h * 0.40f))
                    drawCircle(Color(0xFF60A5FA), w * 0.02f, Offset(w * 0.80f, h * 0.42f))
                }
            }
        }
    }
}

private fun DrawScope.drawAcornEggStage(
    w: Float,
    h: Float,
    dy: Float,
    strokeW: Float,
    isSilhouette: Boolean
) {
    val eggFill = if (isSilhouette) Color(0xFF334740).copy(alpha = 0.45f) else Color(0xFFB5F0DC)
    val capFill = if (isSilhouette) Color(0xFF263731).copy(alpha = 0.55f) else Color(0xFF6ECBA9)
    val outline = if (isSilhouette) Color(0xFF263731).copy(alpha = 0.6f) else Color(0xFF1F7A5C)

    withTransform({ translate(top = dy * 0.65f) }) {
        // Glassy Mint Acorn Body
        val body = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.68f, h * 0.28f, w * 0.72f, h * 0.52f, w * 0.70f, h * 0.66f)
            cubicTo(w * 0.68f, h * 0.77f, w * 0.60f, h * 0.80f, w * 0.50f, h * 0.80f)
            cubicTo(w * 0.40f, h * 0.80f, w * 0.32f, h * 0.77f, w * 0.30f, h * 0.66f)
            cubicTo(w * 0.28f, h * 0.52f, w * 0.32f, h * 0.28f, w * 0.50f, h * 0.28f)
            close()
        }
        drawPath(body, eggFill)

        // Sleeping mini hamster silhouette inside the crystal acorn
        if (!isSilhouette) {
            drawCircle(Color(0xFF47B38C).copy(alpha = 0.42f), w * 0.045f, Offset(w * 0.42f, h * 0.52f))
            drawCircle(Color(0xFF47B38C).copy(alpha = 0.42f), w * 0.045f, Offset(w * 0.58f, h * 0.52f))
            drawOval(Color(0xFF47B38C).copy(alpha = 0.45f), Offset(w * 0.38f, h * 0.52f), Size(w * 0.24f, h * 0.21f))
            drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.35f, h * 0.46f), Size(w * 0.06f, h * 0.14f))
        }

        // Acorn Cap
        val cap = Path().apply {
            moveTo(w * 0.29f, h * 0.44f)
            quadraticTo(w * 0.50f, h * 0.35f, w * 0.71f, h * 0.44f)
            cubicTo(w * 0.69f, h * 0.31f, w * 0.60f, h * 0.26f, w * 0.50f, h * 0.26f)
            cubicTo(w * 0.40f, h * 0.26f, w * 0.31f, h * 0.31f, w * 0.29f, h * 0.44f)
            close()
        }
        drawPath(cap, capFill)
        drawLine(outline, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.53f, h * 0.19f), strokeW * 1.4f, StrokeCap.Round)
        drawPath(body, outline, style = Stroke(width = strokeW))
        drawPath(cap, outline, style = Stroke(width = strokeW))
    }
}

private fun DrawScope.drawEvolutionHamster(
    stage: Int,
    w: Float,
    h: Float,
    furColor: Color,
    earColor: Color,
    creamColor: Color,
    strokeColor: Color,
    strokeW: Float,
    cheekPulse: Float,
    isSilhouette: Boolean,
    isBlinking: Boolean
) {
    // Stage 3+: Pastel Angel Wings behind body
    if (stage >= 3) {
        val wingColor = if (isSilhouette) furColor else Color(0xFFF0FDF8)
        val wingOutline = if (isSilhouette) strokeColor else Color(0xFF34B388)
        val leftWing = Path().apply {
            moveTo(w * 0.27f, h * 0.50f)
            cubicTo(w * 0.10f, h * 0.36f, w * 0.09f, h * 0.55f, w * 0.21f, h * 0.62f)
            cubicTo(w * 0.15f, h * 0.66f, w * 0.19f, h * 0.72f, w * 0.29f, h * 0.64f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(w * 0.73f, h * 0.50f)
            cubicTo(w * 0.90f, h * 0.36f, w * 0.91f, h * 0.55f, w * 0.79f, h * 0.62f)
            cubicTo(w * 0.85f, h * 0.66f, w * 0.81f, h * 0.72f, w * 0.71f, h * 0.64f)
            close()
        }
        drawPath(leftWing, wingColor)
        drawPath(leftWing, wingOutline, style = Stroke(width = strokeW * 0.85f))
        drawPath(rightWing, wingColor)
        drawPath(rightWing, wingOutline, style = Stroke(width = strokeW * 0.85f))
    }

    // Round Hamster Ears
    val leftEarCenter = Offset(w * 0.33f, h * 0.34f)
    val rightEarCenter = Offset(w * 0.67f, h * 0.34f)
    drawCircle(earColor, w * 0.075f, leftEarCenter)
    drawCircle(strokeColor, w * 0.075f, leftEarCenter, style = Stroke(width = strokeW))
    drawCircle(earColor, w * 0.075f, rightEarCenter)
    drawCircle(strokeColor, w * 0.075f, rightEarCenter, style = Stroke(width = strokeW))
    if (!isSilhouette) {
        drawCircle(Color(0xFFF9B8C0), w * 0.04f, leftEarCenter)
        drawCircle(Color(0xFFF9B8C0), w * 0.04f, rightEarCenter)
    }

    // Chubby Hamster Body
    drawOval(furColor, Offset(w * 0.25f, h * 0.31f), Size(w * 0.50f, h * 0.48f))
    if (!isSilhouette) {
        // Cream belly & lower face mask
        drawOval(creamColor, Offset(w * 0.33f, h * 0.47f), Size(w * 0.34f, h * 0.31f))
        // Puffy animated cheeks!
        val cr = w * 0.082f * cheekPulse
        drawCircle(creamColor, cr, Offset(w * 0.33f, h * 0.54f))
        drawCircle(creamColor, cr, Offset(w * 0.67f, h * 0.54f))
        // Rosy blush
        drawOval(Color(0xFFFB7185).copy(alpha = 0.48f), Offset(w * 0.29f, h * 0.53f), Size(w * 0.07f, h * 0.038f))
        drawOval(Color(0xFFFB7185).copy(alpha = 0.48f), Offset(w * 0.64f, h * 0.53f), Size(w * 0.07f, h * 0.038f))
    }
    drawOval(strokeColor, Offset(w * 0.25f, h * 0.31f), Size(w * 0.50f, h * 0.48f), style = Stroke(width = strokeW))

    // Cute Little Feet
    drawOval(creamColor, Offset(w * 0.34f, h * 0.74f), Size(w * 0.11f, h * 0.06f))
    drawOval(strokeColor, Offset(w * 0.34f, h * 0.74f), Size(w * 0.11f, h * 0.06f), style = Stroke(width = strokeW * 0.8f))
    drawOval(creamColor, Offset(w * 0.55f, h * 0.74f), Size(w * 0.11f, h * 0.06f))
    drawOval(strokeColor, Offset(w * 0.55f, h * 0.74f), Size(w * 0.11f, h * 0.06f), style = Stroke(width = strokeW * 0.8f))

    // Face
    if (!isSilhouette) {
        val eyeY = h * 0.48f
        val leftX = w * 0.415f
        val rightX = w * 0.585f
        val eyeR = w * 0.034f
        if (isBlinking) {
            drawLine(Color(0xFF2B2118), Offset(leftX - eyeR, eyeY), Offset(leftX + eyeR, eyeY), strokeW, StrokeCap.Round)
            drawLine(Color(0xFF2B2118), Offset(rightX - eyeR, eyeY), Offset(rightX + eyeR, eyeY), strokeW, StrokeCap.Round)
        } else {
            drawCircle(Color(0xFF2B2118), eyeR, Offset(leftX, eyeY))
            drawCircle(Color.White, eyeR * 0.36f, Offset(leftX - eyeR * 0.28f, eyeY - eyeR * 0.28f))
            drawCircle(Color(0xFF2B2118), eyeR, Offset(rightX, eyeY))
            drawCircle(Color.White, eyeR * 0.36f, Offset(rightX - eyeR * 0.28f, eyeY - eyeR * 0.28f))
        }
        // Tiny pink nose + happy smile
        drawOval(Color(0xFFF472B6), Offset(w * 0.48f, h * 0.515f), Size(w * 0.04f, h * 0.025f))
        val smile = Path().apply {
            moveTo(w * 0.465f, h * 0.55f)
            quadraticTo(w * 0.483f, h * 0.575f, w * 0.50f, h * 0.558f)
            quadraticTo(w * 0.517f, h * 0.575f, w * 0.535f, h * 0.55f)
        }
        drawPath(smile, Color(0xFF2B2118), style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))
    }

    // Stage 1: Holding a Sunflower Seed
    if (stage == 1 && !isSilhouette) {
        drawOval(Color(0xFF4B5563), Offset(w * 0.465f, h * 0.61f), Size(w * 0.07f, h * 0.105f))
        drawLine(Color(0xFFE5E7EB), Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.705f), strokeW * 0.9f, StrokeCap.Round)
    }

    // Stage 2: Cozy Warm Amber Scarf + Golden Star Coin
    if (stage == 2 && !isSilhouette) {
        val scarf = Path().apply {
            moveTo(w * 0.31f, h * 0.59f)
            quadraticTo(w * 0.50f, h * 0.67f, w * 0.69f, h * 0.59f)
            quadraticTo(w * 0.67f, h * 0.66f, w * 0.50f, h * 0.70f)
            quadraticTo(w * 0.33f, h * 0.66f, w * 0.31f, h * 0.59f)
            close()
        }
        drawPath(scarf, Color(0xFFE0842A))
        drawCircle(Color(0xFFFBBF24), w * 0.072f, Offset(w * 0.50f, h * 0.68f))
        drawCircle(Color(0xFFB45309), w * 0.072f, Offset(w * 0.50f, h * 0.68f), style = Stroke(width = strokeW * 0.8f))
        drawHamsterSparkle(Offset(w * 0.50f, h * 0.68f), w * 0.036f, Color(0xFFFFFBEB))
    }

    // Stage 3: Mint Star Hairclip
    if (stage == 3 && !isSilhouette) {
        drawHamsterSparkle(Offset(w * 0.62f, h * 0.35f), w * 0.048f, Color(0xFF5AD1A4))
    }

    // Stage 4: Royal Golden Crown
    if (stage >= 4) {
        val crownColor = if (isSilhouette) furColor else Color(0xFFFBBF24)
        val crownStroke = if (isSilhouette) strokeColor else Color(0xFFB45309)
        val crown = Path().apply {
            moveTo(w * 0.40f, h * 0.31f)
            lineTo(w * 0.38f, h * 0.20f)
            lineTo(w * 0.45f, h * 0.25f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.55f, h * 0.25f)
            lineTo(w * 0.62f, h * 0.20f)
            lineTo(w * 0.60f, h * 0.31f)
            close()
        }
        drawPath(crown, crownColor)
        drawPath(crown, crownStroke, style = Stroke(width = strokeW * 0.8f, join = StrokeJoin.Round))
        if (!isSilhouette) {
            drawCircle(Color(0xFF10B981), w * 0.018f, Offset(w * 0.50f, h * 0.255f))
        }
    }
}

private fun DrawScope.drawHamsterSparkle(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(p, color)
}
