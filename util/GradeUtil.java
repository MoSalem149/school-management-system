package util;

// GradeUtil: utility methods for grade processing
public class GradeUtil {
    // Convert letter grade or numeric percentage to GPA points (0.0 - 4.0)
    public static Double gradeToPoint(String grade) {
        if (grade == null) return null;
        String g = grade.trim().toUpperCase();

        // Common letter grade mapping
        switch (g) {
            case "A+": case "A": return 4.0;
            case "A-": return 3.7;
            case "B+": return 3.3;
            case "B": return 3.0;
            case "B-": return 2.7;
            case "C+": return 2.3;
            case "C": return 2.0;
            case "C-": return 1.7;
            case "D+": return 1.3;
            case "D": return 1.0;
            case "F": return 0.0;
        }

        // Try parsing as numeric percentage (e.g., "85" or "92.5")
        try {
            double val = Double.parseDouble(g);
            if (val < 0) val = 0;
            if (val > 100) val = 100;
            return (val / 100.0) * 4.0;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
