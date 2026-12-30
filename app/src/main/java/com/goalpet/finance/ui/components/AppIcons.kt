package com.goalpet.finance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.AppVisualStyle
import com.goalpet.finance.ui.theme.LocalAppExtendedColors

enum class AppIconType {
    GOALS,
    WALLETS,
    TRANSACTIONS,
    INSIGHTS,
    SETTINGS,
    PLUS,
    BUDGET,
    RECURRING,
    MIC
}

/**
 * Lightweight, theme-adaptive cute vector icons drawn with pure Jetpack Compose Canvas.
 * Automatically adapts to the user's selected AppVisualStyle:
 * - CALM_SAGE: Soft Duotone Rounded (soft pastel fill + clean rounded strokes)
 * - OBSIDIAN_LUXURY: Minimal Pill Glow (crisp thin strokes + glowing pill highlight when active)
 * - WARM_BENTO: Kawaii Chubby Sticker (bold espresso outline + cheerful pastel fill)
 */
@Composable
fun ThemeAdaptiveIcon(
    type: AppIconType,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
) {
    val ext = LocalAppExtendedColors.current
    val style = ext.visualStyle
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val strokeColor = when {
        style == AppVisualStyle.WARM_BENTO && selected -> Color(0xFF1F2430)
        style == AppVisualStyle.WARM_BENTO -> tint
        else -> tint
    }
    val fillAlpha = when (style) {
        AppVisualStyle.CALM_SAGE -> if (selected) 0.24f else 0.10f
        AppVisualStyle.OBSIDIAN_LUXURY -> if (selected) 0.18f else 0.0f
        AppVisualStyle.WARM_BENTO -> if (selected) 0.85f else 0.25f
    }
    val fillColor = when (style) {
        AppVisualStyle.WARM_BENTO -> when (type) {
            AppIconType.GOALS -> Color(0xFFF6C945)
            AppIconType.WALLETS -> Color(0xFFD9F4E8)
            AppIconType.TRANSACTIONS -> Color(0xFFFFE4DE)
            AppIconType.INSIGHTS -> Color(0xFFDCE8FF)
            else -> primary.copy(alpha = 0.25f)
        }
        else -> if (selected) primary else tint
    }.copy(alpha = fillAlpha)

    val containerModifier = if (style == AppVisualStyle.OBSIDIAN_LUXURY && selected) {
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(primary.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    } else {
        modifier
    }

    Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = when (style) {
                AppVisualStyle.WARM_BENTO -> (w * 0.09f).coerceAtLeast(1.9f)
                AppVisualStyle.OBSIDIAN_LUXURY -> (w * 0.075f).coerceAtLeast(1.6f)
                AppVisualStyle.CALM_SAGE -> (w * 0.085f).coerceAtLeast(1.8f)
            }
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (type) {
                AppIconType.GOALS -> {
                    val c = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(fillColor, w * 0.39f, c)
                    drawCircle(strokeColor, w * 0.39f, c, style = stroke)
                    drawCircle(if (selected) primary else strokeColor, w * 0.17f, c)
                }

                AppIconType.WALLETS -> {
                    val topLeft = Offset(w * 0.12f, h * 0.24f)
                    val rectSize = Size(w * 0.76f, h * 0.54f)
                    val cr = CornerRadius(w * 0.16f, w * 0.16f)
                    drawRoundRect(fillColor, topLeft, rectSize, cr)
                    drawRoundRect(strokeColor, topLeft, rectSize, cr, style = stroke)
                    drawCircle(if (selected) secondary else strokeColor, w * 0.07f, Offset(w * 0.70f, h * 0.51f))
                }

                AppIconType.TRANSACTIONS -> {
                    val topLeft = Offset(w * 0.20f, h * 0.14f)
                    val rectSize = Size(w * 0.60f, h * 0.72f)
                    val cr = CornerRadius(w * 0.14f, w * 0.14f)
                    drawRoundRect(fillColor, topLeft, rectSize, cr)
                    drawRoundRect(strokeColor, topLeft, rectSize, cr, style = stroke)
                    drawLine(strokeColor, Offset(w * 0.34f, h * 0.37f), Offset(w * 0.66f, h * 0.37f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.34f, h * 0.67f), Offset(w * 0.52f, h * 0.67f), sw, StrokeCap.Round)
                }

                AppIconType.INSIGHTS -> {
                    val arcTopLeft = Offset(w * 0.14f, h * 0.14f)
                    val arcSize = Size(w * 0.72f, h * 0.72f)
                    drawOval(fillColor, arcTopLeft, arcSize)
                    drawArc(strokeColor, startAngle = 0f, sweepAngle = 270f, useCenter = true, topLeft = arcTopLeft, size = arcSize, style = stroke)
                    drawArc(
                        color = if (selected) secondary else strokeColor,
                        startAngle = -85f,
                        sweepAngle = 80f,
                        useCenter = true,
                        topLeft = Offset(w * 0.19f, h * 0.09f),
                        size = arcSize,
                        style = stroke
                    )
                }

                AppIconType.SETTINGS -> {
                    val c = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(fillColor, w * 0.34f, c)
                    drawCircle(strokeColor, w * 0.34f, c, style = stroke)
                    drawCircle(strokeColor, w * 0.13f, c, style = stroke)
                    // 4 subtle gear notches
                    drawLine(strokeColor, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.18f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.5f, h * 0.82f), Offset(w * 0.5f, h * 0.92f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.18f, h * 0.5f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.82f, h * 0.5f), Offset(w * 0.92f, h * 0.5f), sw, StrokeCap.Round)
                }

                AppIconType.PLUS -> {
                    drawLine(strokeColor, Offset(w * 0.5f, h * 0.20f), Offset(w * 0.5f, h * 0.80f), sw * 1.25f, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.20f, h * 0.5f), Offset(w * 0.80f, h * 0.5f), sw * 1.25f, StrokeCap.Round)
                }

                AppIconType.BUDGET -> {
                    val p = Path().apply {
                        moveTo(w * 0.5f, h * 0.14f)
                        lineTo(w * 0.84f, h * 0.36f)
                        lineTo(w * 0.76f, h * 0.84f)
                        lineTo(w * 0.24f, h * 0.84f)
                        lineTo(w * 0.16f, h * 0.36f)
                        close()
                    }
                    drawPath(p, fillColor)
                    drawPath(p, strokeColor, style = stroke)
                }

                AppIconType.RECURRING -> {
                    val arcSize = Size(w * 0.68f, h * 0.68f)
                    val tl = Offset(w * 0.16f, h * 0.16f)
                    drawArc(strokeColor, 20f, 145f, false, tl, arcSize, style = stroke)
                    drawArc(strokeColor, 200f, 145f, false, tl, arcSize, style = stroke)
                }

                AppIconType.MIC -> {
                    val capsuleTopLeft = Offset(w * 0.36f, h * 0.14f)
                    val capsuleSize = Size(w * 0.28f, h * 0.44f)
                    val cr = CornerRadius(w * 0.14f, w * 0.14f)
                    drawRoundRect(fillColor, capsuleTopLeft, capsuleSize, cr)
                    drawRoundRect(strokeColor, capsuleTopLeft, capsuleSize, cr, style = stroke)
                    drawArc(
                        color = strokeColor,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.24f, h * 0.34f),
                        size = Size(w * 0.52f, h * 0.38f),
                        style = stroke
                    )
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.36f, h * 0.86f), Offset(w * 0.64f, h * 0.86f), sw, StrokeCap.Round)
                }
            }
        }
    }
}
