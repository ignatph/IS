CREATE TABLE IF NOT EXISTS location (
    id          SERIAL PRIMARY KEY,
    x           REAL NOT NULL,
    y           DOUBLE PRECISION NOT NULL,
    z           DOUBLE PRECISION NOT NULL,
    name        VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS coordinates (
    id          SERIAL PRIMARY KEY,
    x           INTEGER NOT NULL,
    y           REAL NOT NULL
);

CREATE TABLE IF NOT EXISTS discipline (
    id                  SERIAL PRIMARY KEY,
    name                VARCHAR(255) NOT NULL CHECK (btrim(name) <> ''),
    self_study_hours    INTEGER
);

CREATE TABLE IF NOT EXISTS person (
    id              SERIAL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL CHECK (btrim(name) <> ''),
    eye_color       VARCHAR(32) NOT NULL CHECK (eye_color IN ('GREEN','RED','BLACK','YELLOW','BROWN')),
    hair_color      VARCHAR(32) CHECK (hair_color IN ('GREEN','RED','BLACK','YELLOW','BROWN')),
    location_id     INTEGER REFERENCES location(id) ON DELETE SET NULL,
    height          DOUBLE PRECISION NOT NULL CHECK (height > 0),
    nationality     VARCHAR(32) CHECK (nationality IN ('RUSSIA','USA','SPAIN','NORTH_KOREA','JAPAN'))
);

CREATE TABLE IF NOT EXISTS lab_work (
    id                          SERIAL PRIMARY KEY CHECK (id > 0),
    name                        VARCHAR(255) NOT NULL CHECK (btrim(name) <> ''),
    coordinates_id              INTEGER NOT NULL UNIQUE REFERENCES coordinates(id) ON DELETE CASCADE,
    creation_date               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    description                 TEXT,
    difficulty                  VARCHAR(32) NOT NULL CHECK (difficulty IN ('EASY','HARD','VERY_HARD','INSANE','HOPELESS')),
    discipline_id               INTEGER NOT NULL REFERENCES discipline(id) ON DELETE CASCADE,
    minimal_point               DOUBLE PRECISION NOT NULL CHECK (minimal_point > 0),
    personal_qualities_minimum  REAL CHECK (personal_qualities_minimum IS NULL OR personal_qualities_minimum > 0),
    personal_qualities_maximum  DOUBLE PRECISION NOT NULL CHECK (personal_qualities_maximum > 0),
    author_id                   INTEGER NOT NULL REFERENCES person(id) ON DELETE CASCADE
);

ALTER TABLE location ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE coordinates ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE discipline ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE person ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE lab_work ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE OR REPLACE FUNCTION labs_by_name(p TEXT)
RETURNS SETOF lab_work AS $$
BEGIN
    RETURN QUERY
    SELECT * FROM lab_work WHERE strpos(lower(name), lower(p)) > 0;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION labs_by_desc(p TEXT)
RETURNS SETOF lab_work AS $$
BEGIN
    RETURN QUERY
    SELECT * FROM lab_work
    WHERE description IS NOT NULL AND left(lower(description), length(p)) = lower(p);
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION uniq_pqmin()
RETURNS TABLE(value REAL) AS $$
BEGIN
    RETURN QUERY
    SELECT DISTINCT personal_qualities_minimum
    FROM lab_work
    ORDER BY 1;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION lower_diff(p_id INTEGER, p_steps INTEGER)
RETURNS VARCHAR AS $$
DECLARE
    cur VARCHAR(32);
    levels TEXT[] := ARRAY['EASY', 'HARD', 'VERY_HARD', 'INSANE', 'HOPELESS'];
    idx INTEGER;
    new_idx INTEGER;
BEGIN
    IF p_steps IS NULL OR p_steps < 0 THEN
        RAISE EXCEPTION 'steps >= 0';
    END IF;
    SELECT difficulty INTO cur FROM lab_work WHERE id = p_id FOR UPDATE;
    IF NOT FOUND OR cur IS NULL THEN
        RAISE EXCEPTION 'not found %', p_id;
    END IF;
    idx := array_position(levels, cur);
    IF idx IS NULL THEN
        RAISE EXCEPTION 'bad difficulty %', cur;
    END IF;
    new_idx := GREATEST(1, idx - p_steps);
    UPDATE lab_work
    SET difficulty = levels[new_idx], version = version + 1
    WHERE id = p_id AND difficulty IS DISTINCT FROM levels[new_idx];
    RETURN levels[new_idx];
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION add_hardest(p_disc INTEGER)
RETURNS VOID AS $$
DECLARE
    levels TEXT[] := ARRAY['EASY', 'HARD', 'VERY_HARD', 'INSANE', 'HOPELESS'];
BEGIN
    IF NOT EXISTS (SELECT 1 FROM discipline WHERE id = p_disc) THEN
        RAISE EXCEPTION 'no disc %', p_disc;
    END IF;
    UPDATE lab_work
    SET discipline_id = p_disc, version = version + 1
    WHERE discipline_id IS DISTINCT FROM p_disc AND id IN (
        SELECT id FROM lab_work
        ORDER BY array_position(levels, difficulty) DESC, id DESC
        LIMIT 10
    );
END;
$$ LANGUAGE plpgsql;

CREATE TABLE IF NOT EXISTS app_user (
    login VARCHAR(64) PRIMARY KEY,
    password_hash VARCHAR(128) NOT NULL,
    role VARCHAR(10) NOT NULL CHECK (role IN ('USER','ADMIN'))
);

CREATE TABLE IF NOT EXISTS import_operation (
    id BIGSERIAL PRIMARY KEY,
    initiated_by VARCHAR(64) NOT NULL REFERENCES app_user(login),
    started_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(16) NOT NULL,
    added_count INTEGER,
    detail VARCHAR(500),
    CHECK ((status = 'SUCCESS' AND added_count IS NOT NULL AND added_count > 0)
        OR (status IN ('RUNNING','FAILED') AND added_count IS NULL))
);
