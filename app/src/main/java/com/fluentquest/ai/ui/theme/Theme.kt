package com.fluentquest.ai.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FQColors {
    val Obsidian = Color(0xFF090C15)
    val DeepSlate = Color(0xFF111726)
    val GlassCard = Color(0xFF172035)
    val GlassBorder = Color(0xFF283554)
    val ElectricCyan = Color(0xFF00E5FF)
    val NeonEmerald = Color(0xFF00E676)
    val VividViolet = Color(0xFF7C4DFF)
    val AmberGold = Color(0xFFFFB300)
    val CoralRed = Color(0xFFFF5252)
    val TextPrimary = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val DarkColors = darkColorScheme(
    primary = FQColors.ElectricCyan,
    secondary = FQColors.VividViolet,
    tertiary = FQColors.NeonEmerald,
    background = FQColors.Obsidian,
    surface = FQColors.DeepSlate,
    surfaceVariant = FQColors.GlassCard,
    onPrimary = FQColors.Obsidian,
    onSecondary = Color.White,
    onBackground = FQColors.TextPrimary,
    onSurface = FQColors.TextPrimary,
    error = FQColors.CoralRed
)

@Composable
fun FluentQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = FQColors.GlassBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = FQColors.GlassCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        content()
    }
}

@Composable
fun NeonGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradient: Brush = Brush.horizontalGradient(
        listOf(FQColors.ElectricCyan, FQColors.VividViolet)
    ),
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = FQColors.GlassBorder
        ),
        contentPadding = PaddingValues()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(
                    brush = if (enabled) gradient else Brush.horizontalGradient(
                        listOf(FQColors.GlassBorder, FQColors.GlassBorder)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
