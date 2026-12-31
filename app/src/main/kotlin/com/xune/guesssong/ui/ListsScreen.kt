package com.xune.guesssong.ui

import androidx.compose.ui.res.painterResource
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.SoftSeekBar
import com.xune.guesssong.ui.design.WhiteCard

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.ListTab
import com.xune.guesssong.Screen
import com.xune.guesssong.data.SavedSong
import com.xune.guesssong.data.Song
import com.xune.guesssong.game.ReviewMode
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ListsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val tab = vm.listTab
    val list: List<SavedSong> = if (tab == ListTab.WRONG) state.wrongBook else state.favorites
    val mixCount = remember(state.wrongBook, state.favorites) {
        (state.wrongBook.map { it.key } + state.favorites.map { it.key }).toSet().size
    }
    val uriHandler = LocalUriHandler.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF35BECB), Color(0xFF1B96A9), Color(0xFF0B5B70)))),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).scrollEndHaptic(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.padding(start = 24.dp).size(40.dp).clip(CircleShape).background(Color(0xE6FFFFFF)).border(1.dp, Color.White, CircleShape).stageClickable(scaleTo = 0.92f) { vm.navigate(Screen.Home) },
                        contentAlignment = Alignment.Center,
                    ) {
                        ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                    }
                    Text("错题本 · 收藏", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    Text("错题 ${state.wrongBook.size} · 收藏 ${state.favorites.size}", color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            item(key = "level") {
                // 错题本专用数据条
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LevelStat("${state.wrongBook.size}", "错题数", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${state.favorites.size}", "收藏数", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${state.seen.size}", "已出歌曲", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
                        LevelStat("${stats.bestRun}", "最高单局", Modifier.weight(1f))
                    }
                }
            }
            item(key = "review") {
                WhiteCard(modifier = Modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("复习入口", color = Color(0xFF11433F), fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ReviewEntryCard("错题复习", state.wrongBook.size, Modifier.weight(1f)) { vm.startReview(ReviewMode.WRONG) }
                        ReviewEntryCard("收藏复习", state.favorites.size, Modifier.weight(1f)) { vm.startReview(ReviewMode.FAVORITES) }
                        ReviewEntryCard("混合复习", mixCount, Modifier.weight(1f)) { vm.startReview(ReviewMode.MIX) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "复习局与普通局玩法一致，但 HUD 会标注「复习局 · 不计分」：不计分、不写战绩；答对错题会把它移出错题本。",
                        color = Color(0xFF4A7A74), fontSize = 12.sp, lineHeight = 17.sp,
                    )
                }
            }
            item(key = "reset") {
                // 出歌记录重置入口
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xE6FFFFFF)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("已出歌曲 ${state.seen.size} 首", color = Color(0xFF11433F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("出过的歌不会重复 · 重置后重新开始", color = Color(0xFF6E9A94), fontSize = 11.sp)
                    }
                    Text(
                        "重置",
                        color = Color(0xFFD95270),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFE0E6))
                            .border(1.dp, Color(0xFFD95270), RoundedCornerShape(50))
                            .stageClickable(scaleTo = 0.95f) { vm.resetSeen() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            item(key = "tabs") {
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0x2EFFFFFF)).border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(50)).padding(4.dp)) {
                    listOf("错题本（${state.wrongBook.size}）" to ListTab.WRONG, "收藏（${state.favorites.size}）" to ListTab.FAVORITES).forEach { (label, tabType) ->
                        val sel = tab == tabType
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (sel) Color(0xE6FFFFFF) else Color.Transparent).stageClickable(scaleTo = 0.95f) { vm.selectListTab(tabType) }.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, color = if (sel) Color(0xFF11433F) else Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                item(key = "empty") {
                    EmptyListState(isWrong = tab == ListTab.WRONG)
                }
            } else {
                items(list, key = { it.key }) { saved ->
                    val song = saved.song
                    val audioState = vm.audio.state.collectAsState().value
                    val isThis = vm.previewKey == song.songKey
                    SongRow(
                        song = song,
                        playing = isThis,
                        loading = vm.previewLoadingKey == song.songKey,
                        favorite = state.favorites.any { it.key == song.songKey },
                        tagText = if (tab == ListTab.WRONG) "错题 ×${saved.missCount}" else "收藏",
                        tagColor = if (tab == ListTab.WRONG) Color(0xFFD9962A) else Color(0xFF139D89),
                        tagBg = if (tab == ListTab.WRONG) Color(0x33F5B93F) else Color(0x331FC5AA),
                        previewPositionMs = if (isThis) audioState.positionMs else 0L,
                        previewDurationMs = if (isThis) audioState.rangeLengthMs else 0L,
                        previewPaused = if (isThis) audioState.phase != com.xune.guesssong.audio.AudioController.Phase.PLAYING else true,
                        onPreview = { vm.togglePreview(song, null) },
                        onTogglePause = { vm.togglePreviewPause() },
                        onSeek = { f -> vm.seekPreviewTo(f) },
                        onNudge = { d -> vm.nudgePreview(d) },
                        onFavorite = { vm.toggleFavorite(song) },
                        onOpen = song.externalUrl.takeIf { it.isNotBlank() }?.let { url -> { runCatching { uriHandler.openUri(url) } } },
                        onRemove = { vm.removeFromList(tab, saved.key) },
                    )
                }
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
}

@Composable
private fun ReviewEntryCard(label: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val enabled = count > 0
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.02f))
            .border(1.dp, if (enabled) Color(0xFFD8EFE8) else Color(0xFFD8EFE8), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = if (enabled) Color(0xFF11433F) else Color(0xFF86A9A4), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(if (enabled) "$count 题" else "暂无可复习", color = if (enabled) Color(0xFF1FC5AA) else Color(0xFF86A9A4), fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun EmptyListState(isWrong: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)))
                .border(1.dp, Color(0xFFD8EFE8), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (isWrong) "♪" else "♥", color = Color(0xFF86A9A4), fontSize = 34.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(if (isWrong) "错题本还是空的" else "还没有收藏", color = Color(0xFF11433F), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            if (isWrong) "答题时答错或超时的歌会自动收进这里，之后可以开一局「错题复习」把它们逐首清出去。"
            else "在揭晓页、结算页或列表里点 ♥ 就能收藏喜欢的歌，收藏可以单独开「收藏复习」。",
            color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, lineHeight = 19.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

/** 小号胶囊按钮（行内次级操作：试听 / 完整版） */
@Composable
private fun MiniPill(text: String, onClick: () -> Unit, color: Color = Color(0xFF11433F), bg: Color = Color(0x1A11433F)) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** 歌曲行：封面 / 歌名歌手 / 判定或标签 / 试听·完整版 / 收藏 / 移除（列表与结算共用） */
@Composable
fun SongRow(
    song: Song,
    playing: Boolean,
    loading: Boolean,
    favorite: Boolean,
    tagText: String? = null,
    tagColor: Color = Color(0xFF139D89),
    tagBg: Color = Color(0x261FC5AA),
    verdict: Boolean? = null,
    previewPositionMs: Long = 0L,
    previewDurationMs: Long = 0L,
    previewPaused: Boolean = true,
    onPreview: () -> Unit,
    onTogglePause: (() -> Unit)? = null,
    onSeek: ((Float) -> Unit)? = null,
    onNudge: ((Long) -> Unit)? = null,
    onFavorite: () -> Unit,
    onOpen: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF6FDFB))), shape)
            .border(1.dp, Color(0xFFD8EFE8), shape),
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (verdict != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (verdict) Color(0x2619A986) else Color(0x2619A986)),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (verdict) "✓" else "✕", color = if (verdict) Color(0xFF19A986) else Color(0xFFE5657F), fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(8.dp))
        }
        RemoteImage(
            url = song.coverUrl,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
            contentDescription = null,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(song.title, color = Color(0xFF11433F), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(song.artist, song.album.takeIf { it.isNotBlank() }).joinToString(" · "),
                color = Color(0xFF6E9A94), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tagText != null) {
                    Text(
                        tagText,
                        color = tagColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tagBg)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                MiniPill(
                    text = if (playing) "停止" else if (loading) "加载…" else "▶ 试听",
                    onClick = onPreview,
                    color = if (playing) Color(0xFF139D89) else Color(0xFF11433F),
                    bg = if (playing) Color(0x261FC5AA) else Color.White.copy(alpha = 0.07f),
                )
                if (onOpen != null) {
                    MiniPill(text = "↗ 完整版", onClick = onOpen, color = Color(0xFF5D8983), bg = Color.Transparent)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onFavorite, modifier = Modifier.size(38.dp)) {
                Icon(
                    painter = rememberSymbolPainter(if (favorite) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Favorites),
                    contentDescription = if (favorite) "取消收藏" else "收藏",
                    tint = if (favorite) Color(0xFFE5657F) else Color(0xFF5D8983),
                    modifier = Modifier.size(19.dp),
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                    Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1), contentDescription = "移出列表", tint = Color(0xFF5D8983), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
    if (playing) {
        // 试听播放器：复用 SoftPlayerBar（与揭晓卡同一套零件）
        SoftPlayerBar(
            playing = !previewPaused,
            positionMs = previewPositionMs,
            durationMs = previewDurationMs,
            onTogglePause = { onTogglePause?.invoke() },
            onSeek = { f -> onSeek?.invoke(f) },
            onNudge = { d -> onNudge?.invoke(d) },
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        )
    }
    }
}
