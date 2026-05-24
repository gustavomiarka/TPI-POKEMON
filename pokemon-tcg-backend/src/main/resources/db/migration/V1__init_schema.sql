CREATE TABLE users (
    id VARCHAR(36) PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    theme VARCHAR(20) DEFAULT 'dark',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE card_cache (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    supertype VARCHAR(20) NOT NULL,
    subtypes VARCHAR(100),
    hp INT DEFAULT 0,
    types VARCHAR(50),
    weakness_type VARCHAR(50),
    weakness_multiplier INT DEFAULT 2,
    resistance_type VARCHAR(50),
    resistance_value INT DEFAULT 0,
    retreat_cost_json TEXT,
    attacks_json TEXT,
    trainer_effect_strategy_id VARCHAR(50),
    image_url VARCHAR(255),
    cached_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE decks (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    card_ids_json TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_decks_users FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
