# E/R Model

```mermaid
erDiagram
    USERS ||--o{ PLAYLISTS : owns
    USERS ||--o{ HISTORY : owns
    TRACKS ||--o{ PLAYLIST_TRACKS : "appears in"
    PLAYLISTS ||--o{ PLAYLIST_TRACKS : contains
    TRACKS ||--o{ HISTORY : "played in"

    USERS {
        bigint id PK
        text username UK "not blank"
        text password_hash "not blank"
        timestamptz created_at "default now()"
    }

    TRACKS {
        bigint id PK
        text type
        text title
        text creator
        integer duration_seconds
        text audio_path
    }

    PLAYLISTS {
        bigint id PK
        bigint user_id FK
        text name
    }

    PLAYLIST_TRACKS {
        bigint playlist_id PK,FK
        bigint track_id PK,FK
        integer position
    }

    HISTORY {
        bigint id PK
        bigint user_id FK
        bigint track_id FK
        timestamptz played_at
    }
```

Each user may have playlists with the same name only once, so `(user_id, name)`
is unique. Deleting a user deletes its playlists and history entries. Playlist
tracks and history entries are indexed by their foreign-key columns.
