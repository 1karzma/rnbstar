package com.onek.rnbstar.viewmodel

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onek.rnbstar.data.AudioFormat
import com.onek.rnbstar.data.DownloadHistoryEntry
import com.onek.rnbstar.data.FlatTrackItem
import com.onek.rnbstar.data.LocalAudioRepository
import com.onek.rnbstar.data.LyricShareRequest
import com.onek.rnbstar.data.MusicSourceFilter
import com.onek.rnbstar.data.RnBArtist
import com.onek.rnbstar.data.RnBHomeCard
import com.onek.rnbstar.data.RnBPlaylist
import com.onek.rnbstar.data.RnBPoll
import com.onek.rnbstar.data.RnBRelease
import com.onek.rnbstar.data.RnBStarApiClient
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarDownloadHelper
import com.onek.rnbstar.data.RnBStarStorage
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.data.TrackSource
import com.onek.rnbstar.media.RnBStarPlayerController
import com.onek.rnbstar.notifications.DailySongNotificationScheduler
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

data class RnBStarUiState(
    val activeView: RnBView = RnBView.DISCOVER,
    val previousView: RnBView = RnBView.DISCOVER,
    val selectedReleaseId: String? = null,
    val selectedPlaylistId: String? = null,
    val artists: List<RnBArtist> = emptyList(),
    val releases: List<RnBRelease> = emptyList(),
    val playlists: List<RnBPlaylist> = emptyList(),
    val activePoll: RnBPoll? = null,
    val homeCards: List<RnBHomeCard> = emptyList(),
    val pollVoting: Boolean = false,
    val pendingPollVoteOption: String? = null,
    val lyricShareRequest: LyricShareRequest? = null,
    val dailyNotificationsEnabled: Boolean = true,
    val localTracks: List<FlatTrackItem> = emptyList(),
    val hasAudioPermission: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val catalogError: String? = null,
    val musicFilter: MusicSourceFilter = MusicSourceFilter.ALL,
    val searchOpen: Boolean = false,
    val globalSearch: String = "",
    val downloadHistory: List<DownloadHistoryEntry> = emptyList(),
    val drawerOpen: Boolean = false,
    val nowPlayingOpen: Boolean = false,
    val queueOpen: Boolean = false,
    val userHandle: String? = null,
    val authModalOpen: Boolean = false,
    val contactSending: Boolean = false,
    val contactSent: Boolean = false,
    val toastMessage: String? = null
) {
    val onlineTracks: List<FlatTrackItem>
        get() = RnBStarDomain.flattenTracks(artists, releases)

    val allTracks: List<FlatTrackItem>
        get() = onlineTracks + localTracks

    fun getArtist(id: String?): RnBArtist? =
        if (id.isNullOrBlank()) null else artists.firstOrNull { it.id == id }

    fun getRelease(id: String?): RnBRelease? =
        if (id.isNullOrBlank()) null else releases.firstOrNull { it.id == id }
}

class RnBStarViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = RnBStarStorage(application)
    private val appContext = application.applicationContext
    private var toastJob: Job? = null

    private val _state = MutableStateFlow(RnBStarUiState())
    val state: StateFlow<RnBStarUiState> = _state.asStateFlow()

    init {
        val cached = storage.loadCachedCatalog()
        val downloads = storage.loadDownloadHistory()
        val savedHandle = storage.loadUserHandle()
        val dailyNotif = storage.loadDailyNotificationsEnabled()
        val hasPerm = LocalAudioRepository.hasAudioPermission(appContext)
        val mergedCachedPoll = mergeLocalVote(cached?.poll, savedHandle)

        _state.update {
            it.copy(
                artists = cached?.artists.orEmpty(),
                releases = cached?.releases.orEmpty(),
                playlists = cached?.playlists.orEmpty(),
                activePoll = mergedCachedPoll,
                homeCards = cached?.homeCards.orEmpty(),
                dailyNotificationsEnabled = dailyNotif,
                downloadHistory = downloads,
                userHandle = savedHandle,
                hasAudioPermission = hasPerm,
                isLoading = cached == null
            )
        }

        refreshLocalMusic()
        refreshCatalog(silent = cached != null)
    }

    private fun mergeLocalVote(poll: RnBPoll?, handle: String?): RnBPoll? {
        if (poll == null) return null
        if (!poll.userVote.isNullOrBlank()) return poll
        val h = handle?.trim().orEmpty()
        if (h.isEmpty()) return poll
        val local = storage.loadLocalPollVote(poll.id, h) ?: return poll
        return poll.copy(userVote = local)
    }

    fun onAudioPermissionResult(granted: Boolean) {
        val hasPerm = granted || LocalAudioRepository.hasAudioPermission(appContext)
        _state.update { it.copy(hasAudioPermission = hasPerm) }
        refreshLocalMusic()
    }

    fun refreshLocalMusic() {
        viewModelScope.launch {
            val hasPerm = LocalAudioRepository.hasAudioPermission(appContext)
            val local = LocalAudioRepository.loadLocalAudioTracks(appContext)
            _state.update {
                it.copy(
                    hasAudioPermission = hasPerm,
                    localTracks = local
                )
            }
        }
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
            RnBStarApiClient.fetchCatalog(_state.value.userHandle)
                .onSuccess { (catalog, rawJson) ->
                    storage.saveCachedCatalog(rawJson)
                    val mergedPoll = mergeLocalVote(catalog.poll, _state.value.userHandle)
                    _state.update {
                        it.copy(
                            artists = catalog.artists,
                            releases = catalog.releases,
                            playlists = catalog.playlists,
                            activePoll = mergedPoll,
                            homeCards = catalog.homeCards,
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
            val local = LocalAudioRepository.loadLocalAudioTracks(appContext)
            val hasPerm = LocalAudioRepository.hasAudioPermission(appContext)
            _state.update { it.copy(localTracks = local, hasAudioPermission = hasPerm) }

            RnBStarApiClient.fetchCatalog(_state.value.userHandle)
                .onSuccess { (catalog, rawJson) ->
                    storage.saveCachedCatalog(rawJson)
                    val mergedPoll = mergeLocalVote(catalog.poll, _state.value.userHandle)
                    _state.update {
                        it.copy(
                            artists = catalog.artists,
                            releases = catalog.releases,
                            playlists = catalog.playlists,
                            activePoll = mergedPoll,
                            homeCards = catalog.homeCards,
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = null
                        )
                    }
                    showToast("Library refreshed")
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            catalogError = err.message ?: "Unable to reach RnBStar catalog"
                        )
                    }
                    showToast("Local music refreshed; couldn't reach RnBStar API")
                }
        }
    }

    fun refreshPoll() {
        viewModelScope.launch {
            RnBStarApiClient.fetchPoll(_state.value.userHandle)
                .onSuccess { poll ->
                    _state.update { it.copy(activePoll = mergeLocalVote(poll, it.userHandle)) }
                }
        }
    }

    fun voteOnPoll(option: String) {
        val poll = _state.value.activePoll ?: return
        if (poll.status != "open" || _state.value.pollVoting) return
        val handle = _state.value.userHandle
        if (handle.isNullOrBlank()) {
            _state.update { it.copy(pendingPollVoteOption = option.uppercase()) }
            showToast("Sign in to vote for the next music video.")
            setAuthModalOpen(true)
            return
        }

        val normalizedOpt = option.uppercase()
        viewModelScope.launch {
            _state.update { it.copy(pollVoting = true, pendingPollVoteOption = null) }
            RnBStarApiClient.submitPollVote(poll.id, normalizedOpt, handle)
                .onSuccess { (updatedPoll, alreadyVoted) ->
                    val chosen = updatedPoll?.userVote ?: normalizedOpt
                    storage.saveLocalPollVote(poll.id, handle, chosen)
                    val mergedPoll = updatedPoll ?: _state.value.activePoll?.copy(userVote = chosen)
                    _state.update {
                        it.copy(
                            pollVoting = false,
                            activePoll = mergedPoll
                        )
                    }
                    val timeLeft = mergedPoll?.endsAt?.let { end -> RnBStarDomain.formatPollTimeRemaining(end) }
                    showToast(
                        when {
                            alreadyVoted -> "You already voted in this poll."
                            timeLeft != null && timeLeft != "Ended" -> "Vote counted! $timeLeft — check back for the winner."
                            else -> "Vote counted! Check back when voting closes for the winner."
                        }
                    )
                }
                .onFailure { err ->
                    _state.update { it.copy(pollVoting = false) }
                    showToast(err.message ?: "Could not record vote. Try again.")
                }
        }
    }

    fun selectPlaylist(playlistId: String?) {
        _state.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun openLyricShare(
        title: String,
        artist: String,
        allLines: List<String>,
        preselectedIndices: List<Int> = emptyList()
    ) {
        val clean = allLines.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) {
            showToast("No lyrics available to share for this track.")
            return
        }
        _state.update {
            it.copy(
                lyricShareRequest = LyricShareRequest(
                    title = title,
                    artist = artist,
                    allLines = clean,
                    preselectedIndices = preselectedIndices
                )
            )
        }
    }

    fun dismissLyricShare() {
        _state.update { it.copy(lyricShareRequest = null) }
    }

    fun setDailyNotificationsEnabled(enabled: Boolean) {
        storage.saveDailyNotificationsEnabled(enabled)
        _state.update { it.copy(dailyNotificationsEnabled = enabled) }
        if (enabled) {
            DailySongNotificationScheduler.scheduleNext(appContext)
            showToast("Weekday 15:00 EAT drop alerts enabled")
        } else {
            DailySongNotificationScheduler.cancel(appContext)
            showToast("Daily drop alerts turned off")
        }
    }

    fun navigateTo(view: RnBView) {
        _state.update {
            it.copy(
                activeView = view,
                selectedReleaseId = if (view == RnBView.DETAIL) it.selectedReleaseId else null,
                selectedPlaylistId = if (view == RnBView.PLAYLISTS || view == RnBView.DETAIL) it.selectedPlaylistId else null,
                drawerOpen = false,
                searchOpen = if (it.globalSearch.isBlank()) false else it.searchOpen,
                contactSent = if (view == RnBView.CONTACT) false else it.contactSent
            )
        }
    }

    fun setAuthModalOpen(open: Boolean) {
        _state.update {
            it.copy(
                authModalOpen = open,
                drawerOpen = if (open) false else it.drawerOpen
            )
        }
    }

    fun signInWithHandle(rawHandle: String): Boolean {
        val normalized = RnBStarDomain.normalizeHandle(rawHandle)
        if (normalized.isEmpty()) {
            showToast("Please enter a valid @handle.")
            return false
        }
        storage.saveUserHandle(normalized)
        val pendingVote = _state.value.pendingPollVoteOption
        _state.update {
            it.copy(
                userHandle = normalized,
                authModalOpen = false,
                drawerOpen = false,
                pendingPollVoteOption = null
            )
        }
        showToast("Signed in as $normalized")
        if (!pendingVote.isNullOrBlank()) {
            voteOnPoll(pendingVote)
        } else {
            refreshPoll()
        }
        return true
    }

    fun signOut() {
        storage.saveUserHandle(null)
        _state.update {
            it.copy(
                userHandle = null,
                pendingPollVoteOption = null,
                contactSent = false,
                activePoll = it.activePoll?.copy(userVote = null)
            )
        }
        showToast("Signed out")
        refreshPoll()
    }

    fun clearContactSent() {
        _state.update { it.copy(contactSent = false) }
    }

    fun submitContactMessage(
        message: String,
        onSuccess: () -> Unit
    ) {
        if (_state.value.contactSending) return
        val handle = _state.value.userHandle
        if (handle.isNullOrBlank()) {
            showToast("Please sign in to send a message.")
            setAuthModalOpen(true)
            return
        }
        val validationError = RnBStarDomain.validateContactMessage(handle, message)
        if (validationError != null) {
            showToast(validationError)
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(contactSending = true, contactSent = false) }
            RnBStarApiClient.submitContactMessage(handle, message)
                .onSuccess {
                    _state.update { it.copy(contactSending = false, contactSent = true) }
                    onSuccess()
                    showToast("Message sent!")
                }
                .onFailure { err ->
                    _state.update { it.copy(contactSending = false) }
                    showToast(err.message ?: "Could not send message. Try again.")
                }
        }
    }

    fun goHome() {
        _state.update {
            it.copy(
                activeView = RnBView.DISCOVER,
                selectedReleaseId = null,
                selectedPlaylistId = null,
                drawerOpen = false,
                searchOpen = if (it.globalSearch.isBlank()) false else it.searchOpen
            )
        }
    }

    fun openReleaseDetail(releaseId: String) {
        if (releaseId.isBlank() || _state.value.getRelease(releaseId) == null) return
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

    fun resetDiscoverFilters() {
        _state.update {
            it.copy(
                musicFilter = MusicSourceFilter.ALL,
                globalSearch = "",
                searchOpen = false
            )
        }
    }

    fun setMusicFilter(filter: MusicSourceFilter) {
        _state.update { it.copy(musicFilter = filter) }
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

    fun downloadRelease(releaseId: String, trackIndex: Int? = null) {
        val release = _state.value.getRelease(releaseId) ?: return
        val playback = RnBStarPlayerController.state.value
        val activeTrackIndex = trackIndex
            ?: if (playback.currentTrack?.releaseId == release.id) playback.currentTrack.trackIndex else 0
        val track = release.tracks.getOrNull(activeTrackIndex) ?: release.tracks.firstOrNull()
        val artistName = _state.value.getArtist(release.artistId)?.name.orEmpty()
        val downloadUrl = RnBStarDomain.resolveDownloadUrl(release, track, AudioFormat.FLAC)

        if (downloadUrl.isBlank()) {
            showToast("No downloadable FLAC file attached yet")
            return
        }

        val titleForFile = if (release.type == "Album" && track != null && trackIndex != null) {
            track.title
        } else {
            release.title
        }

        val result = RnBStarDownloadHelper.enqueueDownload(
            context = appContext,
            url = downloadUrl,
            artistName = artistName,
            title = titleForFile,
            format = AudioFormat.FLAC
        )

        result.onSuccess { dmId ->
            val stamp = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            val entry = DownloadHistoryEntry(
                id = "${System.currentTimeMillis()}",
                releaseId = release.id,
                title = titleForFile,
                artistName = artistName,
                format = AudioFormat.FLAC.label,
                downloadedAt = "Today, $stamp",
                downloadManagerId = dmId,
                audioUrl = downloadUrl
            )
            val updated = (listOf(entry) + _state.value.downloadHistory).take(50)
            storage.saveDownloadHistory(updated)
            _state.update { it.copy(downloadHistory = updated) }
            showToast("Downloading $titleForFile (FLAC)")
        }.onFailure { err ->
            showToast(err.message ?: "Failed to start download")
        }
    }

    fun playDownloadedEntry(entry: DownloadHistoryEntry) {
        // Prefer offline downloaded URI from DownloadManager when available
        if (entry.downloadManagerId > 0L) {
            val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            val localUri = runCatching { dm?.getUriForDownloadedFile(entry.downloadManagerId) }.getOrNull()
            if (localUri != null) {
                val track = FlatTrackItem(
                    key = "dl_${entry.id}",
                    releaseId = entry.releaseId,
                    trackIndex = 0,
                    title = entry.title,
                    artistId = "",
                    artistName = entry.artistName.ifBlank { "RnBStar" },
                    type = "Local",
                    genre = "",
                    durationSec = 0,
                    formatLabel = entry.format.ifBlank { "FLAC" },
                    audioUrl = localUri.toString(),
                    coverUrl = "",
                    lyricsLines = emptyList(),
                    source = TrackSource.LOCAL
                )
                RnBStarPlayerController.playTrack(appContext, track, listOf(track))
                return
            }
        }

        if (entry.releaseId.isNotBlank() && _state.value.getRelease(entry.releaseId) != null) {
            playRelease(entry.releaseId, 0)
            return
        }

        if (entry.audioUrl.isNotBlank()) {
            val track = FlatTrackItem(
                key = "dl_url_${entry.id}",
                releaseId = entry.releaseId,
                trackIndex = 0,
                title = entry.title,
                artistId = "",
                artistName = entry.artistName.ifBlank { "RnBStar" },
                type = "Single",
                genre = "",
                durationSec = 0,
                formatLabel = entry.format.ifBlank { "FLAC" },
                audioUrl = entry.audioUrl,
                coverUrl = "",
                lyricsLines = emptyList(),
                source = TrackSource.ONLINE
            )
            RnBStarPlayerController.playTrack(appContext, track, listOf(track))
            return
        }

        showToast("Downloaded file is no longer available")
    }

    fun clearDownloadHistory() {
        storage.saveDownloadHistory(emptyList())
        _state.update { it.copy(downloadHistory = emptyList()) }
        showToast("Downloads cleared")
    }

    fun playFlatTrack(track: FlatTrackItem, queue: List<FlatTrackItem>) {
        val started = RnBStarPlayerController.playTrack(appContext, track, queue)
        if (!started) {
            showToast("Audio stream not yet available for this track")
        }
    }

    fun playRelease(releaseId: String, trackIndex: Int = 0) {
        val online = _state.value.onlineTracks
        val releaseTracks = online.filter { it.releaseId == releaseId }
        val target = releaseTracks.firstOrNull { it.trackIndex == trackIndex }
            ?: releaseTracks.firstOrNull()
        if (target == null) {
            showToast("No playable tracks in this release")
            return
        }
        val started = RnBStarPlayerController.playTrack(appContext, target, online)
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
            cur.lyricShareRequest != null -> {
                dismissLyricShare()
                true
            }
            cur.authModalOpen -> {
                setAuthModalOpen(false)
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
            cur.globalSearch.isNotBlank() || cur.searchOpen -> {
                _state.update { it.copy(searchOpen = false, globalSearch = "") }
                true
            }
            cur.activeView == RnBView.DETAIL -> {
                navigateBackFromDetail()
                true
            }
            cur.activeView == RnBView.PLAYLISTS && cur.selectedPlaylistId != null -> {
                selectPlaylist(null)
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
