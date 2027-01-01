/* ==========================================================================
   RnBStar — Simplified Music + Downloads + Local Audio Playback (1K Theme)
   ========================================================================== */

(() => {
  'use strict';

  const API_BASE = window.RNBSTAR_API_BASE || localStorage.getItem('rnbstar_api_base') || 'https://rnbstar-api.1archarisma.workers.dev';

  let ARTISTS = [];
  let RELEASES = [];
  let LOCAL_TRACKS = [];
  let catalogLoading = Boolean(API_BASE);
  let catalogError = '';

  const STORAGE_KEY = 'rnbstar_state_v3';

  function loadPersisted() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY) || localStorage.getItem('rnbstar_state_v2');
      if (!raw) return null;
      return JSON.parse(raw);
    } catch {
      return null;
    }
  }

  const persisted = loadPersisted();

  const state = {
    view: 'discover', // discover | downloads | contact | detail
    previousView: 'discover',
    selectedReleaseId: null,
    homeFilter: 'all', // 'all' | 'online' | 'local'
    searchOpen: false,
    globalSearch: '',
    downloadHistory: Array.isArray(persisted?.downloadHistory) ? persisted.downloadHistory : [],
    user: persisted?.user || null,
    showNowPlaying: false,
    showQueueModal: false,
    contactMessage: '',
    contactSending: false,
    contactSent: false,
  };

  function persistState() {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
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

  function getOnlineTracks() {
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
          formatLabel: 'FLAC',
          audioUrl: track.audioUrl || '',
          lyricsLines: getReleaseLyrics(rel, track),
          isLocal: false,
        });
      });
    });
    return items;
  }

  function getAllTracks() {
    return [...getOnlineTracks(), ...LOCAL_TRACKS];
  }

  function findTrackByKey(trackKey) {
    if (!trackKey) return null;
    return getAllTracks().find((t) => t.key === trackKey) || null;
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
     Audio Player Engine (Online FLAC + Local Browser Audio Files)
     ------------------------------------------------------------------------ */

  const audioEl = new Audio();
  audioEl.preload = 'metadata';

  const player = {
    trackKey: null,
    releaseId: null,
    trackIndex: 0,
    isPlaying: false,
    currentTime: 0,
    queue: [], // Array of track keys
    baseQueue: [],
    shuffleEnabled: false,
    repeatMode: 'off', // 'off' | 'all' | 'one'
    isScrubbing: false,
    tickTimer: null,
  };

  function getCurrentTrackItem() {
    if (!player.trackKey) return null;
    const item = findTrackByKey(player.trackKey);
    if (!item) return null;
    return {
      ...item,
      duration: Number(item.duration || (Number.isFinite(audioEl.duration) ? audioEl.duration : 0)),
    };
  }

  function getQueueIndex() {
    return player.queue.indexOf(player.trackKey);
  }

  function ensureQueue() {
    if (!player.queue.length) {
      const allKeys = getAllTracks().map((t) => t.key);
      player.baseQueue = allKeys.slice();
      player.queue = player.shuffleEnabled ? shuffleArray(allKeys) : allKeys;
    }
  }

  audioEl.addEventListener('timeupdate', () => {
    if (!audioEl.paused && !player.isScrubbing) {
      player.currentTime = audioEl.currentTime;
      updatePlaybackUI();
    }
  });

  audioEl.addEventListener('loadedmetadata', () => {
    const item = findTrackByKey(player.trackKey);
    if (item && item.isLocal && Number.isFinite(audioEl.duration) && audioEl.duration > 0) {
      item.duration = Math.round(audioEl.duration);
    }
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
    const item = getCurrentTrackItem();
    if (!item) {
      player.isPlaying = false;
      updatePlaybackUI();
      return;
    }

    if (item.audioUrl) {
      if (audioEl.src !== item.audioUrl) {
        audioEl.src = item.audioUrl;
      }
      audioEl.currentTime = player.currentTime;
      audioEl.play().catch(() => {
        player.isPlaying = false;
        updatePlaybackUI();
      });
      return;
    }

    player.tickTimer = setInterval(() => {
      if (!player.isPlaying || player.isScrubbing) return;
      const t = getCurrentTrackItem();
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
    if (!getCurrentTrackItem()) return;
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

  function playTrackByKey(trackKey, queueItems = null) {
    const item = findTrackByKey(trackKey);
    if (!item) return;

    if (Array.isArray(queueItems) && queueItems.length) {
      const keys = queueItems.map((q) => (typeof q === 'string' ? q : q.key));
      player.baseQueue = keys.slice();
      player.queue = keys.slice();
    } else {
      ensureQueue();
    }

    if (player.trackKey === item.key) {
      togglePlayPause();
      return;
    }

    player.trackKey = item.key;
    player.releaseId = item.isLocal ? null : item.releaseId;
    player.trackIndex = item.trackIndex || 0;
    player.currentTime = 0;
    player.isPlaying = true;
    startTrackPlayback();
    updatePlaybackUI();
    if (state.view === 'discover' || (state.view === 'detail' && state.selectedReleaseId === item.releaseId)) {
      renderCurrentView();
    }
  }

  function playTrack(releaseId, trackIndex = 0, queueSource = null) {
    playTrackByKey(`${releaseId}::${trackIndex}`, queueSource);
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

    const nextKey = player.queue[nextIdx];
    const nextItem = findTrackByKey(nextKey);
    if (!nextItem) return;

    player.trackKey = nextItem.key;
    player.releaseId = nextItem.isLocal ? null : nextItem.releaseId;
    player.trackIndex = nextItem.trackIndex || 0;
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
    const prevKey = player.queue[prevIdx];
    const prevItem = findTrackByKey(prevKey);
    if (!prevItem) return;

    player.trackKey = prevItem.key;
    player.releaseId = prevItem.isLocal ? null : prevItem.releaseId;
    player.trackIndex = prevItem.trackIndex || 0;
    player.currentTime = 0;
    player.isPlaying = true;
    startTrackPlayback();
    updatePlaybackUI();
    if (state.view === 'discover' || state.view === 'detail') {
      renderCurrentView();
    }
  }

  function seekToSeconds(seconds) {
    const item = getCurrentTrackItem();
    if (!item) return;
    const duration = item.duration || 0;
    player.currentTime = Math.max(0, Math.min(duration || seconds, seconds));
    if (item.audioUrl && audioEl.src === item.audioUrl) {
      audioEl.currentTime = player.currentTime;
    }
    updatePlaybackUI();
  }

  function seekToRatio(releaseId, ratio) {
    const rel = getRelease(releaseId);
    if (!rel || !rel.tracks.length) return;
    const clamped = Math.max(0, Math.min(1, ratio));
    const targetKey = player.releaseId === releaseId ? player.trackKey : `${releaseId}::0`;
    const item = findTrackByKey(targetKey);
    if (!item) return;

    player.trackKey = item.key;
    player.releaseId = item.releaseId;
    player.trackIndex = item.trackIndex;
    const duration = item.duration || (Number.isFinite(audioEl.duration) ? audioEl.duration : 0);
    player.currentTime = clamped * duration;
    if (item.audioUrl && audioEl.src === item.audioUrl) {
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
      const currentKey = player.trackKey;
      const rest = player.queue.filter((k) => k !== currentKey);
      player.queue = currentKey ? [currentKey, ...shuffleArray(rest)] : shuffleArray(player.queue);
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

  function handleLocalFilesSelected(fileList) {
    const files = Array.from(fileList || []).filter((f) => {
      const name = String(f.name || '').toLowerCase();
      return (f.type && f.type.startsWith('audio/')) || /\.(flac|mp3|wav|m4a|ogg|aac|opus)$/i.test(name);
    });
    if (!files.length) {
      showToast('No supported audio files selected');
      return;
    }

    files.forEach((file) => {
      const objectUrl = URL.createObjectURL(file);
      const rawTitle = file.name.replace(/\.[^.]+$/, '') || 'Untitled Audio';
      const ext = (file.name.split('.').pop() || 'AUDIO').toUpperCase();
      const track = {
        key: `local::${Date.now()}::${Math.random().toString(36).slice(2, 7)}`,
        releaseId: '',
        trackIndex: 0,
        title: rawTitle,
        artistId: '',
        artistName: 'Local Music',
        type: 'Local',
        genre: '',
        duration: 0,
        formatLabel: ext,
        audioUrl: objectUrl,
        lyricsLines: [],
        isLocal: true,
      };
      LOCAL_TRACKS.unshift(track);

      const probe = new Audio();
      probe.preload = 'metadata';
      probe.onloadedmetadata = () => {
        if (Number.isFinite(probe.duration) && probe.duration > 0) {
          track.duration = Math.round(probe.duration);
          if (state.view === 'discover') updateActiveViewResults();
          updatePlaybackUI();
        }
      };
      probe.src = objectUrl;
    });

    showToast(`Added ${files.length} local track${files.length === 1 ? '' : 's'}`);
    if (state.view === 'discover') {
      renderCurrentView();
    }
  }

  /* ------------------------------------------------------------------------
     UI Helpers & Icons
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
    download: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 4v11"></path><polyline points="7.5,11 12,15.5 16.5,11"></polyline><path d="M5 19h14"></path></svg>',
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="19" y1="12" x2="5" y2="12"></line><polyline points="11,6 5,12 11,18"></polyline></svg>',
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
    const dlEl = document.getElementById('drawer-downloads-count');
    if (dlEl) {
      dlEl.textContent = state.downloadHistory.length ? String(state.downloadHistory.length) : '';
    }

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

    const dlBtn = document.getElementById('np-download-btn');
    if (dlBtn) {
      dlBtn.hidden = Boolean(item.isLocal);
    }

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
    document.getElementById('mini-artist').textContent = item.artistName;
    document.getElementById('mini-progress-fill').style.width = `${(ratio * 100).toFixed(2)}%`;

    const miniPlayBtn = document.getElementById('mini-play-btn');
    miniPlayBtn.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
    miniPlayBtn.setAttribute('aria-label', player.isPlaying ? 'Pause' : 'Play');

    updateNowPlayingOverlay();

    if (state.view === 'detail' && !item.isLocal && state.selectedReleaseId === item.releaseId) {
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
    const queueItems = player.queue.map((k) => allMap.get(k)).filter(Boolean);

    document.getElementById('queue-modal-title').textContent = `Up Next (${queueItems.length})`;
    const listEl = document.getElementById('queue-list');
    listEl.innerHTML = queueItems.length
      ? queueItems
          .map((item) => {
            const active = item.key === player.trackKey;
            return `
              <button type="button" class="queue-item ${active ? 'active' : ''}" data-queue-play-key="${escapeHtml(item.key)}">
                <span class="queue-item-title">${escapeHtml(item.title)}</span>
                <span class="queue-item-dur num">${formatTime(item.duration)}</span>
              </button>
            `;
          })
          .join('')
      : '<p class="auth-note" style="margin:0">No tracks in queue.</p>';
  }

  /* ------------------------------------------------------------------------
     Views
     ------------------------------------------------------------------------ */

  function renderAudioTrackRow(item) {
    const isCurrent = player.trackKey === item.key;
    const isPlaying = isCurrent && player.isPlaying;

    return `
      <button
        type="button"
        class="audio-track-row ${isCurrent ? 'current' : ''}"
        data-home-play-key="${escapeHtml(item.key)}"
      >
        <span class="track-icon-box" aria-hidden="true">
          ${isPlaying ? ICONS.graphicEq : ICONS.musicNote}
        </span>
        <span class="track-row-body">
          <span class="track-row-name">${escapeHtml(item.title)}</span>
          <span class="track-row-sub">
            <span class="track-row-artist">${escapeHtml(item.artistName)}</span>
          </span>
        </span>
        <span class="track-row-duration num">${formatTime(item.duration)}</span>
      </button>
    `;
  }

  function getFilteredHomeTracks() {
    const allTracks = getAllTracks();
    const needle = state.globalSearch.trim().toLowerCase();
    return allTracks.filter((track) => {
      const matchesSource =
        state.homeFilter === 'all' ||
        (state.homeFilter === 'online' && !track.isLocal) ||
        (state.homeFilter === 'local' && track.isLocal);
      const matchesQuery =
        !needle ||
        track.title.toLowerCase().includes(needle) ||
        track.artistName.toLowerCase().includes(needle) ||
        track.genre.toLowerCase().includes(needle);
      return matchesSource && matchesQuery;
    });
  }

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
    const hasActiveFilter = state.homeFilter !== 'all' || Boolean(state.globalSearch.trim());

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
    if (state.homeFilter === 'local' && !state.globalSearch.trim()) {
      return `
        <div class="music-empty-state">
          <div class="music-empty-icon">${ICONS.musicNote}</div>
          <h3 class="music-empty-title">No local music loaded</h3>
          <p class="music-empty-desc">Select audio files from your device to play them in RnBStar.</p>
          <button type="button" class="btn-primary music-empty-action" data-add-local>Add Local Audio Files</button>
        </div>
      `;
    }
    return `
      <div class="music-empty-state">
        <div class="music-empty-icon">${ICONS.musicNote}</div>
        <h3 class="music-empty-title">${catalogError && state.homeFilter !== 'local' ? 'Could not load catalog' : hasActiveFilter ? 'No matching tracks found' : 'No audio files found'}</h3>
        <p class="music-empty-desc">${
          hasActiveFilter
            ? 'Try clearing your search or switching filters.'
            : 'RnBStar releases and local songs will appear here.'
        }</p>
        ${
          hasActiveFilter
            ? '<button type="button" class="btn-ghost-sm music-empty-action" id="reset-discover-btn">Show All Music</button>'
            : '<button type="button" class="btn-ghost-sm music-empty-action" data-add-local>+ Add Local Audio</button>'
        }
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
    }
  }

  function renderDiscoverView() {
    const onlineCount = getOnlineTracks().length;
    const localCount = LOCAL_TRACKS.length;
    const allTracks = getAllTracks();
    const filteredTracks = getFilteredHomeTracks();
    const searchActive = state.searchOpen || Boolean(state.globalSearch.trim());

    const controlsHtml = `
      <div class="music-controls-row">
        <div class="music-chips-scroll" role="tablist" aria-label="Filter music">
          <button type="button" class="music-chip num ${state.homeFilter === 'all' ? 'active' : ''}" data-home-filter="all">All (${allTracks.length})</button>
          <button type="button" class="music-chip num ${state.homeFilter === 'online' ? 'active' : ''}" data-home-filter="online">RnBStar (${onlineCount})</button>
          <button type="button" class="music-chip num ${state.homeFilter === 'local' ? 'active' : ''}" data-home-filter="local">Local (${localCount})</button>
          <button type="button" class="music-chip" data-add-local>+ Local</button>
          <button type="button" class="music-chip music-chip--search ${searchActive ? 'active' : ''}" data-toggle-search aria-expanded="${state.searchOpen}" aria-controls="view-search-bar">
            ${ICONS.searchOpen}<span>Search</span>
          </button>
        </div>
        <button type="button" class="music-shuffle-btn" id="home-shuffle-btn" aria-label="Shuffle play" ${filteredTracks.length ? '' : 'hidden'}>${ICONS.shuffle}</button>
      </div>
      ${renderViewSearchBar('Filter songs, artists...')}
    `;

    return `${controlsHtml}<div id="view-results">${renderDiscoverResultsHtml(allTracks, filteredTracks)}</div>`;
  }

  function renderDownloadsView() {
    const items = state.downloadHistory;

    return `
      <div class="page-header">
        <div class="page-header-row">
          <div>
            <h1 class="page-title">Downloads</h1>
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
              <p class="empty-state-desc">Every release on RnBStar is 100% free in lossless FLAC.</p>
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
    const isCurrentRel = player.releaseId === rel.id;
    const activeTrack = (isCurrentRel && rel.tracks[player.trackIndex]) || rel.tracks[0];
    const activeTime = isCurrentRel ? player.currentTime : 0;
    const duration = activeTrack?.duration || 0;
    const ratio = duration > 0 ? Math.min(1, activeTime / duration) : 0;
    const barHeights = buildWaveformHeights(rel.id + (activeTrack?.id || ''), 48);
    const playedCount = Math.floor(ratio * barHeights.length);

    const metaLine = isAlbum
      ? `${escapeHtml(rel.genre)} &bull; ${rel.tracks.length} Tracks &bull; ${rel.year}`
      : `${escapeHtml(rel.genre)} &bull; ${formatTime(duration)}`;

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
      : `<p class="single-footer-note">Lossless FLAC &bull; 100% Free</p>`;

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

      <h1 class="detail-title">${escapeHtml(rel.title)}</h1>
      ${artist ? `<div class="detail-artist-btn">${escapeHtml(artist.name)}</div>` : ''}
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
          <span>Free Download (FLAC)</span>
          ${ICONS.download}
        </button>
      </div>

      ${tracklistHtml}
    `;
  }

  function renderContactView() {
    const userHandle = state.user?.handle?.trim() || '';

    if (!userHandle) {
      return `
        <div class="page-header">
          <div class="page-header-row">
            <div>
              <h1 class="page-title">Contact</h1>
              <p class="page-subtitle">Request a song, submit your music, report an issue, or send us a note.</p>
            </div>
          </div>
        </div>
        <section class="contact-card contact-signin-card" aria-label="Sign in required">
          <h2 class="contact-signin-title">Sign in to send a message</h2>
          <p class="contact-signin-desc">Sign in to your RnBStar account so your @handle is attached automatically.</p>
          <button type="button" class="btn-primary-full" data-open-auth>Sign In</button>
        </section>
      `;
    }

    return `
      <div class="page-header">
        <div class="page-header-row">
          <div>
            <h1 class="page-title">Contact</h1>
            <p class="page-subtitle">Request a song, submit your music, report an issue, or send us a note.</p>
          </div>
        </div>
      </div>
      ${
        state.contactSent
          ? '<div class="contact-success" role="status">Message sent. Thanks for reaching out!</div>'
          : ''
      }
      <section class="contact-card" aria-label="Contact form">
        <form id="contact-form" class="contact-form" novalidate>
          <div class="contact-field">
            <label class="field-label" for="contact-sender">Your @handle</label>
            <input
              type="text"
              id="contact-sender"
              class="text-input"
              value="${escapeHtml(userHandle)}"
              readonly
              aria-readonly="true"
            />
          </div>
          <div class="contact-field">
            <label class="field-label" for="contact-message">Message</label>
            <textarea
              id="contact-message"
              class="text-input textarea-input"
              rows="5"
              maxlength="1500"
              placeholder="Request a track, submit music, report an issue, or say hello..."
              required
            >${escapeHtml(state.contactMessage)}</textarea>
          </div>
          <button type="submit" class="btn-primary-full" id="contact-submit-btn" ${state.contactSending ? 'disabled' : ''}>
            ${state.contactSending ? 'Sending...' : 'Send Message'}
          </button>
        </form>
      </section>
    `;
  }

  function renderCurrentView() {
    const container = document.getElementById('app-view');
    let html = '';

    switch (state.view) {
      case 'downloads':
        html = renderDownloadsView();
        break;
      case 'contact':
        html = renderContactView();
        break;
      case 'detail':
        html = renderDetailView();
        break;
      case 'discover':
      default:
        html = renderDiscoverView();
    }

    container.innerHTML = html;
    updateDrawerCounts();
    updatePlaybackUI();
  }

  function navigateTo(viewName, opts = {}) {
    if (viewName === 'detail') {
      if (state.view !== 'detail') state.previousView = state.view;
      state.selectedReleaseId = opts.releaseId;
    } else {
      state.selectedReleaseId = null;
    }
    if (viewName === 'contact') {
      state.contactSent = false;
    }
    if (!state.globalSearch.trim()) state.searchOpen = false;
    state.view = ['discover', 'downloads', 'contact', 'detail'].includes(viewName) ? viewName : 'discover';
    closeDrawer();
    renderCurrentView();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  async function submitContactForm() {
    if (state.contactSending) return;
    const sender = state.user?.handle?.trim() || '';
    const message = state.contactMessage.trim();

    if (!sender) {
      openAuthModal();
      return;
    }
    if (message.length < 3) {
      showToast('Message must be at least 3 characters.');
      return;
    }

    state.contactSending = true;
    state.contactSent = false;
    renderCurrentView();

    try {
      const res = await fetch(`${API_BASE.replace(/\/+$/, '')}/api/contact`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          sender,
          message,
          source: 'web',
        }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        throw new Error(data.error || `Failed to send message (${res.status})`);
      }
      state.contactMessage = '';
      state.contactSent = true;
      showToast('Message sent!');
    } catch (err) {
      showToast(err?.message || 'Could not send message. Try again.');
    } finally {
      state.contactSending = false;
      if (state.view === 'contact') {
        renderCurrentView();
      }
    }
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
      if (!drawer.classList.contains('open')) backdrop.hidden = true;
    }, 230);
  }

  function triggerFlacDownload(releaseId) {
    const rel = getRelease(releaseId);
    if (!rel) return;
    const artist = getArtist(rel.artistId);
    const activeTrack =
      player.releaseId === rel.id ? rel.tracks?.[player.trackIndex] || rel.tracks?.[0] : rel.tracks?.[0];
    const downloadUrl =
      activeTrack?.downloads?.flac ||
      rel.downloads?.flac ||
      activeTrack?.audioUrl ||
      rel.tracks?.[0]?.audioUrl ||
      null;

    if (!downloadUrl) {
      showToast('No downloadable FLAC file attached yet');
      return;
    }

    const a = document.createElement('a');
    a.href = downloadUrl;
    a.download = `${artist ? `${artist.name} - ` : ''}${rel.title}.flac`;
    document.body.appendChild(a);
    a.click();
    a.remove();

    const now = new Date();
    const stamp = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    state.downloadHistory.unshift({
      id: `${Date.now()}`,
      releaseId: rel.id,
      title: rel.title,
      artistName: artist ? artist.name : '',
      format: 'FLAC',
      downloadedAt: `Today, ${stamp}`,
    });
    if (state.downloadHistory.length > 50) state.downloadHistory.pop();
    persistState();
    updateDrawerCounts();
    showToast(`Downloading ${rel.title} (FLAC)`);
    if (state.view === 'downloads') renderCurrentView();
  }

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

  function initEvents() {
    const localInput = document.getElementById('local-music-input');
    if (localInput) {
      localInput.addEventListener('change', (e) => {
        handleLocalFilesSelected(e.target.files);
        e.target.value = '';
      });
    }

    document.getElementById('brand-home-btn').addEventListener('click', () => navigateTo('discover'));
    document.getElementById('drawer-brand-btn').addEventListener('click', () => navigateTo('discover'));

    document.getElementById('menu-open-btn').addEventListener('click', openDrawer);
    document.getElementById('menu-close-btn').addEventListener('click', closeDrawer);
    document.getElementById('nav-drawer-backdrop').addEventListener('click', closeDrawer);

    document.querySelectorAll('.drawer-nav-item').forEach((btn) => {
      btn.addEventListener('click', () => navigateTo(btn.dataset.nav));
    });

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
      if (getCurrentTrackItem()) {
        state.showNowPlaying = true;
        updateNowPlayingOverlay();
      }
    });
    miniTrigger.addEventListener('keydown', (e) => {
      if ((e.key === 'Enter' || e.key === ' ') && getCurrentTrackItem()) {
        e.preventDefault();
        state.showNowPlaying = true;
        updateNowPlayingOverlay();
      }
    });

    document.getElementById('np-close-btn').addEventListener('click', () => {
      state.showNowPlaying = false;
      updateNowPlayingOverlay();
    });
    document.getElementById('np-queue-btn').addEventListener('click', () => {
      state.showQueueModal = true;
      renderQueueModal();
    });
    document.getElementById('np-download-btn').addEventListener('click', () => {
      if (player.releaseId) triggerFlacDownload(player.releaseId);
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
      seekToSeconds((Number(e.target.value) / 1000) * item.duration);
    });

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
      const row = e.target.closest('[data-queue-play-key]');
      if (!row) return;
      playTrackByKey(row.dataset.queuePlayKey, player.queue);
      closeQueue();
    });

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
      if (state.view === 'contact') {
        renderCurrentView();
      }
    });

    document.getElementById('drawer-signout-btn').addEventListener('click', () => {
      state.user = null;
      persistState();
      updateDrawerCounts();
      showToast('Signed out');
      if (state.view === 'contact') {
        renderCurrentView();
      }
    });

    const appViewEl = document.getElementById('app-view');

    appViewEl.addEventListener('input', (e) => {
      if (e.target.id === 'global-search-input') {
        state.globalSearch = e.target.value;
        const clearBtn = document.getElementById('global-search-clear');
        if (clearBtn) clearBtn.hidden = !state.globalSearch;
        updateActiveViewResults();
        return;
      }
      if (e.target.id === 'contact-message') {
        state.contactMessage = e.target.value;
        state.contactSent = false;
      }
    });

    appViewEl.addEventListener('submit', (e) => {
      if (e.target.id === 'contact-form') {
        e.preventDefault();
        submitContactForm();
      }
    });

    appViewEl.addEventListener('click', (e) => {
      if (e.target.closest('[data-open-auth]')) {
        openAuthModal();
        return;
      }
      if (e.target.closest('[data-add-local]')) {
        document.getElementById('local-music-input')?.click();
        return;
      }

      if (e.target.closest('[data-toggle-search]')) {
        state.searchOpen = !state.searchOpen;
        if (!state.searchOpen) state.globalSearch = '';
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

      if (e.target.closest('#home-shuffle-btn')) {
        const filtered = getFilteredHomeTracks();
        if (filtered.length) {
          const shuffled = shuffleArray(filtered);
          player.shuffleEnabled = true;
          playTrackByKey(shuffled[0].key, shuffled);
        }
        return;
      }

      const homeTrackRow = e.target.closest('[data-home-play-key]');
      if (homeTrackRow) {
        const filtered = getFilteredHomeTracks();
        playTrackByKey(homeTrackRow.dataset.homePlayKey, filtered);
        return;
      }

      const dlBtn = e.target.closest('[data-open-download]');
      if (dlBtn) {
        e.stopPropagation();
        triggerFlacDownload(dlBtn.dataset.openDownload);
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
        if (player.releaseId === relId) togglePlayPause();
        else playTrack(relId, 0);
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
        seekToRatio(wave.dataset.scrubRelease, (e.clientX - rect.left) / rect.width);
        return;
      }

      const goView = e.target.closest('[data-go-view]');
      if (goView) {
        navigateTo(goView.dataset.goView);
        return;
      }

      if (e.target.closest('#reset-discover-btn')) {
        state.homeFilter = 'all';
        state.globalSearch = '';
        state.searchOpen = false;
        renderCurrentView();
        return;
      }

      if (e.target.closest('#clear-downloads-btn')) {
        state.downloadHistory = [];
        persistState();
        renderCurrentView();
        showToast('Downloads cleared');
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
          const authOpen = !document.getElementById('auth-modal-backdrop').hidden;
          closeDrawer();
          closeAuthModal();
          if (!drawerOpen && !authOpen && state.searchOpen) {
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
      if (state.view !== 'contact') {
        renderCurrentView();
      }
    }
  }

  initEvents();
  renderCurrentView();
  loadRemoteCatalog();
})();
