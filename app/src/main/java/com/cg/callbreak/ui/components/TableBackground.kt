package com.cg.callbreak.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.cg.callbreak.ui.theme.LocalTablePalette
import kotlin.random.Random

private val GRAIN_POINTS: FloatArray = run {
    val rng = Random(42)
    FloatArray(160 * 3) { i ->
        when (i % 3) {
            0 -> rng.nextFloat() // x ratio
            1 -> rng.nextFloat() // y ratio
            else -> rng.nextFloat() * 1.3f + 0.4f // radius
        }
    }
}

@Composable
fun FeltTableSurface(
    modifier: Modifier = Modifier,
    showOvalRim: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalTablePalette.current
    Box(modifier = modifier.fillMaxSize()) {
        // Cached GPU-friendly background layer: computed once per size/theme change, zero work during gameplay
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val bgBrush = Brush.radialGradient(
                        colors = listOf(palette.center, palette.outer),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = maxOf(size.width, size.height) * 0.78f
                    )
                    val spotlightCenter = Offset(size.width * 0.5f, size.height * 0.42f)
                    val spotlightRadius = size.width * 0.85f
                    val spotlightBrush = Brush.radialGradient(
                        colors = listOf(
                            if (palette.isLight) Color.White.copy(alpha = 0.42f)
                            else Color.White.copy(alpha = 0.055f),
                            Color.Transparent
                        ),
                        center = spotlightCenter,
                        radius = spotlightRadius
                    )
                    val drawGrain = palette.outer != Color.Black
                    val grainColorA = (if (palette.isLight) Color(0xFF1E3A2F) else Color.White).copy(alpha = 0.020f)
                    val grainColorB = (if (palette.isLight) Color(0xFF1E3A2F) else Color.White).copy(alpha = 0.011f)

                    val padX = size.width * 0.042f
                    val padY = size.height * 0.13f
                    val innerSize = Size(size.width - padX * 2, size.height - padY * 2)
                    val cr = CornerRadius(size.width * 0.25f, size.width * 0.25f)
                    val outerShadowColor = (if (palette.isLight) Color(0xFF284738) else Color.Black)
                        .copy(alpha = if (palette.isLight) 0.10f else 0.28f)
                    val outerShadowTopLeft = Offset(padX - 5f, padY - 5f)
                    val outerShadowSize = Size(size.width - (padX - 5f) * 2, size.height - (padY - 5f) * 2)
                    val outerShadowCr = CornerRadius(size.width * 0.26f, size.width * 0.26f)
                    val rimColor = palette.accent.copy(alpha = if (palette.isLight) 0.28f else 0.22f)
                    val stitchColor = palette.accent.copy(alpha = if (palette.isLight) 0.16f else 0.11f)
                    val stitchPad = 14f
                    val stitchTopLeft = Offset(padX + stitchPad, padY + stitchPad)
                    val stitchSize = Size(innerSize.width - stitchPad * 2, innerSize.height - stitchPad * 2)
                    val stitchCr = CornerRadius(size.width * 0.23f, size.width * 0.23f)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    val shadowStroke = Stroke(width = 5f)
                    val rimStroke = Stroke(width = 2.0f)
                    val stitchStroke = Stroke(width = 1.1f, pathEffect = dashEffect)

                    onDrawBehind {
                        drawRect(brush = bgBrush)
                        drawCircle(
                            brush = spotlightBrush,
                            center = spotlightCenter,
                            radius = spotlightRadius
                        )
                        if (drawGrain) {
                            var i = 0
                            while (i < GRAIN_POINTS.size) {
                                val x = GRAIN_POINTS[i] * size.width
                                val y = GRAIN_POINTS[i + 1] * size.height
                                val r = GRAIN_POINTS[i + 2]
                                drawCircle(
                                    color = if ((i / 3) % 2 == 0) grainColorA else grainColorB,
                                    radius = r,
                                    center = Offset(x, y)
                                )
                                i += 3
                            }
                        }
                        if (showOvalRim) {
                            drawRoundRect(
                                color = outerShadowColor,
                                topLeft = outerShadowTopLeft,
                                size = outerShadowSize,
                                cornerRadius = outerShadowCr,
                                style = shadowStroke
                            )
                            drawRoundRect(
                                color = rimColor,
                                topLeft = Offset(padX, padY),
                                size = innerSize,
                                cornerRadius = cr,
                                style = rimStroke
                            )
                            drawRoundRect(
                                color = stitchColor,
                                topLeft = stitchTopLeft,
                                size = stitchSize,
                                cornerRadius = stitchCr,
                                style = stitchStroke
                            )
                        }
                    }
                }
        )
        content()
    }
}
