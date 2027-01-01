/**
 * RnBStar Cloudflare Worker API (D1 + R2)
 *
 * Public endpoints:
 *   GET  /api/health
 *   GET  /api/catalog               -> Published releases + artists with ready media URLs
 *   POST /api/contact               -> Submit a public contact message
 *   GET  /media/*                   -> Streams audio/images from R2 (Range 206 + ?download=1)
 *
 * Admin endpoints (Header: X-Admin-Key matching env.ADMIN_SECRET):
 *   GET    /api/admin/catalog       -> All artists, draft + published releases, KPI stats
 *   POST   /api/admin/artists       -> Create or update an artist
 *   DELETE /api/admin/artists/:id   -> Delete an artist (and cascades releases)
 *   POST   /api/admin/releases      -> Create a Single or Album with tracks
 *   PUT    /api/admin/releases/:id  -> Update release metadata, status, and tracks
 *   DELETE /api/admin/releases/:id  -> Delete release + clean up R2 objects
 *   POST   /api/admin/upload        -> Upload lossless FLAC audio to R2
 *   GET    /api/admin/messages      -> List contact messages + status summary
 *   PATCH  /api/admin/messages/:id  -> Update contact message status (new/read/resolved)
 *   DELETE /api/admin/messages/:id  -> Delete a contact message
 */

const ALLOWED_EXTENSIONS = new Set(['flac']);
const ALLOWED_MESSAGE_STATUSES = new Set(['new', 'read', 'resolved']);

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

async function fetchCatalogData(env, origin, includeDrafts = false) {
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
  };

  return { artists, releases, stats };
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

  await env.DB.prepare('DELETE FROM tracks WHERE release_id = ?').bind(releaseId).run();
  await env.DB.prepare('DELETE FROM releases WHERE id = ?').bind(releaseId).run();

  const uniqueKeys = [...new Set(keysToDelete)];
  if (uniqueKeys.length) {
    await Promise.allSettled(uniqueKeys.map((k) => env.MEDIA.delete(k)));
  }

  return jsonResponse({ deleted: true, id: releaseId }, 200, env);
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
        const data = await fetchCatalogData(env, origin, false);
        return jsonResponse({ artists: data.artists, releases: data.releases }, 200, env);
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
