package com.xune.guesssong.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 舞台音频控制器：单 MediaPlayer 播放一个区间 [startMs, startMs + lengthMs)。
 * - 猜题片段：播到区间末尾自动停止（phase = ENDED）
 * - 高潮回放：可循环（loopSpanMs > 0，例如 30 秒试听循环补满 40 秒高潮）；
 *   支持拖动 seek、±5 秒、暂停/继续、重播
 * - 播放出错通过 onError 上报（失败切换音源由调用方处理）
 * 所有方法须在主线程调用。
 */
class AudioController {
    enum class Phase { IDLE, PREPARING, PLAYING, PAUSED, ENDED, ERROR }

    data class State(
        val phase: Phase = Phase.IDLE,
        val positionMs: Long = 0L,
        val rangeLengthMs: Long = 0L,
        val looping: Boolean = false,
    ) {
        val isPlaying: Boolean get() = phase == Phase.PLAYING
        val hasContent: Boolean get() = phase != Phase.IDLE && phase != Phase.ERROR
        val progress: Float
            get() = if (rangeLengthMs <= 0) 0f else (positionMs.toFloat() / rangeLengthMs).coerceIn(0f, 1f)
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var ticker: Runnable? = null

    private var rangeStartMs = 0L    // play() 的起点（非循环模式）
    private var segStartMs = 0L      // 当前音频段起点（seek 目标）
    private var logicalBaseMs = 0L   // 循环累计偏移
    private var loopSpanMs = 0L      // >0 表示按 span 循环（试听源 30 秒）

    /** 音源出错回调（状态已置为 ERROR 之后调用） */
    var onError: ((String) -> Unit)? = null

    fun play(url: String, startMs: Long, lengthMs: Long, loopSpanMs: Long = 0L) {
        releasePlayer()
        this.rangeStartMs = startMs.coerceAtLeast(0L)
        this.loopSpanMs = loopSpanMs.coerceAtLeast(0L)
        this.logicalBaseMs = 0L
        this.segStartMs = this.rangeStartMs
        _state.value = State(
            phase = Phase.PREPARING,
            positionMs = 0L,
            rangeLengthMs = lengthMs.coerceAtLeast(1000L),
            looping = this.loopSpanMs > 0L,
        )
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
                val start = this.segStartMs
                if (start > 0) {
                    prepared.setOnSeekCompleteListener {
                        if (player !== prepared) return@setOnSeekCompleteListener
                        prepared.setOnSeekCompleteListener(null)
                        beginPlayback(prepared, start)
                    }
                    runCatching { prepared.seekTo(start.toInt()) }
                } else {
                    beginPlayback(prepared, 0L)
                }
            }
            mp.setOnCompletionListener { completed ->
                if (player === completed) handleCompletion(completed)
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

    private fun beginPlayback(mp: MediaPlayer, segmentStartMs: Long) {
        if (player !== mp) return
        segStartMs = segmentStartMs
        mp.start()
        _state.value = _state.value.copy(phase = Phase.PLAYING, positionMs = logicalPosition())
        startTicker()
    }

    private fun logicalPosition(): Long {
        val mp = player ?: return 0L
        val cur = runCatching { mp.currentPosition.toLong() }.getOrDefault(segStartMs)
        return (logicalBaseMs + (cur - segStartMs).coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    private fun startTicker() {
        stopTicker()
        val r = object : Runnable {
            override fun run() {
                val mp = player ?: return
                val s = _state.value
                if (s.phase != Phase.PLAYING) return
                val pos = logicalPosition()
                if (pos >= s.rangeLengthMs - 15L) {
                    finishEnded()
                    return
                }
                _state.value = s.copy(positionMs = pos)
                handler.postDelayed(this, 100)
            }
        }
        ticker = r
        handler.post(r)
    }

    private fun stopTicker() {
        ticker?.let { handler.removeCallbacks(it) }
        ticker = null
    }

    private fun handleCompletion(mp: MediaPlayer) {
        if (player !== mp) return
        val s = _state.value
        val reached = logicalBaseMs + loopSpanMs
        if (loopSpanMs > 0L && reached < s.rangeLengthMs - 250L) {
            // 试听源只有 30 秒：循环补满高潮时长
            logicalBaseMs += loopSpanMs
            segStartMs = 0L
            runCatching { mp.seekTo(0) }
            runCatching { mp.start() }
            _state.value = s.copy(positionMs = logicalBaseMs)
            return
        }
        finishEnded()
    }

    private fun finishEnded() {
        stopTicker()
        runCatching { player?.pause() }
        _state.value = _state.value.copy(phase = Phase.ENDED, positionMs = _state.value.rangeLengthMs)
    }

    private fun fail(message: String) {
        stopTicker()
        _state.value = _state.value.copy(phase = Phase.ERROR)
        onError?.invoke(message)
    }

    /** 延长当前区间（道具「延长 4 秒」） */
    fun extend(extraMs: Long) {
        if (extraMs <= 0) return
        val s = _state.value
        if (s.phase == Phase.IDLE || s.phase == Phase.ERROR) return
        _state.value = s.copy(rangeLengthMs = s.rangeLengthMs + extraMs)
    }

    /** 在当前区间内跳转（0 = 区间起点） */
    fun seekToOffset(offsetMs: Long) {
        val mp = player ?: return
        val s = _state.value
        if (s.phase != Phase.PLAYING && s.phase != Phase.PAUSED && s.phase != Phase.ENDED) return
        val target = offsetMs.coerceIn(0L, (s.rangeLengthMs - 150L).coerceAtLeast(0L))
        if (loopSpanMs > 0L) {
            logicalBaseMs = (target / loopSpanMs) * loopSpanMs
            segStartMs = 0L
            runCatching { mp.seekTo((target - logicalBaseMs).toInt()) }
        } else {
            logicalBaseMs = 0L
            segStartMs = rangeStartMs
            runCatching { mp.seekTo((rangeStartMs + target).toInt()) }
        }
        _state.value = s.copy(positionMs = target, phase = if (s.phase == Phase.ENDED) Phase.PAUSED else s.phase)
    }

    fun toggle() {
        val mp = player ?: return
        val s = _state.value
        when (s.phase) {
            Phase.PLAYING -> {
                val pos = logicalPosition()
                runCatching { mp.pause() }
                stopTicker()
                _state.value = s.copy(phase = Phase.PAUSED, positionMs = pos)
            }
            Phase.PAUSED -> {
                runCatching { mp.start() }
                _state.value = s.copy(phase = Phase.PLAYING)
                startTicker()
            }
            Phase.ENDED -> replay()
            else -> Unit
        }
    }

    /** 从区间起点重播（高潮「重播」/ 猜题重听） */
    fun replay() {
        val mp = player ?: return
        seekToOffset(0L)
        runCatching { mp.start() }
        _state.value = _state.value.copy(phase = Phase.PLAYING, positionMs = 0L)
        startTicker()
    }

    fun stop() {
        stopTicker()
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
