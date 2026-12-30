package com.goalpet.finance.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.AppVisualStyle

@Immutable
data class AppExtendedColors(
    val visualStyle: AppVisualStyle,
    val expenseAccent: Color,
    val transferAccent: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOnContent: Color,
    val cardBorderColor: Color,
    val cardBorderWidth: Dp
)

val LocalAppExtendedColors = staticCompositionLocalOf {
    AppExtendedColors(
        visualStyle = AppVisualStyle.CALM_SAGE,
        expenseAccent = Color(0xFF3B5B76),
        transferAccent = Color(0xFF5C6BC0),
        heroStart = Color(0xFF1F7A5C),
        heroEnd = Color(0xFF145842),
        heroOnContent = Color.White,
        cardBorderColor = Color(0xFFDCE5E1),
        cardBorderWidth = 1.dp
    )
}

// 1. Calm Organic Sage (Light & Dark with proper surface tonal separation)
private val SageLightScheme = lightColorScheme(
    primary = Color(0xFF1F7A5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5E8),
    onPrimaryContainer = Color(0xFF0A3828),
    secondary = Color(0xFFC27803),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0D4),
    onSecondaryContainer = Color(0xFF472A00),
    background = Color(0xFFF2F6F4),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE7EFEA),
    onBackground = Color(0xFF14211D),
    onSurface = Color(0xFF14211D),
    onSurfaceVariant = Color(0xFF4F635C),
    outline = Color(0xFFB5C4BD),
    outlineVariant = Color(0xFFD9E3DE)
)

private val SageDarkScheme = darkColorScheme(
    primary = Color(0xFF5AD1A4),
    onPrimary = Color(0xFF053826),
    primaryContainer = Color(0xFF134836),
    onPrimaryContainer = Color(0xFFD6F5E8),
    secondary = Color(0xFFF5B841),
    onSecondary = Color(0xFF3E2600),
    secondaryContainer = Color(0xFF4A3410),
    onSecondaryContainer = Color(0xFFFFE7B8),
    background = Color(0xFF0C1412),
    surface = Color(0xFF15221E),
    surfaceVariant = Color(0xFF1E302A),
    onBackground = Color(0xFFE7F0EC),
    onSurface = Color(0xFFE7F0EC),
    onSurfaceVariant = Color(0xFFA7B8B1),
    outline = Color(0xFF4B6058),
    outlineVariant = Color(0xFF283A33)
)

// 2. Obsidian Fintech Luxury (Dark-first Carbon + Champagne Gold + Electric Mint)
private val ObsidianScheme = darkColorScheme(
    primary = Color(0xFFE5B969),
    onPrimary = Color(0xFF12100A),
    primaryContainer = Color(0xFF342B18),
    onPrimaryContainer = Color(0xFFFCE7BD),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E1E),
    secondaryContainer = Color(0xFF103528),
    onSecondaryContainer = Color(0xFFA7F3D0),
    background = Color(0xFF0A0D10),
    surface = Color(0xFF141A21),
    surfaceVariant = Color(0xFF1D2630),
    onBackground = Color(0xFFF3F6F8),
    onSurface = Color(0xFFF3F6F8),
    onSurfaceVariant = Color(0xFF93A1B0),
    outline = Color(0xFF3D4B59),
    outlineVariant = Color(0xFF232D38)
)

// 3. Warm Cozy Neo-Bento (Warm Linen + Terracotta Coral + Butter Gold + Espresso Ink)
private val BentoLightScheme = lightColorScheme(
    primary = Color(0xFFE05A47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3DD),
    onPrimaryContainer = Color(0xFF4A130B),
    secondary = Color(0xFFD99B16),
    onSecondary = Color(0xFF1F2430),
    secondaryContainer = Color(0xFFFFF2C2),
    onSecondaryContainer = Color(0xFF3E2C00),
    background = Color(0xFFFAF5EC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1E9DC),
    onBackground = Color(0xFF1F2430),
    onSurface = Color(0xFF1F2430),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0xFF1F2430),
    outlineVariant = Color(0xFF2B3140)
)

private val BentoDarkScheme = darkColorScheme(
    primary = Color(0xFFFF8270),
    onPrimary = Color(0xFF3B0C06),
    primaryContainer = Color(0xFF542019),
    onPrimaryContainer = Color(0xFFFFDAD4),
    secondary = Color(0xFFF6C945),
    onSecondary = Color(0xFF2A2000),
    secondaryContainer = Color(0xFF4A3B0E),
    onSecondaryContainer = Color(0xFFFFEBA8),
    background = Color(0xFF17161B),
    surface = Color(0xFF222128),
    surfaceVariant = Color(0xFF2E2C36),
    onBackground = Color(0xFFF8F3EA),
    onSurface = Color(0xFFF8F3EA),
    onSurfaceVariant = Color(0xFFC2B9AD),
    outline = Color(0xFF6B6575),
    outlineVariant = Color(0xFF45414F)
)

@Composable
fun GoalPetFinanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    visualStyle: AppVisualStyle = AppVisualStyle.CALM_SAGE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (visualStyle) {
        AppVisualStyle.CALM_SAGE -> if (darkTheme) SageDarkScheme else SageLightScheme
        AppVisualStyle.OBSIDIAN_LUXURY -> ObsidianScheme
        AppVisualStyle.WARM_BENTO -> if (darkTheme) BentoDarkScheme else BentoLightScheme
    }

    val extended = when (visualStyle) {
        AppVisualStyle.CALM_SAGE -> if (darkTheme) {
            AppExtendedColors(
                visualStyle = visualStyle,
                expenseAccent = Color(0xFF7FB3D5),
                transferAccent = Color(0xFF9FA8DA),
                heroStart = Color(0xFF185C45),
                heroEnd = Color(0xFF0E3B2C),
                heroOnContent = Color(0xFFEAF7F2),
                cardBorderColor = Color(0xFF263832),
                cardBorderWidth = 1.dp
            )
        } else {
            AppExtendedColors(
                visualStyle = visualStyle,
                expenseAccent = Color(0xFF3B5B76),
                transferAccent = Color(0xFF5C6BC0),
                heroStart = Color(0xFF1F7A5C),
                heroEnd = Color(0xFF145943),
                heroOnContent = Color.White,
                cardBorderColor = Color(0xFFDCE5E1),
                cardBorderWidth = 1.dp
            )
        }

        AppVisualStyle.OBSIDIAN_LUXURY -> AppExtendedColors(
            visualStyle = visualStyle,
            expenseAccent = Color(0xFFE5B969),
            transferAccent = Color(0xFF818CF8),
            heroStart = Color(0xFF1C2631),
            heroEnd = Color(0xFF10151C),
            heroOnContent = Color(0xFFF3F6F8),
            cardBorderColor = Color(0xFF2A3542),
            cardBorderWidth = 1.dp
        )

        AppVisualStyle.WARM_BENTO -> if (darkTheme) {
            AppExtendedColors(
                visualStyle = visualStyle,
                expenseAccent = Color(0xFFFF9E80),
                transferAccent = Color(0xFF90B4FF),
                heroStart = Color(0xFF543F10),
                heroEnd = Color(0xFF3D2D0A),
                heroOnContent = Color(0xFFFFF4D1),
                cardBorderColor = Color(0xFF5E586B),
                cardBorderWidth = 1.5.dp
            )
        } else {
            AppExtendedColors(
                visualStyle = visualStyle,
                expenseAccent = Color(0xFFC84B39),
                transferAccent = Color(0xFF2B59C3),
                heroStart = Color(0xFFF6C945),
                heroEnd = Color(0xFFEBB62A),
                heroOnContent = Color(0xFF1F2430),
                cardBorderColor = Color(0xFF1F2430),
                cardBorderWidth = 1.5.dp
            )
        }
    }

    CompositionLocalProvider(LocalAppExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
