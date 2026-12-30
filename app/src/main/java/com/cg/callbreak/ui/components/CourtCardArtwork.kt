package com.cg.callbreak.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.cg.callbreak.domain.model.Rank
import com.cg.callbreak.domain.model.Suit
import kotlin.math.cos
import kotlin.math.sin

/**
 * Classic double-headed mirrored playing card artwork for King, Queen, and Jack (Knave),
 * inspired by timeless French/Bicycle court decks, rendered crisply on Compose Canvas
 * with zero bitmap bloat.
 */
internal fun DrawScope.drawClassicCourtCard(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    gold: Color,
    isDarkDeck: Boolean
) {
    val w = size.width
    val h = size.height
    val insetX = w * 0.21f
    val insetY = h * 0.175f
    val panelW = w - insetX * 2f
    val panelH = h - insetY * 2f
    val cx = w / 2f
    val cy = h / 2f

    // Authentic classic court palette (deep royal reds, navy blues, gold & warm porcelain skin)
    val robePrimary = if (suit.isRed) Color(0xFFB31E2D) else Color(0xFF16325C)
    val robeSecondary = if (suit.isRed) Color(0xFF16325C) else Color(0xFFB31E2D)
    val skinLight = if (isDarkDeck) Color(0xFFF3DAC2) else Color(0xFFF7DFC7)
    val skinShade = Color(0xFFDBB38E)
    val hairColor = when (rank) {
        Rank.KING -> if (suit == Suit.HEARTS) Color(0xFF7C4E22) else Color(0xFF2B2118)
        Rank.QUEEN -> Color(0xFFB8832A)
        else -> Color(0xFF4A2E19)
    }
    val lineInk = Color(0xFF1C1712)
    val crownGold = Color(0xFFE7B83C)
    val crownHighlight = Color(0xFFFFE58A)

    val frameRadius = CornerRadius(w * 0.045f, w * 0.045f)
    val bgTop = if (isDarkDeck) Color(0xFF2B313D) else Color(0xFFFCF8EE)
    val bgMid = if (isDarkDeck) Color(0xFF1B2029) else Color(0xFFF3EBDA)

    val panelPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                rect = Rect(insetX, insetY, insetX + panelW, insetY + panelH),
                cornerRadius = frameRadius
            )
        )
    }

    // Court panel parchment background
    drawPath(
        path = panelPath,
        brush = Brush.verticalGradient(listOf(bgTop, bgMid, bgTop), startY = insetY, endY = insetY + panelH)
    )

    clipPath(panelPath) {
        // Subtle heraldic tapestry diamond tint behind the portrait
        val backTint = if (isDarkDeck) gold.copy(alpha = 0.09f) else suitColor.copy(alpha = 0.055f)
        drawLine(backTint, Offset(insetX, insetY), Offset(insetX + panelW, insetY + panelH), strokeWidth = 1.6f)
        drawLine(backTint, Offset(insetX + panelW, insetY), Offset(insetX, insetY + panelH), strokeWidth = 1.6f)

        // Draw top royal bust, then mirror 180° for authentic double-headed playing card symmetry
        drawCourtHalf(
            rank = rank,
            suit = suit,
            left = insetX,
            top = insetY,
            pw = panelW,
            halfH = panelH / 2f,
            robePrimary = robePrimary,
            robeSecondary = robeSecondary,
            skinLight = skinLight,
            skinShade = skinShade,
            hairColor = hairColor,
            lineInk = lineInk,
            crownGold = crownGold,
            crownHighlight = crownHighlight,
            suitColor = suitColor
        )
        rotate(degrees = 180f, pivot = Offset(cx, cy)) {
            drawCourtHalf(
                rank = rank,
                suit = suit,
                left = insetX,
                top = insetY,
                pw = panelW,
                halfH = panelH / 2f,
                robePrimary = robePrimary,
                robeSecondary = robeSecondary,
                skinLight = skinLight,
                skinShade = skinShade,
                hairColor = hairColor,
                lineInk = lineInk,
                crownGold = crownGold,
                crownHighlight = crownHighlight,
                suitColor = suitColor
            )
        }

        // Classic diagonal gold sash separating the mirrored heads
        val sashPath = Path().apply {
            moveTo(insetX - 2f, cy + panelH * 0.032f)
            lineTo(insetX + panelW + 2f, cy - panelH * 0.058f)
            lineTo(insetX + panelW + 2f, cy - panelH * 0.015f)
            lineTo(insetX - 2f, cy + panelH * 0.075f)
            close()
        }
        drawPath(sashPath, color = crownGold.copy(alpha = 0.92f))
        drawLine(lineInk.copy(alpha = 0.55f), Offset(insetX, cy + panelH * 0.032f), Offset(insetX + panelW, cy - panelH * 0.058f), strokeWidth = 0.9f)
        drawLine(lineInk.copy(alpha = 0.55f), Offset(insetX, cy + panelH * 0.075f), Offset(insetX + panelW, cy - panelH * 0.015f), strokeWidth = 0.9f)

        // Crisp center crest diamond on sash
        val emblemSize = panelW * 0.21f
        drawCircle(color = if (isDarkDeck) Color(0xFF1A1F28) else Color(0xFFFFFCF4), radius = emblemSize * 0.68f, center = Offset(cx, cy + panelH * 0.008f))
        drawCircle(color = crownGold, radius = emblemSize * 0.68f, center = Offset(cx, cy + panelH * 0.008f), style = Stroke(1.2f))
        translate(left = cx - emblemSize / 2f, top = cy + panelH * 0.008f - emblemSize / 2f) {
            drawSuitShape(suit, emblemSize, emblemSize, suitColor)
        }
    }

    // Crisp outer double frame matching traditional casino decks
    drawPath(panelPath, color = suitColor.copy(alpha = 0.85f), style = Stroke(width = 1.5f))
    drawRoundRect(
        color = gold.copy(alpha = 0.72f),
        topLeft = Offset(insetX + 2.2f, insetY + 2.2f),
        size = Size(panelW - 4.4f, panelH - 4.4f),
        cornerRadius = CornerRadius((frameRadius.x - 1.5f).coerceAtLeast(1.5f)),
        style = Stroke(width = 0.9f)
    )
}

private fun DrawScope.drawCourtHalf(
    rank: Rank,
    suit: Suit,
    left: Float,
    top: Float,
    pw: Float,
    halfH: Float,
    robePrimary: Color,
    robeSecondary: Color,
    skinLight: Color,
    skinShade: Color,
    hairColor: Color,
    lineInk: Color,
    crownGold: Color,
    crownHighlight: Color,
    suitColor: Color
) {
    val cx = left + pw * 0.5f
    val y0 = top
    val inkW = (pw * 0.028f).coerceIn(0.8f, 1.5f)

    // --- 1. Weapon / Prop behind shoulder (Sword for King, Rose for Queen, Halberd for Jack) ---
    when (rank) {
        Rank.KING -> {
            // Classic upright royal sword behind King's right shoulder
            val sx = left + pw * 0.19f
            val blade = Path().apply {
                moveTo(sx, y0 + halfH * 0.16f)
                lineTo(sx + pw * 0.05f, y0 + halfH * 0.34f)
                lineTo(sx + pw * 0.03f, y0 + halfH * 0.92f)
                lineTo(sx - pw * 0.03f, y0 + halfH * 0.92f)
                lineTo(sx - pw * 0.05f, y0 + halfH * 0.34f)
                close()
            }
            drawPath(blade, color = Color(0xFFD5DCE4))
            drawPath(blade, color = lineInk, style = Stroke(inkW * 0.85f))
            // Sword cross-guard
            drawLine(
                color = crownGold,
                start = Offset(sx - pw * 0.11f, y0 + halfH * 0.72f),
                end = Offset(sx + pw * 0.11f, y0 + halfH * 0.72f),
                strokeWidth = inkW * 2.1f,
                cap = StrokeCap.Round
            )
            drawCircle(color = crownGold, radius = pw * 0.032f, center = Offset(sx - pw * 0.11f, y0 + halfH * 0.72f))
            drawCircle(color = crownGold, radius = pw * 0.032f, center = Offset(sx + pw * 0.11f, y0 + halfH * 0.72f))
        }
        Rank.QUEEN -> {
            // Heraldic golden-stemmed rose held at Queen's side
            val rx = left + pw * 0.81f
            val ry = y0 + halfH * 0.56f
            drawLine(
                color = Color(0xFF2B6A3A),
                start = Offset(rx, ry + pw * 0.06f),
                end = Offset(rx - pw * 0.06f, y0 + halfH * 0.96f),
                strokeWidth = inkW * 1.4f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFF2B6A3A), radius = pw * 0.05f, center = Offset(rx - pw * 0.06f, ry + halfH * 0.18f))
            drawCircle(color = if (suit.isRed) Color(0xFFC92635) else Color(0xFFE0B43B), radius = pw * 0.088f, center = Offset(rx, ry))
            drawCircle(color = crownHighlight, radius = pw * 0.042f, center = Offset(rx, ry))
            drawCircle(color = lineInk, radius = pw * 0.088f, center = Offset(rx, ry), style = Stroke(inkW * 0.8f))
        }
        else -> {
            // Classic Jack/Knave court halberd staff
            val hx = left + pw * 0.80f
            drawLine(
                color = Color(0xFF6B4720),
                start = Offset(hx, y0 + halfH * 0.18f),
                end = Offset(hx - pw * 0.06f, y0 + halfH * 1.02f),
                strokeWidth = inkW * 1.6f
            )
            val axe = Path().apply {
                moveTo(hx, y0 + halfH * 0.12f)
                lineTo(hx + pw * 0.11f, y0 + halfH * 0.30f)
                lineTo(hx - pw * 0.02f, y0 + halfH * 0.44f)
                lineTo(hx - pw * 0.07f, y0 + halfH * 0.30f)
                close()
            }
            drawPath(axe, color = Color(0xFFCFD6DE))
            drawPath(axe, color = lineInk, style = Stroke(inkW * 0.85f))
        }
    }

    // --- 2. Royal Shoulders & Tunic ---
    val torsoPath = Path().apply {
        moveTo(left + pw * 0.02f, y0 + halfH * 1.04f)
        lineTo(left + pw * 0.08f, y0 + halfH * 0.72f)
        cubicTo(left + pw * 0.22f, y0 + halfH * 0.62f, cx - pw * 0.14f, y0 + halfH * 0.66f, cx, y0 + halfH * 0.66f)
        cubicTo(cx + pw * 0.14f, y0 + halfH * 0.66f, left + pw * 0.78f, y0 + halfH * 0.62f, left + pw * 0.92f, y0 + halfH * 0.72f)
        lineTo(left + pw * 0.98f, y0 + halfH * 1.04f)
        close()
    }
    drawPath(torsoPath, color = robePrimary)

    // Secondary velvet mantle diagonal accent
    val mantle = Path().apply {
        moveTo(left + pw * 0.06f, y0 + halfH * 0.74f)
        lineTo(cx, y0 + halfH * 0.70f)
        lineTo(cx - pw * 0.12f, y0 + halfH * 1.04f)
        lineTo(left + pw * 0.02f, y0 + halfH * 1.04f)
        close()
    }
    drawPath(mantle, color = robeSecondary)

    // Gold brocade V-trim & ermine collar dots
    val vTrim = Path().apply {
        moveTo(cx - pw * 0.18f, y0 + halfH * 0.67f)
        lineTo(cx, y0 + halfH * 0.95f)
        lineTo(cx + pw * 0.18f, y0 + halfH * 0.67f)
    }
    drawPath(vTrim, color = crownGold, style = Stroke(width = inkW * 2.2f, join = StrokeJoin.Round))
    drawPath(torsoPath, color = lineInk, style = Stroke(inkW))

    // Scalloped royal white ermine/lace collar
    val collarY = y0 + halfH * 0.68f
    for (i in -2..2) {
        val px = cx + i * pw * 0.09f
        drawCircle(color = Color(0xFFFAF7F0), radius = pw * 0.056f, center = Offset(px, collarY))
        drawCircle(color = lineInk, radius = pw * 0.056f, center = Offset(px, collarY), style = Stroke(inkW * 0.6f))
    }

    // --- 3. Hair framing the head ---
    val headCy = y0 + halfH * 0.45f
    val headRx = pw * 0.175f
    val headRy = halfH * 0.21f

    if (rank == Rank.QUEEN) {
        // Long graceful flowing curls
        drawOval(
            color = hairColor,
            topLeft = Offset(cx - headRx * 1.38f, headCy - headRy * 0.92f),
            size = Size(headRx * 2.76f, headRy * 2.45f)
        )
        drawOval(
            color = lineInk,
            topLeft = Offset(cx - headRx * 1.38f, headCy - headRy * 0.92f),
            size = Size(headRx * 2.76f, headRy * 2.45f),
            style = Stroke(inkW * 0.85f)
        )
    } else {
        // Curled shoulder-length King / Jack hair puffs
        drawCircle(color = hairColor, radius = headRx * 0.72f, center = Offset(cx - headRx * 0.96f, headCy + headRy * 0.25f))
        drawCircle(color = hairColor, radius = headRx * 0.72f, center = Offset(cx + headRx * 0.96f, headCy + headRy * 0.25f))
        drawCircle(color = lineInk, radius = headRx * 0.72f, center = Offset(cx - headRx * 0.96f, headCy + headRy * 0.25f), style = Stroke(inkW * 0.75f))
        drawCircle(color = lineInk, radius = headRx * 0.72f, center = Offset(cx + headRx * 0.96f, headCy + headRy * 0.25f), style = Stroke(inkW * 0.75f))
    }

    // --- 4. Face (Oval with warm cheek shading & authentic features) ---
    drawOval(
        brush = Brush.verticalGradient(
            listOf(skinLight, skinLight, skinShade),
            startY = headCy - headRy,
            endY = headCy + headRy
        ),
        topLeft = Offset(cx - headRx, headCy - headRy),
        size = Size(headRx * 2f, headRy * 2f)
    )
    drawOval(
        color = lineInk,
        topLeft = Offset(cx - headRx, headCy - headRy),
        size = Size(headRx * 2f, headRy * 2f),
        style = Stroke(inkW)
    )

    // Rosy cheeks
    val cheekColor = Color(0xFFE07A74).copy(alpha = 0.28f)
    drawCircle(cheekColor, radius = headRx * 0.22f, center = Offset(cx - headRx * 0.48f, headCy + headRy * 0.20f))
    drawCircle(cheekColor, radius = headRx * 0.22f, center = Offset(cx + headRx * 0.48f, headCy + headRy * 0.20f))

    // Eyes & Eyebrows
    val eyeY = headCy - headRy * 0.10f
    val eyeOff = headRx * 0.38f
    // Brows
    drawLine(lineInk, Offset(cx - eyeOff - headRx * 0.22f, eyeY - headRy * 0.22f), Offset(cx - eyeOff + headRx * 0.20f, eyeY - headRy * 0.17f), strokeWidth = inkW * 1.1f, cap = StrokeCap.Round)
    drawLine(lineInk, Offset(cx + eyeOff - headRx * 0.20f, eyeY - headRy * 0.17f), Offset(cx + eyeOff + headRx * 0.22f, eyeY - headRy * 0.22f), strokeWidth = inkW * 1.1f, cap = StrokeCap.Round)
    // Pupils
    drawCircle(lineInk, radius = headRx * 0.115f, center = Offset(cx - eyeOff, eyeY))
    drawCircle(lineInk, radius = headRx * 0.115f, center = Offset(cx + eyeOff, eyeY))
    drawCircle(Color.White.copy(alpha = 0.8f), radius = headRx * 0.036f, center = Offset(cx - eyeOff - headRx * 0.03f, eyeY - headRx * 0.03f))
    drawCircle(Color.White.copy(alpha = 0.8f), radius = headRx * 0.036f, center = Offset(cx + eyeOff - headRx * 0.03f, eyeY - headRx * 0.03f))

    // Refined nose line
    val nose = Path().apply {
        moveTo(cx, eyeY - headRy * 0.02f)
        lineTo(cx - headRx * 0.09f, headCy + headRy * 0.26f)
        lineTo(cx + headRx * 0.08f, headCy + headRy * 0.28f)
    }
    drawPath(nose, color = lineInk.copy(alpha = 0.72f), style = Stroke(inkW * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Beard & mustache for King, graceful lips for Queen, confident smile for Jack
    when (rank) {
        Rank.KING -> {
            // Royal stylized beard hugging chin
            val beard = Path().apply {
                moveTo(cx - headRx * 0.88f, headCy + headRy * 0.22f)
                cubicTo(cx - headRx * 0.82f, headCy + headRy * 1.15f, cx + headRx * 0.82f, headCy + headRy * 1.15f, cx + headRx * 0.88f, headCy + headRy * 0.22f)
                cubicTo(cx + headRx * 0.56f, headCy + headRy * 0.62f, cx - headRx * 0.56f, headCy + headRy * 0.62f, cx - headRx * 0.88f, headCy + headRy * 0.22f)
                close()
            }
            drawPath(beard, color = hairColor)
            drawPath(beard, color = lineInk, style = Stroke(inkW * 0.8f))
            // Classic curled mustache
            val stacheL = Path().apply {
                moveTo(cx, headCy + headRy * 0.44f)
                cubicTo(cx - headRx * 0.35f, headCy + headRy * 0.35f, cx - headRx * 0.55f, headCy + headRy * 0.62f, cx - headRx * 0.62f, headCy + headRy * 0.48f)
            }
            val stacheR = Path().apply {
                moveTo(cx, headCy + headRy * 0.44f)
                cubicTo(cx + headRx * 0.35f, headCy + headRy * 0.35f, cx + headRx * 0.55f, headCy + headRy * 0.62f, cx + headRx * 0.62f, headCy + headRy * 0.48f)
            }
            drawPath(stacheL, color = hairColor, style = Stroke(inkW * 1.6f, cap = StrokeCap.Round))
            drawPath(stacheR, color = hairColor, style = Stroke(inkW * 1.6f, cap = StrokeCap.Round))
        }
        Rank.QUEEN -> {
            drawLine(
                color = Color(0xFFB52B39),
                start = Offset(cx - headRx * 0.26f, headCy + headRy * 0.52f),
                end = Offset(cx + headRx * 0.26f, headCy + headRy * 0.52f),
                strokeWidth = inkW * 1.35f,
                cap = StrokeCap.Round
            )
        }
        else -> {
            val smile = Path().apply {
                moveTo(cx - headRx * 0.25f, headCy + headRy * 0.50f)
                quadraticTo(cx, headCy + headRy * 0.62f, cx + headRx * 0.25f, headCy + headRy * 0.50f)
            }
            drawPath(smile, color = lineInk.copy(alpha = 0.85f), style = Stroke(inkW * 0.95f, cap = StrokeCap.Round))
        }
    }

    // --- 5. Headgear (Royal Crown for King, Tiara for Queen, Feathered Cap for Jack) ---
    val bandY = headCy - headRy * 0.72f
    when (rank) {
        Rank.KING -> {
            val crown = Path().apply {
                moveTo(cx - headRx * 1.05f, bandY + headRy * 0.14f)
                lineTo(cx - headRx * 1.18f, y0 + halfH * 0.08f)
                lineTo(cx - headRx * 0.52f, bandY - headRy * 0.36f)
                lineTo(cx, y0 + halfH * 0.02f)
                lineTo(cx + headRx * 0.52f, bandY - headRy * 0.36f)
                lineTo(cx + headRx * 1.18f, y0 + halfH * 0.08f)
                lineTo(cx + headRx * 1.05f, bandY + headRy * 0.14f)
                close()
            }
            drawPath(crown, brush = Brush.verticalGradient(listOf(crownHighlight, crownGold), startY = y0, endY = bandY + headRy * 0.2f))
            drawPath(crown, color = lineInk, style = Stroke(inkW, join = StrokeJoin.Round))
            // Jewels on crown band
            drawCircle(color = robePrimary, radius = headRx * 0.13f, center = Offset(cx, bandY - headRy * 0.04f))
            drawCircle(color = robeSecondary, radius = headRx * 0.10f, center = Offset(cx - headRx * 0.56f, bandY - headRy * 0.02f))
            drawCircle(color = robeSecondary, radius = headRx * 0.10f, center = Offset(cx + headRx * 0.56f, bandY - headRy * 0.02f))
        }
        Rank.QUEEN -> {
            val tiara = Path().apply {
                moveTo(cx - headRx * 0.92f, bandY + headRy * 0.16f)
                lineTo(cx - headRx * 0.72f, y0 + halfH * 0.14f)
                lineTo(cx - headRx * 0.30f, bandY - headRy * 0.22f)
                lineTo(cx, y0 + halfH * 0.06f)
                lineTo(cx + headRx * 0.30f, bandY - headRy * 0.22f)
                lineTo(cx + headRx * 0.72f, y0 + halfH * 0.14f)
                lineTo(cx + headRx * 0.92f, bandY + headRy * 0.16f)
                close()
            }
            drawPath(tiara, brush = Brush.verticalGradient(listOf(crownHighlight, crownGold), startY = y0, endY = bandY + headRy * 0.2f))
            drawPath(tiara, color = lineInk, style = Stroke(inkW * 0.9f, join = StrokeJoin.Round))
            // Pearl tips
            drawCircle(Color(0xFFFFFCF5), radius = headRx * 0.095f, center = Offset(cx, y0 + halfH * 0.06f))
            drawCircle(suitColor, radius = headRx * 0.125f, center = Offset(cx, bandY - headRy * 0.02f))
        }
        else -> {
            // Classic feathered courtier beret cap
            val plume = Path().apply {
                moveTo(cx + headRx * 0.35f, bandY - headRy * 0.25f)
                cubicTo(cx + headRx * 1.15f, y0 + halfH * 0.04f, cx + headRx * 1.38f, y0 + halfH * 0.24f, cx + headRx * 1.18f, y0 + halfH * 0.42f)
                cubicTo(cx + headRx * 0.95f, y0 + halfH * 0.28f, cx + headRx * 0.72f, y0 + halfH * 0.18f, cx + headRx * 0.35f, bandY - headRy * 0.25f)
                close()
            }
            drawPath(plume, color = robeSecondary)
            drawPath(plume, color = lineInk, style = Stroke(inkW * 0.75f))

            val beret = Path().apply {
                moveTo(cx - headRx * 1.08f, bandY + headRy * 0.20f)
                cubicTo(cx - headRx * 1.26f, y0 + halfH * 0.02f, cx + headRx * 1.18f, y0 + halfH * 0.02f, cx + headRx * 1.08f, bandY + headRy * 0.20f)
                close()
            }
            drawPath(beret, color = robePrimary)
            drawPath(beret, color = lineInk, style = Stroke(inkW * 0.95f))
            // Gold cap band
            drawRoundRect(
                color = crownGold,
                topLeft = Offset(cx - headRx * 1.06f, bandY + headRy * 0.04f),
                size = Size(headRx * 2.12f, headRy * 0.24f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = lineInk,
                topLeft = Offset(cx - headRx * 1.06f, bandY + headRy * 0.04f),
                size = Size(headRx * 2.12f, headRy * 0.24f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(inkW * 0.75f)
            )
        }
    }
}

internal fun DrawScope.drawAceOfSpadesArtwork(suitColor: Color, gold: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f + size.height * 0.02f
    val r = size.width * 0.31f

    // Engraved double gold sunburst medallion
    drawCircle(color = gold.copy(alpha = 0.14f), radius = r * 1.15f, center = Offset(cx, cy))
    drawCircle(color = gold.copy(alpha = 0.78f), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.6f))
    drawCircle(color = gold.copy(alpha = 0.45f), radius = r * 1.18f, center = Offset(cx, cy), style = Stroke(width = 0.9f))

    for (i in 0 until 16) {
        val angle = (i * 22.5) * Math.PI / 180.0
        val innerR = if (i % 2 == 0) r * 0.88f else r * 0.96f
        val outerR = if (i % 2 == 0) r * 1.17f else r * 1.10f
        drawLine(
            color = gold.copy(alpha = if (i % 2 == 0) 0.75f else 0.48f),
            start = Offset(cx + (innerR * cos(angle)).toFloat(), cy + (innerR * sin(angle)).toFloat()),
            end = Offset(cx + (outerR * cos(angle)).toFloat(), cy + (outerR * sin(angle)).toFloat()),
            strokeWidth = if (i % 2 == 0) 1.25f else 0.85f
        )
    }

    val glyphSize = size.width * 0.50f
    translate(left = cx - glyphSize / 2f, top = cy - glyphSize / 2f) {
        drawSuitShape(Suit.SPADES, glyphSize, glyphSize, suitColor)
    }
    // Delicate engraved gold inner highlight inside the giant spade
    val innerSpade = glyphSize * 0.36f
    translate(left = cx - innerSpade / 2f, top = cy - innerSpade / 2f - glyphSize * 0.04f) {
        drawSuitShape(Suit.SPADES, innerSpade, innerSpade, gold.copy(alpha = 0.32f))
    }
}
