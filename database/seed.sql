-- Smart University Management System - seed data
-- Target: MySQL 8.0+
--
-- Usage (after database/schema.sql):
--   mysql -u root -p smart_university < database/seed.sql
--
-- Passwords are stored only as SHA-256 hex digests (see PasswordHasher in the server module).
-- Demo accounts and their passwords are documented in README.md; no plain password is stored here.

USE smart_university;

-- Users (user IDs are explicit so the related rows below stay readable).
INSERT INTO users (user_id, username, password_hash, full_name, email, role) VALUES
    (1, 'admin',
     'e86f78a8a3caf0b60d8e74e5942aa6d86dc150cd3c03338aef25b7d2d7e3acc7',
     'System Administrator', 'admin@smartuniversity.edu', 'ADMIN'),
    (2, 'instructor1',
     'b1401718671311238747767c675dddad6fcf05730b1ff2c4edec2264caa3612a',
     'Dr. Sara Hassan', 'sara.hassan@smartuniversity.edu', 'INSTRUCTOR'),
    (3, 'student1',
     'b2a1f4fd0a460606b34c8913e2981dac8d2e283d778aba586c416ee2629bfa54',
     'Omar Khaled', 'omar.khaled@smartuniversity.edu', 'STUDENT'),
    (4, 'student2',
     'b2a1f4fd0a460606b34c8913e2981dac8d2e283d778aba586c416ee2629bfa54',
     'Mona Adel', 'mona.adel@smartuniversity.edu', 'STUDENT'),
    (5, 'student3',
     'b2a1f4fd0a460606b34c8913e2981dac8d2e283d778aba586c416ee2629bfa54',
     'Youssef Tarek', 'youssef.tarek@smartuniversity.edu', 'STUDENT');

INSERT INTO students (student_id, user_id, department, academic_year) VALUES
    (1, 3, 'Computer Science', 2),
    (2, 4, 'Information Systems', 3),
    (3, 5, 'Computer Science', 1);

INSERT INTO instructors (instructor_id, user_id, department) VALUES
    (1, 2, 'Computer Science');

INSERT INTO courses (course_id, course_name, description, capacity, instructor_id, schedule) VALUES
    (1, 'Introduction to Programming',
     'Programming fundamentals using Java.', 30, 1, 'Mon & Wed 09:00-10:30'),
    (2, 'Database Systems',
     'Relational modelling, SQL and JDBC. Small capacity on purpose to exercise the last-seat rule.',
     2, 1, 'Tue & Thu 11:00-12:30'),
    (3, 'Data Structures',
     'Lists, trees, graphs and algorithmic complexity.', 25, NULL, 'Sun 10:00-12:00');

INSERT INTO enrollments (enrollment_id, student_id, course_id, enrollment_date, status) VALUES
    (1, 1, 1, '2026-09-01', 'ENROLLED'),
    (2, 2, 2, '2026-09-01', 'ENROLLED');

INSERT INTO grades (grade_id, enrollment_id, grade, remarks) VALUES
    (1, 1, 'A', 'Excellent participation');
