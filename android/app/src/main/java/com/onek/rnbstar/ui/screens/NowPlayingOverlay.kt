package com.onek.rnbstar.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.media.AudioLyricsExtractor
import com.onek.rnbstar.media.RnBPlaybackState
import com.onek.rnbstar.ui.components.TactileIconButton
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular

@Composable
fun NowPlayingOverlay(
    playback: RnBPlaybackState,
    onDismiss: () -> Unit,
    onShowQueue: () -> Unit,
    onOpenDownload: (String, Int) -> Unit,
    onShareLyricCard: (title: String, artist: String, allLines: List<String>, preselectedIndices: List<Int>) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val track = playback.currentTrack ?: return
    val durationMs = playback.durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var localLyricsLoading by remember { mutableStateOf(false) }
    var localLyricsLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedIndices by remember(track.key) { mutableStateOf<List<Int>>(emptyList()) }

    LaunchedEffect(track.key, track.isLocal, track.audioUrl) {
        if (track.isLocal && track.audioUrl.isNotBlank()) {
            localLyricsLoading = true
            val raw = AudioLyricsExtractor.extractLyrics(context, Uri.parse(track.audioUrl))
            localLyricsLines = raw?.let { RnBStarDomain.stripLrcTimestamps(it) }.orEmpty()
            localLyricsLoading = false
        } else {
            localLyricsLoading = false
            localLyricsLines = emptyList()
        }
    }

    val displayedLyrics = if (track.isLocal) localLyricsLines else track.lyricsLines

    val sliderFraction = if (isDragging) {
        dragFraction
    } else {
        (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            TactileIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Close player",
                onClick = onDismiss
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "LYRICS",
                    color = RnBStarColors.TextMuted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (track.isLocal) "Local Music" else "RnBStar",
                    color = RnBStarColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            if (displayedLyrics.isNotEmpty()) {
                TactileIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share lyric card",
                    onClick = {
                        onShareLyricCard(
                            track.title,
                            track.artistName,
                            displayedLyrics,
                            selectedIndices
                        )
                    }
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            TactileIconButton(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Open Up Next queue",
                onClick = onShowQueue
            )
            if (!track.isLocal && track.releaseId.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                TactileIconButton(
                    icon = Icons.Rounded.Download,
                    contentDescription = "Free download",
                    onClick = { onOpenDownload(track.releaseId, track.trackIndex) }
                )
            }
        }

        // Scrollable Interactive Lyrics Card (tap 1-6 lines to share lyric card)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(14.dp))
        ) {
            when {
                localLyricsLoading -> {
                    Text(
                        text = "Reading embedded lyrics...",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                displayedLyrics.isNotEmpty() -> {
                    val scrollState = rememberScrollState()
                    LaunchedEffect(track.key) { scrollState.scrollTo(0) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = 14.dp,
                                bottom = if (selectedIndices.isNotEmpty()) 68.dp else 16.dp
                            )
                    ) {
                        Text(
                            text = "Tap 1–6 lines to create a shareable lyric card",
                            color = RnBStarColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        displayedLyrics.forEachIndexed { idx, line ->
                            val isSelected = selectedIndices.contains(idx)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (isSelected) RnBStarColors.Accent.copy(alpha = 0.16f)
                                        else RnBStarColors.Surface
                                    )
                                    .clickable {
                                        selectedIndices = if (isSelected) {
                                            selectedIndices - idx
                                        } else if (selectedIndices.size < 6) {
                                            (selectedIndices + idx).sorted()
                                        } else {
                                            onToast("Select up to 6 lines for a lyric card.")
                                            selectedIndices
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(RnBStarColors.Accent)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                } else {
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Text(
                                    text = line,
                                    color = RnBStarColors.TextPrimary,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }

                    if (selectedIndices.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RnBStarColors.Surface2)
                                .border(1.dp, RnBStarColors.Accent, RoundedCornerShape(9.dp))
                                .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)
                        ) {
                            Text(
                                text = "${selectedIndices.size} line${if (selectedIndices.size == 1) "" else "s"} selected",
                                color = RnBStarColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                style = TextStyle(fontSize = 12.sp).tabular()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(RnBStarColors.Surface)
                                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(7.dp))
                                        .clickable { selectedIndices = emptyList() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Clear",
                                        color = RnBStarColors.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(RnBStarColors.Accent)
                                        .clickable {
                                            onShareLyricCard(
                                                track.title,
                                                track.artistName,
                                                displayedLyrics,
                                                selectedIndices
                                            )
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Share Card",
                                        color = RnBStarColors.AccentInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = RnBStarColors.TextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No tagged lyrics found",
                            color = RnBStarColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Embedded lyrics appear here automatically when available.",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Track Title & Artist
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = track.title,
                color = RnBStarColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artistName,
                color = RnBStarColors.TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Scrubber
        Slider(
            value = sliderFraction,
            onValueChange = {
                isDragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                onSeek((dragFraction * durationMs).toLong())
                isDragging = false
            },
            colors = SliderDefaults.colors(
                thumbColor = RnBStarColors.TextPrimary,
                activeTrackColor = RnBStarColors.Accent,
                inactiveTrackColor = RnBStarColors.Surface2
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = RnBStarDomain.formatDurationMs(
                    if (isDragging) (dragFraction * durationMs).toLong() else playback.positionMs
                ),
                color = RnBStarColors.TextMuted,
                fontSize = 11.sp,
                style = TextStyle(fontSize = 11.sp).tabular()
            )
            Text(
                text = RnBStarDomain.formatDurationMs(playback.durationMs),
                color = RnBStarColors.TextMuted,
                fontSize = 11.sp,
                style = TextStyle(fontSize = 11.sp).tabular()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Transport Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleShuffle)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Toggle shuffle",
                    tint = if (playback.shuffleEnabled) RnBStarColors.Accent else RnBStarColors.TextMuted,
                    modifier = Modifier.size(21.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface2)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onPrev)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = RnBStarColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RnBStarColors.TabActiveFill)
                    .border(1.5.dp, RnBStarColors.Accent, RoundedCornerShape(16.dp))
                    .clickable(onClick = onTogglePlay)
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                    tint = RnBStarColors.TextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface2)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onNext)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = RnBStarColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleRepeat)
            ) {
                val repeatIcon = if (playback.repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = "Cycle repeat mode",
                    tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) {
                        RnBStarColors.Accent
                    } else {
                        RnBStarColors.TextMuted
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
