package dao;
import database.DBConnection;
import java.sql.*;

// EnrollmentDAO: link students to subjects and list enrollments
public class EnrollmentDAO {
    // Enroll a student in a subject and return assigned id (reuses gaps if available), or -1 on failure
    public int addEnrollment(int studentId, int subjectId) {
        int assignId = util.IdUtil.findSmallestAvailableId("enrollments");
        if (assignId <= 0) {
            System.out.println("Failed to determine id for enrollment.");
            return -1;
        }
        String sql = "INSERT INTO enrollments (id, student_id, subject_id) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, assignId);
            pstmt.setInt(2, studentId);
            pstmt.setInt(3, subjectId);
            pstmt.executeUpdate();
            System.out.println("Enrollment added successfully! id=" + assignId);
            return assignId;
        } catch (SQLException e) {
            System.out.println("Error adding enrollment: " + e.getMessage());
        }
        return -1;
    }

    // List enrollments with student and subject names
    public void viewEnrollments() {
        String sql = "SELECT e.id, s.name AS student_name, sub.name AS subject_name " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.id " +
                     "JOIN subjects sub ON e.subject_id = sub.id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n--- Enrollments ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("ID: " + rs.getInt("id") + " | Student: " + rs.getString("student_name") + " | Subject: " + rs.getString("subject_name"));
            }
            if (!found) System.out.println("No enrollments found.");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Show students enrolled in a given subject id
    public void viewEnrolledStudentsBySubject(int subjectId) {
        String sql = "SELECT s.id, s.name FROM enrollments e JOIN students s ON e.student_id = s.id WHERE e.subject_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, subjectId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n--- Students enrolled in subject id " + subjectId + " ---");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("ID: " + rs.getInt("id") + " | Name: " + rs.getString("name"));
                }
                if (!found) System.out.println("No students enrolled in this subject.");
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Retrieve an enrollment by id; returns null if not found
    public model.Enrollment getEnrollmentById(int id) {
        String sql = "SELECT * FROM enrollments WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new model.Enrollment(rs.getInt("id"), rs.getInt("student_id"), rs.getInt("subject_id"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Update an enrollment's student or subject (pass null to keep unchanged)
    public boolean updateEnrollment(int id, Integer studentId, Integer subjectId) {
        String sql = "UPDATE enrollments SET student_id = ?, subject_id = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (studentId == null) pstmt.setNull(1, java.sql.Types.INTEGER); else pstmt.setInt(1, studentId);
            if (subjectId == null) pstmt.setNull(2, java.sql.Types.INTEGER); else pstmt.setInt(2, subjectId);
            pstmt.setInt(3, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Enrollment updated successfully!");
                return true;
            } else {
                System.out.println("No enrollment found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Delete an enrollment by id; cascades to grades and returns true if a row was deleted
    public boolean deleteEnrollment(int id) {
        String deleteGradesSql = "DELETE FROM grades WHERE enrollment_id = ?";
        String deleteEnrollSql = "DELETE FROM enrollments WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement(deleteGradesSql);
                 PreparedStatement p2 = conn.prepareStatement(deleteEnrollSql)) {
                p1.setInt(1, id); p1.executeUpdate();
                p2.setInt(1, id);
                int affected = p2.executeUpdate();
                conn.commit();
                if (affected > 0) {
                    System.out.println("Enrollment and related grades deleted successfully!");
                    // Compact enrollment ids to be contiguous
                    compactEnrollmentIds();
                    return true;
                } else {
                    System.out.println("No enrollment found with id " + id);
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

    // Compact enrollment ids so they become contiguous starting from 1 and update grades accordingly
    private void compactEnrollmentIds() {
        String selectSql = "SELECT id, student_id, subject_id FROM enrollments ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            java.util.List<model.Enrollment> enrolls = new java.util.ArrayList<>();
            while (rs.next()) {
                enrolls.add(new model.Enrollment(rs.getInt("id"), rs.getInt("student_id"), rs.getInt("subject_id")));
            }
            boolean needs = false;
            for (int i = 0; i < enrolls.size(); i++) { if (enrolls.get(i).getId() != i + 1) { needs = true; break; } }
            if (!needs) return;

            conn.setAutoCommit(false);
            try (PreparedStatement updateGrades = conn.prepareStatement("UPDATE grades SET enrollment_id = ? WHERE enrollment_id = ?");
                 PreparedStatement deleteAllEnroll = conn.prepareStatement("DELETE FROM enrollments");
                 PreparedStatement insertEnroll = conn.prepareStatement("INSERT INTO enrollments (id, student_id, subject_id) VALUES (?, ?, ?)") ) {
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=0"); }
                for (int i = 0; i < enrolls.size(); i++) {
                    int oldId = enrolls.get(i).getId();
                    int newId = i + 1;
                    if (oldId == newId) continue;
                    updateGrades.setInt(1, newId);
                    updateGrades.setInt(2, oldId);
                    updateGrades.executeUpdate();
                }
                deleteAllEnroll.executeUpdate();
                for (int i = 0; i < enrolls.size(); i++) {
                    int newId = i + 1;
                    model.Enrollment e = enrolls.get(i);
                    insertEnroll.setInt(1, newId);
                    insertEnroll.setInt(2, e.getStudentId());
                    insertEnroll.setInt(3, e.getSubjectId());
                    insertEnroll.executeUpdate();
                }
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=1"); }
                conn.commit();
                System.out.println("Enrollment IDs compacted to contiguous sequence starting from 1.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}