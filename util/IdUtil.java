package util;

import database.DBConnection;
import java.sql.*;

// IdUtil: utility methods for ID management
public class IdUtil {
    // Returns smallest available id >=1 for the given table (by checking gaps), or -1 on error
    public static int findSmallestAvailableId(String tableName) {
        String checkOne = "SELECT 1 FROM " + tableName + " WHERE id = 1 LIMIT 1";
        String gapSql = "SELECT t1.id + 1 AS gap FROM " + tableName + " t1 LEFT JOIN " + tableName + " t2 ON t1.id + 1 = t2.id WHERE t2.id IS NULL ORDER BY t1.id LIMIT 1";
        String maxSql = "SELECT MAX(id) AS m FROM " + tableName;
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            // If table empty or id 1 missing, return 1
            try (ResultSet rs = stmt.executeQuery(checkOne)) {
                if (!rs.next()) return 1;
            }
            // Look for gap
            try (ResultSet rs = stmt.executeQuery(gapSql)) {
                if (rs.next()) {
                    int gap = rs.getInt("gap");
                    if (gap > 0) return gap;
                }
            }
            // No gaps; return max+1
            try (ResultSet rs = stmt.executeQuery(maxSql)) {
                if (rs.next()) {
                    int m = rs.getInt("m");
                    return m + 1;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }
}
