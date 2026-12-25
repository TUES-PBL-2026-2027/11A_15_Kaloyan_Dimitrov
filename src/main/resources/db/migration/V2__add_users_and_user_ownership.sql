CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT ck_users_username_not_blank CHECK (username ~ '[^[:space:]]'),
    CONSTRAINT ck_users_password_hash_not_blank CHECK (password_hash ~ '[^[:space:]]')
);

DELETE FROM history;
DELETE FROM playlist_tracks;
DELETE FROM playlists;

ALTER TABLE playlists
    ADD COLUMN user_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_playlists_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    DROP CONSTRAINT uq_playlists_name,
    ADD CONSTRAINT uq_playlists_user_name UNIQUE (user_id, name);

ALTER TABLE history
    ADD COLUMN user_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_history_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

CREATE INDEX idx_playlists_user_id ON playlists (user_id);
CREATE INDEX idx_history_user_id ON history (user_id);
