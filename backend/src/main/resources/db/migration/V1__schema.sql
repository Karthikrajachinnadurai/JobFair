-- MegaJobFair: simple schema

-- Qualifications (exactly the Google Form options: BA, B.E/B.Tech, MBA ...)
CREATE TABLE courses (
    id    BIGSERIAL    PRIMARY KEY,
    name  VARCHAR(50)  NOT NULL UNIQUE
);

-- Companies
CREATE TABLE companies (
    id      BIGSERIAL     PRIMARY KEY,
    name    VARCHAR(150)  NOT NULL UNIQUE,
    absent  BOOLEAN       NOT NULL DEFAULT FALSE
);

-- Eligibility: which qualifications each company accepts
CREATE TABLE company_courses (
    company_id  BIGINT  NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    course_id   BIGINT  NOT NULL REFERENCES courses (id)   ON DELETE CASCADE,
    PRIMARY KEY (company_id, course_id)
);

-- Logins: ADMIN, HELPDESK, COMPANY (company_id only for COMPANY)
CREATE TABLE users (
    id             BIGSERIAL     PRIMARY KEY,
    email          VARCHAR(255)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255)  NOT NULL,
    role           VARCHAR(20)   NOT NULL CHECK (role IN ('ADMIN', 'HELPDESK', 'COMPANY')),
    company_id     BIGINT        REFERENCES companies (id)
);

-- Candidates (from the Google Form)
CREATE TABLE students (
    id          BIGSERIAL     PRIMARY KEY,
    name        VARCHAR(150)  NOT NULL,
    email       VARCHAR(255)  NOT NULL UNIQUE,
    phone       VARCHAR(20),
    course_id   BIGINT        NOT NULL REFERENCES courses (id),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- The companies each candidate chose (max 5, checked in Java)
CREATE TABLE registrations (
    id          BIGSERIAL    PRIMARY KEY,
    student_id  BIGINT       NOT NULL REFERENCES students (id),
    company_id  BIGINT       NOT NULL REFERENCES companies (id),
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                CHECK (status IN ('PENDING', 'SHORTLISTED', 'SELECTED', 'REJECTED')),
    UNIQUE (student_id, company_id)
);

-- Help desk log: absent company replaced by another
CREATE TABLE registration_changes (
    id                  BIGSERIAL    PRIMARY KEY,
    student_id          BIGINT       NOT NULL REFERENCES students (id),
    removed_company_id  BIGINT       NOT NULL REFERENCES companies (id),
    added_company_id    BIGINT       NOT NULL REFERENCES companies (id),
    changed_by          BIGINT       NOT NULL REFERENCES users (id),
    changed_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
