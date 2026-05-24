ALTER TABLE users ADD COLUMN wins INT DEFAULT 0;
ALTER TABLE users ADD COLUMN losses INT DEFAULT 0;

CREATE TABLE match_history (
    id VARCHAR(36) PRIMARY KEY,
    p1_id VARCHAR(36) NOT NULL,
    p1_username VARCHAR(50) NOT NULL,
    p2_id VARCHAR(36) NOT NULL,
    p2_username VARCHAR(50) NOT NULL,
    winner_id VARCHAR(36),
    winner_username VARCHAR(50),
    p1_deck_name VARCHAR(100),
    p2_deck_name VARCHAR(100),
    turn_number INT DEFAULT 1,
    ended_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
