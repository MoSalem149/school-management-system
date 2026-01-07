package model;

// Enrollment model: links student and subject by id
public class Enrollment {
    private int id;
    private int studentId;
    private int subjectId;

    // Construct an Enrollment (student-subject link)
    public Enrollment(int id, int studentId, int subjectId) {
        this.id = id;
        this.studentId = studentId;
        this.subjectId = subjectId;
    }

    public int getId() { return id; }
    public int getStudentId() { return studentId; }
    public int getSubjectId() { return subjectId; }
}