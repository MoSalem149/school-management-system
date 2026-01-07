package model;

// Grade model: stores a grade tied to an enrollment record
public class Grade {
    private int id;
    private int enrollmentId;
    private String grade;

    // Construct a Grade with id, enrollmentId and grade value
    public Grade(int id, int enrollmentId, String grade) {
        this.id = id;
        this.enrollmentId = enrollmentId;
        this.grade = grade;
    }

    public int getId() { return id; }
    public int getEnrollmentId() { return enrollmentId; }
    public String getGrade() { return grade; }
}