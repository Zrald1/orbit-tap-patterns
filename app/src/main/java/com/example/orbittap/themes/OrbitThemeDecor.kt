package com.example.orbittap.themes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun OrbitThemeBackdrop(
    theme: OrbitTheme,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(theme.backgroundColors)),
        )
        if (theme.motif == OrbitMotif.Split) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF1B2A4A),
                                Color(0xFF8FB8E8),
                                Color(0xFFF5E9C8),
                                Color(0xFFF2C789),
                                Color(0xFFB33A1E),
                                Color(0xFF1A0505),
                            ),
                        ),
                    ),
            )
        }
        ThemeMotifLayer(theme)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.22f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun ThemeMotifLayer(theme: OrbitTheme) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        when (theme.motif) {
            OrbitMotif.Grove -> drawGrove(theme)
            OrbitMotif.Skull -> drawSkullNeon(theme)
            OrbitMotif.Synthwave -> drawSynthwave(theme)
            OrbitMotif.Minimal -> drawMinimalGrid(theme)
            OrbitMotif.Console -> drawConsole(theme)
            OrbitMotif.Split -> drawSplit(theme)
            OrbitMotif.Angelic -> drawAngelic(theme)
            OrbitMotif.Demonic -> drawDemonic(theme)
            OrbitMotif.Ice -> drawIce(theme)
        }
    }
}

private fun DrawScope.drawGrove(theme: OrbitTheme) {
    repeat(7) { index ->
        val x = size.width * (0.08f + index * 0.13f)
        drawLine(
            color = theme.glow.copy(alpha = 0.10f),
            start = Offset(x, -20f),
            end = Offset(x + size.width * 0.18f, size.height * 0.72f),
            strokeWidth = 28f,
            cap = StrokeCap.Round,
        )
    }
    scatterDots(theme.secondaryAccent.copy(alpha = 0.22f), count = 36, seed = 11, minRadius = 2f, maxRadius = 5f)
    scatterDots(Color.White.copy(alpha = 0.14f), count = 22, seed = 41, minRadius = 1.5f, maxRadius = 3.5f)
}

private fun DrawScope.drawSkullNeon(theme: OrbitTheme) {
    drawCircle(theme.secondaryAccent.copy(alpha = 0.10f), radius = size.minDimension * 0.22f, center = Offset(size.width * 0.06f, size.height * 0.15f))
    drawCircle(theme.accent.copy(alpha = 0.07f), radius = size.minDimension * 0.24f, center = Offset(size.width * 0.95f, size.height * 0.91f))
    drawLine(theme.secondaryAccent.copy(alpha = 0.34f), Offset(size.width * 0.82f, size.height * 0.12f), Offset(size.width * 0.88f, size.height * 0.18f), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(theme.secondaryAccent.copy(alpha = 0.34f), Offset(size.width * 0.88f, size.height * 0.18f), Offset(size.width * 0.84f, size.height * 0.18f), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(theme.secondaryAccent.copy(alpha = 0.34f), Offset(size.width * 0.84f, size.height * 0.18f), Offset(size.width * 0.91f, size.height * 0.28f), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(theme.textSecondary.copy(alpha = 0.20f), Offset(size.width * 0.10f, size.height * 0.56f), Offset(size.width * 0.16f, size.height * 0.65f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(theme.textSecondary.copy(alpha = 0.16f), Offset(size.width * 0.88f, size.height * 0.45f), Offset(size.width * 0.83f, size.height * 0.54f), strokeWidth = 7f, cap = StrokeCap.Round)
    scatterDots(theme.accent.copy(alpha = 0.16f), count = 24, seed = 19, minRadius = 1.5f, maxRadius = 4f)
}

private fun DrawScope.drawSynthwave(theme: OrbitTheme) {
    val sunCenter = Offset(size.width * 0.5f, size.height * 0.23f)
    val sunRadius = size.minDimension * 0.20f
    drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFB74D), Color(0xFFFF4DA6))),
        radius = sunRadius,
        center = sunCenter,
    )
    repeat(7) { index ->
        val y = sunCenter.y - sunRadius * 0.15f + index * sunRadius * 0.20f
        drawLine(
            color = Color(0xFF160735).copy(alpha = 0.50f + index * 0.04f),
            start = Offset(sunCenter.x - sunRadius, y),
            end = Offset(sunCenter.x + sunRadius, y),
            strokeWidth = 4f + index * 2f,
        )
    }
    val horizonY = size.height * 0.55f
    val vanishing = Offset(size.width * 0.5f, horizonY)
    for (index in -8..8) {
        drawLine(
            color = theme.accent.copy(alpha = 0.20f),
            start = vanishing,
            end = Offset(size.width * (0.5f + index * 0.12f), size.height),
            strokeWidth = 2f,
        )
    }
    repeat(8) { row ->
        val progress = (row + 1) / 8f
        val y = horizonY + (size.height - horizonY) * progress * progress
        drawLine(theme.accent.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
    }
}

private fun DrawScope.drawMinimalGrid(theme: OrbitTheme) {
    val step = size.minDimension / 18f
    var x = 0f
    while (x < size.width) {
        drawLine(theme.textSecondary.copy(alpha = 0.045f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawLine(theme.textSecondary.copy(alpha = 0.045f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawConsole(theme: OrbitTheme) {
    scatterDots(Color.White.copy(alpha = 0.28f), count = 46, seed = 71, minRadius = 1f, maxRadius = 2.8f)
    drawArc(
        color = theme.accent.copy(alpha = 0.16f),
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(size.width * -0.20f, size.height * 0.42f),
        size = androidx.compose.ui.geometry.Size(size.width * 1.4f, size.height * 0.92f),
        style = Stroke(width = 5f),
    )
    drawArc(
        color = theme.secondaryAccent.copy(alpha = 0.10f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(size.width * -0.12f, size.height * 0.48f),
        size = androidx.compose.ui.geometry.Size(size.width * 1.25f, size.height * 0.74f),
        style = Stroke(width = 3f),
    )
}

private fun DrawScope.drawSplit(theme: OrbitTheme) {
    val seamX = size.width * 0.5f
    drawLine(
        brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFFF0B8).copy(alpha = 0.72f), Color(0xFFFF6A00).copy(alpha = 0.42f), Color.Transparent)),
        start = Offset(seamX, 0f),
        end = Offset(seamX, size.height),
        strokeWidth = 18f,
        cap = StrokeCap.Round,
    )
    scatterDots(Color(0xFFFFF8DC).copy(alpha = 0.34f), count = 22, seed = 101, minRadius = 1.5f, maxRadius = 4f, maxX = 0.48f)
    scatterDots(Color(0xFFFF6A00).copy(alpha = 0.34f), count = 30, seed = 131, minRadius = 2f, maxRadius = 5f, minX = 0.52f)
}

private fun DrawScope.drawAngelic(theme: OrbitTheme) {
    drawCircle(theme.glow.copy(alpha = 0.18f), radius = size.minDimension * 0.42f, center = Offset(size.width * 0.50f, size.height * 0.02f))
    repeat(5) { cluster ->
        val baseX = size.width * (0.12f + cluster * 0.18f)
        val baseY = size.height * (0.76f + (cluster % 2) * 0.08f)
        repeat(4) { puff ->
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.minDimension * (0.055f + puff * 0.012f),
                center = Offset(baseX + puff * size.width * 0.035f, baseY - puff * size.height * 0.012f),
            )
        }
    }
    drawArc(
        color = theme.accent.copy(alpha = 0.28f),
        startAngle = 205f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(size.width * 0.32f, size.height * 0.03f),
        size = androidx.compose.ui.geometry.Size(size.width * 0.36f, size.height * 0.24f),
        style = Stroke(width = 4f),
    )
    scatterDots(theme.glow.copy(alpha = 0.34f), count = 24, seed = 151, minRadius = 1.5f, maxRadius = 3.5f)
}

private fun DrawScope.drawDemonic(theme: OrbitTheme) {
    repeat(5) { layer ->
        drawCircle(
            color = theme.glow.copy(alpha = 0.08f + layer * 0.025f),
            radius = size.minDimension * (0.42f - layer * 0.055f),
            center = Offset(size.width * 0.5f, size.height * 1.05f),
        )
    }
    val crack = Path().apply {
        moveTo(size.width * 0.14f, size.height * 0.92f)
        lineTo(size.width * 0.20f, size.height * 0.86f)
        lineTo(size.width * 0.18f, size.height * 0.79f)
        lineTo(size.width * 0.25f, size.height * 0.72f)
        moveTo(size.width * 0.82f, size.height * 0.93f)
        lineTo(size.width * 0.76f, size.height * 0.86f)
        lineTo(size.width * 0.80f, size.height * 0.78f)
        lineTo(size.width * 0.72f, size.height * 0.70f)
    }
    drawPath(crack, theme.glow.copy(alpha = 0.38f), style = Stroke(width = 5f, cap = StrokeCap.Round))
    scatterDots(theme.glow.copy(alpha = 0.42f), count = 34, seed = 181, minRadius = 1.5f, maxRadius = 4.5f)
}

private fun DrawScope.drawIce(theme: OrbitTheme) {
    drawLine(theme.accent.copy(alpha = 0.16f), Offset(size.width * -0.05f, size.height * 0.18f), Offset(size.width * 0.55f, size.height * 0.02f), strokeWidth = 52f, cap = StrokeCap.Round)
    drawLine(theme.secondaryAccent.copy(alpha = 0.13f), Offset(size.width * 0.25f, size.height * 0.12f), Offset(size.width * 1.05f, size.height * 0.05f), strokeWidth = 44f, cap = StrokeCap.Round)
    drawLine(theme.glow.copy(alpha = 0.10f), Offset(size.width * 0.05f, size.height * 0.25f), Offset(size.width * 0.95f, size.height * 0.12f), strokeWidth = 34f, cap = StrokeCap.Round)
    scatterDots(Color.White.copy(alpha = 0.34f), count = 48, seed = 211, minRadius = 1.2f, maxRadius = 3.4f)
    repeat(8) { index ->
        val x = size.width * (0.08f + index * 0.12f)
        val y = size.height * (0.74f + (index % 2) * 0.10f)
        val shard = Path().apply {
            moveTo(x, y - 18f)
            lineTo(x + 10f, y)
            lineTo(x, y + 18f)
            lineTo(x - 10f, y)
            close()
        }
        drawPath(shard, theme.glow.copy(alpha = 0.14f))
    }
}

private fun DrawScope.drawCrossBones(center: Offset, color: Color, length: Float) {
    val half = length / 2f
    drawLine(color, Offset(center.x - half, center.y - half), Offset(center.x + half, center.y + half), strokeWidth = 9f, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + half, center.y - half), Offset(center.x - half, center.y + half), strokeWidth = 9f, cap = StrokeCap.Round)
}

private fun DrawScope.scatterDots(
    color: Color,
    count: Int,
    seed: Int,
    minRadius: Float,
    maxRadius: Float,
    minX: Float = 0f,
    maxX: Float = 1f,
) {
    repeat(count) { index ->
        val xUnit = pseudoRandomUnit(seed + index * 17)
        val yUnit = pseudoRandomUnit(seed + index * 29 + 7)
        val radiusUnit = pseudoRandomUnit(seed + index * 13 + 3)
        val x = size.width * (minX + (maxX - minX) * xUnit)
        val y = size.height * yUnit
        drawCircle(color, radius = minRadius + (maxRadius - minRadius) * radiusUnit, center = Offset(x, y))
    }
}

private fun pseudoRandomUnit(seed: Int): Float {
    val value = sin(seed * 12.9898) * 43758.5453
    return (value - floor(value)).toFloat()
}
