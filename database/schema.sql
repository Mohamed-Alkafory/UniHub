-- Smart University Management System - schema
-- Target: MySQL 8.0+
--
-- Usage:
--   mysql -u root -p < database/schema.sql
--   mysql -u root -p smart_university < database/seed.sql
--
-- Re-running this file recreates the tables. It is meant for local development only.

CREATE DATABASE IF NOT EXISTS smart_university
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smart_university;

-- Drop in reverse dependency order so the script is safe to re-run.
DROP TABLE IF EXISTS grades;
DROP TABLE IF EXISTS enrollments;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS instructors;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    user_id       INT           NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)   NOT NULL,
    password_hash VARCHAR(255)  NOT NULL,
    full_name     VARCHAR(100)  NOT NULL,
    email         VARCHAR(150)  NOT NULL,
    role          ENUM('STUDENT', 'INSTRUCTOR', 'ADMIN') NOT NULL,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_username (username),
    UNIQUE KEY uq_users_email (email)
) ENGINE = InnoDB;

CREATE TABLE students (
    student_id    INT           NOT NULL AUTO_INCREMENT,
    user_id       INT           NOT NULL,
    department    VARCHAR(100)  NOT NULL,
    academic_year INT           NOT NULL,
    PRIMARY KEY (student_id),
    UNIQUE KEY uq_students_user (user_id),
    CONSTRAINT fk_students_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_students_academic_year CHECK (academic_year >= 1)
) ENGINE = InnoDB;

CREATE TABLE instructors (
    instructor_id INT           NOT NULL AUTO_INCREMENT,
    user_id       INT           NOT NULL,
    department    VARCHAR(100)  NOT NULL,
    PRIMARY KEY (instructor_id),
    UNIQUE KEY uq_instructors_user (user_id),
    CONSTRAINT fk_instructors_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE courses (
    course_id     INT           NOT NULL AUTO_INCREMENT,
    course_name   VARCHAR(150)  NOT NULL,
    description   TEXT          NULL,
    capacity      INT           NOT NULL,
    instructor_id INT           NULL,
    schedule      VARCHAR(100)  NULL,
    PRIMARY KEY (course_id),
    KEY idx_courses_instructor (instructor_id),
    CONSTRAINT fk_courses_instructor
        FOREIGN KEY (instructor_id) REFERENCES instructors (instructor_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_courses_capacity CHECK (capacity >= 0)
) ENGINE = InnoDB;

CREATE TABLE enrollments (
    enrollment_id   INT          NOT NULL AUTO_INCREMENT,
    student_id      INT          NOT NULL,
    course_id       INT          NOT NULL,
    enrollment_date DATE         NOT NULL,
    status          ENUM('ENROLLED', 'DROPPED', 'COMPLETED') NOT NULL DEFAULT 'ENROLLED',
    PRIMARY KEY (enrollment_id),
    -- Prevents duplicate registration in the same course.
    UNIQUE KEY uq_enrollments_student_course (student_id, course_id),
    KEY idx_enrollments_course (course_id),
    CONSTRAINT fk_enrollments_student
        FOREIGN KEY (student_id) REFERENCES students (student_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_enrollments_course
        FOREIGN KEY (course_id) REFERENCES courses (course_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

CREATE TABLE grades (
    grade_id      INT          NOT NULL AUTO_INCREMENT,
    enrollment_id INT          NOT NULL,
    grade         VARCHAR(5)   NOT NULL,
    remarks       VARCHAR(255) NULL,
    PRIMARY KEY (grade_id),
    UNIQUE KEY uq_grades_enrollment (enrollment_id),
    CONSTRAINT fk_grades_enrollment
        FOREIGN KEY (enrollment_id) REFERENCES enrollments (enrollment_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;
