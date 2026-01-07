package util;

import database.DBConnection;
import java.sql.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

// ReportUtil: utility methods for generating student reports
public class ReportUtil {
    // Export to a filename; returns the path string on success or null on failure
    public static String exportStudentReport(int studentId, String filename) {
        // Ensure filename
        if (filename == null || filename.trim().isEmpty()) {
            filename = "reports/student_" + studentId + ".txt";
        }

        Path reportsDir = Paths.get("reports");
        try {
            if (!Files.exists(reportsDir)) Files.createDirectories(reportsDir);
        } catch (IOException e) {
            System.out.println("Failed to create reports directory: " + e.getMessage());
            return null;
        }

        Path outPath = Paths.get(filename);
        // If filename is relative, put it inside reports dir
        if (!outPath.isAbsolute()) outPath = reportsDir.resolve(Paths.get(filename).getFileName());

        String studentSql = "SELECT * FROM students WHERE id = ?";
        String gradesSql = "SELECT sub.name AS subject_name, g.grade AS grade_value " +
                           "FROM grades g JOIN enrollments e ON g.enrollment_id = e.id " +
                           "JOIN subjects sub ON e.subject_id = sub.id " +
                           "WHERE e.student_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement psStudent = conn.prepareStatement(studentSql);
             PreparedStatement psGrades = conn.prepareStatement(gradesSql);
             BufferedWriter bw = Files.newBufferedWriter(outPath)) {

            psStudent.setInt(1, studentId);
            try (ResultSet rs = psStudent.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Student with id " + studentId + " not found.");
                    return null;
                }
                String name = rs.getString("name");
                String email = rs.getString("email");
                int age = rs.getInt("age");

                // Header
                bw.write("Student Report\n");
                bw.write("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")) + "\n");
                bw.write("-------------------------\n");
                bw.write("ID: " + studentId + "\n");
                bw.write("Name: " + name + "\n");
                bw.write("Email: " + email + "\n");
                bw.write("Age: " + age + "\n\n");

                // Grades
                bw.write("Subjects & Grades:\n");
                psGrades.setInt(1, studentId);
                double sumPts = 0.0;
                int count = 0;
                try (ResultSet rsG = psGrades.executeQuery()) {
                    boolean any = false;
                    while (rsG.next()) {
                        any = true;
                        String subj = rsG.getString("subject_name");
                        String gradeStr = rsG.getString("grade_value");
                        bw.write(String.format("- %s : %s\n", subj, gradeStr));
                        Double pts = GradeUtil.gradeToPoint(gradeStr);
                        if (pts != null) {
                            sumPts += pts;
                            count++;
                        }
                    }
                    if (!any) bw.write("(No grades recorded)\n");
                }

                bw.write("\n");
                if (count == 0) {
                    bw.write("GPA: N/A (no numeric/recognizable grades found)\n");
                } else {
                    double gpa = sumPts / count;
                    bw.write(String.format("GPA: %.2f (based on %d grade(s))\n", gpa, count));
                }

                bw.flush();
                System.out.println("Report exported to: " + outPath.toAbsolutePath());
                return outPath.toAbsolutePath().toString();
            }
        } catch (SQLException | IOException e) {
            System.out.println("Failed to export report: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // Convenience method: generate default filename
    public static String exportStudentReport(int studentId) {
        String defaultName = "student_" + studentId + ".txt";
        return exportStudentReport(studentId, defaultName);
    }
}
