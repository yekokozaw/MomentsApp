package com.padc.moments.activities

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.padc.moments.R

internal enum class CommunityTab(val label: Int, val icon: ImageVector) {
    HOME(R.string.lbl_home, Icons.Rounded.Home),
    PLAY(R.string.lbl_penalty_play, Icons.Rounded.PlayArrow),
    SETTINGS(R.string.lbl_setting, Icons.Rounded.Settings)
}

@Composable
internal fun CommunityNavigation(selected: CommunityTab, select: (CommunityTab) -> Unit) {
    val tabs = CommunityTab.values()
    val position by animateFloatAsState(selected.ordinal - 1f, label = "Selected tab")
    val surface = colorResource(R.color.community_surface)
    val muted = colorResource(R.color.community_muted)
    BoxWithConstraints(Modifier.fillMaxWidth().background(colorResource(R.color.community_background))
        .padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        val stacked = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.05f
        val shell = RoundedCornerShape(if (stacked) 30.dp else 36.dp)
        val pill = RoundedCornerShape(if (stacked) 25.dp else 31.dp)
        Box(Modifier.widthIn(max = 480.dp).fillMaxWidth().shadow(7.dp, shell)
            .background(surface).padding(5.dp)) {
            Box(Modifier.matchParentSize()) {
                Box(Modifier.align(BiasAlignment(position, 0f)).fillMaxWidth(1f / tabs.size)
                    .fillMaxHeight().background(Color(0xff07755f), pill))
            }
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                tabs.forEach { tab ->
                    val active = selected == tab
                    val ink by animateColorAsState(if (active) Color.White else muted, label = "Tab color")
                    val target = Modifier.weight(1f).heightIn(min = 50.dp).clip(pill)
                        .selectable(active, role = Role.Tab) { if (!active) select(tab) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                    if (stacked) {
                        Column(target, horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TabIcon(tab, active, ink)
                            TabLabel(tab, ink, true)
                        }
                    } else {
                        Row(target, horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically) {
                            TabIcon(tab, active, ink)
                            TabLabel(tab, ink, false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: CommunityTab, active: Boolean, ink: Color) {
    val scale by animateFloatAsState(if (active) 1f else .92f, label = "Tab icon scale")
    val halo by animateColorAsState(if (active) Color.White.copy(alpha = .2f)
        else colorResource(R.color.community_muted).copy(alpha = .10f), label = "Tab icon halo")
    Box(Modifier.size(32.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        .background(halo, CircleShape), contentAlignment = Alignment.Center) {
        Icon(tab.icon, contentDescription = null, tint = ink,
            modifier = Modifier.size(if (tab == CommunityTab.PLAY) 25.dp else 21.dp))
    }
}

@Composable
private fun TabLabel(tab: CommunityTab, ink: Color, stacked: Boolean) {
    Text(stringResource(tab.label), fontWeight = FontWeight.SemiBold,
        fontSize = if (stacked) 12.sp else 14.sp, color = ink,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}
