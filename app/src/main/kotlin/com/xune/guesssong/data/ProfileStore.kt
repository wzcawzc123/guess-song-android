package com.xune.guesssong.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ProfileStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("player_profile", Context.MODE_PRIVATE)

    private val _nickname = MutableStateFlow(prefs.getString("nickname", "乐迷").orEmpty().ifBlank { "乐迷" })
    val nickname: StateFlow<String> = _nickname

    private val _avatarBase64 = MutableStateFlow(prefs.getString("avatar_b64", "").orEmpty())
    val avatarBase64: StateFlow<String> = _avatarBase64

    /** 对战里是否接收对手的表情（默认接收；静音只影响接收，不影响自己发） */
    private val _muteBattleReactions = MutableStateFlow(prefs.getBoolean("mute_battle_reactions", false))
    val muteBattleReactions: StateFlow<Boolean> = _muteBattleReactions

    fun setMuteBattleReactions(mute: Boolean) {
        prefs.edit().putBoolean("mute_battle_reactions", mute).apply()
        _muteBattleReactions.value = mute
    }

    fun setNickname(name: String) {
        val clean = name.trim().take(12).ifBlank { "乐迷" }
        prefs.edit().putString("nickname", clean).apply()
        _nickname.value = clean
    }

    fun setAvatar(b64: String) {
        prefs.edit().putString("avatar_b64", b64).apply()
        _avatarBase64.value = b64
    }

    fun clearAvatar() = setAvatar("")

    /** 读取相册 Uri，中心裁方缩放到 96×96，压成 JPEG Base64（约 4~6KB，方便对战房间传输） */
    suspend fun loadAvatarFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("无法读取图片")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val w = bounds.outWidth.coerceAtLeast(1)
            val h = bounds.outHeight.coerceAtLeast(1)
            var sample = 1
            while (maxOf(w, h) / sample > 512) sample *= 2
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: throw IllegalStateException("图片解析失败")
            val side = minOf(raw.width, raw.height)
            val crop = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
            val scaled = Bitmap.createScaledBitmap(crop, 96, 96, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
            setAvatar(Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP))
            Unit
        }
    }

    fun avatarBitmap(): Bitmap? {
        val b64 = _avatarBase64.value
        if (b64.isBlank()) return null
        return runCatching {
            val raw = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)
        }.getOrNull()
    }
}
