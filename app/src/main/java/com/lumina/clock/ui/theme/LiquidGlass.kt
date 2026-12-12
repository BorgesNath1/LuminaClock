package com.lumina.clock.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight Liquid Glass specular border modifier using drawWithCache.
 * Renders a directional top-lit glass rim highlight with zero per-frame allocations.
 */
fun Modifier.liquidGlassRim(
    cornerRadius: Dp,
    strokeWidth: Dp = 1.dp,
    topHighlight: Color = GlassRimBright,
    midHighlight: Color = GlassRimMid,
    bottomFade: Color = GlassRimFaint
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val strokePx = strokeWidth.toPx()
    val halfStroke = strokePx / 2f
    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to topHighlight,
            0.25f to midHighlight,
            0.65f to bottomFade,
            1.0f to midHighlight.copy(alpha = midHighlight.alpha * 0.6f)
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height)
    )
    onDrawWithContent {
        drawContent()
        drawRoundRect(
            brush = rimBrush,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Pin 2 inspired Hero Card with stacked glass deck edges peeking at top
 * and an atmospheric slate-indigo -> lavender -> peach -> coral radial glow.
 */
@Composable
fun LiquidGlassHeroCard(
    modifier: Modifier = Modifier,
    topColor: Color = HeroSlateTop,
    midColor: Color = HeroLavenderMid,
    bottomWarmColor: Color = HeroWarmPeach,
    hotspotColor: Color = HeroCoralHotspot,
    showStackedDeck: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showStackedDeck) {
            // Back-most card peek
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color(0xFF141822))
                    .liquidGlassRim(
                        cornerRadius = 20.dp,
                        strokeWidth = 0.8.dp,
                        topHighlight = Color(0x38FFFFFF),
                        midHighlight = Color(0x14FFFFFF),
                        bottomFade = Color.Transparent
                    )
            )
            // Second card peek
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(Color(0xFF1E2636))
                    .liquidGlassRim(
                        cornerRadius = 26.dp,
                        strokeWidth = 0.9.dp,
                        topHighlight = Color(0x52FFFFFF),
                        midHighlight = Color(0x1EFFFFFF),
                        bottomFade = Color.Transparent
                    )
            )
        }

        val shape = RoundedCornerShape(36.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .drawWithCache {
                    val baseVertical = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to topColor,
                            0.42f to midColor,
                            0.78f to bottomWarmColor,
                            1.0f to hotspotColor
                        )
                    )
                    val bottomHotspot = Brush.radialGradient(
                        colors = listOf(
                            hotspotColor.copy(alpha = 0.95f),
                            hotspotColor.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.94f),
                        radius = size.width * 0.85f
                    )
                    val topSheen = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, 0f),
                        radius = size.width * 0.7f
                    )
                    onDrawBehind {
                        drawRect(brush = baseVertical)
                        drawRect(brush = bottomHotspot)
                        drawRect(brush = topSheen)
                    }
                }
                .liquidGlassRim(
                    cornerRadius = 36.dp,
                    strokeWidth = 1.1.dp,
                    topHighlight = Color(0x88FFFFFF),
                    midHighlight = Color(0x30FFFFFF),
                    bottomFade = Color(0x20FFFFFF)
                )
                .padding(horizontal = 24.dp, vertical = 24.dp),
            content = content
        )
    }
}

/**
 * Pin 2 inspired Bento card: OLED dark top fading into a luminous colored bottom glow
 * with a fine liquid glass rim.
 */
@Composable
fun LiquidGlassBentoCard(
    glowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 30.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val darkBase = Color(0xFF0A0A0E)
                val bottomGlow = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.82f),
                        glowColor.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 1.05f),
                    radius = size.width * 0.95f
                )
                val topInnerHighlight = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.35f
                )
                onDrawBehind {
                    drawRect(darkBase)
                    drawRect(bottomGlow)
                    drawRect(topInnerHighlight)
                }
            }
            .liquidGlassRim(
                cornerRadius = cornerRadius,
                strokeWidth = 1.dp,
                topHighlight = Color(0x45FFFFFF),
                midHighlight = Color(0x1EFFFFFF),
                bottomFade = glowColor.copy(alpha = 0.35f)
            )
            .then(clickableModifier)
            .padding(18.dp),
        content = content
    )
}

/**
 * Signature Apple Liquid Glass floating capsule pill (Pin 2 play pill style):
 * Translucent center, crisp specular rim, subtle drop shadow.
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fillColor: Color = GlassPillClear,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .liquidGlassRim(
                cornerRadius = 50.dp,
                strokeWidth = 1.15.dp,
                topHighlight = Color(0xD9FFFFFF),
                midHighlight = Color(0x48FFFFFF),
                bottomFade = Color(0x88FFFFFF)
            )
            .then(clickMod)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Circular smoked Liquid Glass icon button (Pin 2 top bar & floating dock).
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    selected: Boolean = false,
    fillColor: Color = if (selected) Color(0x38FFFFFF) else Color(0x18FFFFFF),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fillColor)
            .liquidGlassRim(
                cornerRadius = size / 2,
                strokeWidth = if (selected) 1.2.dp else 0.9.dp,
                topHighlight = if (selected) Color(0xD9FFFFFF) else Color(0x55FFFFFF),
                midHighlight = Color(0x22FFFFFF),
                bottomFade = Color(0x12FFFFFF)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Pin 2 inspired dot-matrix waveform visualizer.
 * Used as an ultra-lightweight live seconds / progress rhythm indicator.
 */
@Composable
fun DotMatrixVisualizer(
    progress: Float,
    modifier: Modifier = Modifier,
    columns: Int = 28,
    maxRows: Int = 7,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.28f)
) {
    Canvas(modifier = modifier.fillMaxWidth().height(54.dp)) {
        val colSpacing = size.width / (columns + 1)
        val rowSpacing = size.height / (maxRows + 1)
        val dotRadius = (minOf(colSpacing, rowSpacing) * 0.26f).coerceIn(1.8f, 3.6f)
        val activeColIndex = (progress.coerceIn(0f, 1f) * columns).toInt()

        for (col in 0 until columns) {
            val normalizedX = col.toFloat() / columns.toFloat()
            val envelope = sin(normalizedX * PI).toFloat().coerceAtLeast(0.15f)
            val wave = (0.45f + 0.55f * sin((col * 0.72f + progress * 6.28f).toDouble()).toFloat() * 0.5f + 0.25f)
            val rowsForCol = ((envelope * wave * maxRows).toInt()).coerceIn(1, maxRows)
            val startRow = (maxRows - rowsForCol) / 2
            val isLit = col <= activeColIndex

            for (row in 0 until rowsForCol) {
                val cx = (col + 1) * colSpacing
                val cy = (startRow + row + 1) * rowSpacing
                drawCircle(
                    color = if (isLit) activeColor.copy(alpha = 0.88f) else inactiveColor,
                    radius = dotRadius,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}
