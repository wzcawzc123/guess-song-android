package com.xune.guesssong.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 简单的音频播放控制：播放某个 URL 的 [startMs, startMs + lengthMs) 区间，
 * 负责加载、进度回调、播完停止与出错上报（失败切换音源由调用方处理）。
 * 所有方法须在主线程调用（MediaPlayer 回调也在主线程）。
 */
class AudioController {
    enum class Phase { IDLE, PREPARING, PLAYING, PAUSED, ENDED, ERROR }

    data class State(
        val phase: Phase = Phase.IDLE,
        val positionMs: Long = 0L,
        val rangeStartMs: Long = 0L,
        val rangeLengthMs: Long = 0L,
        val error: String? = null,
    ) {
        val isPlaying: Boolean get() = phase == Phase.PLAYING
        val hasClip: Boolean get() = phase != Phase.IDLE && phase != Phase.ERROR
        val progress: Float
            get() = if (rangeLengthMs <= 0) 0f else (positionMs.toFloat() / rangeLengthMs).coerceIn(0f, 1f)
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    /** 音源出错回调（在状态更新为 ERROR 之后调用） */
    var onError: ((String) -> Unit)? = null

    private val ticker = object : Runnable {
        override fun run() {
            val mp = player ?: return
            val current = _state.value
            if (current.phase != Phase.PLAYING) return
            val position = (mp.currentPosition - current.rangeStartMs).coerceAtLeast(0L)
            if (position >= current.rangeLengthMs) {
                finishRange()
                return
            }
            _state.value = current.copy(positionMs = position)
            handler.postDelayed(this, 100)
        }
    }

    fun play(url: String, startMs: Long, lengthMs: Long) {
        releasePlayer()
        _state.value = State(phase = Phase.PREPARING, rangeStartMs = startMs, rangeLengthMs = lengthMs)
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener
                if (startMs > 0) {
                    prepared.setOnSeekCompleteListener {
                        if (player !== prepared) return@setOnSeekCompleteListener
                        prepared.setOnSeekCompleteListener(null)
                        beginPlayback(prepared)
                    }
                    runCatching { prepared.seekTo(startMs.toInt()) }
                } else {
                    beginPlayback(prepared)
                }
            }
            mp.setOnCompletionListener { completed ->
                if (player === completed) finishRange()
            }
            mp.setOnErrorListener { failed, what, extra ->
                if (player === failed) fail("播放失败（$what/$extra）")
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            fail(e.message ?: "无法播放该音源")
        }
    }

    private fun beginPlayback(mp: MediaPlayer) {
        if (player !== mp) return
        mp.start()
        _state.value = _state.value.copy(phase = Phase.PLAYING, error = null)
        startTicker()
    }

    private fun startTicker() {
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun finishRange() {
        handler.removeCallbacks(ticker)
        runCatching { player?.pause() }
        _state.value = _state.value.copy(phase = Phase.ENDED, positionMs = _state.value.rangeLengthMs)
    }

    private fun fail(message: String) {
        handler.removeCallbacks(ticker)
        _state.value = _state.value.copy(phase = Phase.ERROR, error = message)
        onError?.invoke(message)
    }

    fun toggle() {
        val mp = player ?: return
        val current = _state.value
        when (current.phase) {
            Phase.PLAYING -> {
                runCatching { mp.pause() }
                handler.removeCallbacks(ticker)
                _state.value = current.copy(phase = Phase.PAUSED)
            }
            Phase.PAUSED -> {
                runCatching { mp.start() }
                _state.value = current.copy(phase = Phase.PLAYING)
                startTicker()
            }
            Phase.ENDED -> {
                runCatching {
                    mp.seekTo(current.rangeStartMs.toInt())
                    mp.start()
                }
                _state.value = current.copy(phase = Phase.PLAYING, positionMs = 0L)
                startTicker()
            }
            else -> Unit
        }
    }

    /** 在当前区间内跳转（0 = 区间起点） */
    fun seekToOffset(offsetMs: Long) {
        val mp = player ?: return
        val current = _state.value
        if (current.phase != Phase.PLAYING && current.phase != Phase.PAUSED && current.phase != Phase.ENDED) return
        val maxOffset = (current.rangeLengthMs - 200).coerceAtLeast(0)
        val target = offsetMs.coerceIn(0, maxOffset)
        runCatching { mp.seekTo((current.rangeStartMs + target).toInt()) }
        _state.value = current.copy(positionMs = target, phase = if (current.phase == Phase.ENDED) Phase.PAUSED else current.phase)
    }

    fun stop() {
        handler.removeCallbacks(ticker)
        releasePlayer()
        _state.value = State()
    }

    fun release() = stop()

    private fun releasePlayer() {
        val mp = player ?: return
        player = null
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }
}
