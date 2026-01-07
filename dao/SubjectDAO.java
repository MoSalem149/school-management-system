package dao;
import database.DBConnection;
import java.sql.*;

// SubjectDAO: manage subjects and related helpers
public class SubjectDAO {
    // Add a new subject; assigns an id reusing gaps if available and returns it, or -1 on failure
    public int addSubject(String name, int teacherId) {
        int assignId = util.IdUtil.findSmallestAvailableId("subjects");
        if (assignId <= 0) {
            System.out.println("Failed to determine id for subject.");
            return -1;
        }
        String sql = "INSERT INTO subjects (id, name, teacher_id) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, assignId);
            pstmt.setString(2, name);
            if (teacherId == 0) pstmt.setNull(3, java.sql.Types.INTEGER); else pstmt.setInt(3, teacherId);
            pstmt.executeUpdate();
            System.out.println("Subject added successfully! id=" + assignId);
            return assignId;
        } catch (SQLException e) {
            System.out.println("Error: Make sure the teacher is present first! " + e.getMessage());
        }
        return -1;
    }

    // List subjects with optional teacher name and class assignment
    public void viewSubjects() {
        String sql = "SELECT s.id, s.name, s.teacher_id, t.name AS teacher_name, s.class_name " +
                     "FROM subjects s LEFT JOIN teachers t ON s.teacher_id = t.id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n--- Subject List ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("ID: " + rs.getInt("id") + " | Name: " + rs.getString("name") +
                                   " | Teacher: " + rs.getString("teacher_name") + " | Class: " + rs.getString("class_name"));
            }
            if (!found) System.out.println("No subjects found.");
        } catch (SQLException e) {
            // If class_name column doesn't exist, show a hint
            System.out.println("Error reading subjects: " + e.getMessage());
            System.out.println("Tip: To enable class assignment, add a 'class_name' column to subjects (see sql/add_classname_to_subjects.sql)");
        }
    }

    // Assign or update class_name for a subject; returns true on success
    public boolean assignSubjectToClass(int subjectId, String className) {
        String sql = "UPDATE subjects SET class_name = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, className);
            pstmt.setInt(2, subjectId);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Subject assigned to class successfully!");
                return true;
            } else {
                System.out.println("No subject found with id " + subjectId);
            }
        } catch (SQLException e) {
            System.out.println("Error assigning subject to class: " + e.getMessage());
            System.out.println("Tip: Add 'class_name' column to `subjects` if it's missing (see sql/add_classname_to_subjects.sql)");
        }
        return false;
    }

    // Retrieve a subject by id; returns null if not found
    public model.Subject getSubjectById(int id) {
        String sql = "SELECT * FROM subjects WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new model.Subject(rs.getInt("id"), rs.getString("name"), rs.getInt("teacher_id"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Update subject info; returns true if a row was updated
    public boolean updateSubject(int id, String name, Integer teacherId, String className) {
        String sql = "UPDATE subjects SET name = ?, teacher_id = ?, class_name = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (teacherId == null) pstmt.setNull(2, java.sql.Types.INTEGER); else pstmt.setInt(2, teacherId);
            pstmt.setString(1, name);
            pstmt.setString(3, className);
            pstmt.setInt(4, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Subject updated successfully!");
                compactSubjectIds();
                return true;
            } else {
                System.out.println("No subject found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Compact subject ids so they become contiguous starting from 1 and update enrollments accordingly
    private void compactSubjectIds() {
        String selectSql = "SELECT id, name, teacher_id, class_name FROM subjects ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            java.util.List<model.Subject> subs = new java.util.ArrayList<>();
            while (rs.next()) {
                subs.add(new model.Subject(rs.getInt("id"), rs.getString("name"), rs.getInt("teacher_id")));
            }
            boolean needs = false;
            for (int i = 0; i < subs.size(); i++) { if (subs.get(i).getId() != i + 1) { needs = true; break; } }
            if (!needs) return;

            conn.setAutoCommit(false);
            try (PreparedStatement updateEnroll = conn.prepareStatement("UPDATE enrollments SET subject_id = ? WHERE subject_id = ?");
                 PreparedStatement deleteAll = conn.prepareStatement("DELETE FROM subjects");
                 PreparedStatement insert = conn.prepareStatement("INSERT INTO subjects (id, name, teacher_id, class_name) VALUES (?, ?, ?, ?)") ) {
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=0"); }
                for (int i = 0; i < subs.size(); i++) {
                    int oldId = subs.get(i).getId();
                    int newId = i + 1;
                    if (oldId == newId) continue;
                    updateEnroll.setInt(1, newId);
                    updateEnroll.setInt(2, oldId);
                    updateEnroll.executeUpdate();
                }
                deleteAll.executeUpdate();
                for (int i = 0; i < subs.size(); i++) {
                    int newId = i + 1;
                    model.Subject s = subs.get(i);
                    insert.setInt(1, newId);
                    insert.setString(2, s.getName());
                    if (s.getTeacherId() <= 0) insert.setNull(3, java.sql.Types.INTEGER); else insert.setInt(3, s.getTeacherId());
                    insert.setString(4, null);
                    insert.executeUpdate();
                }
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=1"); }
                conn.commit();
                System.out.println("Subject IDs compacted to contiguous sequence starting from 1.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Delete a subject by id; cascades to enrollments and grades; returns true if a row was deleted
    public boolean deleteSubject(int id) {
        String deleteGradesSql = "DELETE g FROM grades g JOIN enrollments e ON g.enrollment_id = e.id WHERE e.subject_id = ?";
        String deleteEnrollSql = "DELETE FROM enrollments WHERE subject_id = ?";
        String deleteSubjectSql = "DELETE FROM subjects WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement(deleteGradesSql);
                 PreparedStatement p2 = conn.prepareStatement(deleteEnrollSql);
                 PreparedStatement p3 = conn.prepareStatement(deleteSubjectSql)) {
                p1.setInt(1, id); p1.executeUpdate();
                p2.setInt(1, id); p2.executeUpdate();
                p3.setInt(1, id);
                int affected = p3.executeUpdate();
                conn.commit();
                if (affected > 0) {
                    System.out.println("Subject and related records deleted successfully!");
                    compactSubjectIds();
                    return true;
                } else {
                    System.out.println("No subject found with id " + id);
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
}
