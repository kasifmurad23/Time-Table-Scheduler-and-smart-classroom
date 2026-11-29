CREATE TABLE institutions
(
    id         CHAR(36) PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE departments
(
    id             CHAR(36) PRIMARY KEY,
    institution_id CHAR(36)     NOT NULL,
    name           VARCHAR(255) NOT NULL,
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX          ix_departments_institution(institution_id),
    CONSTRAINT fk_departments_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE
);
CREATE TABLE programs
(
    id            CHAR(36) PRIMARY KEY,
    department_id CHAR(36)     NOT NULL,
    name          VARCHAR(255) NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX         ix_programs_department(department_id),
    CONSTRAINT fk_programs_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE CASCADE
);
CREATE TABLE sections
(
    id           CHAR(36) PRIMARY KEY,
    program_id   CHAR(36)     NOT NULL,
    name         VARCHAR(255) NOT NULL,
    code         VARCHAR(64) UNIQUE,
    passkey_hash VARCHAR(100) NOT NULL,
    semester     INT          NOT NULL CHECK (semester > 0),
    strength     INT          NOT NULL CHECK (strength > 0),
    batch_count  INT          NOT NULL DEFAULT 1 CHECK (batch_count >= 1),
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX        ix_sections_program(program_id),
    CONSTRAINT fk_sections_program FOREIGN KEY (program_id) REFERENCES programs (id) ON DELETE CASCADE
);
CREATE TABLE rooms
(
    id             CHAR(36) PRIMARY KEY,
    institution_id CHAR(36)     NOT NULL,
    name           VARCHAR(255) NOT NULL,
    room_type      VARCHAR(24)  NOT NULL DEFAULT 'classroom',
    capacity       INT          NOT NULL CHECK (capacity > 0),
    equipment_tags JSON         NOT NULL,
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_rooms_type CHECK (room_type IN ('classroom', 'lab', 'seminar')),
    CONSTRAINT fk_rooms_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE
);
CREATE TABLE courses
(
    id                CHAR(36) PRIMARY KEY,
    department_id     CHAR(36)     NOT NULL,
    code              VARCHAR(64)  NOT NULL,
    name              VARCHAR(255) NOT NULL,
    credits           INT          NOT NULL DEFAULT 3,
    sessions_per_week INT          NOT NULL CHECK (sessions_per_week > 0),
    lab_required      BOOLEAN      NOT NULL DEFAULT FALSE,
    is_elective       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_courses_department_code(department_id,code),
    CONSTRAINT fk_courses_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE CASCADE
);
CREATE TABLE faculty
(
    id              CHAR(36) PRIMARY KEY,
    institution_id  CHAR(36)     NOT NULL,
    department_id   CHAR(36),
    name            VARCHAR(255) NOT NULL,
    email           VARCHAR(320) NOT NULL UNIQUE,
    max_weekly_load INT          NOT NULL DEFAULT 18 CHECK (max_weekly_load > 0),
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX           ix_faculty_department(department_id),
    CONSTRAINT fk_faculty_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE,
    CONSTRAINT fk_faculty_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL
);
CREATE TABLE faculty_qualifications
(
    id         CHAR(36) PRIMARY KEY,
    faculty_id CHAR(36) NOT NULL,
    course_id  CHAR(36) NOT NULL,
    UNIQUE KEY uq_faculty_course(faculty_id,course_id),
    CONSTRAINT fk_qualification_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_qualification_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
);
CREATE TABLE section_courses
(
    id                CHAR(36) PRIMARY KEY,
    section_id        CHAR(36) NOT NULL,
    course_id         CHAR(36) NOT NULL,
    sessions_per_week INT,
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_section_course(section_id,course_id),
    CONSTRAINT fk_section_courses_section FOREIGN KEY (section_id) REFERENCES sections (id) ON DELETE CASCADE,
    CONSTRAINT fk_section_courses_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
);
CREATE TABLE time_slots
(
    id             CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    day_of_week    INT      NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    period INT NOT NULL CHECK (period > 0),
    starts_at      TIME     NOT NULL,
    ends_at        TIME     NOT NULL,
    UNIQUE KEY uq_slot_day_period(institution_id,day_of_week, period),
    CONSTRAINT fk_slots_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE
);
CREATE TABLE elective_slot_blocks
(
    time_slot_id CHAR(36) PRIMARY KEY,
    CONSTRAINT fk_elective_slot FOREIGN KEY (time_slot_id) REFERENCES time_slots (id) ON DELETE CASCADE
);
CREATE TABLE scheduling_constraints
(
    id               CHAR(36) PRIMARY KEY,
    institution_id   CHAR(36)     NOT NULL,
    constraint_key   VARCHAR(128) NOT NULL,
    constraint_value JSON         NOT NULL,
    kind             VARCHAR(8)   NOT NULL DEFAULT 'soft',
    UNIQUE KEY uq_constraint(institution_id,constraint_key),
    CHECK (kind IN ('hard', 'soft')),
    CONSTRAINT fk_constraints_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE
);
CREATE TABLE timetable_versions
(
    id             CHAR(36) PRIMARY KEY,
    institution_id CHAR(36)    NOT NULL,
    status         VARCHAR(16) NOT NULL DEFAULT 'draft',
    created_by     CHAR(36),
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    published_at   DATETIME(6),
    violations     JSON        NOT NULL,
    INDEX          ix_versions_status_created(status,created_at),
    CHECK (status IN ('draft', 'published', 'archived')),
    CONSTRAINT fk_versions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE
);
CREATE TABLE timetable_entries
(
    id           CHAR(36) PRIMARY KEY,
    version_id   CHAR(36) NOT NULL,
    section_id   CHAR(36) NOT NULL,
    course_id    CHAR(36) NOT NULL,
    faculty_id   CHAR(36) NOT NULL,
    room_id      CHAR(36) NOT NULL,
    time_slot_id CHAR(36) NOT NULL,
    batch        INT,
    is_elective  BOOLEAN  NOT NULL DEFAULT FALSE,
    INDEX        ix_entries_version(version_id),
    INDEX        ix_entries_faculty(faculty_id),
    INDEX        ix_entries_section(section_id),
    INDEX        ix_entries_section_batch(section_id,batch),
    CONSTRAINT fk_entries_version FOREIGN KEY (version_id) REFERENCES timetable_versions (id) ON DELETE CASCADE,
    CONSTRAINT fk_entries_section FOREIGN KEY (section_id) REFERENCES sections (id) ON DELETE CASCADE,
    CONSTRAINT fk_entries_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT fk_entries_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_entries_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE,
    CONSTRAINT fk_entries_slot FOREIGN KEY (time_slot_id) REFERENCES time_slots (id) ON DELETE CASCADE
);
CREATE TABLE substitution_requests
(
    id                   CHAR(36) PRIMARY KEY,
    institution_id       CHAR(36)    NOT NULL,
    requester_faculty_id CHAR(36)    NOT NULL,
    timetable_entry_id   CHAR(36)    NOT NULL,
    reason               TEXT,
    deadline             DATETIME(6) NOT NULL,
    status               VARCHAR(16) NOT NULL DEFAULT 'open',
    assigned_faculty_id  CHAR(36),
    created_at           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX                ix_sub_requests_status(status),
    INDEX                ix_sub_requests_requester(requester_faculty_id),
    CONSTRAINT fk_subreq_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE,
    CONSTRAINT fk_subreq_requester FOREIGN KEY (requester_faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_subreq_entry FOREIGN KEY (timetable_entry_id) REFERENCES timetable_entries (id) ON DELETE CASCADE,
    CONSTRAINT fk_subreq_assignee FOREIGN KEY (assigned_faculty_id) REFERENCES faculty (id) ON DELETE SET NULL,
    CHECK (status IN ('open', 'assigned', 'unfilled', 'expired'))
);
CREATE TABLE substitution_candidates
(
    id           CHAR(36) PRIMARY KEY,
    request_id   CHAR(36)    NOT NULL,
    faculty_id   CHAR(36)    NOT NULL,
    priority     INT         NOT NULL,
    response     VARCHAR(16) NOT NULL DEFAULT 'pending',
    responded_at DATETIME(6),
    UNIQUE KEY uq_candidate_request_faculty(request_id,faculty_id),
    INDEX        ix_candidates_faculty(faculty_id),
    CONSTRAINT fk_candidates_request FOREIGN KEY (request_id) REFERENCES substitution_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_candidates_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CHECK (priority IN (1, 2, 3)),
    CHECK (response IN ('pending', 'accepted', 'rejected', 'timed_out'))
);
CREATE TABLE substitution_penalties
(
    id             CHAR(36) PRIMARY KEY,
    institution_id CHAR(36)    NOT NULL,
    faculty_id     CHAR(36)    NOT NULL,
    request_id     CHAR(36),
    reason         VARCHAR(16) NOT NULL,
    created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX          ix_penalties_faculty(faculty_id),
    CONSTRAINT fk_penalties_institution FOREIGN KEY (institution_id) REFERENCES institutions (id) ON DELETE CASCADE,
    CONSTRAINT fk_penalties_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_penalties_request FOREIGN KEY (request_id) REFERENCES substitution_requests (id) ON DELETE SET NULL,
    CHECK (reason IN ('rejected', 'timed_out'))
);
CREATE TABLE users
(
    id            CHAR(36) PRIMARY KEY,
    email         VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    faculty_id    CHAR(36),
    section_id    CHAR(36),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX         ix_users_faculty(faculty_id),
    INDEX         ix_users_section(section_id),
    CONSTRAINT fk_users_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE SET NULL,
    CONSTRAINT fk_users_section FOREIGN KEY (section_id) REFERENCES sections (id) ON DELETE SET NULL,
    CHECK (role IN ('ADMIN', 'FACULTY', 'STUDENT'))
);
CREATE TABLE notifications
(
    id         CHAR(36) PRIMARY KEY,
    user_id    CHAR(36)     NOT NULL,
    title      VARCHAR(255) NOT NULL,
    body       TEXT         NOT NULL,
    kind       VARCHAR(64)  NOT NULL DEFAULT 'info',
    read_at    DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX      ix_notifications_user_created(user_id,created_at),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE device_tokens
(
    id         CHAR(36) PRIMARY KEY,
    user_id    CHAR(36)     NOT NULL,
    token      VARCHAR(512) NOT NULL,
    platform   VARCHAR(32)  NOT NULL DEFAULT 'web',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_device_user_token(user_id,token),
    CONSTRAINT fk_device_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE refresh_tokens
(
    id         CHAR(36) PRIMARY KEY,
    token_hash CHAR(64) NOT NULL UNIQUE,
    user_id    CHAR(36) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX      ix_refresh_user(user_id),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
