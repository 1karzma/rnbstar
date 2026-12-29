/* ==========================================================================
   RnBStar — 1K Browser Mobile Music Tab Style Free R&B Streaming & Download App
   Production-ready shell (no sample catalog data; ready for real artists & releases)
   ========================================================================== */

(() => {
  'use strict';

  /* ------------------------------------------------------------------------
     1. Catalog Data (Empty by default — ready for real artists & releases)
     ------------------------------------------------------------------------ */

  // Set this to your deployed Cloudflare Worker URL (e.g. 'https://rnbstar-api.<your-subdomain>.workers.dev')
  const API_BASE = window.RNBSTAR_API_BASE || localStorage.getItem('rnbstar_api_base') || 'https://rnbstar-api.1archarisma.workers.dev';

  let ARTISTS = [];
  let RELEASES = [];
  let catalogLoading = Boolean(API_BASE);
  let catalogError = '';

  /* ------------------------------------------------------------------------
     2. Persistence & App State
     ------------------------------------------------------------------------ */

  const STORAGE_KEY = 'rnbstar_state_v2';

  function loadPersisted() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      return JSON.parse(raw);
    } catch {
      return null;
    }
  }

  const persisted = loadPersisted();

  const state = {
    view: 'discover', // discover (Music Tab Home) | artists | catalog | saved | downloads | detail
    previousView: 'discover',
    selectedReleaseId: null,
    homeFilter: 'all', // 'all' | 'Single' | 'Album'
    selectedArtistFilter: 'all', // 'all' or artistId
    catalogFilter: 'all', // 'all' | 'Single' | 'Album'
    savedFilter: 'all', // 'all' | 'Single' | 'Album'
    searchOpen: false,
    globalSearch: '',
    artistSearch: '',
    savedIds: Array.isArray(persisted?.savedIds) ? persisted.savedIds : [],
    downloadHistory: Array.isArray(persisted?.downloadHistory) ? persisted.downloadHistory : [],
    user: persisted?.user || null, // Starts unauthenticated per 1K Theme
    pendingDownloadReleaseId: null,
    showNowPlaying: false,
    showQueueModal: false,
  };

  function persistState() {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          savedIds: state.savedIds,
          downloadHistory: state.downloadHistory,
          user: state.user,
        })
      );
    } catch {
      // Ignore storage quota issues
    }
  }

  function getArtist(artistId) {
    return ARTISTS.find((a) => a.id === artistId) || null;
  }

  function getRelease(releaseId) {
    return RELEASES.find((r) => r.id === releaseId) || null;
  }

  function getArtistReleaseCount(artistId) {
    return RELEASES.filter((r) => r.artistId === artistId).length;
  }

  function inferTrackFormat(rel, track) {
    if (track?.format) return String(track.format).toUpperCase();
    if (rel?.format) return String(rel.format).toUpperCase();
    if (rel?.downloads?.flac) return 'FLAC';
    if (rel?.downloads?.wav) return 'WAV';
    if (rel?.downloads?.mp3) return 'MP3';
    const url = String(track?.audioUrl || '').toLowerCase();
    if (url.endsWith('.flac')) return 'FLAC';
    if (url.endsWith('.wav')) return 'WAV';
    if (url.endsWith('.mp3')) return 'MP3';
    if (url.endsWith('.m4a')) return 'M4A';
    return 'FLAC';
  }

  function getAllTracks() {
    const items = [];
    RELEASES.forEach((rel) => {
      const artist = getArtist(rel.artistId);
      const tracks = Array.isArray(rel.tracks) ? rel.tracks : [];
      tracks.forEach((track, idx) => {
        items.push({
          key: `${rel.id}::${idx}`,
          releaseId: rel.id,
          trackIndex: idx,
          title: track.title || rel.title || 'Untitled',
          artistId: rel.artistId || '',
          artistName: artist ? artist.name : track.artist || rel.artistName || 'Unknown Artist',
          type: rel.type || 'Single',
          genre: rel.genre || '',
          duration: Number(track.duration || 0),
          formatLabel: inferTrackFormat(rel, track),
          audioUrl: track.audioUrl || '',
          lyricsLines: getReleaseLyrics(rel, track),
        });
      });
    });
    return items;
  }

  /* ------------------------------------------------------------------------
     3. Artwork, Lyrics & Formatting Helpers
     ------------------------------------------------------------------------ */

  function getReleaseCoverUrl(release) {
    return release?.coverUrl || release?.metadata?.coverUrl || release?.metadata?.image || '';
  }

  function getReleaseLyrics(release, track = null) {
    const raw =
      track?.lyrics ||
      track?.metadata?.lyrics ||
      release?.lyrics ||
      release?.metadata?.lyrics ||
      release?.tracks?.find((t) => t?.lyrics || t?.metadata?.lyrics)?.lyrics ||
      release?.tracks?.find((t) => t?.metadata?.lyrics)?.metadata?.lyrics ||
      '';

    if (!raw) return [];
    const rawLines = Array.isArray(raw) ? raw : String(raw).split(/\r?\n/);
    return rawLines
      .map((line) => String(line).replace(/^\s*(?:\[\d{1,2}:\d{2}(?:\.\d{1,3})?\]\s*)+/, '').trim())
      .filter(Boolean);
  }

  function renderCoverMarkup(release, className = 'release-cover-art', opts = {}) {
    const coverUrl = getReleaseCoverUrl(release);
    if (coverUrl) {
      return `<img class="${className}" src="${escapeHtml(coverUrl)}" alt="${escapeHtml(release.title)} cover art" style="object-fit:cover" />`;
    }

    const lyricLines = getReleaseLyrics(release, opts.track || null);
    if (lyricLines.length) {
      if (opts.compact) {
        const snippet = lyricLines.slice(0, 2).join(' / ');
        return `
          <div class="${className} lyric-cover lyric-cover--compact" aria-label="Lyrics preview">
            <span class="lyric-compact-mark">LYR</span>
            <span class="lyric-compact-snippet">${escapeHtml(snippet)}</span>
          </div>
        `;
      }

      if (opts.detail) {
        return `
          <div class="${className} lyric-cover lyric-cover--detail" aria-label="Lyrics preview">
            <div class="lyric-cover-kicker">Lyrics</div>
            <div class="lyric-cover-lines">
              ${lyricLines.map((line) => `<p class="lyric-line">${escapeHtml(line)}</p>`).join('')}
            </div>
          </div>
        `;
      }

      const previewLines = lyricLines.slice(0, 4);
      return `
        <div class="${className} lyric-cover lyric-cover--card" aria-label="Lyrics preview">
          <div class="lyric-cover-lines">
            ${previewLines.map((line) => `<p class="lyric-line">${escapeHtml(line)}</p>`).join('')}
          </div>
        </div>
      `;
    }

    return `
      <svg class="${className}" viewBox="0 0 480 300" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
        <defs>
          <linearGradient id="g-default" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#141820"/>
            <stop offset="55%" stop-color="#1b2232"/>
            <stop offset="100%" stop-color="#0c0e12"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-default)"/>
        <circle cx="240" cy="150" r="56" fill="none" stroke="#6ea4d8" stroke-opacity="0.28" stroke-width="2"/>
        <circle cx="240" cy="150" r="14" fill="#6ea4d8" fill-opacity="0.22"/>
      </svg>
    `;
  }

  function renderAvatarMarkup(artist) {
    if (artist?.avatarUrl) {
      return `<img src="${escapeHtml(artist.avatarUrl)}" alt="${escapeHtml(artist.name)}" style="width:100%;height:100%;object-fit:cover;display:block" />`;
    }
    const initials = (artist?.initials || (artist?.name || '?').slice(0, 2)).toUpperCase();
    const [c1, c2, c3] = artist?.palette || ['#1b202b', '#6ea4d8', '#141820'];
    return `
      <svg viewBox="0 0 80 80" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
        <defs>
          <linearGradient id="av-${escapeHtml(artist?.id || 'default')}" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="${c1}"/>
            <stop offset="100%" stop-color="${c3}"/>
          </linearGradient>
        </defs>
        <rect width="80" height="80" fill="url(#av-${escapeHtml(artist?.id || 'default')})"/>
        <circle cx="40" cy="30" r="14" fill="${c2}" fill-opacity="0.34"/>
        <path d="M16 74c2-15 12-23 24-23s22 8 24 23" fill="${c2}" fill-opacity="0.28"/>
        <text x="40" y="47" text-anchor="middle" fill="#EDF1F7" font-size="22" font-weight="700" font-family="-apple-system, BlinkMacSystemFont, Segoe UI, sans-serif">${escapeHtml(initials)}</text>
      </svg>
    `;
  }

  function formatTime(sec) {
    const s = Math.max(0, Math.floor(sec || 0));
    const m = Math.floor(s / 60);
    const rem = s % 60;
    return `${m}:${rem < 10 ? '0' : ''}${rem}`;
  }

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function shuffleArray(list) {
    const arr = list.slice();
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [arr[i], arr[j]] = [arr[j], arr[i]];
    }
    return arr;
  }

  /* ------------------------------------------------------------------------
     4. Audio Player Engine (Queue, Shuffle, Repeat, HTML5 Audio + Fallback)
     ------------------------------------------------------------------------ */

  const audioEl = new Audio();
  audioEl.preload = 'metadata';

  const player = {
    releaseId: null,
    trackIndex: 0,
    isPlaying: false,
    currentTime: 0,
    queue: [], // Array of { releaseId, trackIndex }
    baseQueue: [],
    shuffleEnabled: false,
    repeatMode: 'off', // 'off' | 'all' | 'one'
    isScrubbing: false,
    tickTimer: null,
  };

  function getCurrentRelease() {
    return player.releaseId ? getRelease(player.releaseId) : null;
  }

  function getCurrentTrack() {
    const rel = getCurrentRelease();
    if (!rel || !Array.isArray(rel.tracks) || !rel.tracks.length) return null;
    return rel.tracks[player.trackIndex] || rel.tracks[0];
  }

  function getCurrentTrackItem() {
    const rel = getCurrentRelease();
    const track = getCurrentTrack();
    if (!rel || !track) return null;
    const artist = getArtist(rel.artistId);
    return {
      key: `${rel.id}::${player.trackIndex}`,
      releaseId: rel.id,
      trackIndex: player.trackIndex,
      title: track.title || rel.title || 'Untitled',
      artistName: artist ? artist.name : track.artist || rel.artistName || 'Unknown Artist',
      type: rel.type || 'Single',
      duration: Number(track.duration || audioEl.duration || 0),
      formatLabel: inferTrackFormat(rel, track),
      audioUrl: track.audioUrl || '',
      lyricsLines: getReleaseLyrics(rel, track),
    };
  }

  function getQueueIndex() {
    return player.queue.findIndex(
      (q) => q.releaseId === player.releaseId && q.trackIndex === player.trackIndex
    );
  }

  function ensureQueue() {
    if (!player.queue.length) {
      const all = getAllTracks().map((t) => ({ releaseId: t.releaseId, trackIndex: t.trackIndex }));
      player.baseQueue = all.slice();
      player.queue = player.shuffleEnabled ? shuffleArray(all) : all;
    }
  }

  audioEl.addEventListener('timeupdate', () => {
    if (!audioEl.paused && !player.isScrubbing) {
      player.currentTime = audioEl.currentTime;
      updatePlaybackUI();
    }
  });

  audioEl.addEventListener('loadedmetadata', () => {
    updatePlaybackUI();
  });

  audioEl.addEventListener('ended', () => {
    handleTrackEnded();
  });

  function stopAudioPlayback() {
    audioEl.pause();
    if (player.tickTimer) {
      clearInterval(player.tickTimer);
      player.tickTimer = null;
    }
  }

  function startTrackPlayback() {
    stopAudioPlayback();
    const track = getCurrentTrack();
    if (!track) {
      player.isPlaying = false;
      updatePlaybackUI();
      return;
    }

    if (track.audioUrl) {
      if (audioEl.src !== track.audioUrl) {
        audioEl.src = track.audioUrl;
      }
      audioEl.currentTime = player.currentTime;
      audioEl.play().catch(() => {
        player.isPlaying = false;
        updatePlaybackUI();
      });
      return;
    }

    // Fallback timer if a track has metadata without an audioUrl
    player.tickTimer = setInterval(() => {
      if (!player.isPlaying || player.isScrubbing) return;
      const t = getCurrentTrack();
      if (!t) return;
      player.currentTime += 0.25;
      if (player.currentTime >= (t.duration || 180)) {
        handleTrackEnded();
        return;
      }
      updatePlaybackUI();
    }, 250);
  }

  function handleTrackEnded() {
    if (player.repeatMode === 'one') {
      player.currentTime = 0;
      startTrackPlayback();
      updatePlaybackUI();
      return;
    }
    playNextTrack(true);
  }

  function togglePlayPause() {
    if (!getCurrentTrack()) return;
    if (player.isPlaying) {
      player.isPlaying = false;
      stopAudioPlayback();
    } else {
      player.isPlaying = true;
      startTrackPlayback();
    }
    updatePlaybackUI();
    if (state.view === 'discover') {
      renderCurrentView();
    }
  }

  function playTrack(releaseId, trackIndex = 0, queueSource = null) {
    const rel = getRelease(releaseId);
    if (!rel || !Array.isArray(rel.tracks) || !rel.tracks.length) return;

    if (Array.isArray(queueSource) && queueSource.length) {
      const normalized = queueSource.map((item) => ({
        releaseId: item.releaseId,
        trackIndex: item.trackIndex,
      }));
      player.baseQueue = normalized.slice();
      player.queue = normalized.slice();
    } else {
      ensureQueue();
    }

    const sameTrack = player.releaseId === releaseId && player.trackIndex === trackIndex;
    if (sameTrack) {
      togglePlayPause();
      return;
    }

    player.releaseId = releaseId;
    player.trackIndex = trackIndex;
    player.currentTime = 0;
    player.isPlaying = true;
    startTrackPlayback();
    updatePlaybackUI();
    if (state.view === 'discover' || (state.view === 'detail' && state.selectedReleaseId === releaseId)) {
      renderCurrentView();
    }
  }

  function playNextTrack(fromAutoEnd = false) {
    ensureQueue();
    if (!player.queue.length) return;

    const idx = getQueueIndex();
    let nextIdx = idx + 1;
    if (nextIdx >= player.queue.length) {
      if (fromAutoEnd && player.repeatMode === 'off') {
        player.isPlaying = false;
        player.currentTime = 0;
        stopAudioPlayback();
        updatePlaybackUI();
        if (state.view === 'discover') renderCurrentView();
        return;
      }
      nextIdx = 0;
    }

    const next = player.queue[nextIdx];
    player.releaseId = next.releaseId;
    player.trackIndex = next.trackIndex;
    player.currentTime = 0;
    if (player.isPlaying || !fromAutoEnd) {
      player.isPlaying = true;
      startTrackPlayback();
    }
    updatePlaybackUI();
    if (state.view === 'discover' || state.view === 'detail') {
      renderCurrentView();
    }
  }

  function playPrevTrack() {
    ensureQueue();
    if (!player.queue.length) return;

    if (player.currentTime > 3) {
      seekToSeconds(0);
      return;
    }

    const idx = getQueueIndex();
    const prevIdx = idx <= 0 ? player.queue.length - 1 : idx - 1;
    const prev = player.queue[prevIdx];
    player.releaseId = prev.releaseId;
    player.trackIndex = prev.trackIndex;
    player.currentTime = 0;
    player.isPlaying = true;
    startTrackPlayback();
    updatePlaybackUI();
    if (state.view === 'discover' || state.view === 'detail') {
      renderCurrentView();
    }
  }

  function seekToSeconds(seconds) {
    const track = getCurrentTrack();
    if (!track) return;
    const duration = track.duration || audioEl.duration || 0;
    player.currentTime = Math.max(0, Math.min(duration || seconds, seconds));
    if (track.audioUrl && audioEl.src === track.audioUrl) {
      audioEl.currentTime = player.currentTime;
    }
    updatePlaybackUI();
  }

  function seekToRatio(releaseId, ratio) {
    const rel = getRelease(releaseId);
    if (!rel || !rel.tracks.length) return;
    const clamped = Math.max(0, Math.min(1, ratio));
    if (player.releaseId !== releaseId) {
      player.releaseId = releaseId;
      player.trackIndex = 0;
    }
    const track = getCurrentTrack();
    if (!track) return;
    player.currentTime = clamped * (track.duration || audioEl.duration || 0);
    if (track.audioUrl && audioEl.src === track.audioUrl) {
      audioEl.currentTime = player.currentTime;
    }
    if (!player.isPlaying) {
      player.isPlaying = true;
      startTrackPlayback();
    }
    updatePlaybackUI();
  }

  function toggleShuffle() {
    player.shuffleEnabled = !player.shuffleEnabled;
    ensureQueue();
    if (player.shuffleEnabled) {
      const current = player.queue[getQueueIndex()];
      const rest = player.queue.filter(
        (q) => !(current && q.releaseId === current.releaseId && q.trackIndex === current.trackIndex)
      );
      player.queue = current ? [current, ...shuffleArray(rest)] : shuffleArray(player.queue);
    } else if (player.baseQueue.length) {
      player.queue = player.baseQueue.slice();
    }
    updatePlaybackUI();
    if (state.showQueueModal) renderQueueModal();
  }

  function cycleRepeatMode() {
    const order = ['off', 'all', 'one'];
    const nextIdx = (order.indexOf(player.repeatMode) + 1) % order.length;
    player.repeatMode = order[nextIdx];
    updatePlaybackUI();
  }

  /* ------------------------------------------------------------------------
     5. UI Helpers & Icons
     ------------------------------------------------------------------------ */

  const ICONS = {
    play: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><polygon points="8,5.5 19,12 8,18.5"></polygon></svg>',
    pause: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="6.5" y="5.5" width="3.8" height="13" rx="1"></rect><rect x="13.7" y="5.5" width="3.8" height="13" rx="1"></rect></svg>',
    musicNote: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6z"></path></svg>',
    graphicEq: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="4" y="10" width="2.4" height="4" rx="1.2"></rect><rect x="8.2" y="6" width="2.4" height="12" rx="1.2"></rect><rect x="12.4" y="3.5" width="2.4" height="17" rx="1.2"></rect><rect x="16.6" y="7.5" width="2.4" height="9" rx="1.2"></rect></svg>',
    shuffle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="16,3 21,3 21,8"></polyline><line x1="4" y1="20" x2="21" y2="3"></line><polyline points="21,16 21,21 16,21"></polyline><line x1="15" y1="15" x2="21" y2="21"></line><line x1="4" y1="4" x2="9" y2="9"></line></svg>',
    repeat: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="17,2 21,6 17,10"></polyline><path d="M3 11V9a4 4 0 0 1 4-4h14"></path><polyline points="7,22 3,18 7,14"></polyline><path d="M21 13v2a4 4 0 0 1-4 4H3"></path></svg>',
    repeatOne: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="17,2 21,6 17,10"></polyline><path d="M3 11V9a4 4 0 0 1 4-4h14"></path><polyline points="7,22 3,18 7,14"></polyline><path d="M21 13v2a4 4 0 0 1-4 4H3"></path><text x="12" y="15" text-anchor="middle" fill="currentColor" stroke="none" font-size="8.5" font-weight="700">1</text></svg>',
    lyrics: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H8l-4 4V6a1 1 0 0 1 1-1z"></path><line x1="8" y1="9.5" x2="16" y2="9.5"></line><line x1="8" y1="13" x2="13" y2="13"></line></svg>',
    searchOpen: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="11" cy="11" r="7"></circle><line x1="20" y1="20" x2="16.2" y2="16.2"></line></svg>',
    close: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>',
    bookmarkOutline: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 4h12a1 1 0 0 1 1 1v15l-7-4.2L5 20V5a1 1 0 0 1 1-1z"></path></svg>',
    bookmarkFilled: '<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" aria-hidden="true"><path d="M6 4h12a1 1 0 0 1 1 1v15l-7-4.2L5 20V5a1 1 0 0 1 1-1z"></path></svg>',
    download: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 4v11"></path><polyline points="7.5,11 12,15.5 16.5,11"></polyline><path d="M5 19h14"></path></svg>',
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="19" y1="12" x2="5" y2="12"></line><polyline points="11,6 5,12 11,18"></polyline></svg>',
    search: '<svg class="search-field-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="11" cy="11" r="7.5"></circle><line x1="20.5" y1="20.5" x2="16.4" y2="16.4"></line></svg>',
  };

  function showToast(message) {
    const container = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = 'toast';
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transition = 'opacity 180ms ease';
      setTimeout(() => el.remove(), 200);
    }, 2400);
  }

  function updateDrawerCounts() {
    const savedValidCount = state.savedIds.filter((id) => Boolean(getRelease(id))).length;
    const savedEl = document.getElementById('drawer-saved-count');
    const dlEl = document.getElementById('drawer-downloads-count');

    savedEl.textContent = savedValidCount ? String(savedValidCount) : '';
    dlEl.textContent = state.downloadHistory.length ? String(state.downloadHistory.length) : '';

    document.querySelectorAll('.drawer-nav-item').forEach((btn) => {
      const active = btn.dataset.nav === state.view;
      btn.classList.toggle('active', active);
    });

    const userPill = document.getElementById('drawer-user-pill');
    const authBtn = document.getElementById('drawer-auth-btn');
    if (state.user) {
      userPill.hidden = false;
      authBtn.hidden = true;
      document.getElementById('drawer-user-handle').textContent = state.user.handle;
      document.getElementById('drawer-user-avatar').textContent = state.user.handle.slice(1, 3).toUpperCase();
    } else {
      userPill.hidden = true;
      authBtn.hidden = false;
    }
  }

  let lastRenderedLyricsKey = null;

  function updateNowPlayingOverlay() {
    const overlay = document.getElementById('now-playing-overlay');
    const item = getCurrentTrackItem();
    if (!state.showNowPlaying || !item) {
      overlay.hidden = true;
      return;
    }

    overlay.hidden = false;

    const duration = item.duration || 0;
    const ratio = duration > 0 ? Math.min(1, player.currentTime / duration) : 0;

    document.getElementById('np-track-title').textContent = item.title;
    document.getElementById('np-track-artist').textContent = item.artistName;

    const scrubber = document.getElementById('np-scrubber');
    if (!player.isScrubbing) {
      scrubber.value = String(Math.round(ratio * 1000));
    }
    scrubber.style.setProperty('--progress', `${(ratio * 100).toFixed(2)}%`);

    document.getElementById('np-time-current').textContent = formatTime(player.currentTime);
    document.getElementById('np-time-duration').textContent = formatTime(duration);

    const npPlayBtn = document.getElementById('np-play-btn');
    npPlayBtn.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
    npPlayBtn.setAttribute('aria-label', player.isPlaying ? 'Pause' : 'Play');

    const shuffleBtn = document.getElementById('np-shuffle-btn');
    shuffleBtn.classList.toggle('active', player.shuffleEnabled);
    shuffleBtn.setAttribute('aria-pressed', String(player.shuffleEnabled));

    const repeatBtn = document.getElementById('np-repeat-btn');
    repeatBtn.classList.toggle('active', player.repeatMode !== 'off');
    repeatBtn.innerHTML = player.repeatMode === 'one' ? ICONS.repeatOne : ICONS.repeat;

    if (lastRenderedLyricsKey !== item.key) {
      lastRenderedLyricsKey = item.key;
      const panel = document.getElementById('np-lyrics-panel');
      if (item.lyricsLines.length) {
        panel.innerHTML = `<p class="np-lyrics-text">${escapeHtml(item.lyricsLines.join('\n'))}</p>`;
      } else {
        panel.innerHTML = `
          <div class="np-lyrics-empty">
            ${ICONS.lyrics}
            <p class="np-lyrics-empty-title">No tagged lyrics found</p>
            <p class="np-lyrics-empty-desc">Embedded lyrics appear here automatically when available.</p>
          </div>
        `;
      }
      panel.scrollTop = 0;
    }
  }

  function updatePlaybackUI() {
    const miniPlayer = document.getElementById('mini-player');
    const item = getCurrentTrackItem();

    if (!item) {
      miniPlayer.hidden = true;
      document.body.classList.add('no-player');
      state.showNowPlaying = false;
      updateNowPlayingOverlay();
      return;
    }

    miniPlayer.hidden = false;
    document.body.classList.remove('no-player');

    const duration = item.duration || 0;
    const ratio = duration > 0 ? Math.min(1, player.currentTime / duration) : 0;

    document.getElementById('mini-title').textContent = item.title;
    document.getElementById('mini-artist').textContent = `${item.artistName} • ${item.formatLabel}`;
    document.getElementById('mini-progress-fill').style.width = `${(ratio * 100).toFixed(2)}%`;

    const miniPlayBtn = document.getElementById('mini-play-btn');
    miniPlayBtn.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
    miniPlayBtn.setAttribute('aria-label', player.isPlaying ? 'Pause' : 'Play');

    updateNowPlayingOverlay();

    if (state.view === 'detail' && state.selectedReleaseId === item.releaseId) {
      const detailPlay = document.getElementById('detail-play-btn');
      if (detailPlay) {
        detailPlay.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
      }
      const timeEl = document.getElementById('detail-time');
      if (timeEl) {
        timeEl.textContent = `${formatTime(player.currentTime)} / ${formatTime(duration)}`;
      }
      const bars = document.querySelectorAll('#detail-waveform .wave-bar');
      const playedCount = Math.floor(ratio * bars.length);
      bars.forEach((bar, i) => {
        bar.classList.toggle('played', i < playedCount);
      });
    }
  }

  function renderQueueModal() {
    const backdrop = document.getElementById('queue-modal-backdrop');
    if (!state.showQueueModal) {
      backdrop.hidden = true;
      return;
    }
    backdrop.hidden = false;

    const allMap = new Map(getAllTracks().map((t) => [t.key, t]));
    const queueItems = player.queue
      .map((q) => allMap.get(`${q.releaseId}::${q.trackIndex}`))
      .filter(Boolean);

    document.getElementById('queue-modal-title').textContent = `Up Next (${queueItems.length})`;
    const listEl = document.getElementById('queue-list');
    listEl.innerHTML = queueItems.length
      ? queueItems
          .map((item) => {
            const active =
              item.releaseId === player.releaseId && item.trackIndex === player.trackIndex;
            return `
              <button type="button" class="queue-item ${active ? 'active' : ''}" data-queue-play="${escapeHtml(item.releaseId)}" data-queue-index="${item.trackIndex}">
                <span class="queue-item-title">${escapeHtml(item.title)}</span>
                <span class="queue-item-dur num">${formatTime(item.duration)}</span>
              </button>
            `;
          })
          .join('')
      : '<p class="auth-note" style="margin:0">No tracks in queue.</p>';
  }

  /* ------------------------------------------------------------------------
     6. Reusable Component Renderers
     ------------------------------------------------------------------------ */

  function renderAudioTrackRow(item) {
    const isCurrent =
      player.releaseId === item.releaseId && player.trackIndex === item.trackIndex;
    const isPlaying = isCurrent && player.isPlaying;

    return `
      <button
        type="button"
        class="audio-track-row ${isCurrent ? 'current' : ''}"
        data-home-play="${escapeHtml(item.releaseId)}"
        data-home-index="${item.trackIndex}"
      >
        <span class="track-icon-box" aria-hidden="true">
          ${isPlaying ? ICONS.graphicEq : ICONS.musicNote}
        </span>
        <span class="track-row-body">
          <span class="track-row-name">${escapeHtml(item.title)}</span>
          <span class="track-row-sub">
            <span class="track-row-artist">${escapeHtml(item.artistName)}</span>
            <span class="track-source-badge">${escapeHtml(item.type)}</span>
          </span>
        </span>
        <span class="track-row-duration num">${formatTime(item.duration)}</span>
      </button>
    `;
  }

  function renderReleaseCard(release) {
    const artist = getArtist(release.artistId);
    const isSaved = state.savedIds.includes(release.id);
    const trackCountLabel = release.tracks.length === 1 ? '1 Track' : `${release.tracks.length} Tracks`;

    return `
      <article class="release-card" data-release-id="${escapeHtml(release.id)}">
        <div class="release-cover-wrap" data-open-release="${escapeHtml(release.id)}">
          ${renderCoverMarkup(release)}
          <span class="release-type-pill">${escapeHtml(release.type)}</span>
          <button
            type="button"
            class="bookmark-fab ${isSaved ? 'saved' : ''}"
            data-toggle-save="${escapeHtml(release.id)}"
            aria-label="${isSaved ? 'Remove from Saved Releases' : 'Save release'}"
            aria-pressed="${isSaved}"
          >
            ${isSaved ? ICONS.bookmarkFilled : ICONS.bookmarkOutline}
          </button>
        </div>
        <div class="release-card-body">
          <div class="release-card-info">
            <h3 class="release-title" data-open-release="${escapeHtml(release.id)}">${escapeHtml(release.title)}</h3>
            ${
              artist
                ? `<button type="button" class="release-artist-link" data-filter-artist="${escapeHtml(artist.id)}">${escapeHtml(artist.name)}</button>`
                : ''
            }
            <div class="release-meta num">${escapeHtml(release.genre)} &bull; ${trackCountLabel}</div>
          </div>
          <button type="button" class="btn-download-outline" data-open-download="${escapeHtml(release.id)}">
            <span>Free Download</span>
            ${ICONS.download}
          </button>
        </div>
      </article>
    `;
  }

  function renderArtistCard(artist) {
    const count = getArtistReleaseCount(artist.id);
    const releaseLabel = count === 1 ? '1 Release' : `${count} Releases`;

    return `
      <article class="artist-card">
        <div class="artist-card-left" data-filter-artist="${escapeHtml(artist.id)}" role="button" tabindex="0">
          <div class="artist-avatar">${renderAvatarMarkup(artist)}</div>
          <div class="artist-info">
            <h3 class="artist-name">${escapeHtml(artist.name)}</h3>
            <p class="artist-sub">${escapeHtml(artist.genre)}${artist.location ? ` &bull; ${escapeHtml(artist.location)}` : ''}</p>
            <span class="artist-count-pill num">${releaseLabel} &bull; Free</span>
          </div>
        </div>
      </article>
    `;
  }

  function filterByGlobalSearch(releases) {
    const q = state.globalSearch.trim().toLowerCase();
    if (!q) return releases;
    return releases.filter((r) => {
      const artist = getArtist(r.artistId);
      const trackMatch = r.tracks.some((t) => t.title.toLowerCase().includes(q));
      return (
        r.title.toLowerCase().includes(q) ||
        (artist && artist.name.toLowerCase().includes(q)) ||
        r.genre.toLowerCase().includes(q) ||
        trackMatch
      );
    });
  }

  function getFilteredHomeTracks() {
    const allTracks = getAllTracks();
    const needle = state.globalSearch.trim().toLowerCase();
    return allTracks.filter((track) => {
      const matchesType = state.homeFilter === 'all' || track.type === state.homeFilter;
      const matchesArtist =
        state.selectedArtistFilter === 'all' || track.artistId === state.selectedArtistFilter;
      const matchesQuery =
        !needle ||
        track.title.toLowerCase().includes(needle) ||
        track.artistName.toLowerCase().includes(needle) ||
        track.genre.toLowerCase().includes(needle);
      return matchesType && matchesArtist && matchesQuery;
    });
  }

  /* ------------------------------------------------------------------------
     7. Page Views
     ------------------------------------------------------------------------ */

  function renderViewSearchBar(placeholder) {
    if (!state.searchOpen) return '';
    return `
      <div class="view-search-wrap" id="view-search-bar">
        <input
          type="search"
          id="global-search-input"
          class="music-search-input"
          placeholder="${escapeHtml(placeholder)}"
          value="${escapeHtml(state.globalSearch)}"
          autocomplete="off"
          spellcheck="false"
        />
        <button type="button" class="search-clear-btn" id="global-search-clear" aria-label="Clear search" ${state.globalSearch ? '' : 'hidden'}>
          ${ICONS.close}
        </button>
      </div>
    `;
  }

  function renderDiscoverResultsHtml(allTracks = getAllTracks(), filteredTracks = getFilteredHomeTracks()) {
    const hasActiveFilter =
      state.homeFilter !== 'all' ||
      state.selectedArtistFilter !== 'all' ||
      Boolean(state.globalSearch.trim());

    if (catalogLoading && !allTracks.length) {
      return `
        <div class="music-empty-state">
          <div class="music-empty-icon">${ICONS.musicNote}</div>
          <h3 class="music-empty-title">Loading music...</h3>
          <p class="music-empty-desc">Fetching catalog from RnBStar API.</p>
        </div>
      `;
    }
    if (filteredTracks.length) {
      return `<div class="music-track-list">${filteredTracks.map(renderAudioTrackRow).join('')}</div>`;
    }
    return `
      <div class="music-empty-state">
        <div class="music-empty-icon">${ICONS.musicNote}</div>
        <h3 class="music-empty-title">${catalogError ? 'Could not load catalog' : hasActiveFilter ? 'No matching tracks found' : 'No audio files found'}</h3>
        <p class="music-empty-desc">${
          hasActiveFilter
            ? 'Try clearing your search or switching filters.'
            : 'Singles and albums will appear here once published.'
        }</p>
        ${
          hasActiveFilter
            ? '<button type="button" class="btn-ghost-sm music-empty-action" id="reset-discover-btn">Show All Music</button>'
            : ''
        }
      </div>
    `;
  }

  function getFilteredCatalogReleases() {
    let list = RELEASES;
    if (state.catalogFilter !== 'all') {
      list = list.filter((r) => r.type === state.catalogFilter);
    }
    return filterByGlobalSearch(list);
  }

  function renderCatalogResultsHtml(list = getFilteredCatalogReleases()) {
    if (list.length) {
      return `<div class="card-stack">${list.map(renderReleaseCard).join('')}</div>`;
    }
    return `
      <div class="empty-state">
        <h3 class="empty-state-title">${RELEASES.length ? 'No releases found' : 'No releases yet'}</h3>
        <p class="empty-state-desc">${
          RELEASES.length
            ? 'Try a different filter or clear your search.'
            : 'All free singles and albums will appear here once published.'
        }</p>
      </div>
    `;
  }

  function getFilteredSavedReleases() {
    let list = RELEASES.filter((r) => state.savedIds.includes(r.id));
    if (state.savedFilter !== 'all') {
      list = list.filter((r) => r.type === state.savedFilter);
    }
    return filterByGlobalSearch(list);
  }

  function renderSavedResultsHtml(list = getFilteredSavedReleases()) {
    if (list.length) {
      return `<div class="card-stack">${list.map(renderReleaseCard).join('')}</div>`;
    }
    const hasSavedAny = RELEASES.some((r) => state.savedIds.includes(r.id));
    const hasFilter = state.savedFilter !== 'all' || Boolean(state.globalSearch.trim());
    return `
      <div class="empty-state">
        <h3 class="empty-state-title">${hasSavedAny && hasFilter ? 'No matching saved releases' : 'No saved releases yet'}</h3>
        <p class="empty-state-desc">${
          hasSavedAny && hasFilter
            ? 'Try a different filter or clear your search.'
            : 'Tap the bookmark icon on any single or album to save it here.'
        }</p>
        ${hasSavedAny && hasFilter ? '' : '<button type="button" class="btn-primary" data-go-view="discover">Back to Music</button>'}
      </div>
    `;
  }

  function renderArtistsResultsHtml() {
    const q = (state.artistSearch || state.globalSearch).trim().toLowerCase();
    let list = ARTISTS;
    if (q) {
      list = list.filter(
        (a) =>
          a.name.toLowerCase().includes(q) ||
          a.genre.toLowerCase().includes(q) ||
          (a.location && a.location.toLowerCase().includes(q))
      );
    }
    return list.length
      ? `<div class="card-stack">${list.map(renderArtistCard).join('')}</div>`
      : `
        <div class="empty-state">
          <h3 class="empty-state-title">${q ? 'No artists found' : 'No artists yet'}</h3>
          ${q ? '<p class="empty-state-desc">Try a different artist name, genre, or city.</p>' : ''}
        </div>
      `;
  }

  function updateActiveViewResults() {
    const resultsEl = document.getElementById('view-results');
    if (!resultsEl) return;
    if (state.view === 'discover') {
      const allTracks = getAllTracks();
      const filteredTracks = getFilteredHomeTracks();
      resultsEl.innerHTML = renderDiscoverResultsHtml(allTracks, filteredTracks);
      const shuffleBtn = document.getElementById('home-shuffle-btn');
      if (shuffleBtn) shuffleBtn.hidden = !filteredTracks.length;
    } else if (state.view === 'catalog') {
      const list = getFilteredCatalogReleases();
      resultsEl.innerHTML = renderCatalogResultsHtml(list);
      const subEl = document.getElementById('catalog-subtitle');
      if (subEl) subEl.innerHTML = `All free releases &bull; ${list.length} tracks &amp; albums`;
    } else if (state.view === 'saved') {
      resultsEl.innerHTML = renderSavedResultsHtml();
    } else if (state.view === 'artists') {
      resultsEl.innerHTML = renderArtistsResultsHtml();
    }
  }

  function renderDiscoverView() {
    const allTracks = getAllTracks();
    const singlesCount = allTracks.filter((t) => t.type === 'Single').length;
    const albumsCount = allTracks.filter((t) => t.type === 'Album').length;
    const filteredTracks = getFilteredHomeTracks();
    const activeArtist =
      state.selectedArtistFilter !== 'all' ? getArtist(state.selectedArtistFilter) : null;
    const searchActive = state.searchOpen || Boolean(state.globalSearch.trim());

    const controlsHtml = `
      <div class="music-controls-row">
        <div class="music-chips-scroll" role="tablist" aria-label="Filter music">
          <button type="button" class="music-chip num ${state.homeFilter === 'all' ? 'active' : ''}" data-home-filter="all">All (${allTracks.length})</button>
          <button type="button" class="music-chip num ${state.homeFilter === 'Single' ? 'active' : ''}" data-home-filter="Single">Singles (${singlesCount})</button>
          <button type="button" class="music-chip num ${state.homeFilter === 'Album' ? 'active' : ''}" data-home-filter="Album">Albums (${albumsCount})</button>
          <button type="button" class="music-chip music-chip--search ${searchActive ? 'active' : ''}" data-toggle-search aria-expanded="${state.searchOpen}" aria-controls="view-search-bar">
            ${ICONS.searchOpen}<span>Search</span>
          </button>
        </div>
        <button type="button" class="music-shuffle-btn" id="home-shuffle-btn" aria-label="Shuffle play" ${filteredTracks.length ? '' : 'hidden'}>${ICONS.shuffle}</button>
      </div>
      ${
        activeArtist
          ? `<div class="active-filter-row">
              <button type="button" class="music-chip active music-chip--artist" id="clear-artist-chip" aria-label="Clear artist filter">
                <span>${escapeHtml(activeArtist.name)}</span>
                <span class="chip-x">&times;</span>
              </button>
            </div>`
          : ''
      }
      ${renderViewSearchBar('Filter songs, artists...')}
    `;

    return `${controlsHtml}<div id="view-results">${renderDiscoverResultsHtml(allTracks, filteredTracks)}</div>`;
  }

  function renderArtistsView() {
    return `
      <div class="page-header">
        <h1 class="page-title">Artists</h1>
      </div>
      <div class="artist-search-wrap">
        ${ICONS.search}
        <input
          type="search"
          id="artist-search-input"
          class="search-input"
          placeholder="Search artists..."
          value="${escapeHtml(state.artistSearch)}"
          autocomplete="off"
          spellcheck="false"
        />
      </div>
      <div id="view-results">${renderArtistsResultsHtml()}</div>
    `;
  }

  function renderCatalogView() {
    const list = getFilteredCatalogReleases();
    const searchActive = state.searchOpen || Boolean(state.globalSearch.trim());

    return `
      <div class="page-header">
        <h1 class="page-title">Singles &amp; Albums</h1>
        <p class="page-subtitle num" id="catalog-subtitle">All free releases &bull; ${list.length} tracks &amp; albums</p>
      </div>
      <div class="pill-row" role="tablist" aria-label="Filter by release type">
        <button type="button" class="filter-pill ${state.catalogFilter === 'all' ? 'active' : ''}" data-catalog-filter="all">All</button>
        <button type="button" class="filter-pill ${state.catalogFilter === 'Single' ? 'active' : ''}" data-catalog-filter="Single">Singles</button>
        <button type="button" class="filter-pill ${state.catalogFilter === 'Album' ? 'active' : ''}" data-catalog-filter="Album">Albums</button>
        <button type="button" class="filter-pill filter-pill--search ${searchActive ? 'active' : ''}" data-toggle-search aria-expanded="${state.searchOpen}" aria-controls="view-search-bar">
          ${ICONS.searchOpen}<span>Search</span>
        </button>
      </div>
      ${renderViewSearchBar('Search singles & albums...')}
      <div id="view-results">${renderCatalogResultsHtml(list)}</div>
    `;
  }

  function renderSavedView() {
    const list = getFilteredSavedReleases();
    const searchActive = state.searchOpen || Boolean(state.globalSearch.trim());

    return `
      <div class="page-header">
        <h1 class="page-title">Saved Releases</h1>
      </div>
      <div class="pill-row" role="tablist" aria-label="Filter saved releases">
        <button type="button" class="filter-pill ${state.savedFilter === 'all' ? 'active' : ''}" data-saved-filter="all">All</button>
        <button type="button" class="filter-pill ${state.savedFilter === 'Single' ? 'active' : ''}" data-saved-filter="Single">Singles</button>
        <button type="button" class="filter-pill ${state.savedFilter === 'Album' ? 'active' : ''}" data-saved-filter="Album">Albums</button>
        <button type="button" class="filter-pill filter-pill--search ${searchActive ? 'active' : ''}" data-toggle-search aria-expanded="${state.searchOpen}" aria-controls="view-search-bar">
          ${ICONS.searchOpen}<span>Search</span>
        </button>
      </div>
      ${renderViewSearchBar('Search saved releases...')}
      <div id="view-results">${renderSavedResultsHtml(list)}</div>
    `;
  }

  function renderDownloadsView() {
    const items = state.downloadHistory;

    return `
      <div class="page-header">
        <div class="page-header-row">
          <div>
            <h1 class="page-title">Download History</h1>
          </div>
          ${items.length ? '<button type="button" class="btn-ghost-sm" id="clear-downloads-btn">Clear</button>' : ''}
        </div>
      </div>
      ${
        items.length
          ? `<div class="card-stack">
              ${items
                .map((item) => {
                  const rel = getRelease(item.releaseId);
                  const artist = rel ? getArtist(rel.artistId) : null;
                  const title = rel ? rel.title : item.title || 'Release';
                  const artistName = artist ? artist.name : item.artistName || '';
                  return `
                    <article class="history-card">
                      <div class="history-thumb" ${rel ? `data-open-release="${escapeHtml(rel.id)}"` : ''}>
                        ${renderCoverMarkup(rel, 'release-cover-art', { compact: true })}
                      </div>
                      <div class="history-info">
                        <div class="history-title" ${rel ? `data-open-release="${escapeHtml(rel.id)}"` : ''}>${escapeHtml(title)}</div>
                        <div class="history-meta">
                          <span class="format-pill-sm">${escapeHtml(item.format)}</span>
                          ${escapeHtml(artistName)}${artistName ? ' &bull; ' : ''}<span class="num">${escapeHtml(item.downloadedAt)}</span>
                        </div>
                      </div>
                      ${rel ? `<button type="button" class="btn-ghost-sm" data-open-download="${escapeHtml(rel.id)}">Again ↓</button>` : ''}
                    </article>
                  `;
                })
                .join('')}
            </div>`
          : `
            <div class="empty-state">
              <h3 class="empty-state-title">No downloads yet</h3>
              <p class="empty-state-desc">Every release on RnBStar is 100% free in FLAC, WAV, or MP3.</p>
              <button type="button" class="btn-primary" data-go-view="discover">Browse Music</button>
            </div>
          `
      }
    `;
  }

  function buildWaveformHeights(seedStr, count = 48) {
    let hash = 2166136261;
    for (let i = 0; i < seedStr.length; i++) {
      hash ^= seedStr.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }
    const heights = [];
    for (let i = 0; i < count; i++) {
      hash ^= hash << 13;
      hash ^= hash >>> 17;
      hash ^= hash << 5;
      const norm = (Math.abs(hash) % 100) / 100;
      const arch = Math.sin((i / (count - 1)) * Math.PI);
      const pct = Math.round(22 + (norm * 0.65 + arch * 0.35) * 74);
      heights.push(Math.min(96, Math.max(18, pct)));
    }
    return heights;
  }

  function renderDetailView() {
    const rel = getRelease(state.selectedReleaseId);
    if (!rel) {
      return `
        <div class="detail-back-bar">
          <button type="button" class="back-btn" id="detail-back-btn">
            ${ICONS.back}
            <span>Back</span>
          </button>
        </div>
        <div class="empty-state">
          <h3 class="empty-state-title">Release not found</h3>
          <p class="empty-state-desc">This release is no longer available.</p>
          <button type="button" class="btn-primary" data-go-view="discover">Back to Music</button>
        </div>
      `;
    }

    const artist = getArtist(rel.artistId);
    const isAlbum = rel.type === 'Album';
    const isSaved = state.savedIds.includes(rel.id);
    const isCurrentRel = player.releaseId === rel.id;
    const activeTrack = (isCurrentRel && getCurrentTrack()) || rel.tracks[0];
    const activeTime = isCurrentRel ? player.currentTime : 0;
    const duration = activeTrack?.duration || 0;
    const ratio = duration > 0 ? Math.min(1, activeTime / duration) : 0;
    const barHeights = buildWaveformHeights(rel.id + (activeTrack?.id || ''), 48);
    const playedCount = Math.floor(ratio * barHeights.length);

    const metaLine = isAlbum
      ? `${escapeHtml(rel.genre)} &bull; ${rel.tracks.length} Tracks &bull; ${rel.year}`
      : `${escapeHtml(rel.genre)} &bull; Single &bull; ${formatTime(duration)}`;

    const tracklistHtml = isAlbum
      ? `
        <section class="tracklist-card" aria-label="Album tracklist">
          ${rel.tracks
            .map((t, idx) => {
              const isRowActive = isCurrentRel && player.trackIndex === idx;
              const numStr = String(idx + 1).padStart(2, '0');
              return `
                <button type="button" class="track-row ${isRowActive ? 'active' : ''}" data-play-track="${escapeHtml(rel.id)}" data-track-index="${idx}">
                  <span class="track-num-col num">${isRowActive && player.isPlaying ? '▶' : numStr}</span>
                  <span class="track-row-title">${escapeHtml(t.title)}</span>
                  <span class="track-row-dur num">${formatTime(t.duration)}</span>
                </button>
              `;
            })
            .join('')}
        </section>
      `
      : `<p class="single-footer-note">Lossless FLAC, WAV &amp; 320kbps MP3 &bull; 100% Free</p>`;

    return `
      <div class="detail-back-bar">
        <button type="button" class="back-btn" id="detail-back-btn">
          ${ICONS.back}
          <span>Back</span>
        </button>
      </div>

      <div class="detail-cover-wrap ${isAlbum ? 'is-album' : 'is-single'}">
        ${renderCoverMarkup(rel, 'release-cover-art', { detail: true, track: activeTrack })}
      </div>

      <span class="detail-type-pill">${escapeHtml(rel.type)}</span>
      <h1 class="detail-title">${escapeHtml(rel.title)}</h1>
      ${
        artist
          ? `<button type="button" class="detail-artist-btn" data-filter-artist="${escapeHtml(artist.id)}">${escapeHtml(artist.name)}</button>`
          : ''
      }
      <p class="detail-meta num">${metaLine}</p>

      <div class="waveform-card">
        <button
          type="button"
          class="detail-play-btn"
          id="detail-play-btn"
          data-detail-play="${escapeHtml(rel.id)}"
          aria-label="${isCurrentRel && player.isPlaying ? 'Pause' : 'Play'}"
        >
          ${isCurrentRel && player.isPlaying ? ICONS.pause : ICONS.play}
        </button>
        <div class="waveform-right">
          <div class="waveform-bars" id="detail-waveform" data-scrub-release="${escapeHtml(rel.id)}" role="slider" aria-label="Audio scrubber" tabindex="0">
            ${barHeights
              .map((h, i) => `<span class="wave-bar ${i < playedCount ? 'played' : ''}" style="height:${h}%"></span>`)
              .join('')}
          </div>
          <div class="waveform-footer">
            <span class="waveform-track-name">${escapeHtml(activeTrack?.title || rel.title)}</span>
            <span class="waveform-time num" id="detail-time">${formatTime(activeTime)} / ${formatTime(duration)}</span>
          </div>
        </div>
      </div>

      <div class="detail-actions-row">
        <button type="button" class="btn-primary-full" data-open-download="${escapeHtml(rel.id)}">
          <span>Free Download (FLAC / WAV / MP3)</span>
          ${ICONS.download}
        </button>
        <button
          type="button"
          class="btn-bookmark-square ${isSaved ? 'saved' : ''}"
          data-toggle-save="${escapeHtml(rel.id)}"
          aria-label="${isSaved ? 'Remove bookmark' : 'Save release'}"
          aria-pressed="${isSaved}"
        >
          ${isSaved ? ICONS.bookmarkFilled : ICONS.bookmarkOutline}
        </button>
      </div>

      ${tracklistHtml}
    `;
  }

  function renderCurrentView() {
    const container = document.getElementById('app-view');
    let html = '';

    switch (state.view) {
      case 'discover':
        html = renderDiscoverView();
        break;
      case 'artists':
        html = renderArtistsView();
        break;
      case 'catalog':
        html = renderCatalogView();
        break;
      case 'saved':
        html = renderSavedView();
        break;
      case 'downloads':
        html = renderDownloadsView();
        break;
      case 'detail':
        html = renderDetailView();
        break;
      default:
        html = renderDiscoverView();
    }

    container.innerHTML = html;
    updateDrawerCounts();
    updatePlaybackUI();
  }

  /* ------------------------------------------------------------------------
     8. Navigation, Drawer, Modals & User Actions
     ------------------------------------------------------------------------ */

  function navigateTo(viewName, opts = {}) {
    if (viewName === 'detail') {
      if (state.view !== 'detail') {
        state.previousView = state.view;
      }
      state.selectedReleaseId = opts.releaseId;
    } else {
      state.selectedReleaseId = null;
    }
    if (!state.globalSearch.trim()) {
      state.searchOpen = false;
    }
    state.view = viewName;
    closeDrawer();
    renderCurrentView();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function openDrawer() {
    const drawer = document.getElementById('nav-drawer');
    const backdrop = document.getElementById('nav-drawer-backdrop');
    const btn = document.getElementById('menu-open-btn');
    backdrop.hidden = false;
    requestAnimationFrame(() => {
      backdrop.classList.add('open');
      drawer.classList.add('open');
    });
    drawer.setAttribute('aria-hidden', 'false');
    btn.setAttribute('aria-expanded', 'true');
  }

  function closeDrawer() {
    const drawer = document.getElementById('nav-drawer');
    const backdrop = document.getElementById('nav-drawer-backdrop');
    const btn = document.getElementById('menu-open-btn');
    backdrop.classList.remove('open');
    drawer.classList.remove('open');
    drawer.setAttribute('aria-hidden', 'true');
    btn.setAttribute('aria-expanded', 'false');
    setTimeout(() => {
      if (!drawer.classList.contains('open')) {
        backdrop.hidden = true;
      }
    }, 230);
  }

  function toggleSaveRelease(releaseId) {
    const rel = getRelease(releaseId);
    if (!rel) return;
    const idx = state.savedIds.indexOf(releaseId);
    if (idx >= 0) {
      state.savedIds.splice(idx, 1);
      showToast(`Removed "${rel.title}" from Saved Releases`);
    } else {
      state.savedIds.unshift(releaseId);
      showToast(`Saved "${rel.title}"`);
    }
    persistState();
    renderCurrentView();
  }

  function openDownloadModal(releaseId) {
    const rel = getRelease(releaseId);
    if (!rel) return;
    const artist = getArtist(rel.artistId);
    state.pendingDownloadReleaseId = releaseId;

    document.getElementById('download-modal-subtitle').textContent = `${rel.type} • 100% Free — choose your audio format`;
    document.getElementById('download-release-preview').innerHTML = `
      <div class="mini-thumb">${renderCoverMarkup(rel, 'release-cover-art', { compact: true })}</div>
      <div class="mini-meta">
        <div class="mini-title">${escapeHtml(rel.title)}</div>
        <div class="mini-artist">${escapeHtml(artist ? artist.name : '')}</div>
      </div>
    `;
    document.getElementById('download-modal-backdrop').hidden = false;
  }

  function closeDownloadModal() {
    document.getElementById('download-modal-backdrop').hidden = true;
    state.pendingDownloadReleaseId = null;
  }

  function triggerDownload(format) {
    const rel = getRelease(state.pendingDownloadReleaseId);
    if (!rel) {
      closeDownloadModal();
      return;
    }
    const artist = getArtist(rel.artistId);
    const activeTrack =
      player.releaseId === rel.id ? rel.tracks?.[player.trackIndex] || rel.tracks?.[0] : rel.tracks?.[0];
    const fmtKey = format.toLowerCase();
    const downloadUrl =
      activeTrack?.downloads?.[fmtKey] ||
      rel.downloads?.[fmtKey] ||
      activeTrack?.audioUrl ||
      rel.tracks?.[0]?.audioUrl ||
      null;

    if (downloadUrl) {
      const a = document.createElement('a');
      a.href = downloadUrl;
      a.download = `${artist ? `${artist.name} - ` : ''}${rel.title}.${format.toLowerCase()}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
    }

    const now = new Date();
    const stamp = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    state.downloadHistory.unshift({
      id: `${Date.now()}`,
      releaseId: rel.id,
      title: rel.title,
      artistName: artist ? artist.name : '',
      format,
      downloadedAt: `Today, ${stamp}`,
    });
    if (state.downloadHistory.length > 50) {
      state.downloadHistory.pop();
    }
    persistState();
    updateDrawerCounts();
    closeDownloadModal();
    showToast(`Downloading ${rel.title} (${format}) — logged in Download History`);
    if (state.view === 'downloads') {
      renderCurrentView();
    }
  }

  /* 1K Theme Handle Normalization (Elfumoja Standard) */
  function normalizeHandle(raw) {
    const stripped = String(raw || '').replace(/\s+/g, '');
    if (!stripped || stripped === '@') return '';
    return stripped.startsWith('@') ? stripped : `@${stripped}`;
  }

  function openAuthModal() {
    closeDrawer();
    document.getElementById('auth-step-google').hidden = false;
    document.getElementById('auth-step-handle').hidden = true;
    document.getElementById('auth-modal-backdrop').hidden = false;
  }

  function closeAuthModal() {
    document.getElementById('auth-modal-backdrop').hidden = true;
  }

  /* ------------------------------------------------------------------------
     9. Global Event Delegation & Wiring
     ------------------------------------------------------------------------ */

  function initEvents() {
    document.getElementById('brand-home-btn').addEventListener('click', () => {
      state.selectedArtistFilter = 'all';
      navigateTo('discover');
    });
    document.getElementById('drawer-brand-btn').addEventListener('click', () => {
      state.selectedArtistFilter = 'all';
      navigateTo('discover');
    });

    document.getElementById('menu-open-btn').addEventListener('click', openDrawer);
    document.getElementById('menu-close-btn').addEventListener('click', closeDrawer);
    document.getElementById('nav-drawer-backdrop').addEventListener('click', closeDrawer);

    document.querySelectorAll('.drawer-nav-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        navigateTo(btn.dataset.nav);
      });
    });

    // Mini-Player events
    document.getElementById('mini-play-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      togglePlayPause();
    });
    document.getElementById('mini-next-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      playNextTrack(false);
    });
    const miniTrigger = document.getElementById('mini-track-trigger');
    miniTrigger.addEventListener('click', () => {
      if (getCurrentTrack()) {
        state.showNowPlaying = true;
        updateNowPlayingOverlay();
      }
    });
    miniTrigger.addEventListener('keydown', (e) => {
      if ((e.key === 'Enter' || e.key === ' ') && getCurrentTrack()) {
        e.preventDefault();
        state.showNowPlaying = true;
        updateNowPlayingOverlay();
      }
    });

    // Now Playing Overlay events
    document.getElementById('np-close-btn').addEventListener('click', () => {
      state.showNowPlaying = false;
      updateNowPlayingOverlay();
    });
    document.getElementById('np-queue-btn').addEventListener('click', () => {
      state.showQueueModal = true;
      renderQueueModal();
    });
    document.getElementById('np-download-btn').addEventListener('click', () => {
      if (player.releaseId) {
        openDownloadModal(player.releaseId);
      }
    });
    document.getElementById('np-play-btn').addEventListener('click', togglePlayPause);
    document.getElementById('np-next-btn').addEventListener('click', () => playNextTrack(false));
    document.getElementById('np-prev-btn').addEventListener('click', playPrevTrack);
    document.getElementById('np-shuffle-btn').addEventListener('click', toggleShuffle);
    document.getElementById('np-repeat-btn').addEventListener('click', cycleRepeatMode);

    const npScrubber = document.getElementById('np-scrubber');
    npScrubber.addEventListener('input', (e) => {
      player.isScrubbing = true;
      const item = getCurrentTrackItem();
      if (!item) return;
      const fraction = Number(e.target.value) / 1000;
      npScrubber.style.setProperty('--progress', `${(fraction * 100).toFixed(2)}%`);
      document.getElementById('np-time-current').textContent = formatTime(fraction * item.duration);
    });
    npScrubber.addEventListener('change', (e) => {
      const item = getCurrentTrackItem();
      player.isScrubbing = false;
      if (!item) return;
      const fraction = Number(e.target.value) / 1000;
      seekToSeconds(fraction * item.duration);
    });

    // Queue Modal events
    const closeQueue = () => {
      state.showQueueModal = false;
      renderQueueModal();
    };
    document.getElementById('queue-modal-close').addEventListener('click', closeQueue);
    document.getElementById('queue-modal-done').addEventListener('click', closeQueue);
    document.getElementById('queue-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'queue-modal-backdrop') closeQueue();
    });
    document.getElementById('queue-list').addEventListener('click', (e) => {
      const row = e.target.closest('[data-queue-play]');
      if (!row) return;
      playTrack(row.dataset.queuePlay, Number(row.dataset.queueIndex), player.queue);
      closeQueue();
    });

    // Download Modal events
    document.getElementById('download-modal-close').addEventListener('click', closeDownloadModal);
    document.getElementById('download-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'download-modal-backdrop') closeDownloadModal();
    });
    document.querySelectorAll('.format-option').forEach((btn) => {
      btn.addEventListener('click', () => triggerDownload(btn.dataset.format));
    });

    // Auth Modal events
    document.getElementById('drawer-auth-btn').addEventListener('click', openAuthModal);
    document.getElementById('auth-modal-close').addEventListener('click', closeAuthModal);
    document.getElementById('auth-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'auth-modal-backdrop') closeAuthModal();
    });

    document.getElementById('google-signin-btn').addEventListener('click', () => {
      document.getElementById('auth-step-google').hidden = true;
      document.getElementById('auth-step-handle').hidden = false;
      const handleInput = document.getElementById('handle-input');
      handleInput.value = '';
      handleInput.focus();
    });

    const handleInput = document.getElementById('handle-input');
    handleInput.addEventListener('keydown', (e) => {
      if (e.key === ' ') {
        e.preventDefault();
        showToast('Usernames cannot contain spaces.');
      }
    });
    handleInput.addEventListener('input', (e) => {
      if (/\s/.test(e.target.value)) {
        e.target.value = e.target.value.replace(/\s+/g, '');
        showToast('Usernames cannot contain spaces.');
      }
    });

    document.getElementById('auth-reset-btn').addEventListener('click', () => {
      document.getElementById('auth-step-handle').hidden = true;
      document.getElementById('auth-step-google').hidden = false;
    });

    document.getElementById('auth-step-handle').addEventListener('submit', (e) => {
      e.preventDefault();
      const normalized = normalizeHandle(handleInput.value);
      if (!normalized) {
        showToast('Please enter a valid @handle.');
        return;
      }
      state.user = { handle: normalized };
      persistState();
      updateDrawerCounts();
      closeAuthModal();
      showToast(`Signed in as ${normalized}`);
    });

    document.getElementById('drawer-signout-btn').addEventListener('click', () => {
      state.user = null;
      persistState();
      updateDrawerCounts();
      showToast('Signed out');
    });

    // Main View Event Delegation
    const appViewEl = document.getElementById('app-view');

    appViewEl.addEventListener('input', (e) => {
      if (e.target.id === 'global-search-input') {
        state.globalSearch = e.target.value;
        const clearBtn = document.getElementById('global-search-clear');
        if (clearBtn) clearBtn.hidden = !state.globalSearch;
        updateActiveViewResults();
        return;
      }
      if (e.target.id === 'artist-search-input') {
        state.artistSearch = e.target.value;
        updateActiveViewResults();
      }
    });

    appViewEl.addEventListener('click', (e) => {
      if (e.target.closest('[data-toggle-search]')) {
        state.searchOpen = !state.searchOpen;
        if (!state.searchOpen) {
          state.globalSearch = '';
        }
        renderCurrentView();
        if (state.searchOpen) {
          const freshInput = document.getElementById('global-search-input');
          if (freshInput) {
            freshInput.focus();
            const len = freshInput.value.length;
            freshInput.setSelectionRange(len, len);
          }
        }
        return;
      }

      if (e.target.closest('#global-search-clear')) {
        state.globalSearch = '';
        const freshInput = document.getElementById('global-search-input');
        const clearBtn = document.getElementById('global-search-clear');
        if (freshInput) {
          freshInput.value = '';
          freshInput.focus();
        }
        if (clearBtn) clearBtn.hidden = true;
        updateActiveViewResults();
        return;
      }

      const homeFilterBtn = e.target.closest('[data-home-filter]');
      if (homeFilterBtn) {
        state.homeFilter = homeFilterBtn.dataset.homeFilter;
        renderCurrentView();
        return;
      }

      const savedFilterBtn = e.target.closest('[data-saved-filter]');
      if (savedFilterBtn) {
        state.savedFilter = savedFilterBtn.dataset.savedFilter;
        renderCurrentView();
        return;
      }

      if (e.target.closest('#clear-artist-chip')) {
        state.selectedArtistFilter = 'all';
        renderCurrentView();
        return;
      }

      if (e.target.closest('#home-shuffle-btn')) {
        const filtered = getFilteredHomeTracks();
        if (filtered.length) {
          const shuffled = shuffleArray(filtered);
          player.shuffleEnabled = true;
          playTrack(shuffled[0].releaseId, shuffled[0].trackIndex, shuffled);
        }
        return;
      }

      const homeTrackRow = e.target.closest('[data-home-play]');
      if (homeTrackRow) {
        const filtered = getFilteredHomeTracks();
        playTrack(homeTrackRow.dataset.homePlay, Number(homeTrackRow.dataset.homeIndex), filtered);
        return;
      }

      const saveBtn = e.target.closest('[data-toggle-save]');
      if (saveBtn) {
        e.stopPropagation();
        toggleSaveRelease(saveBtn.dataset.toggleSave);
        return;
      }

      const dlBtn = e.target.closest('[data-open-download]');
      if (dlBtn) {
        e.stopPropagation();
        openDownloadModal(dlBtn.dataset.openDownload);
        return;
      }

      const jumpArtist = e.target.closest('[data-filter-artist]');
      if (jumpArtist) {
        e.stopPropagation();
        state.selectedArtistFilter = jumpArtist.dataset.filterArtist;
        navigateTo('discover');
        return;
      }

      const catalogBtn = e.target.closest('[data-catalog-filter]');
      if (catalogBtn) {
        state.catalogFilter = catalogBtn.dataset.catalogFilter;
        renderCurrentView();
        return;
      }

      const openRel = e.target.closest('[data-open-release]');
      if (openRel) {
        navigateTo('detail', { releaseId: openRel.dataset.openRelease });
        return;
      }

      const backBtn = e.target.closest('#detail-back-btn');
      if (backBtn) {
        navigateTo(state.previousView || 'discover');
        return;
      }

      const detailPlay = e.target.closest('[data-detail-play]');
      if (detailPlay) {
        const relId = detailPlay.dataset.detailPlay;
        if (player.releaseId === relId) {
          togglePlayPause();
        } else {
          playTrack(relId, 0);
        }
        return;
      }

      const trackRow = e.target.closest('[data-play-track]');
      if (trackRow) {
        playTrack(trackRow.dataset.playTrack, Number(trackRow.dataset.trackIndex));
        return;
      }

      const wave = e.target.closest('[data-scrub-release]');
      if (wave) {
        const rect = wave.getBoundingClientRect();
        const ratio = (e.clientX - rect.left) / rect.width;
        seekToRatio(wave.dataset.scrubRelease, ratio);
        return;
      }

      const goView = e.target.closest('[data-go-view]');
      if (goView) {
        navigateTo(goView.dataset.goView);
        return;
      }

      if (e.target.closest('#reset-discover-btn')) {
        state.homeFilter = 'all';
        state.selectedArtistFilter = 'all';
        state.globalSearch = '';
        state.searchOpen = false;
        renderCurrentView();
        return;
      }

      if (e.target.closest('#clear-downloads-btn')) {
        state.downloadHistory = [];
        persistState();
        renderCurrentView();
        showToast('Download history cleared');
      }
    });

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        if (state.showQueueModal) {
          closeQueue();
        } else if (state.showNowPlaying) {
          state.showNowPlaying = false;
          updateNowPlayingOverlay();
        } else {
          const drawerOpen = document.getElementById('nav-drawer').classList.contains('open');
          const dlOpen = !document.getElementById('download-modal-backdrop').hidden;
          const authOpen = !document.getElementById('auth-modal-backdrop').hidden;
          closeDrawer();
          closeDownloadModal();
          closeAuthModal();
          if (!drawerOpen && !dlOpen && !authOpen && state.searchOpen) {
            state.searchOpen = false;
            state.globalSearch = '';
            renderCurrentView();
          }
        }
      }
    });
  }

  async function loadRemoteCatalog() {
    if (!API_BASE) {
      catalogLoading = false;
      return;
    }
    catalogLoading = true;
    catalogError = '';
    renderCurrentView();
    try {
      const res = await fetch(`${API_BASE.replace(/\/+$/, '')}/api/catalog`);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      ARTISTS = Array.isArray(data.artists) ? data.artists : [];
      RELEASES = Array.isArray(data.releases) ? data.releases : [];
    } catch (err) {
      catalogError = err?.message || 'Failed to reach catalog API';
    } finally {
      catalogLoading = false;
      renderCurrentView();
    }
  }

  /* ------------------------------------------------------------------------
     10. Boot
     ------------------------------------------------------------------------ */

  initEvents();
  renderCurrentView();
  loadRemoteCatalog();
})();
