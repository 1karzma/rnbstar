package com.onek.rnbstar.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.FlatTrackItem
import com.onek.rnbstar.data.LocalAudioRepository
import com.onek.rnbstar.data.MusicSourceFilter
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.media.RnBPlaybackState
import com.onek.rnbstar.ui.components.FilterPillChip
import com.onek.rnbstar.ui.components.InlineSearchBar
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun MusicHomeScreen(
    state: RnBStarUiState,
    playback: RnBPlaybackState,
    onFilterChange: (MusicSourceFilter) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    onPermissionResult: (Boolean) -> Unit,
    onPlayTrack: (FlatTrackItem, List<FlatTrackItem>) -> Unit,
    onShufflePlay: (List<FlatTrackItem>) -> Unit,
    onOpenRelease: (String) -> Unit,
    onOpenDownload: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var trackForActions by remember { mutableStateOf<FlatTrackItem?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult(granted)
    }

    val onlineTracks = remember(state.artists, state.releases) { state.onlineTracks }
    val localTracks = state.localTracks
    val allTracks = remember(onlineTracks, localTracks) { onlineTracks + localTracks }

    val filteredTracks = remember(allTracks, state.musicFilter, state.globalSearch) {
        RnBStarDomain.filterTracks(
            tracks = allTracks,
            sourceFilter = state.musicFilter,
            query = state.globalSearch
        )
    }
    val searchActive = state.searchOpen || state.globalSearch.isNotBlank()
    val hasActiveFilter = state.musicFilter != MusicSourceFilter.ALL || state.globalSearch.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
    ) {
        // Filter Chips + Shuffle Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterPillChip(
                    label = "All (${allTracks.size})",
                    selected = state.musicFilter == MusicSourceFilter.ALL,
                    onClick = { onFilterChange(MusicSourceFilter.ALL) }
                )
                FilterPillChip(
                    label = "RnBStar (${onlineTracks.size})",
                    selected = state.musicFilter == MusicSourceFilter.RNBSTAR,
                    onClick = { onFilterChange(MusicSourceFilter.RNBSTAR) }
                )
                FilterPillChip(
                    label = "Local (${localTracks.size})",
                    selected = state.musicFilter == MusicSourceFilter.LOCAL,
                    onClick = { onFilterChange(MusicSourceFilter.LOCAL) }
                )
                FilterPillChip(
                    label = "Search",
                    leadingIcon = Icons.Rounded.Search,
                    selected = searchActive,
                    onClick = onToggleSearch
                )
            }

            if (filteredTracks.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(8.dp))
                        .clickable { onShufflePlay(filteredTracks) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle play",
                        tint = RnBStarColors.TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (state.searchOpen) {
            InlineSearchBar(
                query = state.globalSearch,
                placeholder = "Filter songs, artists...",
                onQueryChange = onSearchChange,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
            )
        }

        // Local Music Storage Permission Banner
        if (!state.hasAudioPermission && state.musicFilter != MusicSourceFilter.RNBSTAR) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RnBStarColors.Surface)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local Music Storage",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Allow access to play songs stored on your phone.",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RnBStarColors.TabActiveFill)
                        .border(1.dp, RnBStarColors.Accent, RoundedCornerShape(8.dp))
                        .clickable {
                            permissionLauncher.launch(LocalAudioRepository.requiredAudioPermission())
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Allow",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        when {
            state.isLoading && allTracks.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = RnBStarColors.Accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading music...",
                            color = RnBStarColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Fetching catalog and scanning local songs.",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            filteredTracks.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RnBStarColors.Surface)
                                .border(1.dp, RnBStarColors.Border, RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = RnBStarColors.TextMuted,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                !state.catalogError.isNullOrBlank() && state.musicFilter == MusicSourceFilter.RNBSTAR && onlineTracks.isEmpty() -> "Could not load catalog"
                                hasActiveFilter && state.globalSearch.isNotBlank() -> "No matching tracks found"
                                state.musicFilter == MusicSourceFilter.LOCAL -> "No local music found"
                                else -> "No audio files found"
                            },
                            color = RnBStarColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                !state.catalogError.isNullOrBlank() && state.musicFilter == MusicSourceFilter.RNBSTAR && onlineTracks.isEmpty() -> state.catalogError
                                state.musicFilter == MusicSourceFilter.LOCAL && !state.hasAudioPermission -> "Tap Allow above to scan songs stored on your device."
                                state.musicFilter == MusicSourceFilter.LOCAL -> "Songs stored on your phone will appear here."
                                hasActiveFilter && state.globalSearch.isNotBlank() -> "Try clearing your search or switching filters."
                                else -> "RnBStar releases and local songs will appear here."
                            },
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!state.catalogError.isNullOrBlank() && state.musicFilter != MusicSourceFilter.LOCAL && onlineTracks.isEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(RnBStarColors.Accent)
                                    .clickable(onClick = onRetry)
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = RnBStarColors.AccentInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Retry",
                                    color = RnBStarColors.AccentInk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (hasActiveFilter) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RnBStarColors.Surface2)
                                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(8.dp))
                                    .clickable(onClick = onResetFilters)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Show All Music",
                                    color = RnBStarColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredTracks, key = { it.key }) { track ->
                        val isCurrent = playback.currentTrack?.key == track.key
                        AudioTrackRow(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && playback.isPlaying,
                            onClick = { onPlayTrack(track, filteredTracks) },
                            onMoreClick = { trackForActions = track },
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                trackForActions = track
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(10.dp)) }
                }
            }
        }
    }

    val target = trackForActions
    if (target != null) {
        AlertDialog(
            onDismissRequest = { trackForActions = null },
            containerColor = RnBStarColors.Surface,
            titleContentColor = RnBStarColors.TextPrimary,
            textContentColor = RnBStarColors.TextSecondary,
            title = {
                Column {
                    Text(
                        text = target.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = target.artistName,
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (target.isLocal) {
                        TrackActionSheetRow(
                            icon = Icons.Rounded.PlayArrow,
                            label = "Play",
                            onClick = {
                                trackForActions = null
                                onPlayTrack(target, filteredTracks)
                            }
                        )
                    } else {
                        TrackActionSheetRow(
                            icon = Icons.Rounded.Album,
                            label = "Open Release",
                            onClick = {
                                trackForActions = null
                                onOpenRelease(target.releaseId)
                            }
                        )
                        TrackActionSheetRow(
                            icon = Icons.Rounded.Download,
                            label = "Free Download",
                            onClick = {
                                trackForActions = null
                                onOpenDownload(target.releaseId, target.trackIndex)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackForActions = null }) {
                    Text("Close", color = RnBStarColors.TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudioTrackRow(
    track: FlatTrackItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RnBStarColors.Surface)
            .border(
                width = 1.dp,
                color = if (isCurrent) RnBStarColors.Accent else RnBStarColors.Border,
                shape = shape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isCurrent) RnBStarColors.TabActiveFill else RnBStarColors.Surface2)
                .border(
                    width = 1.dp,
                    color = if (isCurrent) RnBStarColors.Accent else RnBStarColors.Border,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (isCurrent) RnBStarColors.Accent else RnBStarColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = RnBStarColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artistName,
                color = RnBStarColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = RnBStarDomain.formatDurationSeconds(track.durationSec),
            color = RnBStarColors.TextMuted,
            fontSize = 11.sp,
            style = TextStyle(fontSize = 11.sp).tabular()
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .clickable(onClick = onMoreClick)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options",
                tint = RnBStarColors.TextMuted,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun TrackActionSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(RnBStarColors.Surface2)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RnBStarColors.Accent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = RnBStarColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
