package com.onek.rnbstar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.ui.components.AsyncArtworkBox
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun DownloadsScreen(
    state: RnBStarUiState,
    onClearHistory: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onOpenDownload: (String) -> Unit,
    onBrowseMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = state.downloadHistory

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Download History",
                color = RnBStarColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (items.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(RnBStarColors.Surface2)
                        .border(1.dp, RnBStarColors.Border, RoundedCornerShape(7.dp))
                        .clickable(onClick = onClearHistory)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Clear",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No downloads yet",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Every release on RnBStar is 100% free in FLAC, WAV, or MP3.",
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(RnBStarColors.Accent)
                            .clickable(onClick = onBrowseMusic)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Browse Music",
                            color = RnBStarColors.AccentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { entry ->
                    val release = state.getRelease(entry.releaseId)
                    val artist = release?.let { state.getArtist(it.artistId) }
                    val title = release?.title ?: entry.title
                    val artistName = artist?.name ?: entry.artistName
                    val lyrics = release?.let { RnBStarDomain.extractCleanLyricsLines(it) }.orEmpty()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RnBStarColors.Surface)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        AsyncArtworkBox(
                            coverUrl = release?.coverUrl.orEmpty(),
                            lyricsLines = lyrics,
                            contentDescription = title,
                            compact = true,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = release != null) {
                                    release?.let { onOpenRelease(it.id) }
                                }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = release != null) {
                                    release?.let { onOpenRelease(it.id) }
                                }
                        ) {
                            Text(
                                text = title,
                                color = RnBStarColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(RnBStarColors.TabActiveFill)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = entry.format,
                                        color = RnBStarColors.Accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (artistName.isNotBlank()) {
                                        "$artistName • ${entry.downloadedAt}"
                                    } else {
                                        entry.downloadedAt
                                    },
                                    color = RnBStarColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontSize = 11.sp).tabular()
                                )
                            }
                        }
                        if (release != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(RnBStarColors.Surface2)
                                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(7.dp))
                                    .clickable { onOpenDownload(release.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Again ↓",
                                    color = RnBStarColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}
