package com.onek.rnbstar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.media.RnBPlaybackState
import com.onek.rnbstar.ui.components.AsyncArtworkBox
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun ReleaseDetailScreen(
    state: RnBStarUiState,
    playback: RnBPlaybackState,
    onBack: () -> Unit,
    onFilterArtist: (String) -> Unit,
    onPlayRelease: (String, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onScrub: (String, Float) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenDownload: (String, Int?) -> Unit,
    onBackToMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val release = state.getRelease(state.selectedReleaseId)
    if (release == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(RnBStarColors.Bg)
                .padding(16.dp)
        ) {
            BackBar(onBack = onBack)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Release not found",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "This release is no longer available.",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Accent)
                            .clickable(onClick = onBackToMusic)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Back to Music",
                            color = RnBStarColors.AccentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        return
    }

    val artist = state.getArtist(release.artistId)
    val isAlbum = release.type.equals("Album", ignoreCase = true)
    val isSaved = state.savedIds.contains(release.id)
    val isCurrentRel = playback.currentTrack?.releaseId == release.id
    val activeTrackIndex = if (isCurrentRel) {
        (playback.currentTrack?.trackIndex ?: 0).coerceIn(0, (release.tracks.size - 1).coerceAtLeast(0))
    } else 0
    val activeTrack = release.tracks.getOrNull(activeTrackIndex) ?: release.tracks.firstOrNull()
    val lyricsLines = remember(release, activeTrack) {
        RnBStarDomain.extractCleanLyricsLines(release, activeTrack)
    }

    val durationMs = if (isCurrentRel && playback.durationMs > 0L) {
        playback.durationMs
    } else {
        (activeTrack?.durationSec ?: 0) * 1000L
    }
    val positionMs = if (isCurrentRel) playback.positionMs else 0L
    val progressRatio = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val waveformHeights = remember(release.id, activeTrack?.id) {
        RnBStarDomain.buildWaveformHeights(release.id + (activeTrack?.id.orEmpty()), 48)
    }
    val playedBars = (progressRatio * waveformHeights.size).toInt()

    val metaLine = if (isAlbum) {
        "${release.genre} • ${release.tracks.size} Tracks • ${release.year}"
    } else {
        "${release.genre} • Single • ${RnBStarDomain.formatDurationSeconds(activeTrack?.durationSec ?: 0)}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        BackBar(onBack = onBack)
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isAlbum) 1f else 16f / 10f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(14.dp))
        ) {
            AsyncArtworkBox(
                coverUrl = release.coverUrl,
                lyricsLines = lyricsLines,
                contentDescription = "${release.title} cover art",
                detail = true,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(RnBStarColors.TabActiveFill)
                .border(1.dp, RnBStarColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = release.type,
                color = RnBStarColors.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = release.title,
            color = RnBStarColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        if (artist != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = artist.name,
                color = RnBStarColors.Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { onFilterArtist(artist.id) }
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = metaLine,
            color = RnBStarColors.TextSecondary,
            fontSize = 12.sp,
            style = TextStyle(fontSize = 12.sp).tabular()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive 48-Bar Waveform Scrubber Card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(RnBStarColors.Surface)
                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(RnBStarColors.Accent)
                    .clickable {
                        if (isCurrentRel) {
                            onTogglePlayPause()
                        } else {
                            onPlayRelease(release.id, 0)
                        }
                    }
            ) {
                Icon(
                    imageVector = if (isCurrentRel && playback.isPlaying) {
                        Icons.Rounded.Pause
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = if (isCurrentRel && playback.isPlaying) "Pause" else "Play",
                    tint = RnBStarColors.AccentInk,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .pointerInput(release.id) {
                            detectTapGestures { offset ->
                                val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onScrub(release.id, ratio)
                            }
                        }
                        .pointerInput(release.id) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onScrub(release.id, ratio)
                            }
                        }
                ) {
                    waveformHeights.forEachIndexed { idx, h ->
                        val isPlayed = idx < playedBars
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(h)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isPlayed) RnBStarColors.Accent else RnBStarColors.BorderStrong
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeTrack?.title ?: release.title,
                        color = RnBStarColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${RnBStarDomain.formatDurationMs(positionMs)} / ${RnBStarDomain.formatDurationMs(durationMs)}",
                        color = RnBStarColors.TextMuted,
                        fontSize = 11.sp,
                        style = TextStyle(fontSize = 11.sp).tabular()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Primary Accent Free Download Button (dark AccentInk contrast!) + Bookmark Square
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RnBStarColors.Accent)
                    .clickable {
                        onOpenDownload(release.id, if (isCurrentRel) activeTrackIndex else null)
                    }
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = "Free Download (FLAC / WAV / MP3)",
                    color = RnBStarColors.AccentInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = RnBStarColors.AccentInk,
                    modifier = Modifier.size(17.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSaved) RnBStarColors.TabActiveFill else RnBStarColors.Surface)
                    .border(
                        1.dp,
                        if (isSaved) RnBStarColors.Accent else RnBStarColors.Border,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onToggleSave(release.id) }
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save release",
                    tint = if (isSaved) RnBStarColors.Accent else RnBStarColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isAlbum) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
            ) {
                release.tracks.forEachIndexed { idx, track ->
                    val rowActive = isCurrentRel && activeTrackIndex == idx
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (rowActive) RnBStarColors.TabActiveFill.copy(alpha = 0.7f) else RnBStarColors.Surface)
                            .clickable { onPlayRelease(release.id, idx) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (rowActive && playback.isPlaying) {
                                "▶"
                            } else {
                                "%02d".format(idx + 1)
                            },
                            color = if (rowActive) RnBStarColors.Accent else RnBStarColors.TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontSize = 12.sp).tabular(),
                            modifier = Modifier.width(26.dp)
                        )
                        Text(
                            text = track.title,
                            color = if (rowActive) RnBStarColors.TextPrimary else RnBStarColors.TextPrimary.copy(alpha = 0.9f),
                            fontSize = 14.sp,
                            fontWeight = if (rowActive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = RnBStarDomain.formatDurationSeconds(track.durationSec),
                            color = RnBStarColors.TextMuted,
                            fontSize = 12.sp,
                            style = TextStyle(fontSize = 12.sp).tabular()
                        )
                    }
                    if (idx < release.tracks.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(RnBStarColors.Border)
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Lossless FLAC, WAV & 320kbps MP3 • 100% Free",
                color = RnBStarColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun BackBar(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onBack)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = RnBStarColors.TextPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Back",
            color = RnBStarColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
