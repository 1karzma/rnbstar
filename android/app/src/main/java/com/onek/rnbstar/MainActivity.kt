package com.onek.rnbstar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.media.RnBStarPlayerController
import com.onek.rnbstar.ui.components.DownloadFormatModal
import com.onek.rnbstar.ui.components.MiniPlayerBar
import com.onek.rnbstar.ui.components.QueueDialog
import com.onek.rnbstar.ui.components.RnBStarNavDrawer
import com.onek.rnbstar.ui.components.RnBStarToast
import com.onek.rnbstar.ui.components.RnBStarTopBar
import com.onek.rnbstar.ui.screens.ArtistsScreen
import com.onek.rnbstar.ui.screens.CatalogScreen
import com.onek.rnbstar.ui.screens.DownloadsScreen
import com.onek.rnbstar.ui.screens.MusicHomeScreen
import com.onek.rnbstar.ui.screens.NowPlayingOverlay
import com.onek.rnbstar.ui.screens.ReleaseDetailScreen
import com.onek.rnbstar.ui.screens.SavedScreen
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.RnBStarTheme
import com.onek.rnbstar.viewmodel.RnBStarViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: RnBStarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            RnBStarTheme {
                val state by viewModel.state.collectAsState()
                val playback by RnBStarPlayerController.state.collectAsState()

                LaunchedEffect(playback.errorMessage) {
                    val err = playback.errorMessage
                    if (!err.isNullOrBlank()) {
                        viewModel.showToast(err)
                        RnBStarPlayerController.clearError()
                    }
                }

                val hasBackTarget = state.downloadTarget != null ||
                    state.queueOpen ||
                    state.nowPlayingOpen ||
                    state.drawerOpen ||
                    state.searchOpen ||
                    state.activeView != RnBView.DISCOVER

                BackHandler(enabled = hasBackTarget) {
                    viewModel.handleSystemBack()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(RnBStarColors.Bg)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (playback.currentTrack == null) {
                                    Modifier.navigationBarsPadding()
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        RnBStarTopBar(
                            isRefreshing = state.isRefreshing,
                            onHomeClick = viewModel::goHome,
                            onRefreshClick = viewModel::manualRefreshCatalog,
                            onMenuClick = { viewModel.setDrawerOpen(true) }
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            when (state.activeView) {
                                RnBView.DISCOVER -> MusicHomeScreen(
                                    state = state,
                                    playback = playback,
                                    onFilterChange = viewModel::setHomeFilter,
                                    onToggleSearch = viewModel::toggleSearch,
                                    onSearchChange = viewModel::setGlobalSearch,
                                    onClearArtistFilter = viewModel::clearArtistFilter,
                                    onResetFilters = viewModel::resetDiscoverFilters,
                                    onRetry = viewModel::manualRefreshCatalog,
                                    onPlayTrack = viewModel::playFlatTrack,
                                    onShufflePlay = viewModel::shufflePlay,
                                    onOpenRelease = viewModel::openReleaseDetail,
                                    onOpenDownload = { relId, trackIdx ->
                                        viewModel.openDownloadModal(relId, trackIdx)
                                    },
                                    onToggleSave = viewModel::toggleSaveRelease
                                )

                                RnBView.ARTISTS -> ArtistsScreen(
                                    state = state,
                                    onSearchChange = viewModel::setArtistSearch,
                                    onSelectArtist = viewModel::selectArtistFilter
                                )

                                RnBView.CATALOG -> CatalogScreen(
                                    state = state,
                                    onFilterChange = viewModel::setCatalogFilter,
                                    onToggleSearch = viewModel::toggleSearch,
                                    onSearchChange = viewModel::setGlobalSearch,
                                    onOpenRelease = viewModel::openReleaseDetail,
                                    onFilterArtist = viewModel::selectArtistFilter,
                                    onToggleSave = viewModel::toggleSaveRelease,
                                    onOpenDownload = { relId -> viewModel.openDownloadModal(relId) }
                                )

                                RnBView.SAVED -> SavedScreen(
                                    state = state,
                                    onFilterChange = viewModel::setSavedFilter,
                                    onToggleSearch = viewModel::toggleSearch,
                                    onSearchChange = viewModel::setGlobalSearch,
                                    onOpenRelease = viewModel::openReleaseDetail,
                                    onFilterArtist = viewModel::selectArtistFilter,
                                    onToggleSave = viewModel::toggleSaveRelease,
                                    onOpenDownload = { relId -> viewModel.openDownloadModal(relId) },
                                    onBackToMusic = { viewModel.navigateTo(RnBView.DISCOVER) }
                                )

                                RnBView.DOWNLOADS -> DownloadsScreen(
                                    state = state,
                                    onClearHistory = viewModel::clearDownloadHistory,
                                    onOpenRelease = viewModel::openReleaseDetail,
                                    onOpenDownload = { relId -> viewModel.openDownloadModal(relId) },
                                    onBrowseMusic = { viewModel.navigateTo(RnBView.DISCOVER) }
                                )

                                RnBView.DETAIL -> ReleaseDetailScreen(
                                    state = state,
                                    playback = playback,
                                    onBack = viewModel::navigateBackFromDetail,
                                    onFilterArtist = viewModel::selectArtistFilter,
                                    onPlayRelease = viewModel::playRelease,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onScrub = viewModel::scrubRelease,
                                    onToggleSave = viewModel::toggleSaveRelease,
                                    onOpenDownload = { relId, trackIdx ->
                                        viewModel.openDownloadModal(relId, trackIdx)
                                    },
                                    onBackToMusic = { viewModel.navigateTo(RnBView.DISCOVER) }
                                )
                            }
                        }

                        if (playback.currentTrack != null) {
                            MiniPlayerBar(
                                playback = playback,
                                onExpand = { viewModel.setNowPlayingOpen(true) },
                                onTogglePlay = viewModel::togglePlayPause,
                                onNext = viewModel::nextTrack
                            )
                        }
                    }

                    // Slide-Out Navigation Drawer
                    if (state.drawerOpen) {
                        RnBStarNavDrawer(
                            activeView = state.activeView,
                            savedCount = state.getSavedValidCount(),
                            downloadsCount = state.downloadHistory.size,
                            onNavigate = viewModel::navigateTo,
                            onHomeReset = viewModel::goHome,
                            onRefresh = viewModel::manualRefreshCatalog,
                            onDismiss = { viewModel.setDrawerOpen(false) }
                        )
                    }

                    // Full-Screen Now Playing Lyrics Overlay
                    if (state.nowPlayingOpen && playback.currentTrack != null) {
                        NowPlayingOverlay(
                            playback = playback,
                            onDismiss = { viewModel.setNowPlayingOpen(false) },
                            onShowQueue = { viewModel.setQueueOpen(true) },
                            onOpenDownload = { relId, trackIdx ->
                                viewModel.openDownloadModal(relId, trackIdx)
                            },
                            onTogglePlay = viewModel::togglePlayPause,
                            onNext = viewModel::nextTrack,
                            onPrev = viewModel::previousTrack,
                            onSeek = viewModel::seekTo,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeat
                        )
                    }

                    // Up Next Queue Dialog
                    if (state.queueOpen) {
                        QueueDialog(
                            playback = playback,
                            onPlayIndex = { idx ->
                                playback.queue.getOrNull(idx)?.let { track ->
                                    viewModel.playFlatTrack(track, playback.queue)
                                }
                            },
                            onDismiss = { viewModel.setQueueOpen(false) }
                        )
                    }

                    // Free Download Format Modal
                    val dlTarget = state.downloadTarget
                    val dlRelease = state.getRelease(dlTarget?.releaseId)
                    if (dlTarget != null && dlRelease != null) {
                        val activeTrackIdx = dlTarget.trackIndex
                            ?: if (playback.currentTrack?.releaseId == dlRelease.id) {
                                playback.currentTrack?.trackIndex ?: 0
                            } else 0
                        val dlTrack = dlRelease.tracks.getOrNull(activeTrackIdx)
                            ?: dlRelease.tracks.firstOrNull()
                        DownloadFormatModal(
                            release = dlRelease,
                            artist = state.getArtist(dlRelease.artistId),
                            track = dlTrack,
                            onSelectFormat = viewModel::triggerDownload,
                            onDismiss = viewModel::closeDownloadModal
                        )
                    }

                    // Floating Toast
                    val toast = state.toastMessage
                    if (!toast.isNullOrBlank()) {
                        RnBStarToast(
                            message = toast,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (playback.currentTrack != null) 88.dp else 24.dp)
                                .padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}
