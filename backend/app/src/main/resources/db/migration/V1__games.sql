CREATE TABLE player_account (
    id         UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE game (
    id         UUID PRIMARY KEY,
    player_id  UUID        NOT NULL REFERENCES player_account (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX game_player_idx ON game (player_id, created_at DESC);

-- One snapshot per year of life; actions within a year overwrite that year's row.
CREATE TABLE game_state (
    game_id UUID  NOT NULL REFERENCES game (id) ON DELETE CASCADE,
    age     INT   NOT NULL,
    state   JSONB NOT NULL,
    PRIMARY KEY (game_id, age)
);
