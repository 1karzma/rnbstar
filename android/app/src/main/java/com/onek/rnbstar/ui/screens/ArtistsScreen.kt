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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.ui.components.ArtistAvatarBox
import com.onek.rnbstar.ui.components.InlineSearchBar
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun ArtistsScreen(
    state: RnBStarUiState,
    onSearchChange: (String) -> Unit,
    onSelectArtist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveQuery = state.artistSearch.ifBlank { state.globalSearch }
    val filtered = remember(state.artists, effectiveQuery) {
        RnBStarDomain.filterArtists(state.artists, effectiveQuery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RnBStarColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Artists",
                color = RnBStarColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            InlineSearchBar(
                query = state.artistSearch,
                placeholder = "Search artists...",
                onQueryChange = onSearchChange,
                showLeadingIcon = true
            )
        }

        if (filtered.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (effectiveQuery.isNotBlank()) "No artists found" else "No artists yet",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (effectiveQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try a different artist name, genre, or city.",
                            color = RnBStarColors.TextSecondary,
                            fontSize = 12.sp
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
                items(filtered, key = { it.id }) { artist ->
                    val count = state.getArtistReleaseCount(artist.id)
                    val releaseLabel = if (count == 1) "1 Release" else "$count Releases"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RnBStarColors.Surface)
                            .border(1.dp, RnBStarColors.Border, RoundedCornerShape(12.dp))
                            .clickable { onSelectArtist(artist.id) }
                            .padding(14.dp)
                    ) {
                        ArtistAvatarBox(artist = artist, size = 54.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                color = RnBStarColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (artist.location.isNotBlank()) {
                                    "${artist.genre} • ${artist.location}"
                                } else {
                                    artist.genre
                                },
                                color = RnBStarColors.TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(RnBStarColors.TabActiveFill)
                                    .border(1.dp, RnBStarColors.Border, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$releaseLabel • Free",
                                    color = RnBStarColors.Accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = TextStyle(fontSize = 10.sp).tabular()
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
