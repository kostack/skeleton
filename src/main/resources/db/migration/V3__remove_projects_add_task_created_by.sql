-- Tasks no longer belong to projects; access is granted to the task's creator and assignee
ALTER TABLE tasks
    ADD COLUMN created_by VARCHAR(36) NULL AFTER assignee_id;

-- Existing tasks are credited to the owner of their project
UPDATE tasks t
    JOIN projects p ON p.id = t.project_id
SET t.created_by = p.owner_id;

ALTER TABLE projects
    DROP FOREIGN KEY fk_projects_featured_task_id;

ALTER TABLE tasks
    DROP FOREIGN KEY fk_tasks_project_id;

ALTER TABLE tasks
    DROP INDEX idx_tasks_project_id_created_at,
    DROP INDEX idx_tasks_project_id_status,
    DROP COLUMN project_id,
    MODIFY COLUMN created_by VARCHAR(36) NOT NULL,
    ADD INDEX idx_tasks_created_by_created_at (created_by, created_at),
    ADD INDEX idx_tasks_status (status);

DROP TABLE projects;
