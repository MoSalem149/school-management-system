package dao;

import database.DBConnection;
import model.Admin;
import util.PasswordUtil;
import java.sql.*;

public class AdminDAO {
    // Create a new admin user; returns generated id or -1 on failure
    public int createAdmin(String username, String plainPassword) {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(plainPassword, salt);
        String sql = "INSERT INTO admins (username, password_hash, salt) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, username);
            pstmt.setString(2, hash);
            pstmt.setString(3, salt);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (SQLException e) {
            System.out.println("Error creating admin: " + e.getMessage());
        }
        return -1;
    }

    // Check whether any admins exist
    public boolean hasAnyAdmin() {
        String sql = "SELECT COUNT(*) AS c FROM admins";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt("c") > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Validate an admin's username/password
    public boolean validateAdmin(String username, String password) {
        String sql = "SELECT password_hash, salt FROM admins WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("password_hash");
                    String salt = rs.getString("salt");
                    return PasswordUtil.verifyPassword(password, salt, hash);
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Retrieve admin by username
    public Admin getAdminByUsername(String username) {
        String sql = "SELECT id, username, created_at FROM admins WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Admin(rs.getInt("id"), rs.getString("username"), rs.getTimestamp("created_at"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // Change password for admin id
    public boolean changePassword(int adminId, String newPassword) {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(newPassword, salt);
        String sql = "UPDATE admins SET password_hash = ?, salt = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, hash);
            pstmt.setString(2, salt);
            pstmt.setInt(3, adminId);
            int affected = pstmt.executeUpdate();
            if (affected > 0) return true;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }
}