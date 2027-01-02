/**
 * RnBStar Cloudflare Worker API (D1 + R2)
 *
 * Public endpoints:
 *   GET  /api/health
 *   GET  /api/catalog               -> Published releases + artists + playlists + active poll
 *   GET  /api/poll                  -> Active music video vote poll (?voter=@handle)
 *   POST /api/poll/vote             -> Cast a single 1-tap vote on an open poll
 *   POST /api/contact               -> Submit a public contact message
 *   GET  /media/*                   -> Streams audio/images from R2 (Range 206 + ?download=1)
 *
 * Admin endpoints (Header: X-Admin-Key matching env.ADMIN_SECRET):
 *   GET    /api/admin/catalog       -> All artists, draft + published releases, playlists, polls, KPI stats
 *   POST   /api/admin/artists       -> Create or update an artist
 *   DELETE /api/admin/artists/:id   -> Delete an artist (and cascades releases)
 *   POST   /api/admin/releases      -> Create a Single or Album with tracks
 *   PUT    /api/admin/releases/:id  -> Update release metadata, status, tracks, and optional playlistIds
 *   DELETE /api/admin/releases/:id  -> Delete release + clean up R2 objects
 *   POST   /api/admin/upload        -> Upload lossless FLAC audio to R2
 *   POST   /api/admin/playlists     -> Create a playlist
 *   PUT    /api/admin/playlists/:id -> Update a playlist and its ordered releaseIds
 *   DELETE /api/admin/playlists/:id -> Delete a playlist
 *   GET    /api/admin/polls         -> List all polls with live vote counts
 *   POST   /api/admin/polls         -> Create a poll (auto-archives other open polls when status=open)
 *   PUT    /api/admin/polls/:id     -> Update a poll / close / announce winner
 *   DELETE /api/admin/polls/:id     -> Delete a poll and its votes
 *   GET    /api/admin/messages      -> List contact messages + status summary
 *   PATCH  /api/admin/messages/:id  -> Update contact message status (new/read/resolved)
 *   DELETE /api/admin/messages/:id  -> Delete a contact message
 */

const ALLOWED_EXTENSIONS = new Set(['flac']);
const ALLOWED_MESSAGE_STATUSES = new Set(['new', 'read', 'resolved']);
const ALLOWED_POLL_STATUSES = new Set(['open', 'closed', 'archived']);
const ALLOWED_POLL_OPTIONS = new Set(['A', 'B']);
const ALLOWED_HOME_CARD_TYPES = new Set(['note', 'promo', 'video', 'announcement']);
const ALLOWED_CARD_STATUSES = new Set(['draft', 'published']);

const CONTENT_TYPES = {
  flac: 'audio/flac',
};

function corsHeaders(env) {
  return {
    'Access-Control-Allow-Origin': env.CORS_ORIGIN || '*',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, PATCH, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, X-Admin-Key, Range',
    'Access-Control-Expose-Headers': 'Content-Length, Content-Range, Accept-Ranges, Content-Disposition',
  };
}

function jsonResponse(data, status = 200, env = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      'Content-Type': 'application/json; charset=utf-8',
      ...corsHeaders(env),
    },
  });
}

function errorResponse(message, status = 400, env = {}) {
  return jsonResponse({ error: message }, status, env);
}

function isAdminAuthorized(request, env) {
  const secret = String(env.ADMIN_SECRET || '').trim();
  if (!secret) return false;
  const provided = String(request.headers.get('X-Admin-Key') || '').trim();
  return provided.length > 0 && provided === secret;
}

function slugify(str) {
  return String(str || '')
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 48);
}

function generateId(prefix, label = '') {
  const base = slugify(label) || prefix;
  const rand = Math.random().toString(36).slice(2, 7);
  return `${base}-${rand}`;
}

function buildMediaUrl(origin, key, asDownload = false) {
  if (!key) return '';
  if (/^https?:\/\//i.test(key)) return key;
  const cleanKey = String(key).replace(/^\/+/, '');
  const encoded = cleanKey.split('/').map(encodeURIComponent).join('/');
  return `${origin}/media/${encoded}${asDownload ? '?download=1' : ''}`;
}

function inferInitials(name) {
  const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
  if (!parts.length) return '??';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[1][0]).toUpperCase();
}

function normalizeHandle(raw) {
  const stripped = String(raw || '').replace(/\s+/g, '');
  if (!stripped || stripped === '@') return '';
  const withAt = stripped.startsWith('@') ? stripped : `@${stripped}`;
  return withAt.slice(0, 21);
}

async function fetchPlaylists(env, allowedReleaseIds = null) {
  const playlistsRes = await env.DB.prepare(
    'SELECT id, name, description, sort_order, created_at, updated_at FROM playlists ORDER BY sort_order ASC, name COLLATE NOCASE ASC'
  ).all();
  const relRowsRes = await env.DB.prepare(
    'SELECT playlist_id, release_id, position FROM playlist_releases ORDER BY playlist_id ASC, position ASC, added_at ASC'
  ).all();

  const relsByPlaylist = new Map();
  const releaseToPlaylists = new Map();
  for (const row of relRowsRes.results || []) {
    if (allowedReleaseIds && !allowedReleaseIds.has(row.release_id)) continue;
    const list = relsByPlaylist.get(row.playlist_id) || [];
    list.push(row.release_id);
    relsByPlaylist.set(row.playlist_id, list);

    const pList = releaseToPlaylists.get(row.release_id) || [];
    pList.push(row.playlist_id);
    releaseToPlaylists.set(row.release_id, pList);
  }

  const playlists = (playlistsRes.results || []).map((p) => ({
    id: p.id,
    name: p.name,
    description: p.description || '',
    sortOrder: Number(p.sort_order ?? 0),
    releaseIds: relsByPlaylist.get(p.id) || [],
    createdAt: p.created_at,
    updatedAt: p.updated_at,
  }));

  return { playlists, releaseToPlaylists };
}

function parseIsoEndTime(raw) {
  const s = String(raw ?? '').trim();
  if (!s) return '';
  const d = new Date(s);
  if (Number.isNaN(d.getTime())) return null;
  return d.toISOString();
}

async function autoCloseExpiredPolls(env) {
  const nowIso = new Date().toISOString();
  const expiredRes = await env.DB.prepare(
    "SELECT id, winner_option FROM polls WHERE status = 'open' AND ends_at != '' AND ends_at <= ?"
  )
    .bind(nowIso)
    .all();

  const expired = expiredRes.results || [];
  for (const row of expired) {
    const countsRes = await env.DB.prepare(
      'SELECT option_choice, COUNT(*) AS cnt FROM poll_votes WHERE poll_id = ? GROUP BY option_choice'
    )
      .bind(row.id)
      .all();
    let votesA = 0;
    let votesB = 0;
    for (const c of countsRes.results || []) {
      if (c.option_choice === 'A') votesA = Number(c.cnt || 0);
      if (c.option_choice === 'B') votesB = Number(c.cnt || 0);
    }
    const winner = row.winner_option || (votesA > votesB ? 'A' : votesB > votesA ? 'B' : '');
    await env.DB.prepare("UPDATE polls SET status = 'closed', winner_option = ?, updated_at = ? WHERE id = ?")
      .bind(winner, nowIso, row.id)
      .run();
  }
}

async function fetchPollsWithCounts(env, voterHandle = '', onlyActive = false) {
  await autoCloseExpiredPolls(env);

  const pollsQuery = onlyActive
    ? `SELECT * FROM polls
       WHERE status IN ('open', 'closed')
       ORDER BY CASE status WHEN 'open' THEN 0 WHEN 'closed' THEN 1 ELSE 2 END, updated_at DESC, created_at DESC
       LIMIT 1`
    : `SELECT * FROM polls
       ORDER BY CASE status WHEN 'open' THEN 0 WHEN 'closed' THEN 1 ELSE 2 END, updated_at DESC, created_at DESC
       LIMIT 50`;

  const pollsRes = await env.DB.prepare(pollsQuery).all();
  const rows = pollsRes.results || [];
  if (!rows.length) return [];

  const countsRes = await env.DB.prepare(
    'SELECT poll_id, option_choice, COUNT(*) AS cnt FROM poll_votes GROUP BY poll_id, option_choice'
  ).all();
  const countMap = new Map();
  for (const row of countsRes.results || []) {
    const entry = countMap.get(row.poll_id) || { A: 0, B: 0 };
    if (row.option_choice === 'A') entry.A = Number(row.cnt || 0);
    if (row.option_choice === 'B') entry.B = Number(row.cnt || 0);
    countMap.set(row.poll_id, entry);
  }

  const normalizedVoter = normalizeHandle(voterHandle).toLowerCase();
  const userVotesMap = new Map();
  if (normalizedVoter) {
    const uvRes = await env.DB.prepare(
      'SELECT poll_id, option_choice FROM poll_votes WHERE voter_handle = ?'
    )
      .bind(normalizedVoter)
      .all();
    for (const row of uvRes.results || []) {
      if (row.option_choice === 'A' || row.option_choice === 'B') {
        userVotesMap.set(row.poll_id, row.option_choice);
      }
    }
  }

  return rows.map((row) => {
    const counts = countMap.get(row.id) || { A: 0, B: 0 };
    const totalVotes = counts.A + counts.B;
    return {
      id: row.id,
      question: row.question,
      subtitle: row.subtitle || 'Tap once to vote — check back when voting closes to see the winner',
      optionA: row.option_a,
      optionB: row.option_b,
      votesA: counts.A,
      votesB: counts.B,
      totalVotes,
      status: row.status || 'open',
      winnerOption: row.winner_option || '',
      winnerReleaseId: row.winner_release_id || '',
      endsAt: row.ends_at || '',
      userVote: userVotesMap.get(row.id) || null,
      createdAt: row.created_at,
      updatedAt: row.updated_at,
    };
  });
}

async function fetchCatalogData(env, origin, includeDrafts = false, voterHandle = '') {
  const artistsRes = await env.DB.prepare(
    'SELECT id, name, genre, location, initials, avatar_key, avatar_url, created_at FROM artists ORDER BY name COLLATE NOCASE ASC'
  ).all();

  const releasesQuery = includeDrafts
    ? 'SELECT * FROM releases ORDER BY updated_at DESC, created_at DESC'
    : "SELECT * FROM releases WHERE status = 'published' ORDER BY updated_at DESC, created_at DESC";

  const releasesRes = await env.DB.prepare(releasesQuery).all();
  const tracksRes = await env.DB.prepare(
    'SELECT * FROM tracks ORDER BY release_id ASC, track_number ASC, created_at ASC'
  ).all();

  const tracksByRelease = new Map();
  for (const row of tracksRes.results || []) {
    const list = tracksByRelease.get(row.release_id) || [];
    const flacKey = row.flac_key || row.stream_key || '';
    list.push({
      id: row.id,
      trackNumber: row.track_number,
      title: row.title,
      duration: Number(row.duration || 0),
      format: 'FLAC',
      streamKey: flacKey,
      flacKey,
      audioUrl: buildMediaUrl(origin, flacKey, false),
      downloads: {
        flac: buildMediaUrl(origin, flacKey, true),
      },
      lyrics: row.lyrics || '',
    });
    tracksByRelease.set(row.release_id, list);
  }

  const artists = (artistsRes.results || []).map((a) => ({
    id: a.id,
    name: a.name,
    genre: a.genre || 'R&B',
    location: a.location || '',
    initials: a.initials || inferInitials(a.name),
    avatarKey: a.avatar_key || '',
    avatarUrl: a.avatar_key ? buildMediaUrl(origin, a.avatar_key, false) : a.avatar_url || '',
    createdAt: a.created_at,
  }));

  const allowedReleaseIds = includeDrafts
    ? null
    : new Set((releasesRes.results || []).map((r) => r.id));

  const [{ playlists, releaseToPlaylists }, polls, homeCards] = await Promise.all([
    fetchPlaylists(env, allowedReleaseIds),
    fetchPollsWithCounts(env, voterHandle, !includeDrafts),
    fetchHomeCards(env, includeDrafts),
  ]);

  const releases = (releasesRes.results || []).map((r) => {
    const tracks = tracksByRelease.get(r.id) || [];
    const first = tracks[0] || null;
    return {
      id: r.id,
      artistId: r.artist_id,
      title: r.title,
      type: r.type || 'Single',
      genre: r.genre || 'R&B',
      year: Number(r.year || new Date().getFullYear()),
      coverKey: '',
      coverUrl: '',
      status: r.status || 'draft',
      createdAt: r.created_at,
      updatedAt: r.updated_at,
      playlistIds: releaseToPlaylists.get(r.id) || [],
      downloads: {
        flac: first?.downloads?.flac || '',
      },
      tracks,
    };
  });

  const stats = {
    published: releases.filter((r) => r.status === 'published').length,
    drafts: releases.filter((r) => r.status === 'draft').length,
    totalTracks: releases.reduce((sum, r) => sum + r.tracks.length, 0),
    artists: artists.length,
    playlists: playlists.length,
  };

  const poll = polls.find((p) => p.status === 'open') || polls.find((p) => p.status === 'closed') || null;
  if (includeDrafts) {
    return { artists, releases, playlists, polls, poll, homeCards, stats };
  }
  return { artists, releases, playlists, poll, homeCards, stats };
}

function validateHttpUrl(raw) {
  const s = String(raw ?? '').trim().slice(0, 500);
  if (!s) return '';
  if (!/^https?:\/\//i.test(s)) return null;
  try {
    const u = new URL(s);
    if (u.protocol !== 'http:' && u.protocol !== 'https:') return null;
    return u.toString();
  } catch {
    return null;
  }
}

async function fetchHomeCards(env, includeDrafts = false) {
  const query = includeDrafts
    ? 'SELECT * FROM home_cards ORDER BY pinned DESC, sort_order ASC, updated_at DESC LIMIT 100'
    : "SELECT * FROM home_cards WHERE status = 'published' AND (expires_at = '' OR expires_at > ?) ORDER BY pinned DESC, sort_order ASC, updated_at DESC LIMIT 20";
  const stmt = includeDrafts
    ? env.DB.prepare(query)
    : env.DB.prepare(query).bind(new Date().toISOString());
  const res = await stmt.all();
  return (res.results || []).map((row) => ({
    id: row.id,
    cardType: row.card_type || 'note',
    badge: row.badge || '',
    title: row.title || '',
    body: row.body || '',
    linkUrl: row.link_url || '',
    linkLabel: row.link_label || '',
    status: row.status || 'published',
    pinned: Boolean(row.pinned),
    sortOrder: Number(row.sort_order ?? 0),
    expiresAt: row.expires_at || '',
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  }));
}

async function saveHomeCard(request, env, existingId = null) {
  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const cardType = String(body?.cardType || 'note').trim().toLowerCase();
  if (!ALLOWED_HOME_CARD_TYPES.has(cardType)) {
    return errorResponse('cardType must be note, promo, video, or announcement', 400, env);
  }
  const title = String(body?.title || '').trim().slice(0, 120);
  if (!title) return errorResponse('Card title is required', 400, env);

  const badge = String(body?.badge || '').trim().slice(0, 32);
  const cardBody = String(body?.body || '').trim().slice(0, 1000);
  const linkUrl = validateHttpUrl(body?.linkUrl);
  if (linkUrl === null) {
    return errorResponse('Link URL must start with http:// or https://', 400, env);
  }
  const linkLabel = String(body?.linkLabel || '').trim().slice(0, 50);
  const status = String(body?.status || 'published').trim().toLowerCase();
  if (!ALLOWED_CARD_STATUSES.has(status)) {
    return errorResponse('Status must be draft or published', 400, env);
  }
  const pinned = body?.pinned ? 1 : 0;
  const sortOrder = Number.isFinite(Number(body?.sortOrder)) ? Math.round(Number(body.sortOrder)) : 10;

  let expiresAt = '';
  if (body?.durationHours !== undefined && body?.durationHours !== null && body?.durationHours !== '') {
    const hours = Number(body.durationHours);
    if (!Number.isFinite(hours) || hours < 1 || hours > 2160) {
      return errorResponse('Duration must be between 1 hour and 90 days (2160 hours).', 400, env);
    }
    expiresAt = new Date(Date.now() + Math.round(hours * 3600 * 1000)).toISOString();
  } else if (body?.expiresAt !== undefined) {
    const parsedEnd = parseIsoEndTime(body.expiresAt);
    if (parsedEnd === null) {
      return errorResponse('Invalid expiresAt date/time', 400, env);
    }
    expiresAt = parsedEnd;
  }

  const cardId = existingId || String(body?.id || '').trim() || generateId('card', title);
  const now = new Date().toISOString();

  await env.DB.prepare(
    `INSERT INTO home_cards (id, card_type, badge, title, body, link_url, link_label, status, pinned, sort_order, expires_at, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
       card_type = excluded.card_type,
       badge = excluded.badge,
       title = excluded.title,
       body = excluded.body,
       link_url = excluded.link_url,
       link_label = excluded.link_label,
       status = excluded.status,
       pinned = excluded.pinned,
       sort_order = excluded.sort_order,
       expires_at = excluded.expires_at,
       updated_at = excluded.updated_at`
  )
    .bind(cardId, cardType, badge, title, cardBody, linkUrl, linkLabel, status, pinned, sortOrder, expiresAt, now, now)
    .run();

  const homeCards = await fetchHomeCards(env, true);
  const saved = homeCards.find((c) => c.id === cardId) || null;
  return jsonResponse({ card: saved, homeCards }, existingId ? 200 : 201, env);
}

async function deleteHomeCard(env, cardId) {
  await env.DB.prepare('DELETE FROM home_cards WHERE id = ?').bind(cardId).run();
  return jsonResponse({ deleted: true, id: cardId }, 200, env);
}

async function handleMediaRequest(request, env, rawKey) {
  const key = decodeURIComponent(rawKey).replace(/^\/+/, '');
  if (!key || key.includes('..')) {
    return errorResponse('Invalid media key', 400, env);
  }

  const url = new URL(request.url);
  const isDownload = url.searchParams.get('download') === '1';
  const rangeHeader = request.headers.get('Range');

  let r2Range;
  if (rangeHeader) {
    const match = /^bytes=(\d*)-(\d*)$/.exec(rangeHeader.trim());
    if (match) {
      const start = match[1] ? Number(match[1]) : undefined;
      const end = match[2] ? Number(match[2]) : undefined;
      if (start !== undefined && end !== undefined && end >= start) {
        r2Range = { offset: start, length: end - start + 1 };
      } else if (start !== undefined) {
        r2Range = { offset: start };
      } else if (end !== undefined) {
        r2Range = { suffix: end };
      }
    }
  }

  if (request.method === 'HEAD') {
    const headObj = await env.MEDIA.head(key);
    if (!headObj) {
      return errorResponse('Media file not found', 404, env);
    }

    const ext = key.split('.').pop()?.toLowerCase() || '';
    const contentType =
      headObj.httpMetadata?.contentType || CONTENT_TYPES[ext] || 'application/octet-stream';

    const headers = new Headers(corsHeaders(env));
    headers.set('Content-Type', contentType);
    headers.set('Accept-Ranges', 'bytes');
    headers.set('Cache-Control', 'public, max-age=31536000, immutable');
    if (headObj.httpEtag) {
      headers.set('ETag', headObj.httpEtag);
    }
    if (isDownload) {
      const filename = key.split('/').pop() || `track.${ext || 'flac'}`;
      headers.set('Content-Disposition', `attachment; filename="${filename.replace(/"/g, '')}"`);
    }

    if (r2Range) {
      const offset = r2Range.offset ?? (r2Range.suffix !== undefined ? Math.max(0, headObj.size - r2Range.suffix) : 0);
      const length = r2Range.length ?? Math.max(0, headObj.size - offset);
      const endByte = Math.min(headObj.size - 1, offset + length - 1);
      const clampedLen = Math.max(0, endByte - offset + 1);
      headers.set('Content-Range', `bytes ${offset}-${endByte}/${headObj.size}`);
      headers.set('Content-Length', String(clampedLen));
      return new Response(null, { status: 206, headers });
    }

    headers.set('Content-Length', String(headObj.size));
    return new Response(null, { status: 200, headers });
  }

  const object = await env.MEDIA.get(key, r2Range ? { range: r2Range } : undefined);
  if (!object) {
    return errorResponse('Media file not found', 404, env);
  }

  const ext = key.split('.').pop()?.toLowerCase() || '';
  const contentType =
    object.httpMetadata?.contentType || CONTENT_TYPES[ext] || 'application/octet-stream';

  const headers = new Headers(corsHeaders(env));
  headers.set('Content-Type', contentType);
  headers.set('Accept-Ranges', 'bytes');
  headers.set('Cache-Control', 'public, max-age=31536000, immutable');
  if (object.httpEtag) {
    headers.set('ETag', object.httpEtag);
  }

  if (isDownload) {
    const filename = key.split('/').pop() || `track.${ext || 'mp3'}`;
    headers.set('Content-Disposition', `attachment; filename="${filename.replace(/"/g, '')}"`);
  }

  if (r2Range && object.range) {
    const offset = object.range.offset ?? 0;
    const length = object.range.length ?? object.size - offset;
    const endByte = offset + length - 1;
    headers.set('Content-Range', `bytes ${offset}-${endByte}/${object.size}`);
    headers.set('Content-Length', String(length));
    return new Response(object.body, { status: 206, headers });
  }

  headers.set('Content-Length', String(object.size));
  return new Response(object.body, { status: 200, headers });
}

async function handleUpload(request, env, origin) {
  const formData = await request.formData();
  const file = formData.get('file');
  const folder = slugify(formData.get('folder') || 'audio') || 'audio';

  if (!file || typeof file === 'string') {
    return errorResponse('Missing file field in multipart form data', 400, env);
  }

  const originalName = file.name || 'upload.bin';
  const ext = originalName.split('.').pop()?.toLowerCase() || '';
  if (!ALLOWED_EXTENSIONS.has(ext)) {
    return errorResponse(
      `Unsupported file type ".${ext}". Only .flac files are allowed.`,
      400,
      env
    );
  }

  const baseName = slugify(originalName.replace(/\.[^.]+$/, '')) || 'file';
  const stamp = Date.now().toString(36);
  const key = `${folder}/${stamp}-${baseName}.${ext}`;
  const contentType = file.type || CONTENT_TYPES[ext] || 'application/octet-stream';

  await env.MEDIA.put(key, file.stream(), {
    httpMetadata: { contentType },
  });

  return jsonResponse(
    {
      key,
      url: buildMediaUrl(origin, key, false),
      downloadUrl: buildMediaUrl(origin, key, true),
      size: file.size,
      contentType,
      ext,
    },
    201,
    env
  );
}

async function saveArtist(request, env, origin) {
  const body = await request.json();
  const name = String(body.name || '').trim();
  if (!name) return errorResponse('Artist name is required', 400, env);

  const id = String(body.id || '').trim() || generateId('artist', name);
  const genre = String(body.genre || 'R&B').trim() || 'R&B';
  const location = String(body.location || '').trim();
  const initials = String(body.initials || inferInitials(name)).trim().toUpperCase().slice(0, 3);
  const avatarKey = String(body.avatarKey || '').trim();
  const avatarUrl = String(body.avatarUrl || '').trim();

  await env.DB.prepare(
    `INSERT INTO artists (id, name, genre, location, initials, avatar_key, avatar_url)
     VALUES (?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
       name = excluded.name,
       genre = excluded.genre,
       location = excluded.location,
       initials = excluded.initials,
       avatar_key = excluded.avatar_key,
       avatar_url = excluded.avatar_url`
  )
    .bind(id, name, genre, location, initials, avatarKey, avatarUrl)
    .run();

  return jsonResponse(
    {
      artist: {
        id,
        name,
        genre,
        location,
        initials,
        avatarKey,
        avatarUrl: avatarKey ? buildMediaUrl(origin, avatarKey, false) : avatarUrl,
      },
    },
    201,
    env
  );
}

async function deleteArtist(env, artistId) {
  const rels = await env.DB.prepare('SELECT id, cover_key FROM releases WHERE artist_id = ?')
    .bind(artistId)
    .all();

  const keysToDelete = [];
  for (const r of rels.results || []) {
    if (r.cover_key) keysToDelete.push(r.cover_key);
    const tracks = await env.DB.prepare(
      'SELECT stream_key, flac_key, wav_key, mp3_key FROM tracks WHERE release_id = ?'
    )
      .bind(r.id)
      .all();
    for (const t of tracks.results || []) {
      [t.stream_key, t.flac_key, t.wav_key, t.mp3_key].forEach((k) => {
        if (k) keysToDelete.push(k);
      });
    }
  }

  const artistRow = await env.DB.prepare('SELECT avatar_key FROM artists WHERE id = ?')
    .bind(artistId)
    .first();
  if (artistRow?.avatar_key) keysToDelete.push(artistRow.avatar_key);

  await env.DB.prepare('DELETE FROM playlist_releases WHERE release_id IN (SELECT id FROM releases WHERE artist_id = ?)')
    .bind(artistId)
    .run();
  await env.DB.prepare("UPDATE polls SET winner_release_id = '' WHERE winner_release_id IN (SELECT id FROM releases WHERE artist_id = ?)")
    .bind(artistId)
    .run();
  await env.DB.prepare('DELETE FROM tracks WHERE release_id IN (SELECT id FROM releases WHERE artist_id = ?)')
    .bind(artistId)
    .run();
  await env.DB.prepare('DELETE FROM releases WHERE artist_id = ?').bind(artistId).run();
  await env.DB.prepare('DELETE FROM artists WHERE id = ?').bind(artistId).run();

  const uniqueKeys = [...new Set(keysToDelete)];
  if (uniqueKeys.length) {
    await Promise.allSettled(uniqueKeys.map((k) => env.MEDIA.delete(k)));
  }

  return jsonResponse({ deleted: true, id: artistId }, 200, env);
}

async function upsertRelease(request, env, origin, existingId = null) {
  const body = await request.json();
  const title = String(body.title || '').trim();
  const artistId = String(body.artistId || '').trim();
  const type = body.type === 'Album' ? 'Album' : 'Single';
  const genre = String(body.genre || 'R&B').trim() || 'R&B';
  const year = Number(body.year || new Date().getFullYear());
  const status = body.status === 'published' ? 'published' : 'draft';
  const coverKey = '';
  const coverUrl = '';
  const tracks = Array.isArray(body.tracks) ? body.tracks : [];

  if (!title) return errorResponse('Release title is required', 400, env);
  if (!artistId) return errorResponse('Artist is required', 400, env);
  if (!tracks.length) return errorResponse('At least one track is required', 400, env);

  const releaseId = existingId || String(body.id || '').trim() || generateId('rel', title);
  const now = new Date().toISOString();

  await env.DB.prepare(
    `INSERT INTO releases (id, artist_id, title, type, genre, year, cover_key, cover_url, status, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
       artist_id = excluded.artist_id,
       title = excluded.title,
       type = excluded.type,
       genre = excluded.genre,
       year = excluded.year,
       cover_key = excluded.cover_key,
       cover_url = excluded.cover_url,
       status = excluded.status,
       updated_at = excluded.updated_at`
  )
    .bind(releaseId, artistId, title, type, genre, year, coverKey, coverUrl, status, now, now)
    .run();

  await env.DB.prepare('DELETE FROM tracks WHERE release_id = ?').bind(releaseId).run();

  const statements = tracks.map((t, idx) => {
    const trackId = String(t.id || '').trim() || `${releaseId}-t${idx + 1}`;
    const trackTitle = String(t.title || title).trim();
    const duration = Math.max(0, Math.round(Number(t.duration || 0)));
    const flacKey = String(t.flacKey || t.streamKey || '').trim();
    const streamKey = flacKey;
    const mp3Key = '';
    const wavKey = '';
    const format = 'FLAC';
    const lyrics = String(t.lyrics || '');

    return env.DB.prepare(
      `INSERT INTO tracks (id, release_id, track_number, title, duration, format, stream_key, flac_key, wav_key, mp3_key, lyrics)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
    ).bind(
      trackId,
      releaseId,
      idx + 1,
      trackTitle,
      duration,
      format,
      streamKey,
      flacKey,
      wavKey,
      mp3Key,
      lyrics
    );
  });

  if (statements.length) {
    await env.DB.batch(statements);
  }

  if (Array.isArray(body.playlistIds)) {
    const uniquePlaylistIds = [...new Set(body.playlistIds.map((id) => String(id || '').trim()).filter(Boolean))];
    await env.DB.prepare('DELETE FROM playlist_releases WHERE release_id = ?').bind(releaseId).run();
    if (uniquePlaylistIds.length) {
      const playlistStmts = uniquePlaylistIds.map((playlistId) =>
        env.DB.prepare(
          `INSERT OR IGNORE INTO playlist_releases (playlist_id, release_id, position)
           SELECT ?, ?, COALESCE(MAX(position), 0) + 1 FROM playlist_releases WHERE playlist_id = ?`
        ).bind(playlistId, releaseId, playlistId)
      );
      await env.DB.batch(playlistStmts);
    }
  }

  const catalog = await fetchCatalogData(env, origin, true);
  const savedRelease = catalog.releases.find((r) => r.id === releaseId) || null;
  return jsonResponse({ release: savedRelease, stats: catalog.stats }, existingId ? 200 : 201, env);
}

async function deleteRelease(env, releaseId) {
  const releaseRow = await env.DB.prepare('SELECT cover_key FROM releases WHERE id = ?')
    .bind(releaseId)
    .first();
  const trackRows = await env.DB.prepare(
    'SELECT stream_key, flac_key, wav_key, mp3_key FROM tracks WHERE release_id = ?'
  )
    .bind(releaseId)
    .all();

  const keysToDelete = [];
  if (releaseRow?.cover_key) keysToDelete.push(releaseRow.cover_key);
  for (const t of trackRows.results || []) {
    [t.stream_key, t.flac_key, t.wav_key, t.mp3_key].forEach((k) => {
      if (k) keysToDelete.push(k);
    });
  }

  await env.DB.prepare('DELETE FROM playlist_releases WHERE release_id = ?').bind(releaseId).run();
  await env.DB.prepare("UPDATE polls SET winner_release_id = '' WHERE winner_release_id = ?").bind(releaseId).run();
  await env.DB.prepare('DELETE FROM tracks WHERE release_id = ?').bind(releaseId).run();
  await env.DB.prepare('DELETE FROM releases WHERE id = ?').bind(releaseId).run();

  const uniqueKeys = [...new Set(keysToDelete)];
  if (uniqueKeys.length) {
    await Promise.allSettled(uniqueKeys.map((k) => env.MEDIA.delete(k)));
  }

  return jsonResponse({ deleted: true, id: releaseId }, 200, env);
}

async function savePlaylist(request, env, existingId = null) {
  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const name = String(body?.name || '').trim().slice(0, 80);
  if (!name) return errorResponse('Playlist name is required', 400, env);

  const description = String(body?.description || '').trim().slice(0, 240);
  const sortOrder = Number.isFinite(Number(body?.sortOrder)) ? Math.round(Number(body.sortOrder)) : 99;
  const playlistId = existingId || String(body?.id || '').trim() || slugify(name) || generateId('pl', name);
  const now = new Date().toISOString();

  await env.DB.prepare(
    `INSERT INTO playlists (id, name, description, sort_order, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
       name = excluded.name,
       description = excluded.description,
       sort_order = excluded.sort_order,
       updated_at = excluded.updated_at`
  )
    .bind(playlistId, name, description, sortOrder, now, now)
    .run();

  if (Array.isArray(body?.releaseIds)) {
    const uniqueReleaseIds = [...new Set(body.releaseIds.map((id) => String(id || '').trim()).filter(Boolean))];
    await env.DB.prepare('DELETE FROM playlist_releases WHERE playlist_id = ?').bind(playlistId).run();
    if (uniqueReleaseIds.length) {
      const stmts = uniqueReleaseIds.map((relId, idx) =>
        env.DB.prepare(
          'INSERT OR IGNORE INTO playlist_releases (playlist_id, release_id, position) VALUES (?, ?, ?)'
        ).bind(playlistId, relId, idx + 1)
      );
      await env.DB.batch(stmts);
    }
  }

  const { playlists } = await fetchPlaylists(env, null);
  const saved = playlists.find((p) => p.id === playlistId) || null;
  return jsonResponse({ playlist: saved, playlists }, existingId ? 200 : 201, env);
}

async function deletePlaylist(env, playlistId) {
  await env.DB.prepare('DELETE FROM playlist_releases WHERE playlist_id = ?').bind(playlistId).run();
  await env.DB.prepare('DELETE FROM playlists WHERE id = ?').bind(playlistId).run();
  return jsonResponse({ deleted: true, id: playlistId }, 200, env);
}

async function submitPollVote(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const pollId = String(body?.pollId || '').trim();
  const option = String(body?.option || '').trim().toUpperCase();
  const normalizedHandle = normalizeHandle(body?.voterHandle || body?.handle || '');
  const voterKey = normalizedHandle.toLowerCase();
  const source = String(body?.source || 'web').trim().toLowerCase() === 'android' ? 'android' : 'web';

  if (!pollId) return errorResponse('pollId is required', 400, env);
  if (!ALLOWED_POLL_OPTIONS.has(option)) return errorResponse('Option must be A or B', 400, env);
  if (!voterKey) return errorResponse('Please sign in to vote.', 401, env);

  await autoCloseExpiredPolls(env);

  const pollRow = await env.DB.prepare('SELECT id, status FROM polls WHERE id = ?').bind(pollId).first();
  if (!pollRow) return errorResponse('Poll not found', 404, env);
  if (pollRow.status !== 'open') return errorResponse('Voting is closed for this poll.', 409, env);

  const existingVote = await env.DB.prepare(
    'SELECT option_choice FROM poll_votes WHERE poll_id = ? AND voter_handle = ?'
  )
    .bind(pollId, voterKey)
    .first();

  if (existingVote) {
    const polls = await fetchPollsWithCounts(env, voterKey, false);
    const updatedPoll = polls.find((p) => p.id === pollId) || null;
    return jsonResponse({ ok: true, alreadyVoted: true, poll: updatedPoll }, 200, env);
  }

  await env.DB.prepare(
    'INSERT INTO poll_votes (poll_id, voter_handle, option_choice, source) VALUES (?, ?, ?, ?)'
  )
    .bind(pollId, voterKey, option, source)
    .run();

  const polls = await fetchPollsWithCounts(env, voterKey, false);
  const updatedPoll = polls.find((p) => p.id === pollId) || null;
  return jsonResponse({ ok: true, alreadyVoted: false, poll: updatedPoll }, 201, env);
}

async function savePoll(request, env, existingId = null) {
  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const question = String(body?.question || '').trim().slice(0, 120);
  const subtitle =
    String(body?.subtitle || 'Tap once to vote — check back when voting closes to see the winner')
      .trim()
      .slice(0, 180) || 'Tap once to vote — check back when voting closes to see the winner';
  const optionA = String(body?.optionA || '').trim().slice(0, 80);
  const optionB = String(body?.optionB || '').trim().slice(0, 80);
  const status = String(body?.status || 'open').trim().toLowerCase();
  const winnerOption = String(body?.winnerOption || '').trim().toUpperCase();
  const winnerReleaseId = String(body?.winnerReleaseId || '').trim();

  let endsAt = '';
  if (body?.durationHours !== undefined && body?.durationHours !== null && body?.durationHours !== '') {
    const hours = Number(body.durationHours);
    if (!Number.isFinite(hours) || hours < 1 || hours > 2160) {
      return errorResponse('Duration must be between 1 hour and 90 days (2160 hours).', 400, env);
    }
    endsAt = new Date(Date.now() + Math.round(hours * 3600 * 1000)).toISOString();
  } else if (body?.endsAt !== undefined) {
    const parsedEnd = parseIsoEndTime(body.endsAt);
    if (parsedEnd === null) {
      return errorResponse('Invalid endsAt date/time', 400, env);
    }
    endsAt = parsedEnd;
  }

  if (!question) return errorResponse('Poll question is required', 400, env);
  if (!optionA || !optionB) return errorResponse('Both Option A and Option B are required', 400, env);
  if (!ALLOWED_POLL_STATUSES.has(status)) return errorResponse('Status must be open, closed, or archived', 400, env);
  if (winnerOption && !ALLOWED_POLL_OPTIONS.has(winnerOption)) {
    return errorResponse('Winner option must be A, B, or empty', 400, env);
  }

  const pollId = existingId || String(body?.id || '').trim() || generateId('poll', question);
  const now = new Date().toISOString();

  if (status === 'open') {
    await env.DB.prepare("UPDATE polls SET status = 'archived', updated_at = ? WHERE status = 'open' AND id != ?")
      .bind(now, pollId)
      .run();
  }

  await env.DB.prepare(
    `INSERT INTO polls (id, question, subtitle, option_a, option_b, status, winner_option, winner_release_id, ends_at, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
       question = excluded.question,
       subtitle = excluded.subtitle,
       option_a = excluded.option_a,
       option_b = excluded.option_b,
       status = excluded.status,
       winner_option = excluded.winner_option,
       winner_release_id = excluded.winner_release_id,
       ends_at = excluded.ends_at,
       updated_at = excluded.updated_at`
  )
    .bind(pollId, question, subtitle, optionA, optionB, status, winnerOption, winnerReleaseId, endsAt, now, now)
    .run();

  const polls = await fetchPollsWithCounts(env, '', false);
  const saved = polls.find((p) => p.id === pollId) || null;
  return jsonResponse({ poll: saved, polls }, existingId ? 200 : 201, env);
}

async function deletePoll(env, pollId) {
  await env.DB.prepare('DELETE FROM poll_votes WHERE poll_id = ?').bind(pollId).run();
  await env.DB.prepare('DELETE FROM polls WHERE id = ?').bind(pollId).run();
  return jsonResponse({ deleted: true, id: pollId }, 200, env);
}

async function submitContactMessage(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const sender = String(body?.sender ?? body?.name ?? '').trim().slice(0, 80);
  const contact = String(body?.contact ?? '').trim().slice(0, 120);
  const message = String(body?.message ?? '').trim().slice(0, 1500);
  const source = String(body?.source ?? 'web').trim().toLowerCase() === 'android' ? 'android' : 'web';

  if (!sender) {
    return errorResponse('Please enter your name or @handle.', 400, env);
  }
  if (message.length < 3) {
    return errorResponse('Message must be at least 3 characters.', 400, env);
  }

  const res = await env.DB.prepare(
    `INSERT INTO contact_messages (sender, contact, message, source)
     VALUES (?, ?, ?, ?)`
  )
    .bind(sender, contact, message, source)
    .run();

  return jsonResponse({ ok: true, id: res.meta?.last_row_id ?? null }, 201, env);
}

async function listContactMessages(env) {
  const rowsRes = await env.DB.prepare(
    `SELECT id, sender, contact, message, source, status, created_at, updated_at
     FROM contact_messages
     ORDER BY CASE status WHEN 'new' THEN 0 WHEN 'read' THEN 1 ELSE 2 END, created_at DESC, id DESC
     LIMIT 300`
  ).all();

  const messages = rowsRes.results || [];
  let unread = 0;
  let resolved = 0;
  for (const m of messages) {
    if (m.status === 'new') unread += 1;
    else if (m.status === 'resolved') resolved += 1;
  }

  return jsonResponse(
    {
      ok: true,
      summary: { total: messages.length, unread, resolved },
      messages,
    },
    200,
    env
  );
}

async function updateContactMessage(request, env, rawId) {
  const id = Number(rawId);
  if (!Number.isInteger(id) || id <= 0) {
    return errorResponse('Invalid message id', 400, env);
  }

  let body;
  try {
    body = await request.json();
  } catch {
    return errorResponse('Invalid JSON body', 400, env);
  }

  const existing = await env.DB.prepare(
    'SELECT id, status FROM contact_messages WHERE id = ?'
  )
    .bind(id)
    .first();
  if (!existing) {
    return errorResponse('Message not found', 404, env);
  }

  const nextStatus = String(body?.status ?? '').trim().toLowerCase();
  if (!ALLOWED_MESSAGE_STATUSES.has(nextStatus)) {
    return errorResponse('Invalid status. Must be new, read, or resolved.', 400, env);
  }

  await env.DB.prepare(
    "UPDATE contact_messages SET status = ?, updated_at = datetime('now') WHERE id = ?"
  )
    .bind(nextStatus, id)
    .run();

  return jsonResponse({ ok: true, id, status: nextStatus }, 200, env);
}

async function deleteContactMessage(env, rawId) {
  const id = Number(rawId);
  if (!Number.isInteger(id) || id <= 0) {
    return errorResponse('Invalid message id', 400, env);
  }
  await env.DB.prepare('DELETE FROM contact_messages WHERE id = ?').bind(id).run();
  return jsonResponse({ ok: true, deleted: true, id }, 200, env);
}

export default {
  async fetch(request, env) {
    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders(env) });
    }

    const url = new URL(request.url);
    const { pathname, origin } = url;

    try {
      // Public routes
      if (request.method === 'GET' && pathname === '/api/health') {
        return jsonResponse({ ok: true, service: 'rnbstar-api' }, 200, env);
      }

      if (request.method === 'GET' && pathname === '/api/catalog') {
        const voter = url.searchParams.get('voter') || '';
        const data = await fetchCatalogData(env, origin, false, voter);
        return jsonResponse(
          {
            artists: data.artists,
            releases: data.releases,
            playlists: data.playlists,
            poll: data.poll,
            homeCards: data.homeCards,
          },
          200,
          env
        );
      }

      if (request.method === 'GET' && pathname === '/api/poll') {
        const voter = url.searchParams.get('voter') || '';
        const polls = await fetchPollsWithCounts(env, voter, true);
        return jsonResponse({ poll: polls[0] || null }, 200, env);
      }

      if (request.method === 'POST' && pathname === '/api/poll/vote') {
        return await submitPollVote(request, env);
      }

      if (request.method === 'POST' && pathname === '/api/contact') {
        return await submitContactMessage(request, env);
      }

      if ((request.method === 'GET' || request.method === 'HEAD') && pathname.startsWith('/media/')) {
        return await handleMediaRequest(request, env, pathname.slice('/media/'.length));
      }

      // Admin routes
      if (pathname.startsWith('/api/admin/')) {
        if (!isAdminAuthorized(request, env)) {
          return errorResponse('Unauthorized: invalid or missing X-Admin-Key', 401, env);
        }

        if (request.method === 'GET' && pathname === '/api/admin/catalog') {
          const data = await fetchCatalogData(env, origin, true);
          return jsonResponse(data, 200, env);
        }

        if (request.method === 'POST' && pathname === '/api/admin/upload') {
          return await handleUpload(request, env, origin);
        }

        if (request.method === 'POST' && pathname === '/api/admin/artists') {
          return await saveArtist(request, env, origin);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/artists/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/artists/'.length));
          return await deleteArtist(env, id);
        }

        if (request.method === 'POST' && pathname === '/api/admin/releases') {
          return await upsertRelease(request, env, origin, null);
        }

        if (request.method === 'PUT' && pathname.startsWith('/api/admin/releases/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/releases/'.length));
          return await upsertRelease(request, env, origin, id);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/releases/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/releases/'.length));
          return await deleteRelease(env, id);
        }

        if (request.method === 'POST' && pathname === '/api/admin/playlists') {
          return await savePlaylist(request, env, null);
        }

        if (request.method === 'PUT' && pathname.startsWith('/api/admin/playlists/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/playlists/'.length));
          return await savePlaylist(request, env, id);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/playlists/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/playlists/'.length));
          return await deletePlaylist(env, id);
        }

        if (request.method === 'GET' && pathname === '/api/admin/polls') {
          const polls = await fetchPollsWithCounts(env, '', false);
          return jsonResponse({ polls }, 200, env);
        }

        if (request.method === 'POST' && pathname === '/api/admin/polls') {
          return await savePoll(request, env, null);
        }

        if (request.method === 'PUT' && pathname.startsWith('/api/admin/polls/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/polls/'.length));
          return await savePoll(request, env, id);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/polls/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/polls/'.length));
          return await deletePoll(env, id);
        }

        if (request.method === 'GET' && pathname === '/api/admin/home-cards') {
          const homeCards = await fetchHomeCards(env, true);
          return jsonResponse({ homeCards }, 200, env);
        }

        if (request.method === 'POST' && pathname === '/api/admin/home-cards') {
          return await saveHomeCard(request, env, null);
        }

        if (request.method === 'PUT' && pathname.startsWith('/api/admin/home-cards/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/home-cards/'.length));
          return await saveHomeCard(request, env, id);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/home-cards/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/home-cards/'.length));
          return await deleteHomeCard(env, id);
        }

        if (request.method === 'GET' && pathname === '/api/admin/messages') {
          return await listContactMessages(env);
        }

        if (request.method === 'PATCH' && pathname.startsWith('/api/admin/messages/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/messages/'.length));
          return await updateContactMessage(request, env, id);
        }

        if (request.method === 'DELETE' && pathname.startsWith('/api/admin/messages/')) {
          const id = decodeURIComponent(pathname.slice('/api/admin/messages/'.length));
          return await deleteContactMessage(env, id);
        }
      }

      return errorResponse('Not found', 404, env);
    } catch (err) {
      return errorResponse(err?.message || 'Internal server error', 500, env);
    }
  },
};
