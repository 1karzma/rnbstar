package com.onek.rnbstar.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.onek.rnbstar.data.RnBHomeCard
import com.onek.rnbstar.data.RnBPoll
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarImageLoader
import com.onek.rnbstar.media.RnBPlaybackState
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
    onPollVote: (String) -> Unit,
    onPlayPollWinner: (String) -> Unit,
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

    val filteredTracks = remember(allTracks, state.globalSearch) {
        RnBStarDomain.filterTracks(
            tracks = allTracks,
            sourceFilter = MusicSourceFilter.ALL,
            query = state.globalSearch
        )
    }
    val hasSearch = state.globalSearch.isNotBlank()
    val nowIso = remember(state.homeCards, state.globalSearch) { java.time.Instant.now().toString() }
    val activeHomeCards = remember(state.homeCards, hasSearch, nowIso) {
        if (hasSearch) emptyList()
        else state.homeCards.filter { card ->
            card.status != "draft" && (card.expiresAt.isBlank() || card.expiresAt > nowIso)
        }
    }
    val pinnedCards = remember(activeHomeCards) { activeHomeCards.filter { it.pinned } }
    val regularCards = remember(activeHomeCards) { activeHomeCards.filterNot { it.pinned } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
    ) {
        // Full-width Search Bar + Shuffle Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            InlineSearchBar(
                query = state.globalSearch,
                placeholder = "Search songs, artists...",
                onQueryChange = onSearchChange,
                showLeadingIcon = true,
                modifier = Modifier.weight(1f)
            )

            if (filteredTracks.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
                        .clickable { onShufflePlay(filteredTracks) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle play",
                        tint = RnBStarColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Local Music Storage Permission Banner
        if (!state.hasAudioPermission) {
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

        val showPollCard = state.activePoll != null && !hasSearch

        when {
            state.isLoading && allTracks.isEmpty() -> {
                if (pinnedCards.isNotEmpty() || showPollCard || regularCards.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        pinnedCards.forEach { HomeSpotlightCard(card = it) }
                        if (showPollCard) {
                            MusicVideoVoteCard(
                                poll = state.activePoll!!,
                                isVoting = state.pollVoting,
                                hasWinnerRelease = state.activePoll.winnerReleaseId.isNotBlank() &&
                                    state.getRelease(state.activePoll.winnerReleaseId) != null,
                                onVote = onPollVote,
                                onPlayWinner = { onPlayPollWinner(state.activePoll.winnerReleaseId) }
                            )
                        }
                        regularCards.forEach { HomeSpotlightCard(card = it) }
                    }
                }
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
                if (pinnedCards.isNotEmpty() || showPollCard || regularCards.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        pinnedCards.forEach { HomeSpotlightCard(card = it) }
                        if (showPollCard) {
                            MusicVideoVoteCard(
                                poll = state.activePoll!!,
                                isVoting = state.pollVoting,
                                hasWinnerRelease = state.activePoll.winnerReleaseId.isNotBlank() &&
                                    state.getRelease(state.activePoll.winnerReleaseId) != null,
                                onVote = onPollVote,
                                onPlayWinner = { onPlayPollWinner(state.activePoll.winnerReleaseId) }
                            )
                        }
                        regularCards.forEach { HomeSpotlightCard(card = it) }
                    }
                }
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
                                !state.catalogError.isNullOrBlank() && onlineTracks.isEmpty() && !hasSearch -> "Could not load catalog"
                                hasSearch -> "No matching tracks found"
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
                                !state.catalogError.isNullOrBlank() && onlineTracks.isEmpty() && !hasSearch -> state.catalogError
                                hasSearch -> "Try a different song, artist, or clear your search."
                                else -> "RnBStar releases and local songs will appear here."
                            },
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!state.catalogError.isNullOrBlank() && onlineTracks.isEmpty() && !hasSearch) {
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
                        } else if (hasSearch) {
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
                                    text = "Clear Search",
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
                    items(pinnedCards, key = { "hc_pin_${it.id}" }) { card ->
                        HomeSpotlightCard(card = card)
                    }
                    if (showPollCard) {
                        item(key = "mv_vote_poll") {
                            MusicVideoVoteCard(
                                poll = state.activePoll!!,
                                isVoting = state.pollVoting,
                                hasWinnerRelease = state.activePoll.winnerReleaseId.isNotBlank() &&
                                    state.getRelease(state.activePoll.winnerReleaseId) != null,
                                onVote = onPollVote,
                                onPlayWinner = { onPlayPollWinner(state.activePoll.winnerReleaseId) },
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                    items(regularCards, key = { "hc_reg_${it.id}" }) { card ->
                        HomeSpotlightCard(card = card)
                    }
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

@Composable
private fun HomeSpotlightCard(
    card: RnBHomeCard,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val type = card.cardType.lowercase().let {
        if (it == "video" || it == "promo" || it == "announcement") it else "note"
    }
    val badgeText = card.badge.trim().ifBlank {
        when (type) {
            "video" -> "VIDEO"
            "promo" -> "PROMO"
            "announcement" -> "UPDATE"
            else -> "NOTE"
        }
    }
    val badgeColor = when (type) {
        "promo" -> RnBStarColors.Amber
        "announcement" -> RnBStarColors.Green
        else -> RnBStarColors.Accent
    }
    val expiryLabel = remember(card.expiresAt) {
        RnBStarDomain.formatPollTimeRemaining(card.expiresAt)?.takeIf { it != "Ended" }
    }
    val safeUrl = card.linkUrl.trim().takeIf {
        it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
    }
    val ytId = remember(safeUrl) { safeUrl?.let { RnBStarDomain.extractYouTubeVideoId(it) } ?: "" }
    var thumbBitmap by remember(ytId) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(ytId) {
        if (ytId.isNotBlank()) {
            thumbBitmap = RnBStarImageLoader.load("https://i.ytimg.com/vi/$ytId/hqdefault.jpg")
        }
    }

    val openLink: () -> Unit = {
        safeUrl?.let { url ->
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }
    val ctaLabel = card.linkLabel.trim().ifBlank {
        when {
            ytId.isNotBlank() -> "Watch on YouTube"
            type == "promo" -> "Learn More"
            else -> "Open Link"
        }
    }
    val isPrimaryCta = type == "video" || type == "promo"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText.uppercase(),
                    color = badgeColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (expiryLabel != null) {
                Text(
                    text = expiryLabel,
                    color = RnBStarColors.TextSecondary,
                    fontSize = 11.sp,
                    style = TextStyle(fontSize = 11.sp).tabular()
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = card.title,
            color = RnBStarColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 19.sp
        )

        if (card.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                if (type == "note") {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .heightIn(min = 16.dp)
                            .background(RnBStarColors.Accent)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = card.body,
                    color = RnBStarColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (ytId.isNotBlank() && safeUrl != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RnBStarColors.Bg)
                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(10.dp))
                    .clickable(onClick = openLink)
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(RnBStarColors.Bg.copy(alpha = 0.84f))
                        .border(1.5.dp, RnBStarColors.Accent, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video on YouTube",
                        tint = RnBStarColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        if (safeUrl != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isPrimaryCta) RnBStarColors.Accent else RnBStarColors.Surface2)
                    .border(
                        width = if (isPrimaryCta) 0.dp else 1.dp,
                        color = RnBStarColors.Border,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(onClick = openLink)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = ctaLabel,
                    color = if (isPrimaryCta) RnBStarColors.AccentInk else RnBStarColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = if (isPrimaryCta) FontWeight.Bold else FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = if (isPrimaryCta) RnBStarColors.AccentInk else RnBStarColors.TextPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun MusicVideoVoteCard(
    poll: RnBPoll,
    isVoting: Boolean,
    hasWinnerRelease: Boolean,
    onVote: (String) -> Unit,
    onPlayWinner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userVote = poll.userVote?.uppercase()?.takeIf { it == "A" || it == "B" }
    val timeLeft = RnBStarDomain.formatPollTimeRemaining(poll.endsAt)
    val isClosed = poll.status == "closed" || timeLeft == "Ended"
    val showResults = userVote != null || isClosed
    val total = poll.totalVotes.coerceAtLeast(0)
    val pctA = if (total > 0) ((poll.votesA * 100f) / total).toInt() else 0
    val pctB = if (total > 0) 100 - pctA else 0

    val badgeLabel = when {
        isClosed && poll.winnerOption.isNotBlank() -> "WINNER"
        isClosed -> "CLOSED"
        userVote != null -> "VOTED"
        else -> "OPEN"
    }
    val badgeColor = if (isClosed || userVote != null) RnBStarColors.Green else RnBStarColors.Accent
    val subtitle = when {
        userVote != null && !isClosed ->
            if (timeLeft != null) "Vote counted • $timeLeft — check back to see the winner"
            else "Vote counted • Check back when voting closes to see the winner"
        isClosed && poll.winnerOption == "A" -> "Winner: ${poll.optionA}"
        isClosed && poll.winnerOption == "B" -> "Winner: ${poll.optionB}"
        else -> poll.subtitle
    }
    val headerMeta = buildList {
        if (!isClosed && timeLeft != null) add(timeLeft)
        if (total > 0) add("$total vote${if (total == 1) "" else "s"}")
    }.joinToString(" • ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RnBStarColors.Surface)
            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "MUSIC VIDEO VOTE",
                color = RnBStarColors.Accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeLabel,
                    color = badgeColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (headerMeta.isNotEmpty()) {
                Text(
                    text = headerMeta,
                    color = RnBStarColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontSize = 11.sp).tabular()
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = poll.question,
            color = RnBStarColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = RnBStarColors.TextSecondary,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(9.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            VoteOptionButton(
                label = poll.optionA,
                selected = userVote == "A",
                winner = isClosed && poll.winnerOption == "A",
                showResults = showResults,
                pct = pctA,
                count = poll.votesA,
                enabled = !isClosed && userVote == null && !isVoting,
                onClick = { onVote("A") },
                modifier = Modifier.weight(1f)
            )
            VoteOptionButton(
                label = poll.optionB,
                selected = userVote == "B",
                winner = isClosed && poll.winnerOption == "B",
                showResults = showResults,
                pct = pctB,
                count = poll.votesB,
                enabled = !isClosed && userVote == null && !isVoting,
                onClick = { onVote("B") },
                modifier = Modifier.weight(1f)
            )
        }

        if (isClosed && hasWinnerRelease) {
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(RnBStarColors.Accent)
                    .clickable(onClick = onPlayWinner)
                    .padding(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = RnBStarColors.AccentInk,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Listen to Winner",
                    color = RnBStarColors.AccentInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun VoteOptionButton(
    label: String,
    selected: Boolean,
    winner: Boolean,
    showResults: Boolean,
    pct: Int,
    count: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        winner -> RnBStarColors.Green
        selected -> RnBStarColors.Accent
        else -> RnBStarColors.Border
    }
    val fillColor = when {
        winner -> RnBStarColors.Green.copy(alpha = 0.18f)
        else -> RnBStarColors.Accent.copy(alpha = 0.16f)
    }
    val pctColor = when {
        winner -> RnBStarColors.Green
        selected -> RnBStarColors.Accent
        else -> RnBStarColors.TextSecondary
    }

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(RnBStarColors.Bg)
            .border(1.dp, borderColor, RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        if (showResults && pct > 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                        .heightIn(min = 44.dp)
                        .background(fillColor)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (selected) "✓ $label" else label,
                color = RnBStarColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showResults) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$pct% ($count)",
                    color = pctColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontSize = 10.sp).tabular()
                )
            }
        }
    }
}
