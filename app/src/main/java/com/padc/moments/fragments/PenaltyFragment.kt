package com.padc.moments.fragments

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.padc.moments.R
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class PenaltyFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { MaterialTheme { PenaltyGame() } }
        }
}

private const val SHOTS = 5
private val targets = listOf(Offset(81f, 97f), Offset(279f, 97f),
    Offset(95f, 140f), Offset(265f, 140f))

private fun aimAt(t: Float): Offset {
    val x = sin(t)
    return Offset(180f + 148f * x, 122f + 29f * cos(t * 2.5f))
}

private fun keeperAt(t: Float, shot: Int) = 180f + 91f * sin(1.23f * t + 1.6f * shot)

// All collision bounds and drawing coordinates use the same 360 x 348 pitch.
internal fun penaltyPoints(aim: Offset, keeper: Float, target: Offset): Int = when {
    aim.x !in 54f..306f -> -1
    abs(aim.x - keeper) <= 42f -> 0
    (aim - target).getDistance() <= 21f -> 2
    else -> 1
}

@Composable
private fun PenaltyGame() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("penalty_game", Context.MODE_PRIVATE) }
    var mutedSound by remember { mutableStateOf(prefs.getBoolean("muted", false)) }
    val sounds = rememberPenaltySounds(mutedSound)
    val reaction = remember { Animatable(0f) }
    val finale = remember { Animatable(0f) }
    var best by remember { mutableStateOf(prefs.getInt("best", 0)) }
    var previousBest by rememberSaveable { mutableStateOf(best) }
    // One character per completed kick: miss, save, goal or bonus goal.
    var kicks by rememberSaveable { mutableStateOf("") }
    var targetIndex by rememberSaveable { mutableStateOf(Random.nextInt(targets.size)) }
    var lockedTime by rememberSaveable { mutableStateOf<Float?>(null) }
    var phase by remember { mutableStateOf(0f) }
    val flight = remember { Animatable(0f) }
    val score = kicks.count { it == '1' } + 2 * kicks.count { it == '2' }
    val finished = kicks.length == SHOTS
    val target = targets[targetIndex]
    val locked = lockedTime
    val shot = kicks.length
    val result = locked?.let { penaltyPoints(aimAt(it), keeperAt(it, shot), target) }
    val ink = colorResource(R.color.community_ink)

    LaunchedEffect(locked, shot) {
        if (finished) {
            finale.animateTo(1f, tween(1600, easing = LinearEasing))
            return@LaunchedEffect
        }
        finale.snapTo(0f)
        reaction.snapTo(0f)
        if (locked == null) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val seconds = (now - last).coerceIn(0L, 50000000L) / 1_000_000_000f
                phase += seconds * (1.55f + shot * .22f)
                last = now
            }
        } else {
            val points = penaltyPoints(aimAt(locked), keeperAt(locked, shot), target)
            flight.snapTo(0f)
            sounds.play(KickCue.KICK)
            flight.animateTo(1f, tween(475, easing = LinearEasing))
            sounds.play(when (points) {
                -1 -> KickCue.WIDE
                0 -> KickCue.SAVE
                2 -> KickCue.BONUS
                else -> KickCue.GOAL
            })
            val total = score + points.coerceAtLeast(0)
            if (total > best) {
                best = total
                prefs.edit().putInt("best", total).apply()
            }
            reaction.animateTo(1f, tween(720, easing = LinearEasing))
            delay(150)
            if (shot + 1 == SHOTS) sounds.play(KickCue.FULL_TIME)
            flight.snapTo(0f)
            kicks += points.coerceAtLeast(0).toString()
            targetIndex = (targetIndex + Random.nextInt(1, targets.size)) % targets.size
            phase = Random.nextFloat() * 6.28f
            lockedTime = null
        }
    }

    fun kick() {
        if (finished) {
            previousBest = best
            kicks = ""
            phase = 0f
            targetIndex = Random.nextInt(targets.size)
        } else if (lockedTime == null && kicks.length < SHOTS) {
            lockedTime = phase
        }
    }

    val landed by remember { derivedStateOf { flight.value >= 1f } }
    val shown = locked != null && landed
    val pointsNow = score + if (shown) (result ?: 0).coerceAtLeast(0) else 0
    val message = when {
        finished -> "${kicks.count { it != '0' }} goals from $SHOTS shots  ·  $score points"
        !shown -> "Time your shot. Hit the gold ring for 2 points."
        result == -1 -> "Wide! Try to stay inside the posts."
        result == 0 -> "Saved by the keeper!"
        result == 2 -> "Perfect strike!  +2"
        else -> "Goal!  +1"
    }

    Column(Modifier.fillMaxSize().background(colorResource(R.color.community_background))
        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ShootoutHeader(
                best = best,
                points = pointsNow,
                kicks = kicks,
                current = if (shown) result?.coerceAtLeast(0) else null,
                muted = mutedSound,
                scorePulse = {
                    if (shown && (result ?: 0) > 0) sin(Math.PI.toFloat() * reaction.value) * .12f else 0f
                },
                toggleSound = {
                    mutedSound = !mutedSound
                    prefs.edit().putBoolean("muted", mutedSound).apply()
                }
            )
            Box(Modifier.fillMaxWidth().aspectRatio(360f / 348f).clip(RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()
                    .clickable(enabled = !finished && locked == null, onClickLabel = "Shoot") { kick() }) {
                    val time = locked ?: phase
                    drawPenaltyPitch(aimAt(time), keeperAt(time, shot), target,
                        if (locked == null) 0f else flight.value, result, finished,
                        if (locked == null) 0f else reaction.value, finale.value, score > 0)
                }
                if (finished || shown) {
                    val label = when {
                        finished && score > previousBest -> "NEW BEST"
                        finished -> "FULL TIME"
                        result == 2 -> "PERFECT  +2"
                        result == 1 -> "GOAL  +1"
                        result == 0 -> "SAVED"
                        else -> "WIDE"
                    }
                    Text(label, Modifier.align(if (finished) Alignment.Center else Alignment.TopCenter)
                        .padding(top = if (finished) 0.dp else 12.dp)
                        .graphicsLayer {
                            val fraction = if (finished) finale.value else reaction.value
                            val enter = FastOutSlowInEasing.transform((fraction * 5f).coerceIn(0f, 1f))
                            alpha = enter
                            scaleX = .78f + .22f * enter
                            scaleY = scaleX
                        }
                        .background(Color(0xec0a2032), CircleShape)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                        color = if (result == 2 || (finished && score > previousBest))
                            Color(0xffffd355) else Color.White,
                        fontWeight = FontWeight.Black, fontSize = if (finished) 24.sp else 16.sp)
                }
            }
            Crossfade(message, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                animationSpec = tween(140), label = "Shot feedback") { text ->
                Text(text, Modifier.fillMaxWidth(), color = ink, textAlign = TextAlign.Center,
                    fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            if (finished) {
                PlayAgainButton { kick() }
            } else {
                Button(onClick = { kick() }, enabled = locked == null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xff07755f),
                        contentColor = Color.White, disabledBackgroundColor = Color(0xff426b65),
                        disabledContentColor = Color.White), shape = CircleShape, elevation = null) {
                    Text(when {
                        locked != null -> "Shot ${shot + 1}"
                        else -> "Shoot"
                    }, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun PlayAgainButton(onReplay: () -> Unit) {
    val ink = Color(0xff10253c)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val lift by animateFloatAsState(if (pressed) 0f else 4f, tween(95), label = "Replay depth")
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }

    Box(Modifier.fillMaxWidth().graphicsLayer {
        val progress = entrance.value
        scaleX = .94f + .06f * progress
        scaleY = scaleX
        translationY = (1f - progress) * 8.dp.toPx()
    }) {
        Box(Modifier.matchParentSize().offset(y = 4.dp).background(Color(0xffb37712), CircleShape))
        Button(
            onClick = onReplay,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .graphicsLayer { translationY = (4f - lift).dp.toPx() }
                .background(Brush.horizontalGradient(listOf(
                    Color(0xffffdc68), Color(0xffffbf36)
                )), CircleShape),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Transparent, contentColor = ink),
            interactionSource = interactions,
            elevation = null,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Box(Modifier.size(34.dp).background(ink, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(23.dp).graphicsLayer {
                        rotationZ = -180f * (1f - entrance.value)
                    })
            }
            Spacer(Modifier.width(12.dp))
            Text("Play Again", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                letterSpacing = 0.sp, textAlign = TextAlign.Center)
        }
    }
}

private val scoreFont = FontFamily(Font(R.font.noto_sans_semibold, FontWeight.SemiBold))

@Composable
private fun ShootoutHeader(
    best: Int,
    points: Int,
    kicks: String,
    current: Int?,
    muted: Boolean,
    scorePulse: () -> Float,
    toggleSound: () -> Unit
) {
    val ink = colorResource(R.color.community_ink)
    val gold = Color(0xffffd46a)
    val mint = Color(0xff76efd0)
    val finished = kicks.length == SHOTS
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp, 30.dp).background(Color(0xff0ca481), CircleShape))
            Text("Penalty Shootout", Modifier.weight(1f).padding(horizontal = 11.dp),
                fontFamily = scoreFont, fontWeight = FontWeight.SemiBold, fontSize = 25.sp,
                lineHeight = 31.sp, letterSpacing = (-.8).sp, color = ink)
            IconToggleButton(checked = !muted, onCheckedChange = { toggleSound() },
                modifier = Modifier.size(48.dp).background(colorResource(R.color.community_surface), CircleShape)
                    .semantics { contentDescription = "Game sound" }) {
                Canvas(Modifier.size(24.dp)) {
                    val u = size.minDimension / 24f
                    val speaker = Path().apply {
                        moveTo(2*u, 9*u)
                        lineTo(6*u, 9*u)
                        lineTo(12*u, 4*u)
                        lineTo(12*u, 20*u)
                        lineTo(6*u, 15*u)
                        lineTo(2*u, 15*u)
                        close()
                    }
                    drawPath(speaker, ink)
                    if (muted) {
                        drawLine(ink, Offset(16*u, 10*u), Offset(21*u, 15*u), 2*u, StrokeCap.Round)
                        drawLine(ink, Offset(16*u, 15*u), Offset(21*u, 10*u), 2*u, StrokeCap.Round)
                    } else {
                        for (radius in listOf(5*u, 9*u)) {
                            drawArc(ink, -48f, 96f, false, Offset(13*u - radius, 12*u - radius),
                                Size(radius * 2, radius * 2), style = Stroke(2*u, cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xff102843), Color(0xff104b48))))
            .padding(horizontal = 14.dp, vertical = 13.dp)) {
            val compact = maxWidth < 278.dp || LocalDensity.current.fontScale > 1.2f
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ScoreStat("SCORE", points, Color.White, Modifier.weight(1f).graphicsLayer {
                        val zoom = 1f + scorePulse()
                        scaleX = zoom
                        scaleY = zoom
                    })
                    if (!compact) {
                        ScoreDivider()
                        ShotProgress(kicks, current, finished, mint, gold, Modifier.weight(1.65f))
                    }
                    ScoreDivider()
                    ScoreStat("BEST", best, gold, Modifier.weight(1f))
                }
                if (compact) ShotProgress(kicks, current, finished, mint, gold, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ScoreDivider() {
    Box(Modifier.size(1.dp, 36.dp).background(Color.White.copy(alpha = .18f)))
}

@Composable
private fun ScoreStat(label: String, value: Int, tint: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = scoreFont, fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp, letterSpacing = 1.3.sp, color = tint.copy(alpha = .84f))
        Text(value.toString().padStart(2, '0'), fontWeight = FontWeight.Black,
            fontSize = 28.sp, lineHeight = 34.sp, color = tint)
    }
}

@Composable
private fun ShotProgress(kicks: String, current: Int?, finished: Boolean, mint: Color, gold: Color,
                         modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(if (finished) "FULL TIME" else "SHOT ${kicks.length + 1} / $SHOTS",
            fontFamily = scoreFont, fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp, letterSpacing = .8.sp, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(SHOTS) { i ->
                val result = if (i == kicks.length) current else kicks.getOrNull(i)?.digitToInt()
                val tint by animateColorAsState(when (result) {
                    2 -> gold
                    1 -> mint
                    0 -> Color(0xffff8994)
                    else -> if (i == kicks.length) Color.White else Color.White.copy(alpha = .22f)
                }, label = "Shot indicator")
                Box(Modifier.size(14.dp, 6.dp).background(tint, CircleShape))
            }
        }
    }
}

