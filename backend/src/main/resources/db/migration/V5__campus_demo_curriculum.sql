CREATE TABLE academic_schemes
(
    id                  CHAR(36) PRIMARY KEY,
    program_id          CHAR(36)      NOT NULL,
    scheme_year         VARCHAR(32)   NOT NULL,
    title               VARCHAR(255)  NOT NULL,
    source_url          VARCHAR(1024),
    verification_status VARCHAR(24)   NOT NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_academic_scheme_program_year(program_id, scheme_year),
    CONSTRAINT ck_academic_scheme_verification CHECK (
        verification_status IN ('OFFICIAL_VERIFIED', 'PARTIALLY_VERIFIED', 'UNVERIFIED', 'DEMO_ONLY')
    ),
    CONSTRAINT fk_academic_scheme_program FOREIGN KEY (program_id) REFERENCES programs (id) ON DELETE CASCADE
);

CREATE TABLE course_offerings
(
    id                  CHAR(36) PRIMARY KEY,
    academic_scheme_id  CHAR(36)     NOT NULL,
    course_id           CHAR(36)     NOT NULL,
    semester            INT          NOT NULL CHECK (semester BETWEEN 1 AND 8),
    course_category     VARCHAR(48),
    credits             INT,
    lecture_hours       INT,
    tutorial_hours      INT,
    practical_hours     INT,
    weekly_sessions     INT,
    delivery_type       VARCHAR(16),
    lab_required        BOOLEAN,
    source_url          VARCHAR(1024),
    verification_status VARCHAR(24)  NOT NULL,
    created_at          DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_course_offering_scheme_course_semester(academic_scheme_id, course_id, semester),
    INDEX ix_course_offerings_semester(semester),
    CONSTRAINT ck_course_offering_hours CHECK (
        (lecture_hours IS NULL OR lecture_hours >= 0)
        AND (tutorial_hours IS NULL OR tutorial_hours >= 0)
        AND (practical_hours IS NULL OR practical_hours >= 0)
        AND (weekly_sessions IS NULL OR weekly_sessions > 0)
    ),
    CONSTRAINT ck_course_offering_delivery CHECK (
        delivery_type IS NULL OR delivery_type IN ('THEORY', 'PRACTICAL', 'MIXED')
    ),
    CONSTRAINT ck_course_offering_verification CHECK (
        verification_status IN ('OFFICIAL_VERIFIED', 'PARTIALLY_VERIFIED', 'UNVERIFIED', 'DEMO_ONLY')
    ),
    CONSTRAINT fk_course_offerings_scheme FOREIGN KEY (academic_scheme_id) REFERENCES academic_schemes (id) ON DELETE CASCADE,
    CONSTRAINT fk_course_offerings_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
);

CREATE TABLE student_batches
(
    id                  CHAR(36) PRIMARY KEY,
    academic_scheme_id  CHAR(36)      NOT NULL,
    admission_year      INT           NOT NULL,
    label               VARCHAR(64)   NOT NULL,
    source_url          VARCHAR(1024),
    verification_status VARCHAR(24)   NOT NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_student_batch_scheme_year(academic_scheme_id, admission_year),
    CONSTRAINT ck_student_batch_verification CHECK (
        verification_status IN ('OFFICIAL_VERIFIED', 'PARTIALLY_VERIFIED', 'UNVERIFIED', 'DEMO_ONLY')
    ),
    CONSTRAINT fk_student_batch_scheme FOREIGN KEY (academic_scheme_id) REFERENCES academic_schemes (id) ON DELETE CASCADE
);

ALTER TABLE sections
    ADD COLUMN student_batch_id CHAR(36),
    ADD COLUMN shift VARCHAR(16) NOT NULL DEFAULT 'FIRST',
    ADD CONSTRAINT ck_sections_shift CHECK (shift IN ('FIRST', 'SECOND')),
    ADD CONSTRAINT fk_sections_student_batch FOREIGN KEY (student_batch_id) REFERENCES student_batches (id) ON DELETE SET NULL;

ALTER TABLE time_slots
    ADD COLUMN shift VARCHAR(16) NOT NULL DEFAULT 'FIRST',
    ADD CONSTRAINT ck_time_slots_shift CHECK (shift IN ('FIRST', 'SECOND'));

CREATE TABLE campus_demo_seed_records
(
    id                  CHAR(36) PRIMARY KEY,
    dataset_key         VARCHAR(64)   NOT NULL,
    entity_type         VARCHAR(32)   NOT NULL,
    natural_key         VARCHAR(191)  NOT NULL,
    entity_id           CHAR(36)      NOT NULL,
    verification_status VARCHAR(24)   NOT NULL,
    source_url          VARCHAR(1024),
    scheme_year         VARCHAR(32),
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uq_campus_demo_seed_natural_key(dataset_key, entity_type, natural_key),
    UNIQUE KEY uq_campus_demo_seed_entity(dataset_key, entity_type, entity_id),
    CONSTRAINT ck_campus_demo_seed_verification CHECK (
        verification_status IN ('OFFICIAL_VERIFIED', 'PARTIALLY_VERIFIED', 'UNVERIFIED', 'DEMO_ONLY')
    )
);
