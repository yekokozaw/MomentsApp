package com.padc.moments.fragments

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.padc.moments.R

internal enum class KickCue(val resource: Int, val volume: Float) {
    KICK(R.raw.penalty_kick, .64f),
    SAVE(R.raw.penalty_save, .76f),
    WIDE(R.raw.penalty_wide, .56f),
    GOAL(R.raw.penalty_goal, .42f),
    BONUS(R.raw.penalty_bonus, .45f),
    FULL_TIME(R.raw.penalty_fulltime, .32f)
}

internal class PenaltySounds {
    private var pool: SoundPool? = null
    private val samples = mutableMapOf<KickCue, Int>()
    private val ready = mutableSetOf<Int>()
    private var enabled = true
    private var foreground = false

    fun open(context: Context) {
        val audio = SoundPool.Builder().setMaxStreams(3)
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        pool = audio
        audio.setOnLoadCompleteListener { source, id, status ->
            if (source === pool && status == 0) ready.add(id)
        }
        KickCue.values().forEach { samples[it] = audio.load(context, it.resource, 1) }
    }

    fun setForeground(active: Boolean) {
        foreground = active
        if (!active) pool?.autoPause()
    }

    fun mute(muted: Boolean) {
        if (enabled && muted) pool?.autoPause()
        enabled = !muted
    }

    fun play(cue: KickCue) {
        val sample = samples[cue] ?: return
        if (foreground && enabled && sample in ready) {
            pool?.play(sample, cue.volume, cue.volume, 1, 0, 1f)
        }
    }

    fun close() {
        pool?.release()
        pool = null
        samples.clear()
        ready.clear()
    }
}

@Composable
internal fun rememberPenaltySounds(muted: Boolean): PenaltySounds {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sounds = remember { PenaltySounds() }
    DisposableEffect(lifecycle, context) {
        sounds.open(context)
        val observer = LifecycleEventObserver { _, _ ->
            sounds.setForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            sounds.close()
        }
    }
    SideEffect { sounds.mute(muted) }
    return sounds
}
