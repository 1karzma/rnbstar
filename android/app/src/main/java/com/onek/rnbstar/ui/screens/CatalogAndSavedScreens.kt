package com.onek.rnbstar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.TypeFilter
import com.onek.rnbstar.ui.components.FilterPillChip
import com.onek.rnbstar.ui.components.InlineSearchBar
import com.onek.rnbstar.ui.components.ReleaseCard
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.tabular
import com.onek.rnbstar.viewmodel.RnBStarUiState

@Composable
fun CatalogScreen(
    state: RnBStarUiState,
    onFilterChange: (TypeFilter) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenRelease: (String) -> Unit,
    onFilterArtist: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenDownload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val list = remember(state.releases, state.artists, state.catalogFilter, state.globalSearch) {
        RnBStarDomain.filterReleases(state.releases, state.artists, state.catalogFilter, state.globalSearch)
    }
    val searchActive = state.searchOpen || state.globalSearch.isNotBlank()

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
                text = "Singles & Albums",
                color = RnBStarColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "All free releases • ${list.size} tracks & albums",
                color = RnBStarColors.TextSecondary,
                fontSize = 13.sp,
                style = TextStyle(fontSize = 13.sp).tabular()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                TypeFilter.entries.forEach { filter ->
                    FilterPillChip(
                        label = filter.label,
                        selected = state.catalogFilter == filter,
                        onClick = { onFilterChange(filter) }
                    )
                }
                FilterPillChip(
                    label = "Search",
                    leadingIcon = Icons.Rounded.Search,
                    selected = searchActive,
                    onClick = onToggleSearch
                )
            }
            if (state.searchOpen) {
                Spacer(modifier = Modifier.height(10.dp))
                InlineSearchBar(
                    query = state.globalSearch,
                    placeholder = "Search singles & albums...",
                    onQueryChange = onSearchChange
                )
            }
        }

        if (list.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.releases.isNotEmpty()) "No releases found" else "No releases yet",
                        color = RnBStarColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.releases.isNotEmpty()) {
                            "Try a different filter or clear your search."
                        } else {
                            "All free singles and albums will appear here once published."
                        },
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(list, key = { it.id }) { release ->
                    ReleaseCard(
                        release = release,
                        artist = state.getArtist(release.artistId),
                        isSaved = state.savedIds.contains(release.id),
                        onOpenRelease = { onOpenRelease(release.id) },
                        onFilterArtist = onFilterArtist,
                        onToggleSave = { onToggleSave(release.id) },
                        onOpenDownload = { onOpenDownload(release.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
fun SavedScreen(
    state: RnBStarUiState,
    onFilterChange: (TypeFilter) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenRelease: (String) -> Unit,
    onFilterArtist: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenDownload: (String) -> Unit,
    onBackToMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedBase = remember(state.releases, state.savedIds) {
        state.releases.filter { state.savedIds.contains(it.id) }
    }
    val list = remember(savedBase, state.artists, state.savedFilter, state.globalSearch) {
        RnBStarDomain.filterReleases(savedBase, state.artists, state.savedFilter, state.globalSearch)
    }
    val searchActive = state.searchOpen || state.globalSearch.isNotBlank()
    val hasFilter = state.savedFilter != TypeFilter.ALL || state.globalSearch.isNotBlank()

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
                text = "Saved Releases",
                color = RnBStarColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                TypeFilter.entries.forEach { filter ->
                    FilterPillChip(
                        label = filter.label,
                        selected = state.savedFilter == filter,
                        onClick = { onFilterChange(filter) }
                    )
                }
                FilterPillChip(
                    label = "Search",
                    leadingIcon = Icons.Rounded.Search,
                    selected = searchActive,
                    onClick = onToggleSearch
                )
            }
            if (state.searchOpen) {
                Spacer(modifier = Modifier.height(10.dp))
                InlineSearchBar(
                    query = state.globalSearch,
                    placeholder = "Search saved releases...",
                    onQueryChange = onSearchChange
                )
            }
        }

        if (list.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (savedBase.isNotEmpty() && hasFilter) {
                            "No matching saved releases"
                        } else {
                            "No saved releases yet"
                        },
                        color = RnBStarColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (savedBase.isNotEmpty() && hasFilter) {
                            "Try a different filter or clear your search."
                        } else {
                            "Tap the bookmark icon on any single or album to save it here."
                        },
                        color = RnBStarColors.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!(savedBase.isNotEmpty() && hasFilter)) {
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
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(list, key = { it.id }) { release ->
                    ReleaseCard(
                        release = release,
                        artist = state.getArtist(release.artistId),
                        isSaved = true,
                        onOpenRelease = { onOpenRelease(release.id) },
                        onFilterArtist = onFilterArtist,
                        onToggleSave = { onToggleSave(release.id) },
                        onOpenDownload = { onOpenDownload(release.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
