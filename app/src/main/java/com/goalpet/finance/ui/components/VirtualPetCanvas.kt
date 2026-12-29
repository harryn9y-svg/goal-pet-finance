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

private data class SpeciesPalette(
    val body: Color,
    val earInner: Color,
    val stroke: Color,
    val scarf: Color,
    val aura: Color,
    val bgStart: Color,
    val bgEnd: Color
)

private fun paletteFor(species: PetSpecies): SpeciesPalette = when (species) {
    PetSpecies.MOCHI -> SpeciesPalette(
        body = Color(0xFFFFFDF7),
        earInner = Color(0xFFF9C6C9),
        stroke = Color(0xFF1F7A5C),
        scarf = Color(0xFFE88D2A),
        aura = Color(0xFF5AD1A4),
        bgStart = Color(0xFFD7F5E9),
        bgEnd = Color(0xFFFFF6E5)
    )
    PetSpecies.KITSUNE -> SpeciesPalette(
        body = Color(0xFFFF9E64),
        earInner = Color(0xFFFFF1E6),
        stroke = Color(0xFFD95D39),
        scarf = Color(0xFFE04F7B),
        aura = Color(0xFFFFB3C6),
        bgStart = Color(0xFFFFE5EC),
        bgEnd = Color(0xFFFFF3E6)
    )
    PetSpecies.POKO -> SpeciesPalette(
        body = Color(0xFF7ED9B8),
        earInner = Color(0xFFD6F5E8),
        stroke = Color(0xFF0E7C7B),
        scarf = Color(0xFF3B82F6),
        aura = Color(0xFF67E8F9),
        bgStart = Color(0xFFD9F4F7),
        bgEnd = Color(0xFFE6FAF2)
    )
}

@Composable
fun VirtualPetAvatar(
    species: PetSpecies,
    stage: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    isSilhouette: Boolean = false,
    interactive: Boolean = false,
    onTap: (() -> Unit)? = null
) {
    val palette = remember(species) { paletteFor(species) }
    val safeStage = stage.coerceIn(0, 4)

    val infinite = rememberInfiniteTransition(label = "pet_idle")
    val floatOffset by infinite.animateFloat(
        initialValue = -0.025f,
        targetValue = 0.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.07f,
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
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val isBlinking = !isSilhouette && blinkPhase in 0.93f..0.98f

    val jumpOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val boxModifier = modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.28f))
        .background(
            if (isSilhouette) {
                Brush.linearGradient(listOf(Color(0xFFEBF0EE), Color(0xFFE2EAE7)))
            } else {
                Brush.linearGradient(listOf(palette.bgStart, palette.bgEnd))
            }
        )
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

            val bodyColor = if (isSilhouette) Color(0xFF334740).copy(alpha = 0.45f) else palette.body
            val strokeColor = if (isSilhouette) Color(0xFF263731).copy(alpha = 0.5f) else palette.stroke
            val strokeW = (w * 0.018f).coerceAtLeast(1.5f)

            // Aura for Stage 3+
            if (safeStage >= 3 && !isSilhouette) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.aura.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(cx, h * 0.52f),
                        radius = w * 0.44f * auraPulse
                    ),
                    radius = w * 0.44f * auraPulse,
                    center = Offset(cx, h * 0.52f)
                )
            }

            // Ground shadow or Royal Cushion (Stage 4)
            if (safeStage >= 4 && !isSilhouette) {
                drawOval(
                    color = Color(0xFFFDE68A),
                    topLeft = Offset(w * 0.22f, h * 0.78f),
                    size = Size(w * 0.56f, h * 0.11f)
                )
                drawOval(
                    color = Color(0xFFD97706),
                    topLeft = Offset(w * 0.22f, h * 0.78f),
                    size = Size(w * 0.56f, h * 0.11f),
                    style = Stroke(width = strokeW * 0.8f)
                )
            } else {
                drawOval(
                    color = Color.Black.copy(alpha = 0.08f),
                    topLeft = Offset(w * 0.28f, h * 0.80f),
                    size = Size(w * 0.44f, h * 0.07f)
                )
            }

            if (safeStage == 0) {
                drawEggStage(w, h, dy, bodyColor, strokeColor, palette.aura, strokeW, isSilhouette)
            } else {
                val stageScale = when (safeStage) {
                    1 -> 0.84f
                    2 -> 0.93f
                    3 -> 1.0f
                    else -> 1.03f
                }
                withTransform({
                    translate(top = dy)
                    scale(stageScale, stageScale, pivot = Offset(cx, h * 0.72f))
                }) {
                    drawLivingPet(
                        species = species,
                        stage = safeStage,
                        w = w,
                        h = h,
                        palette = palette,
                        bodyColor = bodyColor,
                        strokeColor = strokeColor,
                        strokeW = strokeW,
                        isSilhouette = isSilhouette,
                        isBlinking = isBlinking
                    )
                }
            }

            // Sparkles for non-silhouette
            if (!isSilhouette) {
                val spColor = if (safeStage >= 4) Color(0xFFF59E0B) else palette.stroke
                drawSparkle(Offset(w * 0.20f, h * 0.24f - dy * 0.5f), w * 0.045f, spColor.copy(alpha = 0.8f))
                drawSparkle(Offset(w * 0.82f, h * 0.28f + dy * 0.5f), w * 0.035f, palette.aura)
            }
        }
    }
}

private fun DrawScope.drawEggStage(
    w: Float,
    h: Float,
    dy: Float,
    bodyColor: Color,
    strokeColor: Color,
    auraColor: Color,
    strokeW: Float,
    isSilhouette: Boolean
) {
    // Cloud nest
    if (!isSilhouette) {
        drawCircle(Color.White.copy(alpha = 0.92f), w * 0.09f, Offset(w * 0.34f, h * 0.77f))
        drawCircle(Color.White.copy(alpha = 0.92f), w * 0.09f, Offset(w * 0.66f, h * 0.77f))
        drawOval(Color.White.copy(alpha = 0.95f), Offset(w * 0.25f, h * 0.74f), Size(w * 0.50f, h * 0.11f))
    }

    withTransform({ translate(top = dy * 0.6f) }) {
        val eggPath = Path().apply {
            moveTo(w * 0.50f, h * 0.26f)
            cubicTo(w * 0.67f, h * 0.26f, w * 0.72f, h * 0.50f, w * 0.70f, h * 0.66f)
            cubicTo(w * 0.68f, h * 0.77f, w * 0.60f, h * 0.80f, w * 0.50f, h * 0.80f)
            cubicTo(w * 0.40f, h * 0.80f, w * 0.32f, h * 0.77f, w * 0.30f, h * 0.66f)
            cubicTo(w * 0.28f, h * 0.50f, w * 0.33f, h * 0.26f, w * 0.50f, h * 0.26f)
            close()
        }
        drawPath(eggPath, color = bodyColor)
        if (!isSilhouette) {
            drawCircle(auraColor.copy(alpha = 0.4f), w * 0.06f, Offset(w * 0.44f, h * 0.46f))
            drawCircle(auraColor.copy(alpha = 0.3f), w * 0.045f, Offset(w * 0.58f, h * 0.56f))
            drawOval(Color.White.copy(alpha = 0.7f), Offset(w * 0.38f, h * 0.36f), Size(w * 0.06f, h * 0.12f))
        }
        drawPath(eggPath, color = strokeColor, style = Stroke(width = strokeW))
    }
}

private fun DrawScope.drawLivingPet(
    species: PetSpecies,
    stage: Int,
    w: Float,
    h: Float,
    palette: SpeciesPalette,
    bodyColor: Color,
    strokeColor: Color,
    strokeW: Float,
    isSilhouette: Boolean,
    isBlinking: Boolean
) {
    // Stage 3+ Wings behind body
    if (stage >= 3) {
        val wingColor = if (isSilhouette) bodyColor else Color.White.copy(alpha = 0.95f)
        val leftWing = Path().apply {
            moveTo(w * 0.28f, h * 0.54f)
            cubicTo(w * 0.12f, h * 0.42f, w * 0.10f, h * 0.58f, w * 0.22f, h * 0.65f)
            cubicTo(w * 0.16f, h * 0.68f, w * 0.20f, h * 0.73f, w * 0.30f, h * 0.66f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(w * 0.72f, h * 0.54f)
            cubicTo(w * 0.88f, h * 0.42f, w * 0.90f, h * 0.58f, w * 0.78f, h * 0.65f)
            cubicTo(w * 0.84f, h * 0.68f, w * 0.80f, h * 0.73f, w * 0.70f, h * 0.66f)
            close()
        }
        drawPath(leftWing, wingColor)
        drawPath(leftWing, strokeColor, style = Stroke(width = strokeW * 0.8f))
        drawPath(rightWing, wingColor)
        drawPath(rightWing, strokeColor, style = Stroke(width = strokeW * 0.8f))
    }

    // Species ears / shell / tail
    when (species) {
        PetSpecies.MOCHI -> {
            drawTriangleEar(w, h, left = true, tall = false, bodyColor, palette.earInner, strokeColor, strokeW, isSilhouette)
            drawTriangleEar(w, h, left = false, tall = false, bodyColor, palette.earInner, strokeColor, strokeW, isSilhouette)
        }
        PetSpecies.KITSUNE -> {
            // Fluffy fox tail
            val tail = Path().apply {
                moveTo(w * 0.66f, h * 0.72f)
                cubicTo(w * 0.86f, h * 0.70f, w * 0.90f, h * 0.50f, w * 0.76f, h * 0.48f)
                cubicTo(w * 0.80f, h * 0.56f, w * 0.74f, h * 0.62f, w * 0.65f, h * 0.64f)
                close()
            }
            drawPath(tail, bodyColor)
            drawPath(tail, strokeColor, style = Stroke(width = strokeW * 0.85f))
            drawTriangleEar(w, h, left = true, tall = true, bodyColor, palette.earInner, strokeColor, strokeW, isSilhouette)
            drawTriangleEar(w, h, left = false, tall = true, bodyColor, palette.earInner, strokeColor, strokeW, isSilhouette)
        }
        PetSpecies.POKO -> {
            val shellColor = if (isSilhouette) bodyColor else Color(0xFF0F766E)
            drawOval(shellColor, Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.36f))
            drawOval(strokeColor, Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.36f), style = Stroke(width = strokeW))
        }
    }

    // Chubby body
    val bodyPath = Path().apply {
        moveTo(w * 0.29f, h * 0.58f)
        cubicTo(w * 0.29f, h * 0.39f, w * 0.37f, h * 0.29f, w * 0.50f, h * 0.29f)
        cubicTo(w * 0.63f, h * 0.29f, w * 0.71f, h * 0.39f, w * 0.71f, h * 0.58f)
        cubicTo(w * 0.71f, h * 0.74f, w * 0.63f, h * 0.79f, w * 0.50f, h * 0.79f)
        cubicTo(w * 0.37f, h * 0.79f, w * 0.29f, h * 0.74f, w * 0.29f, h * 0.58f)
        close()
    }
    drawPath(bodyPath, bodyColor)
    if (!isSilhouette) {
        drawOval(Color.White.copy(alpha = 0.5f), Offset(w * 0.37f, h * 0.57f), Size(w * 0.26f, h * 0.18f))
    }
    drawPath(bodyPath, strokeColor, style = Stroke(width = strokeW))

    // Little paws
    drawOval(bodyColor, Offset(w * 0.34f, h * 0.74f), Size(w * 0.11f, h * 0.065f))
    drawOval(strokeColor, Offset(w * 0.34f, h * 0.74f), Size(w * 0.11f, h * 0.065f), style = Stroke(width = strokeW * 0.85f))
    drawOval(bodyColor, Offset(w * 0.55f, h * 0.74f), Size(w * 0.11f, h * 0.065f))
    drawOval(strokeColor, Offset(w * 0.55f, h * 0.74f), Size(w * 0.11f, h * 0.065f), style = Stroke(width = strokeW * 0.85f))

    // Face
    if (!isSilhouette) {
        val eyeY = h * 0.49f
        val leftEyeX = w * 0.415f
        val rightEyeX = w * 0.585f
        val eyeR = w * 0.034f
        if (isBlinking) {
            drawLine(Color(0xFF14211D), Offset(leftEyeX - eyeR, eyeY), Offset(leftEyeX + eyeR, eyeY), strokeW, StrokeCap.Round)
            drawLine(Color(0xFF14211D), Offset(rightEyeX - eyeR, eyeY), Offset(rightEyeX + eyeR, eyeY), strokeW, StrokeCap.Round)
        } else {
            drawCircle(Color(0xFF14211D), eyeR, Offset(leftEyeX, eyeY))
            drawCircle(Color.White, eyeR * 0.36f, Offset(leftEyeX - eyeR * 0.3f, eyeY - eyeR * 0.3f))
            drawCircle(Color(0xFF14211D), eyeR, Offset(rightEyeX, eyeY))
            drawCircle(Color.White, eyeR * 0.36f, Offset(rightEyeX - eyeR * 0.3f, eyeY - eyeR * 0.3f))
        }
        // Blush cheeks
        drawOval(Color(0xFFFB7185).copy(alpha = 0.42f), Offset(w * 0.32f, h * 0.52f), Size(w * 0.065f, h * 0.035f))
        drawOval(Color(0xFFFB7185).copy(alpha = 0.42f), Offset(w * 0.615f, h * 0.52f), Size(w * 0.065f, h * 0.035f))
        // Cute smile
        val smile = Path().apply {
            moveTo(w * 0.465f, h * 0.535f)
            quadraticTo(w * 0.483f, h * 0.560f, w * 0.50f, h * 0.542f)
            quadraticTo(w * 0.517f, h * 0.560f, w * 0.535f, h * 0.535f)
        }
        drawPath(smile, Color(0xFF14211D), style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round))
    }

    // Stage 1: Sprout leaf on head
    if (stage == 1 && !isSilhouette) {
        drawLine(Color(0xFF1F7A5C), Offset(w * 0.50f, h * 0.29f), Offset(w * 0.53f, h * 0.22f), strokeW, StrokeCap.Round)
        drawOval(Color(0xFF34D399), Offset(w * 0.51f, h * 0.19f), Size(w * 0.08f, h * 0.045f))
        drawOval(Color(0xFF10B981), Offset(w * 0.43f, h * 0.21f), Size(w * 0.07f, h * 0.04f))
    }

    // Stage 2+: Cozy Scarf
    if (stage >= 2 && !isSilhouette) {
        val scarfPath = Path().apply {
            moveTo(w * 0.33f, h * 0.60f)
            quadraticTo(w * 0.50f, h * 0.68f, w * 0.67f, h * 0.60f)
            quadraticTo(w * 0.65f, h * 0.67f, w * 0.50f, h * 0.71f)
            quadraticTo(w * 0.35f, h * 0.67f, w * 0.33f, h * 0.60f)
            close()
        }
        drawPath(scarfPath, palette.scarf)
        drawCircle(Color(0xFFFDE68A), w * 0.025f, Offset(w * 0.50f, h * 0.66f))
    }

    // Stage 4: Golden Crown
    if (stage >= 4) {
        val crownColor = if (isSilhouette) bodyColor else Color(0xFFFBBF24)
        val crownStroke = if (isSilhouette) strokeColor else Color(0xFFB45309)
        val crown = Path().apply {
            moveTo(w * 0.40f, h * 0.28f)
            lineTo(w * 0.38f, h * 0.18f)
            lineTo(w * 0.45f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.55f, h * 0.22f)
            lineTo(w * 0.62f, h * 0.18f)
            lineTo(w * 0.60f, h * 0.28f)
            close()
        }
        drawPath(crown, crownColor)
        drawPath(crown, crownStroke, style = Stroke(width = strokeW * 0.8f, join = StrokeJoin.Round))
        if (!isSilhouette) {
            drawCircle(Color(0xFF10B981), w * 0.018f, Offset(w * 0.50f, h * 0.23f))
        }
    }
}

private fun DrawScope.drawTriangleEar(
    w: Float,
    h: Float,
    left: Boolean,
    tall: Boolean,
    bodyColor: Color,
    innerColor: Color,
    strokeColor: Color,
    strokeW: Float,
    isSilhouette: Boolean
) {
    val tipY = if (tall) h * 0.18f else h * 0.22f
    val outerX = if (left) (if (tall) w * 0.22f else w * 0.26f) else (if (tall) w * 0.78f else w * 0.74f)
    val baseOuterX = if (left) w * 0.31f else w * 0.69f
    val baseInnerX = if (left) w * 0.43f else w * 0.57f

    val ear = Path().apply {
        moveTo(baseOuterX, h * 0.40f)
        lineTo(outerX, tipY)
        lineTo(baseInnerX, h * 0.31f)
        close()
    }
    drawPath(ear, bodyColor)
    if (!isSilhouette) {
        val inner = Path().apply {
            moveTo(if (left) w * 0.32f else w * 0.68f, h * 0.37f)
            lineTo(if (left) outerX + w * 0.03f else outerX - w * 0.03f, tipY + h * 0.045f)
            lineTo(if (left) w * 0.40f else w * 0.60f, h * 0.32f)
            close()
        }
        drawPath(inner, innerColor)
    }
    drawPath(ear, strokeColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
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
