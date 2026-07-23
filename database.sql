-- ============================================================
-- Student Grade Tracker - MySQL Schema
-- Academic Performance Management System
-- MySQL 8+
-- ============================================================

CREATE DATABASE IF NOT EXISTS student_grade_tracker
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE student_grade_tracker;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS student_results;
DROP TABLE IF EXISTS student_marks;
DROP TABLE IF EXISTS subjects;
DROP TABLE IF EXISTS students;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. students
-- ------------------------------------------------------------
CREATE TABLE students (
    student_id   VARCHAR(20)  NOT NULL,
    student_name VARCHAR(100) NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (student_id),
    INDEX idx_students_name (student_name)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- 2. subjects
-- ------------------------------------------------------------
CREATE TABLE subjects (
    subject_id    INT          NOT NULL AUTO_INCREMENT,
    subject_name  VARCHAR(50)  NOT NULL,
    display_order INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (subject_id),
    UNIQUE KEY uk_subjects_name (subject_name)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- 3. student_marks
-- ------------------------------------------------------------
CREATE TABLE student_marks (
    mark_id    INT           NOT NULL AUTO_INCREMENT,
    student_id VARCHAR(20)   NOT NULL,
    subject_id INT           NOT NULL,
    marks      DECIMAL(5,2)  NOT NULL,
    PRIMARY KEY (mark_id),
    UNIQUE KEY uk_student_subject (student_id, subject_id),
    CONSTRAINT fk_marks_student
        FOREIGN KEY (student_id) REFERENCES students (student_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_marks_subject
        FOREIGN KEY (subject_id) REFERENCES subjects (subject_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_marks_range CHECK (marks >= 0 AND marks <= 100),
    INDEX idx_marks_student (student_id),
    INDEX idx_marks_subject (subject_id)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- 4. student_results
-- ------------------------------------------------------------
CREATE TABLE student_results (
    result_id      INT           NOT NULL AUTO_INCREMENT,
    student_id     VARCHAR(20)   NOT NULL,
    total          DECIMAL(8,2)  NOT NULL,
    average        DECIMAL(8,2)  NOT NULL,
    percentage     DECIMAL(8,2)  NOT NULL,
    highest_marks  DECIMAL(5,2)  NOT NULL,
    lowest_marks   DECIMAL(5,2)  NOT NULL,
    grade          VARCHAR(5)    NOT NULL,
    status         VARCHAR(10)   NOT NULL,
    PRIMARY KEY (result_id),
    UNIQUE KEY uk_results_student (student_id),
    CONSTRAINT fk_results_student
        FOREIGN KEY (student_id) REFERENCES students (student_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_results_grade (grade),
    INDEX idx_results_status (status),
    INDEX idx_results_percentage (percentage)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Seed subjects
-- ------------------------------------------------------------
INSERT INTO subjects (subject_id, subject_name, display_order) VALUES
(1, 'Mathematics', 1),
(2, 'Science', 2),
(3, 'English', 3),
(4, 'History', 4),
(5, 'Computer', 5);

-- ------------------------------------------------------------
-- Sample students
-- ------------------------------------------------------------
INSERT INTO students (student_id, student_name) VALUES
('S001', 'Alice Johnson'),
('S002', 'Bob Smith'),
('S003', 'Carol Davis'),
('S004', 'David Wilson'),
('S005', 'Emma Brown');

INSERT INTO student_marks (student_id, subject_id, marks) VALUES
('S001', 1, 95), ('S001', 2, 88), ('S001', 3, 92), ('S001', 4, 85), ('S001', 5, 90),
('S002', 1, 70), ('S002', 2, 65), ('S002', 3, 78), ('S002', 4, 72), ('S002', 5, 68),
('S003', 1, 98), ('S003', 2, 96), ('S003', 3, 94), ('S003', 4, 97), ('S003', 5, 99),
('S004', 1, 55), ('S004', 2, 48), ('S004', 3, 60), ('S004', 4, 52), ('S004', 5, 58),
('S005', 1, 82), ('S005', 2, 79), ('S005', 3, 85), ('S005', 4, 80), ('S005', 5, 88);

INSERT INTO student_results
(student_id, total, average, percentage, highest_marks, lowest_marks, grade, status) VALUES
('S001', 450.00, 90.00, 90.00, 95.00, 85.00, 'A+', 'Pass'),
('S002', 353.00, 70.60, 70.60, 78.00, 65.00, 'B+', 'Pass'),
('S003', 484.00, 96.80, 96.80, 99.00, 94.00, 'A+', 'Pass'),
('S004', 273.00, 54.60, 54.60, 60.00, 48.00, 'C',  'Pass'),
('S005', 414.00, 82.80, 82.80, 88.00, 79.00, 'A',  'Pass');
