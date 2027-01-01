package com.xune.guesssong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.ListTab
import com.xune.guesssong.R
import com.xune.guesssong.data.Song
import com.xune.guesssong.game.ReviewMode
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.kit.MintCircleButton
import com.xune.guesssong.ui.kit.MistGroup
import com.xune.guesssong.ui.kit.MistRow
import com.xune.guesssong.ui.kit.MistSegmented
import com.xune.guesssong.ui.kit.MistStat
import com.xune.guesssong.ui.kit.SubSectionLabel
import com.xune.guesssong.ui.kit.SystemPage
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun ListsScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val tab = vm.listTab
    val list = if (tab == ListTab.WRONG) state.wrongBook else state.favorites
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioState = vm.audio.state.collectAsState().value
    val tabIdx = if (tab == ListTab.WRONG) 0 else 1

    Box(Modifier.fillMaxSize()) {
        SystemPage(title = "错题本 · 收藏", onBack = { vm.goBack() }) {
            item(key = "summary") {
                MistGroup {
                    Row(Modifier.fillMaxWidth()) {
                        MistStat("错题数", "${state.wrongBook.size}", Color.White, Modifier.weight(1f))
                        MistStat("收藏数", "${state.favorites.size}", Color.White, Modifier.weight(1f))
                        MistStat("已出歌曲", "${state.seen.size}", Color.White, Modifier.weight(1f))
                        MistStat("最高单局", "${stats.bestRun}", Brand.Gold, Modifier.weight(1f))
                    }
                }
            }

            item(key = "review_label") { SubSectionLabel("复习") }
            item(key = "review") {
                MistGroup {
                    MistRow(
                        title = "错题复习",
                        subtitle = "集中清除 ${state.wrongBook.size} 道错题",
                        iconRes = R.drawable.ic_refresh,
                        onClick = if (state.wrongBook.isNotEmpty()) ({ vm.startReview(ReviewMode.WRONG) }) else null,
                    )
                    MistRow(
                        title = "收藏复习",
                        subtitle = "重听收藏的 ${state.favorites.size} 首好歌",
                        iconRes = R.drawable.ic_heart,
                        onClick = if (state.favorites.isNotEmpty()) ({ vm.startReview(ReviewMode.FAVORITES) }) else null,
                        showDivider = false,
                    )
                }
            }

            item(key = "tabs") {
                MistSegmented(
                    items = listOf("错题本 ${state.wrongBook.size}", "收藏 ${state.favorites.size}"),
                    selectedIndex = tabIdx,
                    onSelect = { idx -> vm.selectListTab(if (idx == 0) ListTab.WRONG else ListTab.FAVORITES) },
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            }

            if (list.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (tab == ListTab.WRONG) "错题本还是空的" else "还没有收藏",
                            color = Color(0x80FFFFFF),
                            fontSize = 13.sp,
                        )
                    }
                }
            } else {
                item(key = "songs_group") {
                    MistGroup {
                        list.forEachIndexed { index, saved ->
                            val song = saved.song
                            val isThis = vm.previewKey == song.songKey
                            SongRow(
                                song = song,
                                playing = isThis,
                                loading = vm.previewLoadingKey == song.songKey,
                                favorite = state.favorites.any { it.key == song.songKey },
                                tagText = null,
                                tagColor = Color(0x73FFFFFF),
                                tagBg = Color.Transparent,
                                previewPositionMs = if (isThis) audioState.positionMs else 0L,
                                previewDurationMs = if (isThis) audioState.rangeLengthMs else 0L,
                                previewPaused = if (isThis) audioState.phase != com.xune.guesssong.audio.AudioController.Phase.PLAYING else true,
                                onPreview = { vm.togglePreview(song, null) },
                                onTogglePause = { vm.togglePreviewPause() },
                                onSeek = { f -> vm.seekPreviewTo(f) },
                                onNudge = { d -> vm.nudgePreview(d) },
                                onFavorite = { vm.toggleFavorite(song) },
                                onOpen = if (song.externalUrl.isNotBlank() || song.qqMusicUrl.isNotBlank()) {
                                    val target = song.externalUrl.ifBlank { song.qqMusicUrl }
                                    ({ openFullVersion(context, target) })
                                } else null,
                                                onRemove = { vm.removeFromList(tab, saved.key) },
                                showDivider = index < list.lastIndex,
                            )
                        }
                    }
                }
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
    if (vm.preparing) PrepStage(vm.prepText)
}

@Composable
fun SongRow(
    song: Song,
    playing: Boolean,
    loading: Boolean,
    favorite: Boolean,
    tagText: String? = null,
    tagColor: Color = Color(0x73FFFFFF),
    tagBg: Color = Color.Transparent,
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
    showDivider: Boolean = true,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RemoteImage(
                url = song.coverUrl,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                contentDescription = null,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (playing) Brand.MintBright else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        song.artist.takeIf { it.isNotBlank() },
                        song.album.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    color = Color(0x73FFFFFF),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            MintCircleButton(
                iconRes = if (playing && !previewPaused) R.drawable.ic_pause else R.drawable.ic_play,
                desc = if (loading) "加载中" else if (playing) "播放控制" else "试听",
                onClick = { if (playing) { val cb = onTogglePause; if (cb != null) cb() else onPreview() } else onPreview() },
                active = !loading,
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_heart),
                contentDescription = "收藏",
                tint = if (favorite) Brand.MintBright else Color(0x4DFFFFFF),
                modifier = Modifier.size(19.dp).stageClickable(scaleTo = 0.88f, onClick = onFavorite),
            )
            if (onOpen != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .stageClickable(scaleTo = 0.9f, onClick = onOpen),
                    contentAlignment = Alignment.Center,
                ) {
                    OpenExternalGlyph(color = Color(0xC4FFFFFF), modifier = Modifier.size(14.dp))
                }
            }
            if (onRemove != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    "×",
                    fontSize = 17.sp,
                    color = Color(0x40FFFFFF),
                    modifier = Modifier.stageClickable(scaleTo = 0.88f, onClick = onRemove).padding(horizontal = 2.dp),
                )
            }
        }
        if (playing) {
            SoftPlayerBar(
                playing = !previewPaused,
                positionMs = previewPositionMs,
                durationMs = previewDurationMs,
                onTogglePause = { onTogglePause?.invoke() },
                onSeek = { f -> onSeek?.invoke(f) },
                onNudge = { d -> onNudge?.invoke(d) },
                modifier = Modifier.fillMaxWidth().padding(start = 56.dp, bottom = 10.dp),
            )
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0x0DFFFFFF)))
        }
    }
}
