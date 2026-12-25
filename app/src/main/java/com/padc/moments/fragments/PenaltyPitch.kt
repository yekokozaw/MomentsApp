package com.padc.moments.fragments

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val white = Color.White
private val navy = Color(0xff112039)
private val gold = Color(0xffffcf4d)

internal fun DrawScope.drawPenaltyPitch(aim: Offset, keeper: Float, target: Offset,
                                        flight: Float, result: Int?, finished: Boolean,
                                        reaction: Float, finale: Float, celebrate: Boolean) {
    scale(size.width / 360f, size.height / 348f, Offset.Zero) {
        drawStadium()
        val goal = Offset(48f, 70f)
        drawRect(Color(0xff0c3146), goal, Size(264f, 106f))
        val mesh = white.copy(alpha = .21f)
        for (x in 48..312 step 12) drawLine(mesh, Offset(x.toFloat(), 70f), Offset(x.toFloat(), 176f), .75f)
        for (y in 80..176 step 12) drawLine(mesh, Offset(48f, y.toFloat()), Offset(312f, y.toFloat()), .75f)
        drawLine(white, Offset(48f, 176f), goal, 5f)
        drawLine(white, goal, Offset(312f, 70f), 5f, StrokeCap.Round)
        drawLine(white, Offset(312f, 70f), Offset(312f, 176f), 5f)
        val line = white.copy(alpha = .78f)
        drawLine(line, Offset(0f, 177f), Offset(360f, 177f), 2f)
        drawLine(line, Offset(28f, 177f), Offset(-8f, 227f), 2f)
        drawLine(line, Offset(332f, 177f), Offset(368f, 227f), 2f)
        drawLine(line, Offset(0f, 220f), Offset(360f, 220f), 2f)
        drawArc(line, 30f, 120f, false, Offset(36f, 257f), Size(288f, 137f), style = Stroke(2f))
        if (!finished) {
            drawCircle(gold.copy(alpha = .18f), 21f, target)
            drawCircle(gold, 21f, target, style = Stroke(2.5f))
            drawCircle(gold, 4f, target)
        }

        val reach = (aim.x - keeper).coerceIn(-42f, 42f)
        val dive = sin(flight * 1.57f) * (1f - reaction * reaction)
        val save = result == 0
        val jump = if (save) (128f - aim.y).coerceAtLeast(0f) else 7f
        drawOval(navy.copy(alpha = .38f), Offset(keeper + reach * dive - 23f, 173f), Size(46f, 8f))
        translate(keeper + reach * dive, 139f - jump * dive) {
            rotate(reach * .85f * dive, Offset.Zero) { drawKeeper() }
        }
        if (!finished && result == null) {
            val marker = if (aim.x in 54f..306f) white else Color(0xffff725f)
            drawCircle(navy.copy(alpha = .65f), 12f, aim, style = Stroke(4f))
            drawCircle(marker, 12f, aim, style = Stroke(2f))
            drawCircle(marker, 3f, aim)
        }

        val travel = 1f - (1f - flight) * (1f - flight)
        fun position(f: Float) = Offset(180f + (aim.x - 180f) * f,
            281f + (aim.y - 281f) * f - 32f * sin(PI.toFloat() * f))
        if (flight > 0f && flight < 1f) {
            for (i in 1..6) {
                val behind = (flight - i * .026f).coerceAtLeast(0f)
                val point = position(1f - (1f - behind) * (1f - behind))
                drawCircle(white.copy(alpha = .035f * (7 - i)), (14f - 8f * travel) * (7 - i) / 6f, point)
            }
        }
        val ball = if (reaction > 0f) rebound(aim, result, reaction) else position(travel)
        val ballX = ball.x
        val ballY = ball.y
        val radius = 21f - travel * 14f + if (save) reaction * 8f else 0f
        drawOval(navy.copy(alpha = .36f), Offset(ballX - radius, 299f - 123f * travel + if (save) reaction * 77f else 0f),
            Size(radius * 2f, radius * .42f))
        translate(ballX, ballY) {
            rotate(420f * flight + if (save) -290f * reaction else 80f * reaction, Offset.Zero) { drawFootball(radius) }
        }
        if (result != null && reaction > 0f && reaction < 1f) {
            drawShotEffects(aim, result, reaction)
        }
        if (finished && celebrate && finale in 0f..1f) drawCelebration(finale)
    }
}

private fun DrawScope.drawStadium() {
    drawRect(Brush.verticalGradient(listOf(Color(0xff0c1733), Color(0xff285379)), endY = 176f),
        size = Size(360f, 348f))
    for (side in listOf(32f, 328f)) {
        drawCircle(Brush.radialGradient(listOf(Color(0x88c0eaff), Color.Transparent),
            Offset(side, 23f), 70f), 70f, Offset(side, 23f))
        for (i in 0..5) for (j in 0..1) {
            drawRect(white, Offset(side - 17f + i * 6f, 18f + j * 6f), Size(4f, 4f))
        }
    }
    drawRect(Color(0xff152442), Offset(0f, 43f), Size(360f, 115f))
    for (row in 0..8) for (col in 0..35) {
        if (row > 1 && col in 5..30) continue
        val color = when ((col * 7 + row * row + col * row) % 6) {
            0 -> gold
            1 -> Color(0xff76d6d0)
            else -> Color(0xff8299b6)
        }
        drawCircle(color.copy(alpha = .75f), 1.6f, Offset(4f + col * 10f + row % 2 * 4f, 49f + row * 10f))
    }
    drawRect(Color(0xff18a88b), Offset(0f, 139f), Size(360f, 12f))
    drawRect(Brush.verticalGradient(listOf(Color(0xff47af6e), Color(0xff087457)),
        startY = 151f, endY = 348f), Offset(0f, 151f), Size(360f, 197f))
    for (row in 0..3) {
        val y = 151f + 28f * row + 6f * row * row
        drawRect(white.copy(alpha = .06f), Offset(0f, y), Size(360f, 13f + row * 6f))
    }
}

private fun DrawScope.drawKeeper() {
    val skin = Color(0xffbc7751)
    for (side in listOf(-1f, 1f)) {
        val foot = Offset(side * 15f, 35f)
        val knee = Offset(side * 12f, 22f)
        val hand = Offset(side * 27f, -17f)
        drawLine(skin, knee, foot, 6f, StrokeCap.Round)
        drawLine(navy, Offset(side * 4f, 10f), knee, 9f, StrokeCap.Round)
        drawLine(navy, foot, foot + Offset(4f * side, 0f), 6f, StrokeCap.Round)
        drawLine(gold, Offset(side * 7f, -8f), Offset(side * 18f, -4f), 8f, StrokeCap.Round)
        drawLine(gold, Offset(side * 18f, -4f), hand, 7f, StrokeCap.Round)
        drawCircle(white, 5.5f, hand)
    }
    drawRect(gold, Offset(-10f, -11f), Size(20f, 23f))
    drawRect(navy, Offset(-10f, 10f), Size(20f, 6f))
    drawLine(navy, Offset.Zero, Offset(0f, 6f), 2.5f)
    drawCircle(skin, 8f, Offset(0f, -19f))
    drawArc(navy, 180f, 180f, true, Offset(-8.5f, -28f), Size(17f, 15f))
}

private fun DrawScope.drawFootball(radius: Float) {
    drawCircle(white, radius, Offset.Zero)
    val panel = Path()
    repeat(5) { i ->
        val angle = (2 * PI * i / 5).toFloat()
        val direction = Offset(cos(angle), sin(angle))
        val corner = direction * (radius * .39f)
        if (i == 0) panel.moveTo(corner.x, corner.y) else panel.lineTo(corner.x, corner.y)
        drawLine(navy, corner, direction * radius, radius * .055f)
        drawCircle(navy, radius * .18f, direction * (radius * .82f))
    }
    panel.close()
    drawPath(panel, navy)
    drawCircle(navy, radius, Offset.Zero, style = Stroke(radius * .055f))
}

// Movement after the ball reaches the goal plane. Positive y points downfield.
private fun rebound(aim: Offset, result: Int?, t: Float): Offset {
    if (t <= 0f || result == null) return aim
    val direction = if (aim.x < 180f) -1f else 1f
    return when (result) {
        -1 -> aim + Offset(direction * 104f * t, 32f * t * t)
        0 -> Offset(aim.x - direction * 84f * t,
            aim.y + (239f - aim.y) * t - 49f * sin(PI.toFloat() * t))
        else -> Offset(aim.x, aim.y + (169f - aim.y) * t * t)
    }
}

private fun DrawScope.drawShotEffects(at: Offset, result: Int, t: Float) {
    val color = when (result) {
        2 -> gold
        1 -> Color(0xff76ffcc)
        0 -> Color(0xff9bd9ff)
        else -> Color(0xffff9c85)
    }
    val fade = (1f - t).coerceIn(0f, 1f)
    drawCircle(color.copy(alpha = .85f * fade), 7f + 36f * t, at, style = Stroke(2f * fade))
    val count = if (result == 2) 26 else 14
    repeat(count) { i ->
        val angle = i * 2f * PI.toFloat() / count
        val direction = Offset(cos(angle), sin(angle))
        val start = at + direction * (8f + (22f + i % 5 * 9f) * t) + Offset(0f, 42f * t * t)
        drawLine((if (i % 3 == 0) white else color).copy(alpha = fade),
            start, start + direction * (4f + 5f * fade), 2f, StrokeCap.Round)
    }
}

private fun DrawScope.drawCelebration(t: Float) {
    repeat(64) { i ->
        val x = (i * 83 % 360) + 18f * sin(i + 8f * t)
        val y = -16f - (i * 53 % 160) + 550f * t * t
        val center = Offset(x, y)
        val color = when (i % 4) {
            0 -> gold
            1 -> white
            2 -> Color(0xff52edbf)
            else -> Color(0xffff829b)
        }
        rotate(i * 17f + 450f * t, center) {
            drawRect(color, center, Size(3f, 7f))
        }
    }
}
