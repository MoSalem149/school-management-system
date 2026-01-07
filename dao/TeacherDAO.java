package dao;
import database.DBConnection;
import java.sql.*;

// TeacherDAO: manage teacher records and assignments
public class TeacherDAO {
    // Add a new teacher and return assigned id (reuses gaps if available), or -1 on failure
    public int addTeacher(String name, String specialization) {
        int assignId = util.IdUtil.findSmallestAvailableId("teachers");
        if (assignId <= 0) {
            System.out.println("Failed to determine id for teacher.");
            return -1;
        }
        String sql = "INSERT INTO teachers (id, name, specialization) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, assignId);
            pstmt.setString(2, name);
            pstmt.setString(3, specialization);
            pstmt.executeUpdate();
            System.out.println("Teacher added successfully! id=" + assignId);
            return assignId;
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    // Print all teachers to stdout (simple listing helper)
    public void viewTeachers() {
        String sql = "SELECT * FROM teachers";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n--- Teacher List ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("ID: " + rs.getInt("id") + " | Name: " + rs.getString("name") + " | Specialization: " + rs.getString("specialization"));
            }
            if (!found) System.out.println("No teachers found.");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Assign a teacher to a subject; returns true if update was successful
    public boolean assignTeacherToSubject(int teacherId, int subjectId) {
        String sql = "UPDATE subjects SET teacher_id = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, teacherId);
            pstmt.setInt(2, subjectId);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Teacher assigned to subject successfully!");
                return true;
            } else {
                System.out.println("No subject found with id " + subjectId);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Retrieve a teacher by id; returns null if not found
    public model.Teacher getTeacherById(int id) {
        String sql = "SELECT * FROM teachers WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new model.Teacher(rs.getInt("id"), rs.getString("name"), rs.getString("specialization"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Update teacher info; returns true if a row was updated
    public boolean updateTeacher(int id, String name, String specialization) {
        String sql = "UPDATE teachers SET name = ?, specialization = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, specialization);
            pstmt.setInt(3, id);
            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                System.out.println("Teacher updated successfully!");
                return true;
            } else {
                System.out.println("No teacher found with id " + id);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Delete a teacher by id; clears subject assignments referencing this teacher, then deletes
    public boolean deleteTeacher(int id) {
        String clearSubjectsSql = "UPDATE subjects SET teacher_id = NULL WHERE teacher_id = ?";
        String deleteTeacherSql = "DELETE FROM teachers WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement(clearSubjectsSql);
                 PreparedStatement p2 = conn.prepareStatement(deleteTeacherSql)) {
                p1.setInt(1, id); p1.executeUpdate();
                p2.setInt(1, id);
                int affected = p2.executeUpdate();
                conn.commit();
                if (affected > 0) {
                    System.out.println("Teacher deleted and subject assignments cleared successfully!");
                    compactTeacherIds();
                    return true;
                } else {
                    System.out.println("No teacher found with id " + id);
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

    // Compact teacher ids so they become contiguous starting from 1 and update subjects accordingly
    private void compactTeacherIds() {
        String selectSql = "SELECT id, name, specialization FROM teachers ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            java.util.List<model.Teacher> teachers = new java.util.ArrayList<>();
            while (rs.next()) {
                teachers.add(new model.Teacher(rs.getInt("id"), rs.getString("name"), rs.getString("specialization")));
            }
            boolean needs = false;
            for (int i = 0; i < teachers.size(); i++) { if (teachers.get(i).getId() != i + 1) { needs = true; break; } }
            if (!needs) return;

            conn.setAutoCommit(false);
            try (PreparedStatement updateSub = conn.prepareStatement("UPDATE subjects SET teacher_id = ? WHERE teacher_id = ?");
                 PreparedStatement deleteAll = conn.prepareStatement("DELETE FROM teachers");
                 PreparedStatement insert = conn.prepareStatement("INSERT INTO teachers (id, name, specialization) VALUES (?, ?, ?)") ) {
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=0"); }
                for (int i = 0; i < teachers.size(); i++) {
                    int oldId = teachers.get(i).getId();
                    int newId = i + 1;
                    if (oldId == newId) continue;
                    updateSub.setInt(1, newId);
                    updateSub.setInt(2, oldId);
                    updateSub.executeUpdate();
                }
                deleteAll.executeUpdate();
                for (int i = 0; i < teachers.size(); i++) {
                    int newId = i + 1;
                    model.Teacher t = teachers.get(i);
                    insert.setInt(1, newId);
                    insert.setString(2, t.getName());
                    insert.setString(3, t.getSpecialization());
                    insert.executeUpdate();
                }
                try (Statement s2 = conn.createStatement()) { s2.execute("SET FOREIGN_KEY_CHECKS=1"); }
                conn.commit();
                System.out.println("Teacher IDs compacted to contiguous sequence starting from 1.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
