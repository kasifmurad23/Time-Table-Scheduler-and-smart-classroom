CREATE TABLE faculty_registration_requests
(
    id            CHAR(36) PRIMARY KEY,
    full_name     VARCHAR(255) NOT NULL,
    email         VARCHAR(320) NOT NULL,
    department_id CHAR(36)     NOT NULL,
    password_hash VARCHAR(100),
    status        VARCHAR(24)  NOT NULL DEFAULT 'PENDING_APPROVAL',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reviewed_at   DATETIME(6),
    reviewed_by   CHAR(36),
    faculty_id    CHAR(36),
    UNIQUE KEY uq_faculty_registration_email(email),
    INDEX ix_faculty_registration_status_created(status, created_at),
    CONSTRAINT fk_faculty_registration_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_registration_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_faculty_registration_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE SET NULL,
    CHECK (status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED'))
);
