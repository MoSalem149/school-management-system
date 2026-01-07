-- Subjects table: stores subjects and a reference to the assigned teacher
CREATE TABLE subjects (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    teacher_id INT,
    class_name VARCHAR(100),
    FOREIGN KEY (teacher_id) REFERENCES teachers(id)
);