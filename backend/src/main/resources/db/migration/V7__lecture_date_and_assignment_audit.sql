ALTER TABLE substitution_requests
    ADD COLUMN lecture_date DATE NULL,
    ADD COLUMN admin_intervention_required BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN assigned_at DATETIME(6) NULL,
    ADD COLUMN assigned_by_user_id CHAR(36) NULL,
    ADD COLUMN assignment_source VARCHAR(24) NULL,
    ADD CONSTRAINT fk_subreq_assigned_by FOREIGN KEY (assigned_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    ADD INDEX ix_sub_requests_lecture_date (lecture_date),
    ADD UNIQUE KEY uq_sub_requests_entry_date (timetable_entry_id, lecture_date);
