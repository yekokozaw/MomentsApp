package com.padc.moments.fragments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.padc.moments.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HomeContactCard(onTelegram: () -> Unit, onViber: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        val stacked = maxWidth < 288.dp || LocalDensity.current.fontScale > 1.25f
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ContactTile(Channel.Telegram, Modifier.fillMaxWidth(), true, onTelegram)
                ContactTile(Channel.Viber, Modifier.fillMaxWidth(), true, onViber)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ContactTile(Channel.Telegram, Modifier.weight(1f), false, onTelegram)
                ContactTile(Channel.Viber, Modifier.weight(1f), false, onViber)
            }
        }
    }
}

private enum class Channel(@DrawableRes val logo: Int, val logoColor: Color, val start: Color, val end: Color) {
    Telegram(R.drawable.telegram_logo, Color(0xff26a5e4), Color(0xff087ab9), Color(0xff124b9e)),
    Viber(R.drawable.viber_logo, Color(0xff7360f2), Color(0xff8252d6), Color(0xff51279e))
}

@Composable
private fun ContactTile(channel: Channel, modifier: Modifier, stacked: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f, label = "Contact press")
    val tile = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(Brush.linearGradient(listOf(channel.start, channel.end)))
        .drawBehind {
            val center = Offset(size.width, 0f)
            drawCircle(Color.White.copy(alpha = .075f), 66.dp.toPx(), center)
            drawCircle(Color.White.copy(alpha = .10f), 82.dp.toPx(), center,
                style = Stroke(1.dp.toPx()))
        }
        .contactSnow(channel.ordinal)
        .clickable(interactionSource = interactions, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
        .padding(16.dp)

    if (stacked) {
        Row(tile, horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            ChannelIcon(channel)
            Spacer(Modifier.width(12.dp))
            ChannelName(channel)
        }
    } else {
        Column(tile, horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChannelIcon(channel)
            ChannelName(channel)
        }
    }
}

@Composable
private fun ChannelIcon(channel: Channel) {
    Icon(
        painter = painterResource(channel.logo),
        contentDescription = null,
        modifier = Modifier.size(44.dp).background(Color.White, CircleShape).padding(3.dp),
        tint = channel.logoColor
    )
}

@Composable
private fun ChannelName(channel: Channel) {
    Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-.3).sp)
}
