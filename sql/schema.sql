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
    name                VARCHAR(255) NOT NULL CHECK (name <> ''),
    self_study_hours    INTEGER
);

CREATE TABLE IF NOT EXISTS person (
    id              SERIAL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL CHECK (name <> ''),
    eye_color       VARCHAR(32) NOT NULL,
    hair_color      VARCHAR(32),
    location_id     INTEGER REFERENCES location(id) ON DELETE SET NULL,
    height          DOUBLE PRECISION NOT NULL CHECK (height > 0),
    nationality     VARCHAR(32)
);

CREATE TABLE IF NOT EXISTS lab_work (
    id                          SERIAL PRIMARY KEY,
    name                        VARCHAR(255) NOT NULL CHECK (name <> ''),
    coordinates_id              INTEGER NOT NULL REFERENCES coordinates(id) ON DELETE CASCADE,
    creation_date               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    description                 TEXT,
    difficulty                  VARCHAR(32) NOT NULL,
    discipline_id               INTEGER NOT NULL REFERENCES discipline(id) ON DELETE CASCADE,
    minimal_point               DOUBLE PRECISION NOT NULL CHECK (minimal_point > 0),
    personal_qualities_minimum  REAL CHECK (personal_qualities_minimum IS NULL OR personal_qualities_minimum > 0),
    personal_qualities_maximum  DOUBLE PRECISION NOT NULL CHECK (personal_qualities_maximum > 0),
    author_id                   INTEGER NOT NULL REFERENCES person(id) ON DELETE CASCADE
);

CREATE OR REPLACE FUNCTION labs_by_name(p TEXT)
RETURNS SETOF lab_work AS $$
BEGIN
    RETURN QUERY
    SELECT * FROM lab_work WHERE name ILIKE '%' || p || '%';
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION labs_by_desc(p TEXT)
RETURNS SETOF lab_work AS $$
BEGIN
    RETURN QUERY
    SELECT * FROM lab_work
    WHERE description IS NOT NULL AND description ILIKE p || '%';
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION uniq_pqmin()
RETURNS TABLE(value REAL) AS $$
BEGIN
    RETURN QUERY
    SELECT DISTINCT personal_qualities_minimum
    FROM lab_work
    WHERE personal_qualities_minimum IS NOT NULL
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
    SELECT difficulty INTO cur FROM lab_work WHERE id = p_id;
    IF NOT FOUND OR cur IS NULL THEN
        RAISE EXCEPTION 'not found %', p_id;
    END IF;
    idx := array_position(levels, cur);
    IF idx IS NULL THEN
        RAISE EXCEPTION 'bad difficulty %', cur;
    END IF;
    -- EASY=1 ... HOPELESS=5; «понизить» = сдвиг к EASY
    new_idx := GREATEST(1, idx - p_steps);
    UPDATE lab_work SET difficulty = levels[new_idx] WHERE id = p_id;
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
    SET discipline_id = p_disc
    WHERE id IN (
        SELECT id FROM lab_work
        ORDER BY array_position(levels, difficulty) DESC, id DESC
        LIMIT 10
    );
END;
$$ LANGUAGE plpgsql;
