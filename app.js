/* ==========================================================================
   RnBStar — Interactive Bandcamp-Style Free R&B Streaming & Download App
   100% self-contained with Web Audio API Neo-Soul / Ambient R&B Synth Engine
   ========================================================================== */

(() => {
  'use strict';

  /* ------------------------------------------------------------------------
     1. Catalog Data (Artists & Releases)
     ------------------------------------------------------------------------ */

  const ARTISTS = [
    {
      id: 'kaelen-vance',
      name: 'Kaelen Vance',
      genre: 'Neo-Soul',
      location: 'Toronto',
      palette: ['#28364e', '#6ea4d8', '#141b29'],
      initials: 'KV',
    },
    {
      id: 'aveline-thorne',
      name: 'Aveline Thorne',
      genre: 'Ambient R&B',
      location: 'London',
      palette: ['#232f48', '#8b7ae6', '#111622'],
      initials: 'AT',
    },
    {
      id: 'maya-lin',
      name: 'Maya Lin',
      genre: 'Alt R&B',
      location: 'Los Angeles',
      palette: ['#422a24', '#e08955', '#171217'],
      initials: 'ML',
    },
    {
      id: 'aris-thorne',
      name: 'Aris Thorne',
      genre: 'Bedroom Soul',
      location: 'Chicago',
      palette: ['#1d3538', '#4cc9f0', '#10181d'],
      initials: 'AR',
    },
    {
      id: 'nova-bloom',
      name: 'Nova Bloom',
      genre: 'Quiet Storm',
      location: 'Atlanta',
      palette: ['#32233d', '#c484d8', '#14111b'],
      initials: 'NB',
    },
  ];

  const RELEASES = [
    {
      id: 'midnight-velvet',
      title: 'MIDNIGHT VELVET',
      artistId: 'kaelen-vance',
      type: 'Album',
      genre: 'Neo-Soul',
      year: 2026,
      artVariant: 'studio',
      bpm: 78,
      chords: [
        [220.0, 261.63, 329.63, 392.0, 493.88],
        [174.61, 220.0, 261.63, 329.63, 392.0],
        [196.0, 246.94, 293.66, 349.23, 440.0],
        [164.81, 196.0, 246.94, 293.66, 392.0],
      ],
      tracks: [
        { id: 'mv-1', title: 'Midnight Velvet', duration: 252 },
        { id: 'mv-2', title: 'Velvet Horizon', duration: 228 },
        { id: 'mv-3', title: 'Neon Rain', duration: 245 },
        { id: 'mv-4', title: 'Slow Burn', duration: 212 },
        { id: 'mv-5', title: 'Blue Hour Tape', duration: 198 },
        { id: 'mv-6', title: 'Satin Smoke', duration: 236 },
        { id: 'mv-7', title: '2AM Rhodes', duration: 204 },
        { id: 'mv-8', title: 'Fade to Indigo', duration: 268 },
      ],
    },
    {
      id: 'silk-and-static',
      title: 'SILK & STATIC',
      artistId: 'aveline-thorne',
      type: 'Single',
      genre: 'Ambient R&B',
      year: 2026,
      artVariant: 'rainstreet',
      bpm: 72,
      chords: [
        [196.0, 233.08, 293.66, 349.23, 440.0],
        [155.56, 196.0, 233.08, 293.66, 349.23],
        [174.61, 207.65, 261.63, 311.13, 392.0],
        [146.83, 174.61, 220.0, 261.63, 349.23],
      ],
      tracks: [{ id: 'ss-1', title: 'Silk & Static', duration: 234 }],
    },
    {
      id: 'after-hours',
      title: 'AFTER HOURS',
      artistId: 'maya-lin',
      type: 'Single',
      genre: 'Alt R&B',
      year: 2026,
      artVariant: 'amberroom',
      bpm: 84,
      chords: [
        [246.94, 293.66, 369.99, 440.0, 554.37],
        [196.0, 246.94, 293.66, 369.99, 440.0],
        [220.0, 277.18, 329.63, 392.0, 493.88],
        [185.0, 220.0, 277.18, 329.63, 440.0],
      ],
      tracks: [{ id: 'ah-1', title: 'After Hours', duration: 218 }],
    },
    {
      id: 'echoes',
      title: 'ECHOES',
      artistId: 'maya-lin',
      type: 'Single',
      genre: 'R&B',
      year: 2026,
      artVariant: 'vinyl',
      bpm: 80,
      chords: [
        [207.65, 246.94, 311.13, 369.99, 466.16],
        [164.81, 207.65, 246.94, 311.13, 369.99],
        [185.0, 233.08, 277.18, 329.63, 415.3],
        [155.56, 185.0, 233.08, 277.18, 369.99],
      ],
      tracks: [{ id: 'ec-1', title: 'Echoes', duration: 206 }],
    },
    {
      id: 'glass-balcony',
      title: 'GLASS BALCONY',
      artistId: 'aris-thorne',
      type: 'Album',
      genre: 'Bedroom Soul',
      year: 2026,
      artVariant: 'skyline',
      bpm: 76,
      chords: [
        [174.61, 220.0, 261.63, 329.63, 392.0],
        [164.81, 196.0, 246.94, 293.66, 392.0],
        [146.83, 174.61, 220.0, 261.63, 329.63],
        [196.0, 246.94, 293.66, 349.23, 440.0],
      ],
      tracks: [
        { id: 'gb-1', title: 'Glass Balcony', duration: 221 },
        { id: 'gb-2', title: 'Warm Static', duration: 194 },
        { id: 'gb-3', title: 'Late Train Home', duration: 240 },
        { id: 'gb-4', title: 'Corner Store Lights', duration: 208 },
        { id: 'gb-5', title: 'Quiet Morning', duration: 263 },
      ],
    },
    {
      id: 'velvet-tide',
      title: 'VELVET TIDE',
      artistId: 'nova-bloom',
      type: 'Album',
      genre: 'Quiet Storm',
      year: 2026,
      artVariant: 'dusk',
      bpm: 70,
      chords: [
        [233.08, 277.18, 349.23, 415.3, 523.25],
        [185.0, 233.08, 277.18, 349.23, 415.3],
        [207.65, 261.63, 311.13, 369.99, 466.16],
        [174.61, 207.65, 261.63, 311.13, 415.3],
      ],
      tracks: [
        { id: 'vt-1', title: 'Velvet Tide', duration: 248 },
        { id: 'vt-2', title: 'Moonlit Drive', duration: 230 },
        { id: 'vt-3', title: 'Indigo Haze', duration: 215 },
        { id: 'vt-4', title: 'Soft Focus', duration: 256 },
      ],
    },
    {
      id: 'amber-lounge',
      title: 'AMBER LOUNGE',
      artistId: 'kaelen-vance',
      type: 'Single',
      genre: 'Neo-Soul',
      year: 2026,
      artVariant: 'lounge',
      bpm: 82,
      chords: [
        [220.0, 277.18, 329.63, 392.0, 493.88],
        [196.0, 246.94, 293.66, 369.99, 440.0],
        [174.61, 220.0, 261.63, 329.63, 392.0],
        [164.81, 196.0, 246.94, 293.66, 392.0],
      ],
      tracks: [{ id: 'al-1', title: 'Amber Lounge', duration: 229 }],
    },
    {
      id: 'mist-and-gold',
      title: 'MIST & GOLD',
      artistId: 'aveline-thorne',
      type: 'Single',
      genre: 'Ambient R&B',
      year: 2025,
      artVariant: 'mist',
      bpm: 74,
      chords: [
        [185.0, 220.0, 277.18, 329.63, 415.3],
        [146.83, 185.0, 220.0, 277.18, 329.63],
        [164.81, 207.65, 246.94, 311.13, 369.99],
        [138.59, 164.81, 207.65, 246.94, 329.63],
      ],
      tracks: [{ id: 'mg-1', title: 'Mist & Gold', duration: 242 }],
    },
  ];

  /* ------------------------------------------------------------------------
     2. Persistence & App State
     ------------------------------------------------------------------------ */

  const STORAGE_KEY = 'rnbstar_state_v1';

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
    view: 'discover', // discover | artists | catalog | saved | followed | downloads | detail
    previousView: 'discover',
    selectedReleaseId: null,
    selectedArtistFilter: 'all', // 'all' or artistId
    catalogFilter: 'all', // 'all' | 'Single' | 'Album'
    globalSearch: '',
    artistSearch: '',
    savedIds: persisted?.savedIds || ['midnight-velvet', 'silk-and-static', 'echoes'],
    followedIds: persisted?.followedIds || ['kaelen-vance', 'aris-thorne'],
    downloadHistory: persisted?.downloadHistory || [],
    user: persisted?.user || null, // { name, handle } or null (starts unauthenticated per 1K Theme)
    pendingDownloadReleaseId: null,
  };

  function persistState() {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          savedIds: state.savedIds,
          followedIds: state.followedIds,
          downloadHistory: state.downloadHistory,
          user: state.user,
        })
      );
    } catch {
      // Ignore storage quota issues
    }
  }

  function getArtist(artistId) {
    return ARTISTS.find((a) => a.id === artistId) || ARTISTS[0];
  }

  function getRelease(releaseId) {
    return RELEASES.find((r) => r.id === releaseId) || RELEASES[0];
  }

  function getArtistReleaseCount(artistId) {
    return RELEASES.filter((r) => r.artistId === artistId).length;
  }

  /* ------------------------------------------------------------------------
     3. Atmospheric Artwork & Avatar SVG Generators (Zero External Deps)
     ------------------------------------------------------------------------ */

  function renderCoverSVG(variant, className = 'release-cover-art') {
    const configs = {
      studio: `
        <defs>
          <linearGradient id="g-st" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#191f31"/>
            <stop offset="50%" stop-color="#2c2944"/>
            <stop offset="100%" stop-color="#111521"/>
          </linearGradient>
          <radialGradient id="gl-st" cx="55%" cy="48%" r="48%">
            <stop offset="0%" stop-color="#83b4e3" stop-opacity="0.34"/>
            <stop offset="100%" stop-color="#111521" stop-opacity="0"/>
          </radialGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-st)"/>
        <rect width="480" height="300" fill="url(#gl-st)"/>
        <rect x="44" y="42" width="54" height="118" rx="4" fill="#171b27" stroke="#2f384e" stroke-opacity="0.5"/>
        <rect x="116" y="34" width="58" height="126" rx="4" fill="#1b2030" stroke="#34405a" stroke-opacity="0.45"/>
        <rect x="292" y="44" width="144" height="84" rx="5" fill="#121826" stroke="#6ea4d8" stroke-opacity="0.35"/>
        <ellipse cx="380" cy="64" rx="28" ry="8" fill="#6ea4d8" fill-opacity="0.28"/>
        <rect x="220" y="158" width="218" height="72" rx="6" fill="#181c28" stroke="#39445c"/>
        <rect x="236" y="172" width="186" height="22" rx="3" fill="#232a3b"/>
        <circle cx="268" cy="183" r="3" fill="#6ea4d8"/><circle cx="288" cy="183" r="3" fill="#4cc9f0"/>
        <circle cx="308" cy="183" r="3" fill="#6ea4d8"/><circle cx="328" cy="183" r="3" fill="#f0b429"/>
        <rect x="242" y="106" width="38" height="52" rx="5" fill="#10141d" stroke="#2d364a"/>
        <circle cx="261" cy="136" r="11" fill="#1d2433" stroke="#6ea4d8" stroke-opacity="0.55"/>
        <rect x="384" y="106" width="38" height="52" rx="5" fill="#10141d" stroke="#2d364a"/>
        <circle cx="403" cy="136" r="11" fill="#1d2433" stroke="#6ea4d8" stroke-opacity="0.55"/>
        <line x1="196" y1="98" x2="196" y2="246" stroke="#8b95a7" stroke-width="3"/>
        <rect x="188" y="88" width="16" height="28" rx="8" fill="#6ea4d8" fill-opacity="0.7" stroke="#edf1f7" stroke-opacity="0.5"/>
        <rect x="40" y="188" width="142" height="22" rx="3" fill="#121620" stroke="#354057"/>
      `,
      rainstreet: `
        <defs>
          <linearGradient id="g-rs" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#111624"/>
            <stop offset="52%" stop-color="#1d2538"/>
            <stop offset="100%" stop-color="#0d111a"/>
          </linearGradient>
          <radialGradient id="gl-rs1" cx="38%" cy="32%" r="32%">
            <stop offset="0%" stop-color="#83b4e3" stop-opacity="0.45"/>
            <stop offset="100%" stop-color="#111624" stop-opacity="0"/>
          </radialGradient>
          <radialGradient id="gl-rs2" cx="24%" cy="56%" r="26%">
            <stop offset="0%" stop-color="#8b7ae6" stop-opacity="0.35"/>
            <stop offset="100%" stop-color="#111624" stop-opacity="0"/>
          </radialGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-rs)"/>
        <rect width="480" height="300" fill="url(#gl-rs1)"/>
        <rect width="480" height="300" fill="url(#gl-rs2)"/>
        <polygon points="0,300 218,162 262,162 480,300" fill="#151b28"/>
        <line x1="240" y1="166" x2="240" y2="300" stroke="#6ea4d8" stroke-opacity="0.32" stroke-width="2" stroke-dasharray="10 10"/>
        <rect x="0" y="20" width="128" height="196" fill="#10141f" stroke="#252e42"/>
        <rect x="352" y="14" width="128" height="202" fill="#10141f" stroke="#252e42"/>
        <rect x="82" y="128" width="38" height="58" rx="3" fill="#6ea4d8" fill-opacity="0.22" stroke="#8b7ae6" stroke-opacity="0.6"/>
        <circle cx="182" cy="96" r="7" fill="#edf1f7" fill-opacity="0.9"/>
        <circle cx="288" cy="112" r="5" fill="#4cc9f0" fill-opacity="0.8"/>
        <ellipse cx="182" cy="244" rx="46" ry="6" fill="#6ea4d8" fill-opacity="0.22"/>
        <ellipse cx="288" cy="252" rx="38" ry="5" fill="#4cc9f0" fill-opacity="0.18"/>
      `,
      amberroom: `
        <defs>
          <linearGradient id="g-ar" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#1b1822"/>
            <stop offset="55%" stop-color="#3a241f"/>
            <stop offset="100%" stop-color="#141117"/>
          </linearGradient>
          <radialGradient id="gl-ar" cx="72%" cy="36%" r="44%">
            <stop offset="0%" stop-color="#f09255" stop-opacity="0.45"/>
            <stop offset="100%" stop-color="#141117" stop-opacity="0"/>
          </radialGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-ar)"/>
        <rect width="480" height="300" fill="url(#gl-ar)"/>
        <rect x="38" y="34" width="144" height="148" rx="4" fill="#131926" stroke="#3c2d2a" stroke-width="4"/>
        <line x1="110" y1="34" x2="110" y2="182" stroke="#3c2d2a" stroke-width="4"/>
        <line x1="38" y1="108" x2="182" y2="108" stroke="#3c2d2a" stroke-width="4"/>
        <rect x="302" y="76" width="128" height="6" rx="3" fill="#ff9e68"/>
        <rect x="302" y="92" width="128" height="6" rx="3" fill="#ff9e68" fill-opacity="0.72"/>
        <rect x="236" y="182" width="194" height="84" rx="5" fill="#231919" stroke="#473330"/>
        <rect x="292" y="160" width="84" height="22" rx="3" fill="#151821" stroke="#53403d"/>
        <circle cx="266" cy="166" r="14" fill="#141720" stroke="#624b45"/>
        <circle cx="398" cy="166" r="14" fill="#141720" stroke="#624b45"/>
        <circle cx="96" cy="212" r="16" fill="#f0b429" fill-opacity="0.65"/>
      `,
      vinyl: `
        <defs>
          <linearGradient id="g-vn" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#171b24"/>
            <stop offset="100%" stop-color="#272026"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-vn)"/>
        <rect x="0" y="196" width="480" height="104" fill="#1e191d"/>
        <rect x="92" y="110" width="196" height="122" rx="8" fill="#121620" stroke="#313a4d"/>
        <circle cx="182" cy="171" r="46" fill="#0c0e12" stroke="#384359" stroke-width="2"/>
        <circle cx="182" cy="171" r="32" fill="none" stroke="#262d3b" stroke-width="1.5"/>
        <circle cx="182" cy="171" r="14" fill="#6ea4d8" fill-opacity="0.8"/>
        <circle cx="182" cy="171" r="3" fill="#0c0e12"/>
        <line x1="254" y1="128" x2="212" y2="178" stroke="#8b95a7" stroke-width="3" stroke-linecap="round"/>
        <rect x="314" y="84" width="88" height="134" rx="6" fill="#281f1e" stroke="#473a39"/>
        <circle cx="358" cy="154" r="24" fill="#131720" stroke="#6ea4d8" stroke-opacity="0.5"/>
        <circle cx="358" cy="112" r="11" fill="#131720" stroke="#8b95a7" stroke-opacity="0.45"/>
      `,
      skyline: `
        <defs>
          <linearGradient id="g-sk" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#101824"/>
            <stop offset="60%" stop-color="#192d3d"/>
            <stop offset="100%" stop-color="#0e141c"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-sk)"/>
        <circle cx="362" cy="72" r="34" fill="#4cc9f0" fill-opacity="0.18"/>
        <circle cx="362" cy="72" r="18" fill="#edf1f7" fill-opacity="0.78"/>
        <rect x="28" y="114" width="64" height="156" fill="#101621"/>
        <rect x="106" y="76" width="76" height="194" fill="#131b29"/>
        <rect x="196" y="132" width="68" height="138" fill="#101621"/>
        <rect x="278" y="96" width="82" height="174" fill="#141e2e"/>
        <rect x="374" y="126" width="78" height="144" fill="#101621"/>
        <rect x="0" y="218" width="480" height="82" fill="#0d131d" fill-opacity="0.72"/>
        <line x1="0" y1="218" x2="480" y2="218" stroke="#4cc9f0" stroke-opacity="0.45" stroke-width="2"/>
      `,
      dusk: `
        <defs>
          <linearGradient id="g-dk" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#1b1428"/>
            <stop offset="55%" stop-color="#332042"/>
            <stop offset="100%" stop-color="#101420"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-dk)"/>
        <circle cx="240" cy="144" r="64" fill="#c484d8" fill-opacity="0.22"/>
        <circle cx="240" cy="144" r="36" fill="#6ea4d8" fill-opacity="0.34"/>
        <path d="M0 198 Q120 172 240 198 T480 198 L480 300 L0 300 Z" fill="#131726"/>
        <path d="M0 226 Q140 206 280 226 T480 226 L480 300 L0 300 Z" fill="#0e121c"/>
      `,
      lounge: `
        <defs>
          <linearGradient id="g-lg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#151926"/>
            <stop offset="100%" stop-color="#292329"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-lg)"/>
        <circle cx="140" cy="110" r="95" fill="#f0b429" fill-opacity="0.16"/>
        <circle cx="350" cy="190" r="110" fill="#6ea4d8" fill-opacity="0.18"/>
        <rect x="70" y="176" width="340" height="14" rx="7" fill="#232938"/>
        <rect x="120" y="130" width="90" height="46" rx="6" fill="#171c28" stroke="#6ea4d8" stroke-opacity="0.4"/>
        <rect x="270" y="130" width="90" height="46" rx="6" fill="#171c28" stroke="#f0b429" stroke-opacity="0.4"/>
      `,
      mist: `
        <defs>
          <linearGradient id="g-ms" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#131a26"/>
            <stop offset="50%" stop-color="#212d40"/>
            <stop offset="100%" stop-color="#171b24"/>
          </linearGradient>
        </defs>
        <rect width="480" height="300" fill="url(#g-ms)"/>
        <ellipse cx="160" cy="140" rx="140" ry="60" fill="#6ea4d8" fill-opacity="0.18"/>
        <ellipse cx="330" cy="180" rx="150" ry="65" fill="#f0b429" fill-opacity="0.16"/>
        <line x1="48" y1="224" x2="432" y2="224" stroke="#6ea4d8" stroke-opacity="0.3" stroke-width="1.5"/>
        <circle cx="240" cy="150" r="42" fill="none" stroke="#edf1f7" stroke-opacity="0.28" stroke-width="1.5"/>
      `,
    };

    const body = configs[variant] || configs.studio;
    return `<svg class="${className}" viewBox="0 0 480 300" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${body}</svg>`;
  }

  function renderAvatarSVG(artist) {
    const [c1, c2, c3] = artist.palette;
    return `
      <svg viewBox="0 0 80 80" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
        <defs>
          <linearGradient id="av-${artist.id}" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="${c1}"/>
            <stop offset="100%" stop-color="${c3}"/>
          </linearGradient>
        </defs>
        <rect width="80" height="80" fill="url(#av-${artist.id})"/>
        <circle cx="40" cy="30" r="14" fill="${c2}" fill-opacity="0.34"/>
        <path d="M16 74c2-15 12-23 24-23s22 8 24 23" fill="${c2}" fill-opacity="0.28"/>
        <text x="40" y="47" text-anchor="middle" fill="#EDF1F7" font-size="22" font-weight="700" font-family="-apple-system, BlinkMacSystemFont, Segoe UI, sans-serif">${artist.initials}</text>
      </svg>
    `;
  }

  function formatTime(sec) {
    const s = Math.max(0, Math.floor(sec));
    const m = Math.floor(s / 60);
    const rem = s % 60;
    return `${m}:${rem < 10 ? '0' : ''}${rem}`;
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  /* ------------------------------------------------------------------------
     4. Web Audio API Neo-Soul / R&B Synth Engine
     ------------------------------------------------------------------------ */

  const player = {
    releaseId: RELEASES[0].id,
    trackIndex: 0,
    isPlaying: false,
    currentTime: 84, // Start at 1:24 preview position matching mockup feel
    audioCtx: null,
    masterGain: null,
    stepTimer: null,
    tickTimer: null,
    stepIndex: 0,
  };

  function getCurrentRelease() {
    return getRelease(player.releaseId);
  }

  function getCurrentTrack() {
    const rel = getCurrentRelease();
    return rel.tracks[player.trackIndex] || rel.tracks[0];
  }

  function ensureAudioContext() {
    if (!player.audioCtx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return null;
      player.audioCtx = new AudioCtx();
      player.masterGain = player.audioCtx.createGain();
      player.masterGain.gain.value = 0.22;
      player.masterGain.connect(player.audioCtx.destination);
    }
    if (player.audioCtx.state === 'suspended') {
      player.audioCtx.resume();
    }
    return player.audioCtx;
  }

  function playRhodesChord(ctx, freqs, durationSec) {
    const now = ctx.currentTime;
    const filter = ctx.createBiquadFilter();
    filter.type = 'lowpass';
    filter.frequency.setValueAtTime(1450, now);
    filter.frequency.exponentialRampToValueAtTime(620, now + durationSec);
    filter.connect(player.masterGain);

    freqs.forEach((f, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = idx === 0 ? 'triangle' : 'sine';
      osc.frequency.setValueAtTime(f * (idx === 0 ? 0.5 : 1), now);
      osc.detune.setValueAtTime((idx - 2) * 3.5, now);

      const amp = idx === 0 ? 0.22 : 0.11;
      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.linearRampToValueAtTime(amp, now + 0.045);
      gain.gain.exponentialRampToValueAtTime(0.0008, now + durationSec);

      osc.connect(gain);
      gain.connect(filter);
      osc.start(now);
      osc.stop(now + durationSec + 0.05);
    });
  }

  function playSoftPerc(ctx, isKick) {
    const now = ctx.currentTime;
    if (isKick) {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(118, now);
      osc.frequency.exponentialRampToValueAtTime(42, now + 0.14);
      gain.gain.setValueAtTime(0.32, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.18);
      osc.connect(gain);
      gain.connect(player.masterGain);
      osc.start(now);
      osc.stop(now + 0.2);
    } else {
      // Soft rim / brush hi-hat
      const bufferSize = ctx.sampleRate * 0.05;
      const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
      const data = buffer.getChannelData(0);
      for (let i = 0; i < bufferSize; i++) {
        data[i] = (Math.random() * 2 - 1) * Math.exp(-i / (bufferSize * 0.28));
      }
      const noise = ctx.createBufferSource();
      noise.buffer = buffer;
      const hp = ctx.createBiquadFilter();
      hp.type = 'highpass';
      hp.frequency.value = 4200;
      const gain = ctx.createGain();
      gain.gain.value = 0.07;
      noise.connect(hp);
      hp.connect(gain);
      gain.connect(player.masterGain);
      noise.start(now);
    }
  }

  function startSynthLoop() {
    stopSynthLoop();
    const ctx = ensureAudioContext();
    const rel = getCurrentRelease();
    const beatMs = Math.round((60 / (rel.bpm || 78)) * 1000);
    const stepMs = Math.round(beatMs / 2); // eighth-note groove

    const triggerStep = () => {
      if (!player.isPlaying || !ctx) return;
      const relNow = getCurrentRelease();
      const stepInBar = player.stepIndex % 8;
      const chordIdx = Math.floor(player.stepIndex / 8) % relNow.chords.length;

      if (stepInBar === 0) {
        playRhodesChord(ctx, relNow.chords[chordIdx], (stepMs * 7.6) / 1000);
        playSoftPerc(ctx, true);
      } else if (stepInBar === 3) {
        playSoftPerc(ctx, true);
      } else if (stepInBar === 2 || stepInBar === 6) {
        playSoftPerc(ctx, false);
      }
      player.stepIndex += 1;
    };

    triggerStep();
    player.stepTimer = setInterval(triggerStep, stepMs);
    player.tickTimer = setInterval(() => {
      if (!player.isPlaying) return;
      const track = getCurrentTrack();
      player.currentTime += 0.25;
      if (player.currentTime >= track.duration) {
        playNextTrack();
        return;
      }
      updatePlaybackUI();
    }, 250);
  }

  function stopSynthLoop() {
    if (player.stepTimer) {
      clearInterval(player.stepTimer);
      player.stepTimer = null;
    }
    if (player.tickTimer) {
      clearInterval(player.tickTimer);
      player.tickTimer = null;
    }
  }

  function togglePlayPause() {
    if (player.isPlaying) {
      player.isPlaying = false;
      stopSynthLoop();
    } else {
      player.isPlaying = true;
      startSynthLoop();
    }
    updatePlaybackUI();
  }

  function playTrack(releaseId, trackIndex = 0) {
    const sameTrack = player.releaseId === releaseId && player.trackIndex === trackIndex;
    if (sameTrack) {
      togglePlayPause();
      return;
    }
    player.releaseId = releaseId;
    player.trackIndex = trackIndex;
    player.currentTime = 0;
    player.stepIndex = 0;
    player.isPlaying = true;
    startSynthLoop();
    updatePlaybackUI();
    if (state.view === 'detail' && state.selectedReleaseId === releaseId) {
      renderCurrentView();
    }
  }

  function playNextTrack() {
    const rel = getCurrentRelease();
    if (player.trackIndex + 1 < rel.tracks.length) {
      player.trackIndex += 1;
    } else {
      const relIdx = RELEASES.findIndex((r) => r.id === rel.id);
      const nextRel = RELEASES[(relIdx + 1) % RELEASES.length];
      player.releaseId = nextRel.id;
      player.trackIndex = 0;
    }
    player.currentTime = 0;
    player.stepIndex = 0;
    if (player.isPlaying) {
      startSynthLoop();
    }
    updatePlaybackUI();
    if (state.view === 'detail') {
      renderCurrentView();
    }
  }

  function seekToRatio(releaseId, ratio) {
    const clamped = Math.max(0, Math.min(1, ratio));
    if (player.releaseId !== releaseId) {
      player.releaseId = releaseId;
      player.trackIndex = 0;
      player.stepIndex = 0;
    }
    const track = getCurrentTrack();
    player.currentTime = clamped * track.duration;
    if (!player.isPlaying) {
      player.isPlaying = true;
      startSynthLoop();
    }
    updatePlaybackUI();
  }

  /* Generate a real playable short WAV audio clip for Free Download */
  function generateDemoWavBlob(release) {
    const sampleRate = 22050;
    const durationSec = 4;
    const numSamples = sampleRate * durationSec;
    const buffer = new ArrayBuffer(44 + numSamples * 2);
    const view = new DataView(buffer);

    const writeStr = (offset, str) => {
      for (let i = 0; i < str.length; i++) view.setUint8(offset + i, str.charCodeAt(i));
    };

    writeStr(0, 'RIFF');
    view.setUint32(4, 36 + numSamples * 2, true);
    writeStr(8, 'WAVE');
    writeStr(12, 'fmt ');
    view.setUint32(16, 16, true);
    view.setUint16(20, 1, true);
    view.setUint16(22, 1, true);
    view.setUint32(24, sampleRate, true);
    view.setUint32(28, sampleRate * 2, true);
    view.setUint16(32, 2, true);
    view.setUint16(34, 16, true);
    writeStr(36, 'data');
    view.setUint32(40, numSamples * 2, true);

    const chord = release.chords[0];
    for (let i = 0; i < numSamples; i++) {
      const t = i / sampleRate;
      const env = Math.min(1, t * 8) * Math.exp(-t * 0.55);
      let sample = 0;
      for (let c = 0; c < chord.length; c++) {
        sample += Math.sin(2 * Math.PI * chord[c] * t) / chord.length;
      }
      const val = Math.max(-1, Math.min(1, sample * env * 0.65));
      view.setInt16(44 + i * 2, val * 32767, true);
    }

    return new Blob([buffer], { type: 'audio/wav' });
  }

  /* ------------------------------------------------------------------------
     5. UI Helpers & Icons
     ------------------------------------------------------------------------ */

  const ICONS = {
    play: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><polygon points="8,5.5 19,12 8,18.5"></polygon></svg>',
    pause: '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="6.5" y="5.5" width="3.8" height="13" rx="1"></rect><rect x="13.7" y="5.5" width="3.8" height="13" rx="1"></rect></svg>',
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
    const savedEl = document.getElementById('drawer-saved-count');
    const followedEl = document.getElementById('drawer-followed-count');
    const dlEl = document.getElementById('drawer-downloads-count');

    savedEl.textContent = state.savedIds.length ? String(state.savedIds.length) : '';
    followedEl.textContent = state.followedIds.length ? String(state.followedIds.length) : '';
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

  function updatePlaybackUI() {
    const rel = getCurrentRelease();
    const artist = getArtist(rel.artistId);
    const track = getCurrentTrack();
    const ratio = track.duration > 0 ? Math.min(1, player.currentTime / track.duration) : 0;

    document.getElementById('mini-thumb').innerHTML = renderCoverSVG(rel.artVariant, 'release-cover-art');
    document.getElementById('mini-title').textContent = track.title;
    document.getElementById('mini-artist').textContent = artist.name;
    document.getElementById('mini-progress-fill').style.width = `${(ratio * 100).toFixed(2)}%`;

    const miniPlayBtn = document.getElementById('mini-play-btn');
    miniPlayBtn.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
    miniPlayBtn.setAttribute('aria-label', player.isPlaying ? 'Pause' : 'Play');

    // Sync detail view waveform if currently viewing this release
    if (state.view === 'detail' && state.selectedReleaseId === rel.id) {
      const detailPlay = document.getElementById('detail-play-btn');
      if (detailPlay) {
        detailPlay.innerHTML = player.isPlaying ? ICONS.pause : ICONS.play;
      }
      const timeEl = document.getElementById('detail-time');
      if (timeEl) {
        timeEl.textContent = `${formatTime(player.currentTime)} / ${formatTime(track.duration)}`;
      }
      const bars = document.querySelectorAll('#detail-waveform .wave-bar');
      const playedCount = Math.floor(ratio * bars.length);
      bars.forEach((bar, i) => {
        bar.classList.toggle('played', i < playedCount);
      });
    }
  }

  /* ------------------------------------------------------------------------
     6. Reusable Component Renderers
     ------------------------------------------------------------------------ */

  function renderReleaseCard(release) {
    const artist = getArtist(release.artistId);
    const isSaved = state.savedIds.includes(release.id);
    const trackCountLabel = release.tracks.length === 1 ? '1 Track' : `${release.tracks.length} Tracks`;

    return `
      <article class="release-card" data-release-id="${release.id}">
        <div class="release-cover-wrap" data-open-release="${release.id}">
          ${renderCoverSVG(release.artVariant)}
          <span class="release-type-pill">${release.type}</span>
          <button
            type="button"
            class="bookmark-fab ${isSaved ? 'saved' : ''}"
            data-toggle-save="${release.id}"
            aria-label="${isSaved ? 'Remove from Saved Releases' : 'Save release'}"
            aria-pressed="${isSaved}"
          >
            ${isSaved ? ICONS.bookmarkFilled : ICONS.bookmarkOutline}
          </button>
        </div>
        <div class="release-card-body">
          <div class="release-card-info">
            <h3 class="release-title" data-open-release="${release.id}">${escapeHtml(release.title)}</h3>
            <button type="button" class="release-artist-link" data-filter-artist="${artist.id}">${escapeHtml(artist.name)}</button>
            <div class="release-meta num">${escapeHtml(release.genre)} &bull; ${trackCountLabel}</div>
          </div>
          <button type="button" class="btn-download-outline" data-open-download="${release.id}">
            <span>Free Download</span>
            ${ICONS.download}
          </button>
        </div>
      </article>
    `;
  }

  function renderArtistCard(artist) {
    const count = getArtistReleaseCount(artist.id);
    const isFollowing = state.followedIds.includes(artist.id);
    const releaseLabel = count === 1 ? '1 Release' : `${count} Releases`;

    return `
      <article class="artist-card">
        <div class="artist-card-left" data-filter-artist="${artist.id}" role="button" tabindex="0">
          <div class="artist-avatar">${renderAvatarSVG(artist)}</div>
          <div class="artist-info">
            <h3 class="artist-name">${escapeHtml(artist.name)}</h3>
            <p class="artist-sub">${escapeHtml(artist.genre)} &bull; ${escapeHtml(artist.location)}</p>
            <span class="artist-count-pill num">${releaseLabel} &bull; Free</span>
          </div>
        </div>
        <button
          type="button"
          class="btn-follow ${isFollowing ? 'following' : ''}"
          data-toggle-follow="${artist.id}"
          aria-pressed="${isFollowing}"
        >
          ${isFollowing ? 'Following' : 'Follow'}
        </button>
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
        artist.name.toLowerCase().includes(q) ||
        r.genre.toLowerCase().includes(q) ||
        trackMatch
      );
    });
  }

  /* ------------------------------------------------------------------------
     7. Page Views
     ------------------------------------------------------------------------ */

  function renderDiscoverView() {
    let list = RELEASES;
    if (state.selectedArtistFilter !== 'all') {
      list = list.filter((r) => r.artistId === state.selectedArtistFilter);
    }
    list = filterByGlobalSearch(list);

    const pillsHtml = [
      `<button type="button" class="filter-pill ${state.selectedArtistFilter === 'all' ? 'active' : ''}" data-discover-artist="all">All</button>`,
      ...ARTISTS.map(
        (a) =>
          `<button type="button" class="filter-pill ${state.selectedArtistFilter === a.id ? 'active' : ''}" data-discover-artist="${a.id}">${escapeHtml(a.name)}</button>`
      ),
    ].join('');

    const cardsHtml = list.length
      ? `<div class="card-stack">${list.map(renderReleaseCard).join('')}</div>`
      : `
        <div class="empty-state">
          <h3 class="empty-state-title">No matching releases</h3>
          <p class="empty-state-desc">Try clearing your search or selecting another artist.</p>
          <button type="button" class="btn-primary" id="reset-discover-btn">Show All Releases</button>
        </div>
      `;

    return `
      <div class="pill-row" role="tablist" aria-label="Filter by artist">
        ${pillsHtml}
      </div>
      ${cardsHtml}
    `;
  }

  function renderArtistsView(onlyFollowed = false) {
    const q = (state.artistSearch || state.globalSearch).trim().toLowerCase();
    let list = onlyFollowed ? ARTISTS.filter((a) => state.followedIds.includes(a.id)) : ARTISTS;
    if (q) {
      list = list.filter(
        (a) =>
          a.name.toLowerCase().includes(q) ||
          a.genre.toLowerCase().includes(q) ||
          a.location.toLowerCase().includes(q)
      );
    }

    const title = onlyFollowed ? 'Followed Artists' : 'Artists';
    const countLabel = `${list.length} ${list.length === 1 ? 'artist' : 'artists'}`;
    const subtitle = onlyFollowed
      ? `Creators you follow • ${countLabel}`
      : `Discover independent creators • ${countLabel}`;

    const searchHtml = onlyFollowed
      ? ''
      : `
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
      `;

    const listHtml = list.length
      ? `<div class="card-stack">${list.map(renderArtistCard).join('')}</div>`
      : `
        <div class="empty-state">
          <h3 class="empty-state-title">${onlyFollowed ? 'No followed artists yet' : 'No artists found'}</h3>
          <p class="empty-state-desc">${
            onlyFollowed
              ? 'Follow independent R&B and Neo-Soul creators to keep them in your library.'
              : 'Try a different artist name, genre, or city.'
          }</p>
          ${onlyFollowed ? '<button type="button" class="btn-primary" data-go-view="artists">Browse Artists</button>' : ''}
        </div>
      `;

    return `
      <div class="page-header">
        <h1 class="page-title">${title}</h1>
        <p class="page-subtitle num">${subtitle}</p>
      </div>
      ${searchHtml}
      ${listHtml}
    `;
  }

  function renderCatalogView() {
    let list = RELEASES;
    if (state.catalogFilter !== 'all') {
      list = list.filter((r) => r.type === state.catalogFilter);
    }
    list = filterByGlobalSearch(list);

    return `
      <div class="page-header">
        <h1 class="page-title">Singles &amp; Albums</h1>
        <p class="page-subtitle num">All free releases &bull; ${list.length} tracks &amp; albums</p>
      </div>
      <div class="pill-row" role="tablist" aria-label="Filter by release type">
        <button type="button" class="filter-pill ${state.catalogFilter === 'all' ? 'active' : ''}" data-catalog-filter="all">All</button>
        <button type="button" class="filter-pill ${state.catalogFilter === 'Single' ? 'active' : ''}" data-catalog-filter="Single">Singles</button>
        <button type="button" class="filter-pill ${state.catalogFilter === 'Album' ? 'active' : ''}" data-catalog-filter="Album">Albums</button>
      </div>
      ${
        list.length
          ? `<div class="card-stack">${list.map(renderReleaseCard).join('')}</div>`
          : `<div class="empty-state"><h3 class="empty-state-title">No releases found</h3><p class="empty-state-desc">Try a different filter or clear your search.</p></div>`
      }
    `;
  }

  function renderSavedView() {
    let list = RELEASES.filter((r) => state.savedIds.includes(r.id));
    list = filterByGlobalSearch(list);
    const label = `${list.length} ${list.length === 1 ? 'release' : 'releases'}`;

    return `
      <div class="page-header">
        <h1 class="page-title">Saved Releases</h1>
        <p class="page-subtitle num">Your bookmarked music &bull; ${label}</p>
      </div>
      ${
        list.length
          ? `<div class="card-stack">${list.map(renderReleaseCard).join('')}</div>`
          : `
            <div class="empty-state">
              <h3 class="empty-state-title">No saved releases yet</h3>
              <p class="empty-state-desc">Tap the bookmark icon on any single or album to save it here.</p>
              <button type="button" class="btn-primary" data-go-view="discover">Explore Discover</button>
            </div>
          `
      }
    `;
  }

  function renderDownloadsView() {
    const items = state.downloadHistory;
    const countLabel = `${items.length} ${items.length === 1 ? 'file' : 'files'}`;

    return `
      <div class="page-header">
        <div class="page-header-row">
          <div>
            <h1 class="page-title">Download History</h1>
            <p class="page-subtitle num">Your free downloads &bull; ${countLabel}</p>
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
                  const artist = getArtist(rel.artistId);
                  return `
                    <article class="history-card">
                      <div class="history-thumb" data-open-release="${rel.id}">
                        ${renderCoverSVG(rel.artVariant)}
                      </div>
                      <div class="history-info">
                        <div class="history-title" data-open-release="${rel.id}">${escapeHtml(rel.title)}</div>
                        <div class="history-meta">
                          <span class="format-pill-sm">${escapeHtml(item.format)}</span>
                          ${escapeHtml(artist.name)} &bull; <span class="num">${escapeHtml(item.downloadedAt)}</span>
                        </div>
                      </div>
                      <button type="button" class="btn-ghost-sm" data-open-download="${rel.id}">Again ↓</button>
                    </article>
                  `;
                })
                .join('')}
            </div>`
          : `
            <div class="empty-state">
              <h3 class="empty-state-title">No downloads yet</h3>
              <p class="empty-state-desc">Every release on RnBStar is 100% free in FLAC, WAV, or MP3.</p>
              <button type="button" class="btn-primary" data-go-view="discover">Discover Free Music</button>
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
    const artist = getArtist(rel.artistId);
    const isAlbum = rel.type === 'Album';
    const isSaved = state.savedIds.includes(rel.id);
    const isCurrentRel = player.releaseId === rel.id;
    const activeTrack = isCurrentRel ? getCurrentTrack() : rel.tracks[0];
    const activeTime = isCurrentRel ? player.currentTime : 0;
    const ratio = activeTrack.duration > 0 ? Math.min(1, activeTime / activeTrack.duration) : 0;
    const barHeights = buildWaveformHeights(rel.id + activeTrack.id, 48);
    const playedCount = Math.floor(ratio * barHeights.length);

    const metaLine = isAlbum
      ? `${escapeHtml(rel.genre)} &bull; ${rel.tracks.length} Tracks &bull; ${rel.year}`
      : `${escapeHtml(rel.genre)} &bull; Single &bull; ${formatTime(rel.tracks[0].duration)}`;

    // Tracklist is rendered ONLY for Albums; omitted completely for Singles
    const tracklistHtml = isAlbum
      ? `
        <section class="tracklist-card" aria-label="Album tracklist">
          ${rel.tracks
            .map((t, idx) => {
              const isRowActive = isCurrentRel && player.trackIndex === idx;
              const numStr = String(idx + 1).padStart(2, '0');
              return `
                <button type="button" class="track-row ${isRowActive ? 'active' : ''}" data-play-track="${rel.id}" data-track-index="${idx}">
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
        ${renderCoverSVG(rel.artVariant)}
      </div>

      <span class="detail-type-pill">${rel.type}</span>
      <h1 class="detail-title">${escapeHtml(rel.title)}</h1>
      <button type="button" class="detail-artist-btn" data-filter-artist="${artist.id}">${escapeHtml(artist.name)}</button>
      <p class="detail-meta num">${metaLine}</p>

      <div class="waveform-card">
        <button
          type="button"
          class="detail-play-btn"
          id="detail-play-btn"
          data-detail-play="${rel.id}"
          aria-label="${isCurrentRel && player.isPlaying ? 'Pause' : 'Play'}"
        >
          ${isCurrentRel && player.isPlaying ? ICONS.pause : ICONS.play}
        </button>
        <div class="waveform-right">
          <div class="waveform-bars" id="detail-waveform" data-scrub-release="${rel.id}" role="slider" aria-label="Audio scrubber" tabindex="0">
            ${barHeights
              .map((h, i) => `<span class="wave-bar ${i < playedCount ? 'played' : ''}" style="height:${h}%"></span>`)
              .join('')}
          </div>
          <div class="waveform-footer">
            <span class="waveform-track-name">${escapeHtml(activeTrack.title)}</span>
            <span class="waveform-time num" id="detail-time">${formatTime(activeTime)} / ${formatTime(activeTrack.duration)}</span>
          </div>
        </div>
      </div>

      <div class="detail-actions-row">
        <button type="button" class="btn-primary-full" data-open-download="${rel.id}">
          <span>Free Download (FLAC / WAV / MP3)</span>
          ${ICONS.download}
        </button>
        <button
          type="button"
          class="btn-bookmark-square ${isSaved ? 'saved' : ''}"
          data-toggle-save="${rel.id}"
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
        html = renderArtistsView(false);
        break;
      case 'catalog':
        html = renderCatalogView();
        break;
      case 'saved':
        html = renderSavedView();
        break;
      case 'followed':
        html = renderArtistsView(true);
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

    // Wire artist search input if present
    const artistInput = document.getElementById('artist-search-input');
    if (artistInput) {
      artistInput.addEventListener('input', (e) => {
        state.artistSearch = e.target.value;
        const caret = e.target.selectionStart;
        renderCurrentView();
        const fresh = document.getElementById('artist-search-input');
        if (fresh) {
          fresh.focus();
          fresh.setSelectionRange(caret, caret);
        }
      });
    }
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
    const idx = state.savedIds.indexOf(releaseId);
    const rel = getRelease(releaseId);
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

  function toggleFollowArtist(artistId) {
    const idx = state.followedIds.indexOf(artistId);
    const artist = getArtist(artistId);
    if (idx >= 0) {
      state.followedIds.splice(idx, 1);
      showToast(`Unfollowed ${artist.name}`);
    } else {
      state.followedIds.unshift(artistId);
      showToast(`Following ${artist.name}`);
    }
    persistState();
    renderCurrentView();
  }

  function openDownloadModal(releaseId) {
    const rel = getRelease(releaseId);
    const artist = getArtist(rel.artistId);
    state.pendingDownloadReleaseId = releaseId;

    document.getElementById('download-modal-subtitle').textContent = `${rel.type} • 100% Free — choose your audio format`;
    document.getElementById('download-release-preview').innerHTML = `
      <div class="mini-thumb">${renderCoverSVG(rel.artVariant)}</div>
      <div class="mini-meta">
        <div class="mini-title">${escapeHtml(rel.title)}</div>
        <div class="mini-artist">${escapeHtml(artist.name)}</div>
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
    const artist = getArtist(rel.artistId);

    const blob = generateDemoWavBlob(rel);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const safeName = `${artist.name} - ${rel.title} (${format}).wav`.replace(/[^\w\s().-]/g, '');
    a.href = url;
    a.download = safeName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1500);

    const now = new Date();
    const stamp = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    state.downloadHistory.unshift({
      id: `${Date.now()}`,
      releaseId: rel.id,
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
    // Brand home links
    document.getElementById('brand-home-btn').addEventListener('click', () => {
      state.selectedArtistFilter = 'all';
      navigateTo('discover');
    });
    document.getElementById('drawer-brand-btn').addEventListener('click', () => {
      state.selectedArtistFilter = 'all';
      navigateTo('discover');
    });

    // Inline Search Toggle
    const searchToggle = document.getElementById('search-toggle-btn');
    const searchBar = document.getElementById('inline-search-bar');
    const searchInput = document.getElementById('global-search-input');
    const searchClear = document.getElementById('global-search-clear');

    searchToggle.addEventListener('click', () => {
      const opening = searchBar.hidden;
      searchBar.hidden = !opening;
      searchToggle.setAttribute('aria-expanded', String(opening));
      if (opening) {
        searchInput.focus();
      } else if (state.globalSearch) {
        state.globalSearch = '';
        searchInput.value = '';
        searchClear.hidden = true;
        renderCurrentView();
      }
    });

    searchInput.addEventListener('input', (e) => {
      state.globalSearch = e.target.value;
      searchClear.hidden = !state.globalSearch;
      if (state.view === 'detail' || state.view === 'downloads') {
        state.view = 'discover';
      }
      renderCurrentView();
    });

    searchClear.addEventListener('click', () => {
      state.globalSearch = '';
      searchInput.value = '';
      searchClear.hidden = true;
      searchInput.focus();
      renderCurrentView();
    });

    // Drawer open / close
    document.getElementById('menu-open-btn').addEventListener('click', openDrawer);
    document.getElementById('menu-close-btn').addEventListener('click', closeDrawer);
    document.getElementById('nav-drawer-backdrop').addEventListener('click', closeDrawer);

    document.querySelectorAll('.drawer-nav-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        navigateTo(btn.dataset.nav);
      });
    });

    // Mini-player controls
    document.getElementById('mini-play-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      togglePlayPause();
    });
    document.getElementById('mini-next-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      playNextTrack();
    });
    const miniTrigger = document.getElementById('mini-track-trigger');
    miniTrigger.addEventListener('click', () => {
      navigateTo('detail', { releaseId: player.releaseId });
    });
    miniTrigger.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        navigateTo('detail', { releaseId: player.releaseId });
      }
    });

    // Download modal
    document.getElementById('download-modal-close').addEventListener('click', closeDownloadModal);
    document.getElementById('download-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'download-modal-backdrop') closeDownloadModal();
    });
    document.querySelectorAll('.format-option').forEach((btn) => {
      btn.addEventListener('click', () => triggerDownload(btn.dataset.format));
    });

    // Auth modal (1K Theme Google Sign-In + @handle validation)
    document.getElementById('drawer-auth-btn').addEventListener('click', openAuthModal);
    document.getElementById('auth-modal-close').addEventListener('click', closeAuthModal);
    document.getElementById('auth-modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'auth-modal-backdrop') closeAuthModal();
    });

    document.getElementById('google-signin-btn').addEventListener('click', () => {
      document.getElementById('auth-step-google').hidden = true;
      document.getElementById('auth-step-handle').hidden = false;
      const handleInput = document.getElementById('handle-input');
      handleInput.value = '@RnBListener';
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

    // Delegated clicks inside #app-view
    document.getElementById('app-view').addEventListener('click', (e) => {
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

      const followBtn = e.target.closest('[data-toggle-follow]');
      if (followBtn) {
        e.stopPropagation();
        toggleFollowArtist(followBtn.dataset.toggleFollow);
        return;
      }

      const artistFilterBtn = e.target.closest('[data-discover-artist]');
      if (artistFilterBtn) {
        state.selectedArtistFilter = artistFilterBtn.dataset.discoverArtist;
        renderCurrentView();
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
        state.selectedArtistFilter = 'all';
        state.globalSearch = '';
        searchInput.value = '';
        searchClear.hidden = true;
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

    // Escape key closes drawer/modals
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        closeDrawer();
        closeDownloadModal();
        closeAuthModal();
      }
    });
  }

  /* ------------------------------------------------------------------------
     10. Boot
     ------------------------------------------------------------------------ */

  initEvents();
  renderCurrentView();
})();
