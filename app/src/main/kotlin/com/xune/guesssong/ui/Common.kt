package com.xune.guesssong.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sin

/** 系统是否关闭了动画（由 MainActivity 提供） */
val LocalReduceMotion = compositionLocalOf { false }

/** 轻量封面图加载（OkHttp + LruCache），不引入额外图片库 */
object CoverLoader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cached(url: String): Bitmap? = cache.get(url)

    fun load(url: String): Bitmap? {
        cache.get(url)?.let { return it }
        val request = Request.Builder().url(url).header("User-Agent", "XunE-GuessSong-Android").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val bytes = response.body.bytes()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            val target = 360
            while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
            cache.put(url, bitmap)
            return bitmap
        }
    }
}

@Composable
fun RemoteImage(url: String, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val image by produceState<ImageBitmap?>(initialValue = CoverLoader.cached(url)?.asImageBitmap(), url) {
        if (url.isBlank()) { value = null; return@produceState }
        value = withContext(Dispatchers.IO) {
            runCatching { CoverLoader.load(url)?.asImageBitmap() }.getOrNull()
        }
    }
    val current = image
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF20202B), Color(0xFF14141C)))))
    }
}

/** 面板：miuix Card 做底，叠一层半透明渐变 + 1dp 描边 */
@Composable
fun StagePanel(
    modifier: Modifier = Modifier,
    radius: Int = 20,
    padding: PaddingValues = AppCardPadding,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius.dp)
    val base = modifier
        .clip(shape)
        .background(Stage.panelBrush, shape)
        .border(1.dp, Stage.Stroke, shape)
    val inner: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().padding(padding), content = content)
    }
    if (onClick != null) {
        Card(
            modifier = base,
            cornerRadius = radius.dp,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = Color.Transparent, contentColor = Stage.Text),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = onClick,
        ) { inner() }
    } else {
        Card(
            modifier = base,
            cornerRadius = radius.dp,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = Color.Transparent, contentColor = Stage.Text),
        ) { inner() }
    }
}

/** 金色主按钮 */
@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Int = 56,
    insideH: Int = 22,
    insideV: Int = 10,
    cornerRadius: Int = 28,
    trailing: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    Button(
        onClick = { haptics.tick(); onClick() },
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColorsPrimary(),
        minHeight = height.dp,
        cornerRadius = cornerRadius.dp,
        insideMargin = PaddingValues(horizontal = insideH.dp, vertical = insideV.dp),
    ) {
        Text(text = text, style = MiuixTheme.textStyles.title4, color = if (enabled) Stage.GoldInk else Stage.GoldInk.copy(alpha = 0.55f), maxLines = 1, softWrap = false)
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
    }
}

/** 半透明幽灵按钮（miuix 次级按钮配色），可带前后图标 */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Int = 48,
    active: Boolean = false,
    insideH: Int = 18,
    insideV: Int = 8,
    cornerRadius: Int = 24,
    leadingIcon: VariableSymbol? = null,
    trailingIcon: VariableSymbol? = null,
) {
    val haptics = rememberStageHaptics()
    val contentColor = if (enabled) (if (active) Stage.GoldHi else Stage.Text) else Stage.Text3
    Button(
        onClick = { haptics.tick(); onClick() },
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            color = if (active) Stage.GoldSoft else Color.White.copy(alpha = 0.06f),
            contentColor = if (active) Stage.GoldHi else Stage.Text,
            disabledColor = Color.White.copy(alpha = 0.03f),
            disabledContentColor = Stage.Text3,
        ),
        minHeight = height.dp,
        cornerRadius = cornerRadius.dp,
        insideMargin = PaddingValues(horizontal = insideH.dp, vertical = insideV.dp),
    ) {
        if (leadingIcon != null) {
            Icon(painter = rememberSymbolPainter(leadingIcon), contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = MiuixTheme.textStyles.button, color = contentColor, maxLines = 1, softWrap = false)
        if (trailingIcon != null) {
            Spacer(Modifier.width(6.dp))
            Icon(painter = rememberSymbolPainter(trailingIcon), contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
        }
    }
}

/** 弹窗面板：实心底色（Dialog 窗口透明，半透明面板会透出下层画面） */
@Composable
private fun DialogSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF171720))
            .border(1.dp, Stage.Stroke, shape)
            .padding(22.dp),
        content = content,
    )
}

/** 二次确认弹窗（危险操作 ok 按钮红色） */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确定",
    dismissText: String = "取消",
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogSurface(modifier = Modifier.fillMaxWidth()) {
            Text(text = title, style = MiuixTheme.textStyles.title4, color = Stage.Text)
            Spacer(Modifier.height(8.dp))
            Text(text = message, style = MiuixTheme.textStyles.body2, color = Stage.Text2)
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(text = dismissText, onClick = onDismiss, modifier = Modifier.weight(1f), height = 48)
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(
                        color = if (danger) Stage.Red else Stage.Gold,
                        contentColor = if (danger) Color.White else Stage.GoldInk,
                    ),
                    minHeight = 48.dp,
                    cornerRadius = 24.dp,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(text = confirmText, style = MiuixTheme.textStyles.button, color = if (danger) Color.White else Stage.GoldInk, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

/** 带输入框的小弹窗（组合重命名） */
@Composable
fun PromptDialog(
    title: String,
    initial: String,
    placeholder: String,
    confirmText: String = "保存",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = androidx.compose.foundation.text.input.rememberTextFieldState(initial)
    Dialog(onDismissRequest = onDismiss) {
        DialogSurface(modifier = Modifier.fillMaxWidth()) {
            Text(text = title, style = MiuixTheme.textStyles.title4, color = Stage.Text)
            Spacer(Modifier.height(12.dp))
            TextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                label = placeholder,
                useLabelAsPlaceholder = true,
                lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 48)
                Spacer(Modifier.width(12.dp))
                GoldButton(
                    text = confirmText,
                    onClick = { onConfirm(state.text.toString()) },
                    modifier = Modifier.weight(1f),
                    height = 48,
                )
            }
        }
    }
}

/** 顶部浮出的轻量 Toast（位于页面底部上方） */
@Composable
fun BoxScope.ToastHost(message: String?, onConsumed: () -> Unit) {
    if (message == null) return
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(2400)
        onConsumed()
    }
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 96.dp, start = 24.dp, end = 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF21C1C26))
            .border(1.dp, Stage.Stroke, RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(text = message, style = MiuixTheme.textStyles.body2, color = Stage.Text)
    }
}

/** 替换输入框全部文本并把光标移到末尾 */
fun TextFieldState.replaceAllText(text: String) {
    edit {
        replace(0, length, text)
        selection = TextRange(text.length)
    }
}

/** miuix Card 默认内边距为 0，这里统一给卡片加内边距 */
val AppCardPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/** 分区标题：左侧标题 + 右侧说明 */
@Composable
fun SectionHeader(text: String, note: String = "", modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = text, style = MiuixTheme.textStyles.title4, color = Stage.Text, modifier = Modifier.weight(1f))
        if (note.isNotEmpty()) {
            Text(text = note, style = MiuixTheme.textStyles.footnote2, color = Stage.Text2, maxLines = 1)
        }
    }
}

/** miuix / 系统触感反馈的口径封装：同一种交互在全 App 里保持同一种震感 */
class StageHaptics(private val feedback: HapticFeedback) {
    /** 拖动滑条、翻到边界等轻刻度 */
    fun tick() { feedback.performHapticFeedback(HapticFeedbackType.SegmentTick) }

    /** 选中卡片、切换开关 */
    fun select() { feedback.performHapticFeedback(HapticFeedbackType.ContextClick) }

    /** 答对、提交成功 */
    fun confirm() { feedback.performHapticFeedback(HapticFeedbackType.Confirm) }

    /** 答错、失败 */
    fun reject() { feedback.performHapticFeedback(HapticFeedbackType.Reject) }

    /** 到达阈值（倒计时紧迫、里程碑） */
    fun threshold() { feedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
}

@Composable
fun rememberStageHaptics(): StageHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { StageHaptics(feedback) }
}

/** 按下轻微回弹 + miuix 水波纹的点击修饰符（替代裸 clickable） */
fun Modifier.stageClickable(
    enabled: Boolean = true,
    scaleTo: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduce) scaleTo else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "stagePressScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
        )
}
