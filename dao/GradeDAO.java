package dao;
import database.DBConnection;
import java.sql.*;

// GradeDAO: add and view student grades (linked via enrollment)
public class GradeDAO {
    // Add a grade for an enrollment and return assigned id (reuses gaps if available), or -1 on failure
    public int addGrade(int enrollmentId, String gradeValue) {
        int assignId = util.IdUtil.findSmallestAvailableId("grades");
        if (assignId <= 0) {
            System.out.println("Failed to determine id for grade.");
            return -1;
        }
        String sql = "INSERT INTO grades (id, enrollment_id, grade) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, assignId);
            pstmt.setInt(2, enrollmentId);
            pstmt.setString(3, gradeValue);
            pstmt.executeUpdate();
            System.out.println("The grade has been added successfully! id=" + assignId);
            return assignId;
        } catch (SQLException e) {
            System.out.println("Error in adding the grade: " + e.getMessage());
        }
        return -1;
    }

    // Show all grades with student and subject names
    public void viewGrades() {
        String sql = "SELECT g.id, s.name AS student_name, sub.name AS subject_name, g.grade " +
                     "FROM grades g " +
                     "JOIN enrollments e ON g.enrollment_id = e.id " +
                     "JOIN students s ON e.student_id = s.id " +
                     "JOIN subjects sub ON e.subject_id = sub.id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n--- Student Grades Report ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("Student: " + rs.getString("student_name") + 
                                   " | Subject: " + rs.getString("subject_name") + 
                                   " | Grade: " + rs.getString("grade"));
            }
            if (!found) System.out.println("No grades found.");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Show grades filtered by student id
    public void viewGradesByStudent(int studentId) {
        String sql = "SELECT g.id, sub.name AS subject_name, g.grade " +
                     "FROM grades g " +
                     "JOIN enrollments e ON g.enrollment_id = e.id " +
                     "JOIN subjects sub ON e.subject_id = sub.id " +
                     "WHERE e.student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n--- Grades for Student ID: " + studentId + " ---");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("Subject: " + rs.getString("subject_name") + " | Grade: " + rs.getString("grade"));
                }
                if (!found) System.out.println("No grades found for this student.");
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Retrieve a grade by id; returns null if not found
    public model.Grade getGradeById(int id) {
        String sql = "SELECT * FROM grades WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new model.Grade(rs.getInt("id"), rs.getInt("enrollment_id"), rs.getString("grade"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Update grade record; enrollmentId may be null to keep unchanged
    public boolean updateGrade(int id, Integer enrollmentId, String gradeValue) {
        String sql = "UPDATE grades SET enrollment_id = ?, grade = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (enrollmentId == null) pstmt.setNull(1, java.sql.Types.INTEGER); else pstmt.setInt(1, enrollmentId);
            pstmt.setString(2, gradeValue);
            pstmt.setInt(3, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Grade updated successfully!");
                return true;
            } else {
                System.out.println("No grade found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Delete a grade by id; returns true if a row was deleted
    public boolean deleteGrade(int id) {
        String sql = "DELETE FROM grades WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Grade deleted successfully!");
                compactGradeIds();
                return true;
            } else {
                System.out.println("No grade found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Compact grade ids so they become contiguous starting from 1
    private void compactGradeIds() {
        String selectSql = "SELECT id, enrollment_id, grade FROM grades ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            java.util.List<model.Grade> grades = new java.util.ArrayList<>();
            while (rs.next()) {
                grades.add(new model.Grade(rs.getInt("id"), rs.getInt("enrollment_id"), rs.getString("grade")));
            }
            boolean needs = false;
            for (int i = 0; i < grades.size(); i++) { if (grades.get(i).getId() != i + 1) { needs = true; break; } }
            if (!needs) return;

            conn.setAutoCommit(false);
            try (PreparedStatement deleteAll = conn.prepareStatement("DELETE FROM grades");
                 PreparedStatement insert = conn.prepareStatement("INSERT INTO grades (id, enrollment_id, grade) VALUES (?, ?, ?)") ) {
                deleteAll.executeUpdate();
                for (int i = 0; i < grades.size(); i++) {
                    int newId = i + 1;
                    model.Grade g = grades.get(i);
                    insert.setInt(1, newId);
                    insert.setInt(2, g.getEnrollmentId());
                    insert.setString(3, g.getGrade());
                    insert.executeUpdate();
                }
                conn.commit();
                System.out.println("Grade IDs compacted to contiguous sequence starting from 1.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
