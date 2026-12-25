package com.padc.moments.views.viewholders

import android.text.format.DateUtils
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.padc.moments.R
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.delegates.MomentItemActionDelegate
import java.text.NumberFormat

class MomentViewHolder(view: ComposeView, delegate: MomentItemActionDelegate) :
    RecyclerView.ViewHolder(view) {
    private var post by mutableStateOf<MomentVO?>(null)
    private val actions = mutableStateOf<MomentVO?>(null)

    init {
        view.setContent {
            post?.let { item ->
                key(item.id) { FeedCard(item, delegate, actions) }
            }
        }
    }

    fun bindData(data: MomentVO) {
        post = data
        actions.value = data
    }

    fun bindActions(data: MomentVO) {
        if (post?.id == data.id) actions.value = data else bindData(data)
    }
}


private val authorFont = FontFamily(Font(R.font.noto_sans_semibold, FontWeight.SemiBold))
private val burmeseFont = FontFamily(Font(R.font.noto_sans_myanmar_regular))

@Composable
private fun FeedCard(post: MomentVO, delegate: MomentItemActionDelegate, actions: State<MomentVO?>) {
    val ink = colorResource(R.color.community_ink)
    val muted = colorResource(R.color.community_muted)
    val accent = if (isSystemInDarkTheme()) Color(0xff71e0c4) else Color(0xff05735b)
    val photos = remember(post.imageUrl) {
        post.imageUrl.split(',').map { it.trim() }.filter { it.isNotBlank() }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        color = colorResource(R.color.community_surface), contentColor = ink,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, muted.copy(alpha = .09f)), elevation = 1.dp
    ) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FeedImage(post.userProfileImage, R.drawable.app_logo,
                    Modifier.size(46.dp).border(1.dp, accent.copy(alpha = .25f), CircleShape)
                        .padding(3.dp).clip(CircleShape))
                Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                    Text(post.userName.ifBlank { "365 Community" }, fontFamily = authorFont,
                        fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    post.id.toLongOrNull()?.let { timestamp ->
                        Text(DateUtils.getRelativeTimeSpanString(timestamp, System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS).toString(), color = muted, fontSize = 12.sp)
                    }
                }
                IconButton({ delegate.onTapOptionButton(post.id, post.userId) }) {
                    Icon(Icons.Default.MoreVert, "Post options", tint = muted)
                }
            }
            if (post.caption.isNotBlank()) Caption(post.caption, accent)
            if (photos.isNotEmpty()) {
                key(photos) { FeedGallery(photos, delegate::onLongClickImage) }
            }
            Divider(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                color = muted.copy(alpha = .15f))
            FeedActions(actions, delegate, accent, muted)
        }
    }
}

@Composable
private fun Caption(text: String, accent: Color) {
    var expanded by remember(text) { mutableStateOf(false) }
    var canExpand by remember(text) { mutableStateOf(false) }
    val myanmar = remember(text) { text.any { it in '\u1000'..'\u109f' } }
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
        Text(text.trim(), fontFamily = if (myanmar) burmeseFont else FontFamily.SansSerif,
            fontSize = 16.sp, lineHeight = if (myanmar) 29.sp else 24.sp,
            letterSpacing = 0.sp, maxLines = if (expanded) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) canExpand = it.hasVisualOverflow })
        if (canExpand) {
            Text(if (expanded) "Show less" else "Read more",
                Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { expanded = !expanded }
                    .heightIn(min = 44.dp).padding(vertical = 10.dp),
                color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedGallery(photos: List<String>, open: (String) -> Unit) {
    val pager = rememberPagerState(pageCount = { photos.size })
    Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp)
        .aspectRatio(1.3f).clip(RoundedCornerShape(17.dp))
        .background(colorResource(R.color.community_background))) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
            FeedImage(photos[index], R.drawable.placeholder_image,
                Modifier.fillMaxSize().clickable(role = Role.Button,
                    onClickLabel = "Open photo") { open(photos[index]) }
                    .semantics { contentDescription = "Photo ${index + 1} of ${photos.size}" })
        }
        if (photos.size > 1) {
            Text("${pager.currentPage + 1} / ${photos.size}",
                Modifier.align(Alignment.TopEnd).padding(10.dp)
                    .background(Color(0xbb112133), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FeedImage(url: String, @DrawableRes fallback: Int, modifier: Modifier) {
    AndroidView(modifier = modifier, factory = { context ->
        ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    }, update = { image ->
        if (image.tag != url) {
            image.tag = url
            Glide.with(image).load(url).placeholder(fallback).error(fallback).into(image)
        }
    })
}

@Composable
private fun FeedActions(state: State<MomentVO?>, delegate: MomentItemActionDelegate, accent: Color, muted: Color) {
    val post = state.value ?: return
    val likes = post.likedList.orEmpty()
    val active = if (isSystemInDarkTheme()) Color(0xffff94a8) else Color(0xffbd264e)
    val heart by animateColorAsState(if (post.isLiked) active else muted,
        animationSpec = tween(160), label = "Reaction color")
    val pulse = remember { Animatable(1f) }
    val spark = remember { Animatable(1f) }
    var wasLiked by remember { mutableStateOf(post.isLiked) }
    LaunchedEffect(post.isLiked) {
        if (wasLiked == post.isLiked) return@LaunchedEffect
        wasLiked = post.isLiked
        spark.snapTo(1f)
        if (post.isLiked) launch {
            spark.snapTo(0f)
            spark.animateTo(1f, tween(390))
        }
        pulse.animateTo(if (post.isLiked) 1.32f else .78f, tween(90))
        pulse.animateTo(1f, spring(dampingRatio = .5f, stiffness = 480f))
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CountButton(likes.size, if (post.isLiked) "Unlike" else "Like", heart, {
            delegate.onTapLikeButton(post.id, likes, !post.isLiked)
        }) {
            Box(Modifier.size(24.dp).drawBehind {
                val progress = spark.value
                if (progress < 1f) {
                    repeat(8) { i ->
                        val angle = i * Math.PI / 4
                        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                        drawCircle(active.copy(alpha = 1f - progress), (2f - progress).dp.toPx(),
                            center + direction * (10f + 8f * progress).dp.toPx())
                    }
                }
            }, contentAlignment = Alignment.Center) {
                Icon(if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null, Modifier.size(21.dp).graphicsLayer {
                        scaleX = pulse.value
                        scaleY = pulse.value
                    }, tint = heart)
            }
        }

        Spacer(Modifier.width(6.dp))
        CountButton(post.commentCount, "Comments", muted, { delegate.onTapCommentButton(post.id) }) {
            Icon(painterResource(R.drawable.icon_post_comment), null, Modifier.size(22.dp), tint = muted)
        }
        Spacer(Modifier.weight(1f))
        IconButton({ delegate.onTapBookmarkButton(post.id, !post.isBookmarked) }) {
            Icon(painterResource(if (post.isBookmarked) R.drawable.baseline_bookmark_accent_24dp
                else R.drawable.baseline_bookmark_border_accent_24dp),
                if (post.isBookmarked) "Remove bookmark" else "Save post",
                Modifier.size(24.dp), tint = if (post.isBookmarked) accent else muted)
        }
    }
}

@Composable
private fun CountButton(count: Int, label: String, tint: Color, click: () -> Unit,
                        icon: @Composable () -> Unit) {
    val value = remember(count) { NumberFormat.getIntegerInstance().format(count) }
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape)
        .clickable(role = Role.Button, onClickLabel = label, onClick = click)
        .semantics { contentDescription = "$label, $value" }, contentAlignment = Alignment.Center) {
        Row(Modifier.background(tint.copy(alpha = .09f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(7.dp))
            Crossfade(value, animationSpec = tween(150), label = "Reaction count") { number ->
                Text(number, Modifier.clearAndSetSemantics {}, color = tint,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}
