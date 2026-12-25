package com.padc.moments.fragments

import android.os.Build
import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val TURN = 2f * PI.toFloat()

private class Flake(random: Random) {
    val x = random.nextFloat()
    val y = random.nextFloat()
    val cycles = random.nextInt(2, 5)
    val radius = .75f + random.nextFloat() * 1.15f
    val opacity = .28f + random.nextFloat() * .45f
}

@Composable
internal fun Modifier.contactSnow(seed: Int): Modifier {
    val flakes = remember(seed) {
        val random = Random(seed)
        List(24) { Flake(random) }
    }
    val motion = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
    val phase = if (motion) {
        rememberInfiniteTransition(label = "Snowfall").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
            label = "Snow drift"
        )
    } else null
    var touch by remember { mutableStateOf(Offset.Zero) }
    var press by remember { mutableStateOf(0) }
    val burst = remember { Animatable(1f) }
    LaunchedEffect(press) {
        if (press > 0 && motion) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(550, easing = LinearEasing))
        }
    }
    return this.pointerInput(motion) {
        if (motion) awaitEachGesture {
            // Observe the first touch without consuming the card click or feed scroll.
            touch = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position
            press++
        }
    }.drawBehind {
        val t = phase?.value ?: 0f
        val margin = 6.dp.toPx()
        flakes.forEachIndexed { index, flake ->
            val angle = TURN * (t * flake.cycles + flake.x)
            val x = size.width * flake.x + sin(angle) * 7.dp.toPx()
            val y = ((flake.y + t * flake.cycles) % 1f) * (size.height + 2 * margin) - margin
            val point = Offset(x, y)
            val color = Color.White.copy(alpha = flake.opacity)
            if (index % 8 == 0) drawSnowStar(point, 4.dp.toPx(), angle / 3f, color)
            else drawCircle(color, flake.radius.dp.toPx(), point)
        }
        val progress = burst.value
        if (progress < 1f) {
            repeat(12) { index ->
                val angle = TURN * index / 12f
                val distance = (8 + (index % 3) * 7 + 42 * progress).dp.toPx()
                val point = touch + Offset(cos(angle), sin(angle)) * distance +
                    Offset(0f, 20.dp.toPx() * progress * progress)
                drawSnowStar(point, (3.5f - progress * 2f).dp.toPx(), angle + progress,
                    Color.White.copy(alpha = .9f * (1f - progress)))
            }
        }
    }
}

private fun DrawScope.drawSnowStar(center: Offset, radius: Float, rotation: Float, color: Color) {
    repeat(3) { arm ->
        val angle = rotation + arm * TURN / 6f
        val tip = Offset(cos(angle), sin(angle)) * radius
        drawLine(color, center - tip, center + tip, 1.dp.toPx())
    }
}
