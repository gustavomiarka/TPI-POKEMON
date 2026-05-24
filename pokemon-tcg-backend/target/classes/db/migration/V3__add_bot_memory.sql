CREATE TABLE bot_memories (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    metric_name VARCHAR(50) NOT NULL,
    metric_value DOUBLE NOT NULL,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_metric UNIQUE (user_id, metric_name),
    CONSTRAINT fk_bot_memories_users FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
