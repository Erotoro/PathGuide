CREATE TABLE IF NOT EXISTS landmarks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_uuid TEXT NOT NULL,
    world_name TEXT NOT NULL,
    x REAL NOT NULL,
    y REAL NOT NULL,
    z REAL NOT NULL,
    name_original TEXT NOT NULL,
    name_normalized TEXT NOT NULL,
    visibility TEXT NOT NULL CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    marker_world TEXT NOT NULL,
    marker_x INTEGER NOT NULL,
    marker_y INTEGER NOT NULL,
    marker_z INTEGER NOT NULL,
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    description TEXT DEFAULT NULL
);

CREATE INDEX IF NOT EXISTS idx_landmarks_public_name
    ON landmarks (visibility, name_normalized);

CREATE INDEX IF NOT EXISTS idx_landmarks_owner_name
    ON landmarks (owner_uuid, name_normalized);

CREATE UNIQUE INDEX IF NOT EXISTS uq_landmarks_public_name
    ON landmarks (name_normalized)
    WHERE visibility = 'PUBLIC';

CREATE UNIQUE INDEX IF NOT EXISTS uq_landmarks_private_owner_name
    ON landmarks (owner_uuid, name_normalized)
    WHERE visibility = 'PRIVATE';

CREATE UNIQUE INDEX IF NOT EXISTS uq_landmarks_marker
    ON landmarks (marker_world, marker_x, marker_y, marker_z);
