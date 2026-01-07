package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

// Utility class to obtain a JDBC Connection for the application.
// Reads configuration from environment variables when available.
public class DBConnection {
    // Default DB connection settings (overridable via env vars)
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/school_db";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    // Load .env file (if present) to allow storing DB credentials outside VCS
    private static final Map<String, String> DOTENV = loadDotenv();

    private static Map<String, String> loadDotenv() {
        Path p = Paths.get(".env");
        Map<String,String> map = new HashMap<>();
        if (!Files.exists(p)) return Collections.emptyMap();
        try {
            for (String raw : Files.readAllLines(p)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int idx = line.indexOf('=');
                if (idx <= 0) continue;
                String k = line.substring(0, idx).trim();
                String v = line.substring(idx+1).trim();
                if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                    v = v.substring(1, v.length()-1);
                }
                map.put(k, v);
            }
            return Collections.unmodifiableMap(map);
        } catch (IOException e) {
            // Ignore errors reading .env to avoid failing startup; defaults will be used
            return Collections.emptyMap();
        }
    }

    // Return env var value if set (checks .env first); otherwise return provided default
    private static String getEnvOrDefault(String name, String def) {
        String v = DOTENV.get(name);
        if (v != null && !v.isEmpty()) return v;
        v = System.getenv(name);
        return (v != null && !v.isEmpty()) ? v : def;
    }

    // Create and return a JDBC connection using env vars or defaults
    public static Connection getConnection() {
        String url = getEnvOrDefault("DB_URL", DEFAULT_URL);
        String user = getEnvOrDefault("DB_USER", DEFAULT_USER);
        String password = getEnvOrDefault("DB_PASSWORD", DEFAULT_PASSWORD);
        try {
            try {
                // Load the MySQL JDBC driver explicitly (some runtimes need this)
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException cnfe) {
                throw new RuntimeException("MySQL JDBC driver not found on classpath. Add the MySQL Connector/J JAR to your project's classpath (e.g., put mysql-connector-j-8.1.0.jar in a lib folder and run: java -cp \"lib/mysql-connector-j-8.1.0.jar;bin\" main.MainApp).", cnfe);
            }
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            // Wrap SQL errors with a clear message
            throw new RuntimeException("Database connection failed. Check URL/credentials and ensure the JDBC driver JAR is on the classpath. Cause: " + e.getMessage(), e);
        }
    }
}