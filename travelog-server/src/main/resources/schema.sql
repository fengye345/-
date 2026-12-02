-- Travelog core schema. Portable across PostgreSQL and H2 (PostgreSQL mode).
CREATE TABLE IF NOT EXISTS core_users (
    id VARCHAR(64) PRIMARY KEY,
    phone VARCHAR(32) NOT NULL UNIQUE,
    nickname VARCHAR(80) NOT NULL,
    adult BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS core_cities (
    adcode VARCHAR(16) PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    province VARCHAR(80) NOT NULL
);

CREATE TABLE IF NOT EXISTS core_visits (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    city_adcode VARCHAR(16) NOT NULL,
    city_name VARCHAR(80) NOT NULL,
    arrived_at TIMESTAMP NOT NULL,
    method VARCHAR(16) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_core_visits_user_time ON core_visits (user_id, arrived_at);
CREATE INDEX IF NOT EXISTS idx_core_visits_user_city ON core_visits (user_id, city_adcode, arrived_at);

CREATE TABLE IF NOT EXISTS core_memory_boxes (
    id VARCHAR(64) PRIMARY KEY,
    owner_id VARCHAR(64) NOT NULL,
    city_adcode VARCHAR(16) NOT NULL,
    city_name VARCHAR(80) NOT NULL,
    title VARCHAR(120) NOT NULL,
    privacy VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_core_boxes_owner_time ON core_memory_boxes (owner_id, updated_at);

CREATE TABLE IF NOT EXISTS core_media_assets (
    id VARCHAR(64) PRIMARY KEY,
    box_id VARCHAR(64) NOT NULL,
    object_key VARCHAR(300) NOT NULL,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_core_media_box ON core_media_assets (box_id);

CREATE TABLE IF NOT EXISTS core_share_links (
    id VARCHAR(64) PRIMARY KEY,
    box_id VARCHAR(64) NOT NULL,
    token VARCHAR(80) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_core_share_token ON core_share_links (token);

CREATE TABLE IF NOT EXISTS core_share_sessions (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    city_adcode VARCHAR(16) NOT NULL,
    city_name VARCHAR(80) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_core_share_city_expire ON core_share_sessions (city_adcode, expires_at);

CREATE TABLE IF NOT EXISTS core_share_likes (
    id VARCHAR(64) PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    from_user_id VARCHAR(64) NOT NULL,
    to_user_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    UNIQUE (from_user_id, to_user_id, session_id)
);

CREATE TABLE IF NOT EXISTS core_teams (
    id VARCHAR(64) PRIMARY KEY,
    owner_id VARCHAR(64) NOT NULL,
    city_adcode VARCHAR(16) NOT NULL,
    city_name VARCHAR(80) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS core_team_members (
    id VARCHAR(64) PRIMARY KEY,
    team_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    joined_at TIMESTAMP NOT NULL,
    UNIQUE (team_id, user_id)
);

CREATE TABLE IF NOT EXISTS core_knowledge_chunks (
    id VARCHAR(64) PRIMARY KEY,
    city_adcode VARCHAR(16) NOT NULL,
    city_name VARCHAR(80) NOT NULL,
    spot VARCHAR(120) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    source VARCHAR(160) NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_core_knowledge_city ON core_knowledge_chunks (city_adcode, spot);
