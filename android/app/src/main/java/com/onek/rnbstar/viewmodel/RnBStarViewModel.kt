package com.onek.rnbstar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onek.rnbstar.data.AudioFormat
import com.onek.rnbstar.data.DownloadHistoryEntry
import com.onek.rnbstar.data.FlatTrackItem
import com.onek.rnbstar.data.RnBArtist
import com.onek.rnbstar.data.RnBRelease
import com.onek.rnbstar.data.RnBStarApiClient
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarDownloadHelper
import com.onek.rnbstar.data.RnBStarStorage
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.data.TypeFilter
import com.onek.rnbstar.media.RnBStarPlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DownloadTarget(
    val releaseId: String,
    val trackIndex: Int? = null
)

data class RnBStarUiState(
    val activeView: RnBView = RnBView.DISCOVER,
    val previousView: RnBView = RnBView.DISCOVER,
    val selectedReleaseId: String? = null,
    val artists: List<RnBArtist> = emptyList(),
    val releases: List<RnBRelease> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val catalogError: String? = null,
    val homeFilter: TypeFilter = TypeFilter.ALL,
    val catalogFilter: TypeFilter = TypeFilter.ALL,
    val savedFilter: TypeFilter = TypeFilter.ALL,
    val selectedArtistFilter: String? = null,
    val searchOpen: Boolean = false,
    val globalSearch: String = "",
    val artistSearch: String = "",
    val savedIds: List<String> = emptyList(),
    val downloadHistory: List<DownloadHistoryEntry> = emptyList(),
    val drawerOpen: Boolean = false,
    val nowPlayingOpen: Boolean = false,
    val queueOpen: Boolean = false,
    val downloadTarget: DownloadTarget? = null,
    val toastMessage: String? = null
) {
    val allTracks: List<FlatTrackItem>
        get() = RnBStarDomain.flattenTracks(artists, releases)

    fun getArtist(id: String?): RnBArtist? =
        if (id.isNullOrBlank()) null else artists.firstOrNull { it.id == id }

    fun getRelease(id: String?): RnBRelease? =
        if (id.isNullOrBlank()) null else releases.firstOrNull { it.id == id }

    fun getArtistReleaseCount(artistId: String): Int =
        releases.count { it.artistId == artistId }

    fun getSavedValidCount(): Int =
        savedIds.count { id -> releases.any { it.id == id } }
}

class RnBStarViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = RnBStarStorage(application)
    private val appContext = application.applicationContext
    private var toastJob: Job? = null

    private val _state = MutableStateFlow(RnBStarUiState())
    val state: StateFlow<RnBStarUiState> = _state.asStateFlow()

    init {
        val cached = storage.loadCachedCatalog()
        val savedIds = storage.loadSavedIds()
        val downloads = storage.loadDownloadHistory()

        _state.update {
            it.copy(
                artists = cached?.artists.orEmpty(),
                releases = cached?.releases.orEmpty(),
                savedIds = savedIds,
                downloadHistory = downloads,
                isLoading = cached == null
            )
        }

        refreshCatalog(silent = cached != null)
    }

    fun refreshCatalog(silent: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = !silent && it.releases.isEmpty() && it.artists.isEmpty(),
                    isRefreshing = true,
                    catalogError = null
                )
            }
            RnBStarApiClient.fetchCatalog()
                .onSuccess { (catalog, rawJson) ->
                    storage.saveCachedCatalog(rawJson)
                    _state.update {
                        it.copy(
                            artists = catalog.artists,
                            releases = catalog.releases,
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = null
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = err.message ?: "Unable to reach RnBStar catalog"
                        )
                    }
                }
        }
    }

    fun manualRefreshCatalog() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, catalogError = null) }
            RnBStarApiClient.fetchCatalog()
                .onSuccess { (catalog, rawJson) ->
                    storage.saveCachedCatalog(rawJson)
                    _state.update {
                        it.copy(
                            artists = catalog.artists,
                            releases = catalog.releases,
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = null
                        )
                    }
                    showToast("Catalog updated")
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = err.message ?: "Unable to reach RnBStar catalog"
                        )
                    }
                    showToast("Couldn't refresh catalog")
                }
        }
    }

    fun navigateTo(view: RnBView) {
        _state.update {
            it.copy(
                activeView = view,
                selectedReleaseId = if (view == RnBView.DETAIL) it.selectedReleaseId else null,
                drawerOpen = false,
                searchOpen = if (it.globalSearch.isBlank()) false else it.searchOpen
            )
        }
    }

    fun goHome() {
        _state.update {
            it.copy(
                activeView = RnBView.DISCOVER,
                selectedReleaseId = null,
                selectedArtistFilter = null,
                drawerOpen = false,
                searchOpen = if (it.globalSearch.isBlank()) false else it.searchOpen
            )
        }
    }

    fun openReleaseDetail(releaseId: String) {
        _state.update {
            it.copy(
                previousView = if (it.activeView != RnBView.DETAIL) it.activeView else it.previousView,
                selectedReleaseId = releaseId,
                activeView = RnBView.DETAIL,
                drawerOpen = false
            )
        }
    }

    fun navigateBackFromDetail() {
        _state.update {
            it.copy(
                activeView = it.previousView.takeIf { prev -> prev != RnBView.DETAIL } ?: RnBView.DISCOVER,
                selectedReleaseId = null
            )
        }
    }

    fun selectArtistFilter(artistId: String) {
        _state.update {
            it.copy(
                selectedArtistFilter = artistId,
                activeView = RnBView.DISCOVER,
                selectedReleaseId = null,
                drawerOpen = false
            )
        }
    }

    fun clearArtistFilter() {
        _state.update { it.copy(selectedArtistFilter = null) }
    }

    fun resetDiscoverFilters() {
        _state.update {
            it.copy(
                homeFilter = TypeFilter.ALL,
                selectedArtistFilter = null,
                globalSearch = "",
                searchOpen = false
            )
        }
    }

    fun setHomeFilter(filter: TypeFilter) {
        _state.update { it.copy(homeFilter = filter) }
    }

    fun setCatalogFilter(filter: TypeFilter) {
        _state.update { it.copy(catalogFilter = filter) }
    }

    fun setSavedFilter(filter: TypeFilter) {
        _state.update { it.copy(savedFilter = filter) }
    }

    fun toggleSearch() {
        _state.update {
            val nextOpen = !it.searchOpen
            it.copy(
                searchOpen = nextOpen,
                globalSearch = if (!nextOpen) "" else it.globalSearch
            )
        }
    }

    fun setGlobalSearch(query: String) {
        _state.update { it.copy(globalSearch = query) }
    }

    fun setArtistSearch(query: String) {
        _state.update { it.copy(artistSearch = query) }
    }

    fun toggleSaveRelease(releaseId: String) {
        val release = _state.value.getRelease(releaseId) ?: return
        val current = _state.value.savedIds.toMutableList()
        val msg = if (current.contains(releaseId)) {
            current.remove(releaseId)
            "Removed \"${release.title}\" from Saved Releases"
        } else {
            current.add(0, releaseId)
            "Saved \"${release.title}\""
        }
        storage.saveSavedIds(current)
        _state.update { it.copy(savedIds = current) }
        showToast(msg)
    }

    fun openDownloadModal(releaseId: String, trackIndex: Int? = null) {
        if (_state.value.getRelease(releaseId) == null) return
        _state.update { it.copy(downloadTarget = DownloadTarget(releaseId, trackIndex)) }
    }

    fun closeDownloadModal() {
        _state.update { it.copy(downloadTarget = null) }
    }

    fun triggerDownload(format: AudioFormat) {
        val target = _state.value.downloadTarget ?: return
        val release = _state.value.getRelease(target.releaseId)
        if (release == null) {
            closeDownloadModal()
            return
        }
        val playback = RnBStarPlayerController.state.value
        val activeTrackIndex = target.trackIndex
            ?: if (playback.currentTrack?.releaseId == release.id) playback.currentTrack.trackIndex else 0
        val track = release.tracks.getOrNull(activeTrackIndex) ?: release.tracks.firstOrNull()
        val artistName = _state.value.getArtist(release.artistId)?.name.orEmpty()
        val downloadUrl = RnBStarDomain.resolveDownloadUrl(release, track, format)

        if (downloadUrl.isBlank()) {
            closeDownloadModal()
            showToast("No downloadable audio file attached yet")
            return
        }

        val titleForFile = if (release.type == "Album" && track != null && target.trackIndex != null) {
            track.title
        } else {
            release.title
        }

        val result = RnBStarDownloadHelper.enqueueDownload(
            context = appContext,
            url = downloadUrl,
            artistName = artistName,
            title = titleForFile,
            format = format
        )

        result.onSuccess { dmId ->
            val stamp = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            val entry = DownloadHistoryEntry(
                id = "${System.currentTimeMillis()}",
                releaseId = release.id,
                title = titleForFile,
                artistName = artistName,
                format = format.label,
                downloadedAt = "Today, $stamp",
                downloadManagerId = dmId,
                audioUrl = downloadUrl
            )
            val updated = (listOf(entry) + _state.value.downloadHistory).take(50)
            storage.saveDownloadHistory(updated)
            _state.update {
                it.copy(
                    downloadHistory = updated,
                    downloadTarget = null
                )
            }
            showToast("Downloading $titleForFile (${format.label})")
        }.onFailure { err ->
            _state.update { it.copy(downloadTarget = null) }
            showToast(err.message ?: "Failed to start download")
        }
    }

    fun clearDownloadHistory() {
        storage.saveDownloadHistory(emptyList())
        _state.update { it.copy(downloadHistory = emptyList()) }
        showToast("Download history cleared")
    }

    fun playFlatTrack(track: FlatTrackItem, queue: List<FlatTrackItem>) {
        val started = RnBStarPlayerController.playTrack(appContext, track, queue)
        if (!started) {
            showToast("Audio stream not yet available for this track")
        }
    }

    fun playRelease(releaseId: String, trackIndex: Int = 0) {
        val all = _state.value.allTracks
        val releaseTracks = all.filter { it.releaseId == releaseId }
        val target = releaseTracks.firstOrNull { it.trackIndex == trackIndex }
            ?: releaseTracks.firstOrNull()
        if (target == null) {
            showToast("No playable tracks in this release")
            return
        }
        val started = RnBStarPlayerController.playTrack(appContext, target, all)
        if (!started) {
            showToast("Audio stream not yet available for this track")
        }
    }

    fun shufflePlay(tracks: List<FlatTrackItem>) {
        val playable = tracks.filter { it.audioUrl.isNotBlank() }
        if (playable.isEmpty()) {
            showToast("No playable tracks available to shuffle")
            return
        }
        val shuffled = playable.shuffled()
        RnBStarPlayerController.setShuffleEnabled(appContext, true)
        RnBStarPlayerController.playTrack(appContext, shuffled.first(), shuffled)
    }

    fun scrubRelease(releaseId: String, ratio: Float) {
        val playback = RnBStarPlayerController.state.value
        if (playback.currentTrack?.releaseId != releaseId) {
            playRelease(releaseId, 0)
        }
        RnBStarPlayerController.seekToRatio(appContext, ratio)
    }

    fun togglePlayPause() = RnBStarPlayerController.togglePlayPause(appContext)
    fun nextTrack() = RnBStarPlayerController.next(appContext)
    fun previousTrack() = RnBStarPlayerController.previous(appContext)
    fun seekTo(ms: Long) = RnBStarPlayerController.seekTo(ms)
    fun toggleShuffle() = RnBStarPlayerController.toggleShuffle(appContext)
    fun cycleRepeat() = RnBStarPlayerController.cycleRepeat(appContext)

    fun setDrawerOpen(open: Boolean) {
        _state.update { it.copy(drawerOpen = open) }
    }

    fun setNowPlayingOpen(open: Boolean) {
        _state.update { it.copy(nowPlayingOpen = open) }
    }

    fun setQueueOpen(open: Boolean) {
        _state.update { it.copy(queueOpen = open) }
    }

    fun handleSystemBack(): Boolean {
        val cur = _state.value
        return when {
            cur.downloadTarget != null -> {
                closeDownloadModal()
                true
            }
            cur.queueOpen -> {
                setQueueOpen(false)
                true
            }
            cur.nowPlayingOpen -> {
                setNowPlayingOpen(false)
                true
            }
            cur.drawerOpen -> {
                setDrawerOpen(false)
                true
            }
            cur.searchOpen -> {
                _state.update { it.copy(searchOpen = false, globalSearch = "") }
                true
            }
            cur.activeView == RnBView.DETAIL -> {
                navigateBackFromDetail()
                true
            }
            cur.activeView != RnBView.DISCOVER -> {
                navigateTo(RnBView.DISCOVER)
                true
            }
            else -> false
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2400L)
            _state.update { it.copy(toastMessage = null) }
        }
    }
}
