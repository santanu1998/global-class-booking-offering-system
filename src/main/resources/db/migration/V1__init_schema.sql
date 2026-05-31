-- ============================================================
-- V1__init_schema.sql
-- Global Class Offering Booking System - Initial Schema
-- All datetime fields stored in UTC
-- ============================================================

CREATE TABLE teachers (
                          id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                          name        VARCHAR(255) NOT NULL,
                          email       VARCHAR(255) NOT NULL UNIQUE,
                          timezone    VARCHAR(100) NOT NULL COMMENT 'IANA timezone, e.g. America/New_York',
                          created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          INDEX idx_teachers_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE parents (
                         id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                         name        VARCHAR(255) NOT NULL,
                         email       VARCHAR(255) NOT NULL UNIQUE,
                         timezone    VARCHAR(100) NOT NULL COMMENT 'IANA timezone, e.g. Asia/Kolkata',
                         created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         INDEX idx_parents_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE courses (
                         id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                         name        VARCHAR(255) NOT NULL,
                         description TEXT,
                         teacher_id  BIGINT NOT NULL,
                         created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         CONSTRAINT fk_courses_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id),
                         INDEX idx_courses_teacher_id (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE offerings (
                           id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
                           course_id           BIGINT       NOT NULL,
                           teacher_id          BIGINT       NOT NULL,
                           name                VARCHAR(255) NOT NULL COMMENT 'e.g. Saturday Batch, Evening Batch',
                           description         TEXT,
                           max_capacity        INT          NULL     COMMENT 'NULL means unlimited',
                           current_enrollment  INT          NOT NULL DEFAULT 0,
                           status              VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE | CANCELLED',
                           created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           CONSTRAINT fk_offerings_course  FOREIGN KEY (course_id)  REFERENCES courses  (id),
                           CONSTRAINT fk_offerings_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id),
                           INDEX idx_offerings_teacher_id (teacher_id),
                           INDEX idx_offerings_course_id  (course_id),
                           INDEX idx_offerings_status     (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sessions (
                          id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                          offering_id BIGINT       NOT NULL,
                          teacher_id  BIGINT       NOT NULL,
                          start_time  DATETIME(6)  NOT NULL COMMENT 'Stored in UTC',
                          end_time    DATETIME(6)  NOT NULL COMMENT 'Stored in UTC',
                          created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          CONSTRAINT fk_sessions_offering FOREIGN KEY (offering_id) REFERENCES offerings (id),
                          CONSTRAINT fk_sessions_teacher  FOREIGN KEY (teacher_id)  REFERENCES teachers  (id),
                          INDEX idx_sessions_offering_id (offering_id),
                          INDEX idx_sessions_time        (start_time, end_time),
                          CONSTRAINT chk_sessions_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bookings (
                          id          BIGINT      AUTO_INCREMENT PRIMARY KEY,
                          parent_id   BIGINT      NOT NULL,
                          offering_id BIGINT      NOT NULL,
                          status      VARCHAR(50) NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED | CANCELLED',
                          version     BIGINT      NOT NULL DEFAULT 0           COMMENT 'Optimistic lock version',
                          booked_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          CONSTRAINT fk_bookings_parent   FOREIGN KEY (parent_id)   REFERENCES parents   (id),
                          CONSTRAINT fk_bookings_offering FOREIGN KEY (offering_id) REFERENCES offerings (id),
                          INDEX idx_bookings_parent_id   (parent_id),
                          INDEX idx_bookings_offering_id (offering_id),
                          INDEX idx_bookings_status      (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
