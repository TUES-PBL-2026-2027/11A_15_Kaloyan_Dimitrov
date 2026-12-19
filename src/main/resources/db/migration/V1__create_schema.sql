CREATE TABLE tracks (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type TEXT NOT NULL,
    title TEXT NOT NULL,
    creator TEXT NOT NULL,
    duration_seconds INTEGER NOT NULL,
    audio_path TEXT NOT NULL,
    CONSTRAINT ck_tracks_type CHECK (type IN ('SONG', 'PODCAST')),
    CONSTRAINT ck_tracks_title_not_blank CHECK (title ~ '[^[:space:]]'),
    CONSTRAINT ck_tracks_creator_not_blank CHECK (creator ~ '[^[:space:]]'),
    CONSTRAINT ck_tracks_duration_positive CHECK (duration_seconds > 0),
    CONSTRAINT ck_tracks_audio_path_not_blank CHECK (audio_path ~ '[^[:space:]]')
);

CREATE TABLE playlists (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL,
    CONSTRAINT uq_playlists_name UNIQUE (name),
    CONSTRAINT ck_playlists_name_not_blank CHECK (name ~ '[^[:space:]]')
);

CREATE TABLE playlist_tracks (
    playlist_id BIGINT NOT NULL,
    track_id BIGINT NOT NULL,
    position INTEGER NOT NULL,
    CONSTRAINT pk_playlist_tracks PRIMARY KEY (playlist_id, position),
    CONSTRAINT ck_playlist_tracks_position_non_negative CHECK (position >= 0),
    CONSTRAINT fk_playlist_tracks_playlist
        FOREIGN KEY (playlist_id) REFERENCES playlists (id) ON DELETE CASCADE,
    CONSTRAINT fk_playlist_tracks_track
        FOREIGN KEY (track_id) REFERENCES tracks (id) ON DELETE RESTRICT
);

CREATE TABLE history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    track_id BIGINT NOT NULL,
    played_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_history_track
        FOREIGN KEY (track_id) REFERENCES tracks (id) ON DELETE RESTRICT
);

CREATE INDEX idx_playlist_tracks_track_id ON playlist_tracks (track_id);
CREATE INDEX idx_history_track_id ON history (track_id);
CREATE INDEX idx_history_played_at ON history (played_at DESC);
