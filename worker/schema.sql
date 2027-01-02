-- RnBStar D1 Schema (Artists, Releases, Tracks)

CREATE TABLE IF NOT EXISTS artists (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  genre TEXT NOT NULL DEFAULT 'R&B',
  location TEXT NOT NULL DEFAULT '',
  initials TEXT NOT NULL DEFAULT '',
  avatar_key TEXT NOT NULL DEFAULT '',
  avatar_url TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS releases (
  id TEXT PRIMARY KEY,
  artist_id TEXT NOT NULL,
  title TEXT NOT NULL,
  type TEXT NOT NULL DEFAULT 'Single' CHECK (type IN ('Single', 'Album')),
  genre TEXT NOT NULL DEFAULT 'R&B',
  year INTEGER NOT NULL DEFAULT 2026,
  cover_key TEXT NOT NULL DEFAULT '',
  cover_url TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'published')),
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  updated_at TEXT NOT NULL DEFAULT (datetime('now')),
  FOREIGN KEY (artist_id) REFERENCES artists(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tracks (
  id TEXT PRIMARY KEY,
  release_id TEXT NOT NULL,
  track_number INTEGER NOT NULL DEFAULT 1,
  title TEXT NOT NULL,
  duration INTEGER NOT NULL DEFAULT 0,
  format TEXT NOT NULL DEFAULT 'FLAC',
  stream_key TEXT NOT NULL DEFAULT '',
  flac_key TEXT NOT NULL DEFAULT '',
  wav_key TEXT NOT NULL DEFAULT '',
  mp3_key TEXT NOT NULL DEFAULT '',
  lyrics TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  FOREIGN KEY (release_id) REFERENCES releases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_releases_status ON releases(status);
CREATE INDEX IF NOT EXISTS idx_releases_artist ON releases(artist_id);
CREATE INDEX IF NOT EXISTS idx_tracks_release ON tracks(release_id, track_number);

CREATE TABLE IF NOT EXISTS contact_messages (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  sender TEXT NOT NULL DEFAULT '',
  contact TEXT NOT NULL DEFAULT '',
  message TEXT NOT NULL,
  source TEXT NOT NULL DEFAULT 'web',
  status TEXT NOT NULL DEFAULT 'new' CHECK (status IN ('new', 'read', 'resolved')),
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX IF NOT EXISTS idx_contact_messages_status ON contact_messages(status, created_at DESC);

-- Curated Playlists (seeded from YT Creator playlist suggestions)
CREATE TABLE IF NOT EXISTS playlists (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS playlist_releases (
  playlist_id TEXT NOT NULL,
  release_id TEXT NOT NULL,
  position INTEGER NOT NULL DEFAULT 0,
  added_at TEXT NOT NULL DEFAULT (datetime('now')),
  PRIMARY KEY (playlist_id, release_id),
  FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
  FOREIGN KEY (release_id) REFERENCES releases(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_playlists_order ON playlists(sort_order ASC, name COLLATE NOCASE ASC);
CREATE INDEX IF NOT EXISTS idx_playlist_releases_order ON playlist_releases(playlist_id, position ASC, added_at ASC);

INSERT OR IGNORE INTO playlists (id, name, description, sort_order) VALUES
  ('for-moving-on', 'For moving on', 'Letting go, healing, and stepping forward', 1),
  ('asking-forgiveness', 'Asking Forgiveness', 'Apology ballads and making things right', 2),
  ('when-you-feel-lonely', 'When You Feel Lonely', 'Midnight comfort for quiet, empty rooms', 3),
  ('when-you-feel-sad', 'When You Feel Sad', 'Vulnerable slow jams to sit with your feelings', 4),
  ('when-someone-dies', 'When Someone Dies', 'Tributes, grief, and soulful remembrance', 5),
  ('when-you-feel-heartbroken', 'When You Feel Heartbroken', 'Raw R&B for heartbreak and unhealed love', 6),
  ('when-you-have-doubts', 'When You Have Doubts', 'Trust, tension, and second-guessing love', 7),
  ('late-night-rnb', 'Late-Night R&B', 'Smooth after-hours and bedroom R&B vibes', 8),
  ('forever-love-dedication', 'Forever Love / Dedication', 'Devotion, loyalty, and timeless love songs', 9),
  ('toxic-savage-rnb', 'Toxic / Savage R&B', 'Unfiltered confessions and savage R&B energy', 10),
  ('love-and-romance', 'Love & Romance', 'Warm slow jams for love and intimacy', 11);

INSERT OR IGNORE INTO playlist_releases (playlist_id, release_id, position)
  SELECT 'when-you-have-doubts', 'puppet', 1
  WHERE EXISTS (SELECT 1 FROM releases WHERE id = 'puppet');

INSERT OR IGNORE INTO playlist_releases (playlist_id, release_id, position)
  SELECT 'late-night-rnb', 'puppet', 1
  WHERE EXISTS (SELECT 1 FROM releases WHERE id = 'puppet');

-- 1-Tap Music Video Vote Polls
CREATE TABLE IF NOT EXISTS polls (
  id TEXT PRIMARY KEY,
  question TEXT NOT NULL,
  subtitle TEXT NOT NULL DEFAULT 'Tap once to vote — check back when voting closes to see the winner',
  option_a TEXT NOT NULL,
  option_b TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed', 'archived')),
  winner_option TEXT NOT NULL DEFAULT '' CHECK (winner_option IN ('', 'A', 'B')),
  winner_release_id TEXT NOT NULL DEFAULT '',
  ends_at TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS poll_votes (
  poll_id TEXT NOT NULL,
  voter_handle TEXT NOT NULL,
  option_choice TEXT NOT NULL CHECK (option_choice IN ('A', 'B')),
  source TEXT NOT NULL DEFAULT 'web',
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  PRIMARY KEY (poll_id, voter_handle),
  FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_polls_status ON polls(status, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_poll_votes_poll ON poll_votes(poll_id, option_choice);

INSERT OR IGNORE INTO polls (id, question, subtitle, option_a, option_b, status)
  SELECT 'mv-vote-1', 'Which music video do you want to see?', 'Tap once to vote — check back when voting closes to see the winner', 'Bedroom Safari', 'Dopamine', 'open'
  WHERE NOT EXISTS (SELECT 1 FROM polls);

-- Home Feed Cards (Notes, Promotions, External/YouTube Videos, Announcements)
CREATE TABLE IF NOT EXISTS home_cards (
  id TEXT PRIMARY KEY,
  card_type TEXT NOT NULL DEFAULT 'note' CHECK (card_type IN ('note', 'promo', 'video', 'announcement')),
  badge TEXT NOT NULL DEFAULT '',
  title TEXT NOT NULL,
  body TEXT NOT NULL DEFAULT '',
  link_url TEXT NOT NULL DEFAULT '',
  link_label TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'published' CHECK (status IN ('draft', 'published')),
  pinned INTEGER NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 0,
  expires_at TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE INDEX IF NOT EXISTS idx_home_cards_status ON home_cards(status, pinned DESC, sort_order ASC, updated_at DESC);
