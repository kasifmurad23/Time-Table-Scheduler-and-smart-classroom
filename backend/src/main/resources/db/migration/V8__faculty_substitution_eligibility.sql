CREATE TABLE faculty_substitution_eligibility (
    id CHAR(36) NOT NULL PRIMARY KEY,
    faculty_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_substitution_eligibility_faculty_course UNIQUE (faculty_id, course_id),
    CONSTRAINT fk_substitution_eligibility_faculty FOREIGN KEY (faculty_id)
        REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_substitution_eligibility_course FOREIGN KEY (course_id)
        REFERENCES courses (id) ON DELETE CASCADE
);
