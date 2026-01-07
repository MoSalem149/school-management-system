package dao;

import database.DBConnection;
import java.sql.*;
import model.Student;
import util.GradeUtil;

// StudentDAO: performs CRUD operations and simple student queries
public class StudentDAO {
    // Add a new student and return the assigned id (reuses gaps if available), or -1 on failure
    public int addStudent(String name, String email, int age) {
        int assignId = util.IdUtil.findSmallestAvailableId("students");
        if (assignId <= 0) {
            System.out.println("Failed to determine id for new student.");
            return -1;
        }
        String sql = "INSERT INTO students (id, name, email, age) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, assignId);
            pstmt.setString(2, name);
            pstmt.setString(3, email);
            pstmt.setInt(4, age);
            pstmt.executeUpdate();
            System.out.println("Student added successfully! id=" + assignId);
            return assignId;
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    // Print all students to stdout (simple listing helper)
    public void viewStudents() {
        String sql = "SELECT * FROM students";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n--- Student List ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("ID: " + rs.getInt("id") +
                    " | Name: " + rs.getString("name") +
                    " | Email: " + rs.getString("email") +
                    " | Age: " + rs.getInt("age"));
            }
            if (!found) System.out.println("No students found.");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Retrieve a student by id; returns null if not found
    public Student getStudentById(int id) {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Student(rs.getInt("id"),
                                       rs.getString("name"),
                                       rs.getString("email"),
                                       rs.getInt("age"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Update student fields; returns true if update affected a row
    public boolean updateStudent(int id, String name, String email, int age) {
        String sql = "UPDATE students SET name = ?, email = ?, age = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setInt(3, age);
            pstmt.setInt(4, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Student updated successfully!");
                // Compact ids to be contiguous starting at 1
                compactStudentIds();
                return true;
            } else {
                System.out.println("No student found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Compact student ids so they become contiguous starting from 1 and update enrollments accordingly
    private void compactStudentIds() {
        String selectSql = "SELECT id, name, email, age FROM students ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            // Read all students into memory
            java.util.List<model.Student> students = new java.util.ArrayList<>();
            while (rs.next()) {
                students.add(new model.Student(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getInt("age")));
            }
            // If empty or already contiguous starting at 1, nothing to do
            boolean needsCompact = false;
            for (int i = 0; i < students.size(); i++) {
                if (students.get(i).getId() != i + 1) { needsCompact = true; break; }
            }
            if (!needsCompact) return;

            conn.setAutoCommit(false);
            try (PreparedStatement updateEnroll = conn.prepareStatement("UPDATE enrollments SET student_id = ? WHERE student_id = ?");
                 PreparedStatement deleteAllStudents = conn.prepareStatement("DELETE FROM students");
                 PreparedStatement insertStudent = conn.prepareStatement("INSERT INTO students (id, name, email, age) VALUES (?, ?, ?, ?)")) {
                // Disable FK checks to allow temporary inconsistent FK values
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=0"); }

                // Update enrollments to new ids directly
                for (int i = 0; i < students.size(); i++) {
                    int oldId = students.get(i).getId();
                    int newId = i + 1;
                    if (oldId == newId) continue;
                    updateEnroll.setInt(1, newId);
                    updateEnroll.setInt(2, oldId);
                    updateEnroll.executeUpdate();
                }

                // Recreate students table contents with new ids
                deleteAllStudents.executeUpdate();
                for (int i = 0; i < students.size(); i++) {
                    int newId = i + 1;
                    model.Student s = students.get(i);
                    insertStudent.setInt(1, newId);
                    insertStudent.setString(2, s.getName());
                    insertStudent.setString(3, s.getEmail());
                    insertStudent.setInt(4, s.getAge());
                    insertStudent.executeUpdate();
                }

                // Re-enable FK checks
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=1"); }
                conn.commit();
                System.out.println("Student IDs compacted to contiguous sequence starting from 1.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Delete a student by id; cascades to enrollments and grades; returns true if a row was deleted
    public boolean deleteStudent(int id) {
        String deleteGradesSql = "DELETE g FROM grades g JOIN enrollments e ON g.enrollment_id = e.id WHERE e.student_id = ?";
        String deleteEnrollSql = "DELETE FROM enrollments WHERE student_id = ?";
        String deleteStudentSql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement(deleteGradesSql);
                 PreparedStatement p2 = conn.prepareStatement(deleteEnrollSql);
                 PreparedStatement p3 = conn.prepareStatement(deleteStudentSql)) {
                p1.setInt(1, id); p1.executeUpdate();
                p2.setInt(1, id); p2.executeUpdate();
                p3.setInt(1, id);
                int affected = p3.executeUpdate();
                conn.commit();
                if (affected > 0) {
                    System.out.println("Student and related records deleted successfully!");
                    compactStudentIds();
                    return true;
                } else {
                    System.out.println("No student found with id " + id);
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Search students by name (case-insensitive, partial match)
    public void searchStudentsByName(String namePart) {
        String sql = "SELECT * FROM students WHERE name LIKE ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + namePart + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n--- Search Results ---");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("ID: " + rs.getInt("id") +
                        " | Name: " + rs.getString("name") +
                        " | Email: " + rs.getString("email") +
                        " | Age: " + rs.getInt("age"));
                }
                if (!found) System.out.println("No students found matching '" + namePart + "'.");
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Calculate GPA for a student by converting stored grades to 4.0-scale points.
    // Returns the GPA as a Double (null if the student has no grades or on error).
    public Double calculateGPA(int studentId) {
        String sql = "SELECT g.grade FROM grades g JOIN enrollments e ON g.enrollment_id = e.id WHERE e.student_id = ?";
        double sum = 0.0;
        int count = 0;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String gradeStr = rs.getString("grade");
                    Double pts = GradeUtil.gradeToPoint(gradeStr);
                    if (pts == null) {
                        System.out.println("Warning: unrecognized grade '" + gradeStr + "' skipped.");
                        continue;
                    }
                    sum += pts;
                    count++;
                }
                if (count == 0) {
                    System.out.println("No grades found for this student.");
                    return null;
                }
                double gpa = sum / count;
                System.out.printf("GPA for Student ID %d: %.2f (based on %d grade(s))%n", studentId, gpa, count);
                return gpa;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
}