-- =====================================================================
-- Online Learning Platform - database schema
-- Managed by Flyway: never change tables by hand in the Supabase dashboard,
-- add a new file V2__..., V3__... instead.
--
-- Ids come from sequences with INCREMENT BY 50 so Hibernate can assign ids
-- in memory and send inserts in JDBC batches (fast Excel import).
-- =====================================================================

CREATE SEQUENCE users_seq            START 1 INCREMENT BY 50;
CREATE SEQUENCE course_seq           START 1 INCREMENT BY 50;
CREATE SEQUENCE module_seq           START 1 INCREMENT BY 50;
CREATE SEQUENCE lesson_seq           START 1 INCREMENT BY 50;
CREATE SEQUENCE assignment_seq       START 1 INCREMENT BY 50;
CREATE SEQUENCE enrollment_seq       START 1 INCREMENT BY 50;
CREATE SEQUENCE lesson_progress_seq  START 1 INCREMENT BY 50;
CREATE SEQUENCE submission_seq       START 1 INCREMENT BY 50;
CREATE SEQUENCE certificate_seq      START 1 INCREMENT BY 50;

-- ---------------------------------------------------------------------
-- Users: single-table inheritance (Student / Instructor / Admin)
-- The "role" column is the JPA discriminator.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             BIGINT       PRIMARY KEY DEFAULT nextval('users_seq'),
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('STUDENT', 'INSTRUCTOR', 'ADMIN')),
    first_name     VARCHAR(100) NOT NULL,
    last_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(100),             -- BCrypt hash; NULL = imported account, not activated
    date_of_birth  DATE,                     -- students only
    department     VARCHAR(100),             -- instructors only
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_users_role      ON users (role);
CREATE INDEX idx_users_last_name ON users (last_name);

-- ---------------------------------------------------------------------
-- Course -> Module -> Lesson (composition)
-- ---------------------------------------------------------------------
CREATE TABLE course (
    id                 BIGINT       PRIMARY KEY DEFAULT nextval('course_seq'),
    title              VARCHAR(200) NOT NULL,
    description        TEXT,
    category           VARCHAR(80)  NOT NULL,
    instructor_id      BIGINT       NOT NULL REFERENCES users (id),
    start_date         DATE         NOT NULL,
    end_date           DATE         NOT NULL,
    pass_mark_percent  INTEGER      NOT NULL DEFAULT 50 CHECK (pass_mark_percent BETWEEN 1 AND 100),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_course_dates CHECK (end_date >= start_date)
);
CREATE INDEX idx_course_instructor ON course (instructor_id);
CREATE INDEX idx_course_category   ON course (category);

CREATE TABLE module (
    id           BIGINT       PRIMARY KEY DEFAULT nextval('module_seq'),
    course_id    BIGINT       NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    title        VARCHAR(200) NOT NULL,
    order_index  INTEGER      NOT NULL CHECK (order_index >= 1)
);
CREATE INDEX idx_module_course ON module (course_id);

-- Single-table inheritance again: VideoLesson / TextLesson
CREATE TABLE lesson (
    id            BIGINT       PRIMARY KEY DEFAULT nextval('lesson_seq'),
    module_id     BIGINT       NOT NULL REFERENCES module (id) ON DELETE CASCADE,
    lesson_type   VARCHAR(10)  NOT NULL CHECK (lesson_type IN ('VIDEO', 'TEXT')),
    title         VARCHAR(200) NOT NULL,
    duration_min  INTEGER      NOT NULL CHECK (duration_min > 0),
    order_index   INTEGER      NOT NULL CHECK (order_index >= 1),
    video_url     TEXT,
    content       TEXT,
    CONSTRAINT chk_lesson_video_url CHECK (lesson_type <> 'VIDEO' OR video_url IS NOT NULL)
);
CREATE INDEX idx_lesson_module ON lesson (module_id);

CREATE TABLE assignment (
    id           BIGINT       PRIMARY KEY DEFAULT nextval('assignment_seq'),
    course_id    BIGINT       NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    deadline     TIMESTAMPTZ  NOT NULL,
    max_points   INTEGER      NOT NULL CHECK (max_points > 0)
);
CREATE INDEX idx_assignment_course ON assignment (course_id);

-- ---------------------------------------------------------------------
-- Student activity
-- ---------------------------------------------------------------------
CREATE TABLE enrollment (
    id            BIGINT       PRIMARY KEY DEFAULT nextval('enrollment_seq'),
    student_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    course_id     BIGINT       NOT NULL REFERENCES course (id) ON DELETE CASCADE,
    enrolled_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    status        VARCHAR(12)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED', 'DROPPED')),
    completed_at  TIMESTAMPTZ,
    CONSTRAINT uq_enrollment UNIQUE (student_id, course_id)   -- no double enrollment
);
CREATE INDEX idx_enrollment_course ON enrollment (course_id);

CREATE TABLE lesson_progress (
    id            BIGINT       PRIMARY KEY DEFAULT nextval('lesson_progress_seq'),
    student_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    lesson_id     BIGINT       NOT NULL REFERENCES lesson (id) ON DELETE CASCADE,
    completed_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_lesson_progress UNIQUE (student_id, lesson_id)
);
CREATE INDEX idx_progress_lesson ON lesson_progress (lesson_id);

CREATE TABLE submission (
    id             BIGINT       PRIMARY KEY DEFAULT nextval('submission_seq'),
    assignment_id  BIGINT       NOT NULL REFERENCES assignment (id) ON DELETE CASCADE,
    student_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content        TEXT         NOT NULL,
    submitted_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    late           BOOLEAN      NOT NULL DEFAULT FALSE,
    grade          INTEGER      CHECK (grade IS NULL OR grade >= 0),  -- upper bound checked in Java (max_points)
    feedback       TEXT,
    graded_at      TIMESTAMPTZ,
    CONSTRAINT uq_submission UNIQUE (assignment_id, student_id)
);
CREATE INDEX idx_submission_student ON submission (student_id);

CREATE TABLE certificate (
    id                 BIGINT       PRIMARY KEY DEFAULT nextval('certificate_seq'),
    enrollment_id      BIGINT       NOT NULL UNIQUE REFERENCES enrollment (id) ON DELETE CASCADE,
    verification_code  VARCHAR(32)  NOT NULL UNIQUE,
    issued_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
