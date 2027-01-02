package com.onek.rnbstar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onek.rnbstar.data.RnBStarStorage
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.media.RnBStarPlayerController
import com.onek.rnbstar.ui.components.LyricCardShareDialog
import com.onek.rnbstar.ui.components.MiniPlayerBar
import com.onek.rnbstar.ui.components.QueueDialog
import com.onek.rnbstar.ui.components.RnBStarNavDrawer
import com.onek.rnbstar.ui.components.RnBStarToast
import com.onek.rnbstar.ui.components.RnBStarTopBar
import com.onek.rnbstar.ui.components.SignInDialog
import com.onek.rnbstar.ui.components.UpdateDialog
import com.onek.rnbstar.ui.screens.ContactScreen
import com.onek.rnbstar.ui.screens.DownloadsScreen
import com.onek.rnbstar.ui.screens.MusicHomeScreen
import com.onek.rnbstar.ui.screens.NowPlayingOverlay
import com.onek.rnbstar.ui.screens.PlaylistsScreen
import com.onek.rnbstar.ui.screens.ReleaseDetailScreen
import com.onek.rnbstar.ui.theme.RnBStarColors
import com.onek.rnbstar.ui.theme.RnBStarTheme
import com.onek.rnbstar.update.PortalAppUpdater
import com.onek.rnbstar.viewmodel.RnBStarViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: RnBStarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        PortalAppUpdater.checkForUpdateOnce(this)

        setContent {
            RnBStarTheme {
                val state by viewModel.state.collectAsState()
                val updateState by PortalAppUpdater.state.collectAsState()
                val playback by RnBStarPlayerController.state.collectAsState()
                val storage = remember { RnBStarStorage(this@MainActivity) }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        viewModel.setDailyNotificationsEnabled(true)
                    }
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        state.dailyNotificationsEnabled &&
                        !storage.hasAskedNotificationPermission() &&
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        storage.markAskedNotificationPermission()
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                LaunchedEffect(playback.errorMessage) {
                    val err = playback.errorMessage
                    if (!err.isNullOrBlank()) {
                        viewModel.showToast(err)
                        RnBStarPlayerController.clearError()
                    }
                }

                val hasBackTarget = state.lyricShareRequest != null ||
                    state.authModalOpen ||
                    state.queueOpen ||
                    state.nowPlayingOpen ||
                    state.drawerOpen ||
                    state.globalSearch.isNotBlank() ||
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
                                    onFilterChange = viewModel::setMusicFilter,
                                    onToggleSearch = viewModel::toggleSearch,
                                    onSearchChange = viewModel::setGlobalSearch,
                                    onResetFilters = viewModel::resetDiscoverFilters,
                                    onRetry = viewModel::manualRefreshCatalog,
                                    onPermissionResult = viewModel::onAudioPermissionResult,
                                    onPlayTrack = viewModel::playFlatTrack,
                                    onShufflePlay = viewModel::shufflePlay,
                                    onOpenRelease = viewModel::openReleaseDetail,
                                    onOpenDownload = { relId, trackIdx ->
                                        viewModel.downloadRelease(relId, trackIdx)
                                    },
                                    onPollVote = viewModel::voteOnPoll,
                                    onPlayPollWinner = { relId ->
                                        viewModel.playRelease(relId, 0)
                                        viewModel.openReleaseDetail(relId)
                                    }
                                )

                                RnBView.PLAYLISTS -> PlaylistsScreen(
                                    state = state,
                                    playback = playback,
                                    onSelectPlaylist = viewModel::selectPlaylist,
                                    onPlayTrack = viewModel::playFlatTrack,
                                    onShufflePlay = viewModel::shufflePlay,
                                    onBrowseMusic = { viewModel.navigateTo(RnBView.DISCOVER) }
                                )

                                RnBView.DOWNLOADS -> DownloadsScreen(
                                    state = state,
                                    onClearHistory = viewModel::clearDownloadHistory,
                                    onPlayEntry = viewModel::playDownloadedEntry,
                                    onOpenDownload = { relId -> viewModel.downloadRelease(relId) },
                                    onBrowseMusic = { viewModel.navigateTo(RnBView.DISCOVER) }
                                )

                                RnBView.CONTACT -> ContactScreen(
                                    state = state,
                                    onOpenAuth = { viewModel.setAuthModalOpen(true) },
                                    onSubmit = viewModel::submitContactMessage,
                                    onClearSent = viewModel::clearContactSent
                                )

                                RnBView.DETAIL -> ReleaseDetailScreen(
                                    state = state,
                                    playback = playback,
                                    onBack = viewModel::navigateBackFromDetail,
                                    onPlayRelease = viewModel::playRelease,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onScrub = viewModel::scrubRelease,
                                    onOpenDownload = { relId, trackIdx ->
                                        viewModel.downloadRelease(relId, trackIdx)
                                    },
                                    onShareLyricCard = { title, artist, lines ->
                                        viewModel.openLyricShare(title, artist, lines)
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
                            playlistsCount = state.playlists.size,
                            downloadsCount = state.downloadHistory.size,
                            userHandle = state.userHandle,
                            dailyNotificationsEnabled = state.dailyNotificationsEnabled,
                            onToggleDailyNotifications = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    storage.markAskedNotificationPermission()
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setDailyNotificationsEnabled(enable)
                                }
                            },
                            onOpenAuth = { viewModel.setAuthModalOpen(true) },
                            onSignOut = viewModel::signOut,
                            onNavigate = viewModel::navigateTo,
                            onHomeReset = viewModel::goHome,
                            onRefresh = viewModel::manualRefreshCatalog,
                            onDismiss = { viewModel.setDrawerOpen(false) }
                        )
                    }

                    // Sign In Dialog
                    if (state.authModalOpen) {
                        SignInDialog(
                            onConfirmHandle = viewModel::signInWithHandle,
                            onInvalidSpace = { viewModel.showToast("Usernames cannot contain spaces.") },
                            onDismiss = { viewModel.setAuthModalOpen(false) }
                        )
                    }

                    // Full-Screen Now Playing Lyrics Overlay
                    if (state.nowPlayingOpen && playback.currentTrack != null) {
                        NowPlayingOverlay(
                            playback = playback,
                            onDismiss = { viewModel.setNowPlayingOpen(false) },
                            onShowQueue = { viewModel.setQueueOpen(true) },
                            onOpenDownload = { relId, trackIdx ->
                                viewModel.downloadRelease(relId, trackIdx)
                            },
                            onShareLyricCard = { title, artist, lines, preselected ->
                                viewModel.openLyricShare(title, artist, lines, preselected)
                            },
                            onTogglePlay = viewModel::togglePlayPause,
                            onNext = viewModel::nextTrack,
                            onPrev = viewModel::previousTrack,
                            onSeek = viewModel::seekTo,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeat,
                            onToast = viewModel::showToast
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

                    // Shareable Lyric Card Dialog (9:16 1K Theme with bottom-left "RnBStar." logo box)
                    val shareReq = state.lyricShareRequest
                    if (shareReq != null) {
                        LyricCardShareDialog(
                            request = shareReq,
                            onToast = viewModel::showToast,
                            onDismiss = viewModel::dismissLyricShare
                        )
                    }

                    if (updateState.availableUpdate != null && !updateState.dismissed) {
                        UpdateDialog(
                            state = updateState,
                            onUpdateNow = { PortalAppUpdater.downloadAndInstall(this@MainActivity) },
                            onDismiss = PortalAppUpdater::dismissForSession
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
