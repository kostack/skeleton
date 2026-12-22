CREATE TABLE tasks
(
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    identifier       VARCHAR(50)  NOT NULL,
    title            VARCHAR(100) NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'TODO',
    assignee_id      VARCHAR(36)  NULL,
    created_by       VARCHAR(36)  NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    last_modified_at DATETIME(6)  NOT NULL,
    version          BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_tasks_identifier UNIQUE (identifier),
    INDEX idx_tasks_created_by_created_at (created_by, created_at),
    INDEX idx_tasks_assignee_id (assignee_id),
    INDEX idx_tasks_status (status)
);
