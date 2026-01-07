package main;

import dao.*;
import model.Student;
import java.util.Scanner;

// Main application: console interface for interacting with DAOs and models
// Keeps the app simple and dependency-free (no frameworks)
public class MainApp {
    public static void main(String[] args) {
        StudentDAO studentDAO = new StudentDAO();
        TeacherDAO teacherDAO = new TeacherDAO();
        SubjectDAO subjectDAO = new SubjectDAO();
        dao.EnrollmentDAO enrollmentDAO = new dao.EnrollmentDAO();
        GradeDAO gradeDAO = new GradeDAO();

        try (Scanner sc = new Scanner(System.in)) {
            AdminDAO adminDAO = new AdminDAO();
            // If no admin exists, prompt to create the initial admin account
            if (!adminDAO.hasAnyAdmin()) {
                System.out.println("No admin account found. Create the initial admin.");
                createInitialAdmin(sc, adminDAO);
            }
            // Require admin login before allowing access
            if (!adminLogin(sc, adminDAO)) {
                System.out.println("Authentication failed. Exiting.");
                return;
            }
            while (true) {
                System.out.println("\n=== School Management ===");
                System.out.println("1. Student Module");
                System.out.println("2. Teacher Module");
                System.out.println("3. Subject Module");
                System.out.println("4. Enrollment Module");
                System.out.println("5. Grades Module");
                System.out.println("6. Admin Module");
                System.out.println("0. Exit");
                System.out.print("Choice: ");
                int mainChoice = Integer.parseInt(sc.nextLine());
                switch (mainChoice) {
                    case 1:
                        studentModule(sc, studentDAO);
                        break;
                    case 2:
                        teacherModule(sc, teacherDAO);
                        break;
                    case 3:
                        subjectModule(sc, subjectDAO);
                        break;
                    case 4:
                        enrollmentModule(sc, enrollmentDAO);
                        break;
                    case 5:
                        gradesModule(sc, gradeDAO);
                        break;
                    case 6:
                        adminModule(sc, adminDAO);
                        break;
                    case 0:
                        System.out.println("Bye!");
                        return;
                    default:
                        System.out.println("Invalid choice");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // Student Module: menu for student CRUD operations
    private static void studentModule(Scanner sc, StudentDAO dao) {
        System.out.println("\n--- Student Module ---");
        System.out.println("1. Add student");
        System.out.println("2. View all students");
        System.out.println("3. View student by id");
        System.out.println("4. Update student");
        System.out.println("5. Delete student");
        System.out.println("6. Search students by name");
        System.out.println("7. Calculate GPA for student");
        System.out.println("8. Export student report to file");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Name: ");
                String name = sc.nextLine();
                System.out.print("Email: ");
                String email = sc.nextLine();
                System.out.print("Age: ");
                int age = Integer.parseInt(sc.nextLine());
                int studentId = dao.addStudent(name, email, age);
                if (studentId != -1) System.out.println("New student id: " + studentId);
                break;
            }
            case 2: {
                dao.viewStudents();
                break;
            }
            case 3: {
                System.out.print("Student id: ");
                int idView = Integer.parseInt(sc.nextLine());
                Student s = dao.getStudentById(idView);
                if (s != null) {
                    System.out.println("ID: " + s.getId() + " | Name: " + s.getName() + " | Email: " + s.getEmail() + " | Age: " + s.getAge());
                } else {
                    System.out.println("Student not found.");
                }
                break;
            }
            case 4: {
                System.out.print("Student id to update: ");
                int idUpdate = Integer.parseInt(sc.nextLine());
                Student existing = dao.getStudentById(idUpdate);
                if (existing == null) {
                    System.out.println("Student not found.");
                    break;
                }
                System.out.println("What would you like to update?");
                System.out.println("1. Name");
                System.out.println("2. Email");
                System.out.println("3. Age");
                System.out.println("4. All (name, email, age)");
                System.out.print("Choice: ");
                int updChoice = Integer.parseInt(sc.nextLine());

                String newName = existing.getName();
                String newEmail = existing.getEmail();
                int newAge = existing.getAge();

                switch (updChoice) {
                    case 1: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        break;
                    }
                    case 2: {
                        System.out.print("New email: ");
                        newEmail = sc.nextLine();
                        break;
                    }
                    case 3: {
                        System.out.print("New age: ");
                        newAge = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    case 4: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        System.out.print("New email: ");
                        newEmail = sc.nextLine();
                        System.out.print("New age: ");
                        newAge = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    default: {
                        System.out.println("Invalid choice");
                        break;
                    }
                }
                dao.updateStudent(idUpdate, newName, newEmail, newAge);
                break;
            }
            case 5: {
                System.out.print("Student id to delete: ");
                int idDel = Integer.parseInt(sc.nextLine());
                System.out.print("Are you sure you want to delete student id " + idDel + "? (y/N): ");
                String confirm = sc.nextLine().trim().toLowerCase();
                if (!confirm.equals("y") && !confirm.equals("yes")) {
                    System.out.println("Deletion cancelled.");
                    break;
                }
                dao.deleteStudent(idDel);
                break;
            }
            case 6: {
                System.out.print("Enter name or part of name to search: ");
                String q = sc.nextLine();
                dao.searchStudentsByName(q);
                break;
            }
            case 7: {
                System.out.print("Student id to calculate GPA: ");
                int sid = Integer.parseInt(sc.nextLine());
                dao.calculateGPA(sid);
                break;
            }
            case 8: {
                System.out.print("Student id to export report for: ");
                int sid = Integer.parseInt(sc.nextLine());
                System.out.print("Filename (leave empty for default in reports/): ");
                String fname = sc.nextLine().trim();
                if (fname.isEmpty()) {
                    util.ReportUtil.exportStudentReport(sid);
                } else {
                    util.ReportUtil.exportStudentReport(sid, fname);
                }
                break;
            }
            case 0: {
                // Back to main menu
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Teacher Module: add, view and assign teachers
    private static void teacherModule(Scanner sc, TeacherDAO dao) {
        System.out.println("\n--- Teacher Module ---");
        System.out.println("1. Add teacher");
        System.out.println("2. View all teachers");
        System.out.println("3. Assign teacher to subject");
        System.out.println("4. Update teacher");
        System.out.println("5. Delete teacher");
        System.out.println("6. Export student report");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Name: ");
                String name = sc.nextLine();
                System.out.print("Specialization: ");
                String spec = sc.nextLine();
                int newTeacherId = dao.addTeacher(name, spec);
                if (newTeacherId != -1) System.out.println("New teacher id: " + newTeacherId);
                break;
            }
            case 2: {
                dao.viewTeachers();
                break;
            }
            case 3: {
                System.out.print("Teacher id: ");
                int teacherId = Integer.parseInt(sc.nextLine());
                System.out.print("Subject id: ");
                int sId = Integer.parseInt(sc.nextLine());
                dao.assignTeacherToSubject(teacherId, sId);
                break;
            }
            case 4: {
                System.out.print("Teacher id to update: ");
                int idUpdate = Integer.parseInt(sc.nextLine());
                model.Teacher existing = dao.getTeacherById(idUpdate);
                if (existing == null) {
                    System.out.println("Teacher not found.");
                    break;
                }
                System.out.println("What would you like to update?");
                System.out.println("1. Name");
                System.out.println("2. Specialization");
                System.out.println("3. All (name & specialization)");
                System.out.print("Choice: ");
                int updChoice = Integer.parseInt(sc.nextLine());

                String newName = existing.getName();
                String newSpec = existing.getSpecialization();

                switch (updChoice) {
                    case 1: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        break;
                    }
                    case 2: {
                        System.out.print("New specialization: ");
                        newSpec = sc.nextLine();
                        break;
                    }
                    case 3: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        System.out.print("New specialization: ");
                        newSpec = sc.nextLine();
                        break;
                    }
                    default: {
                        System.out.println("Invalid choice");
                        break;
                    }
                }
                dao.updateTeacher(idUpdate, newName, newSpec);
                break;
            }
            case 5: {
                System.out.print("Teacher id to delete: ");
                int idDel = Integer.parseInt(sc.nextLine());
                System.out.print("Are you sure you want to delete teacher id " + idDel + "? (y/N): ");
                String confirm = sc.nextLine().trim().toLowerCase();
                if (!confirm.equals("y") && !confirm.equals("yes")) {
                    System.out.println("Deletion cancelled.");
                    break;
                }
                dao.deleteTeacher(idDel);
                break;
            }
            case 6: {
                System.out.print("Student id to export report for: ");
                int sid = Integer.parseInt(sc.nextLine());
                System.out.print("Filename (leave empty for default in reports/): ");
                String fname = sc.nextLine().trim();
                if (fname.isEmpty()) {
                    util.ReportUtil.exportStudentReport(sid);
                } else {
                    util.ReportUtil.exportStudentReport(sid, fname);
                }
                break;
            }
            case 0: {
                // Back to main menu
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Subject Module: manage subjects and class assignments
    private static void subjectModule(Scanner sc, SubjectDAO dao) {
        System.out.println("\n--- Subject Module ---");
        System.out.println("1. Add subject");
        System.out.println("2. View all subjects");
        System.out.println("3. Assign subject to class");
        System.out.println("4. Update subject");
        System.out.println("5. Delete subject");
        System.out.println("6. Export student report");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Name: ");
                String name = sc.nextLine();
                System.out.print("Teacher id (or 0 for none): ");
                int tId = Integer.parseInt(sc.nextLine());
                int subjId = dao.addSubject(name, tId == 0 ? 0 : tId);
                if (subjId != -1) System.out.println("New subject id: " + subjId);
                break;
            }
            case 2: {
                dao.viewSubjects();
                break;
            }
            case 3: {
                System.out.print("Subject id: ");
                int subjIdToAssign = Integer.parseInt(sc.nextLine());
                System.out.print("Class name: ");
                String className = sc.nextLine();
                dao.assignSubjectToClass(subjIdToAssign, className);
                break;
            }
            case 4: {
                System.out.print("Subject id to update: ");
                int idUpdate = Integer.parseInt(sc.nextLine());
                model.Subject existing = dao.getSubjectById(idUpdate);
                if (existing == null) {
                    System.out.println("Subject not found.");
                    break;
                }
                System.out.println("What would you like to update?");
                System.out.println("1. Name");
                System.out.println("2. Teacher id");
                System.out.println("3. Class name");
                System.out.println("4. All (name, teacher, class)");
                System.out.print("Choice: ");
                int updChoice = Integer.parseInt(sc.nextLine());

                String newName = existing.getName();
                Integer newTeacherId = existing.getTeacherId();
                String newClassName = ""; // class_name may be null, leave empty if unknown

                switch (updChoice) {
                    case 1: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        break;
                    }
                    case 2: {
                        System.out.print("New teacher id (or 0 to remove): ");
                        int t = Integer.parseInt(sc.nextLine());
                        newTeacherId = (t == 0) ? null : t;
                        break;
                    }
                    case 3: {
                        System.out.print("New class name: ");
                        newClassName = sc.nextLine();
                        break;
                    }
                    case 4: {
                        System.out.print("New name: ");
                        newName = sc.nextLine();
                        System.out.print("New teacher id (or 0 to remove): ");
                        int t2 = Integer.parseInt(sc.nextLine());
                        newTeacherId = (t2 == 0) ? null : t2;
                        System.out.print("New class name: ");
                        newClassName = sc.nextLine();
                        break;
                    }
                    default: {
                        System.out.println("Invalid choice");
                        break;
                    }
                }
                dao.updateSubject(idUpdate, newName, newTeacherId, newClassName);
                break;
            }
            case 5: {
                System.out.print("Subject id to delete: ");
                int idDel = Integer.parseInt(sc.nextLine());
                System.out.print("Are you sure you want to delete subject id " + idDel + "? (y/N): ");
                String confirm = sc.nextLine().trim().toLowerCase();
                if (!confirm.equals("y") && !confirm.equals("yes")) {
                    System.out.println("Deletion cancelled.");
                    break;
                }
                dao.deleteSubject(idDel);
                break;
            }
            case 6: {
                System.out.print("Student id to export report for: ");
                int sid = Integer.parseInt(sc.nextLine());
                System.out.print("Filename (leave empty for default in reports/): ");
                String fname = sc.nextLine().trim();
                if (fname.isEmpty()) {
                    util.ReportUtil.exportStudentReport(sid);
                } else {
                    util.ReportUtil.exportStudentReport(sid, fname);
                }
                break;
            }
            case 0: {
                // Back to main menu
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Enrollment Module: enroll students and list enrollments
    private static void enrollmentModule(Scanner sc, dao.EnrollmentDAO dao) {
        System.out.println("\n--- Enrollment Module ---");
        System.out.println("1. Enroll student in subject");
        System.out.println("2. View all enrollments");
        System.out.println("3. View students by subject");
        System.out.println("4. Update enrollment");
        System.out.println("5. Delete enrollment");
        System.out.println("6. Export student report");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Student id: ");
                int stId = Integer.parseInt(sc.nextLine());
                System.out.print("Subject id: ");
                int subId = Integer.parseInt(sc.nextLine());
                int enrollId = dao.addEnrollment(stId, subId);
                if (enrollId != -1) System.out.println("New enrollment id: " + enrollId);
                break;
            }
            case 2: {
                dao.viewEnrollments();
                break;
            }
            case 3: {
                System.out.print("Subject id: ");
                int subj = Integer.parseInt(sc.nextLine());
                dao.viewEnrolledStudentsBySubject(subj);
                break;
            }
            case 4: {
                System.out.print("Enrollment id to update: ");
                int idUpdate = Integer.parseInt(sc.nextLine());
                model.Enrollment existing = dao.getEnrollmentById(idUpdate);
                if (existing == null) {
                    System.out.println("Enrollment not found.");
                    break;
                }
                System.out.println("What would you like to update?");
                System.out.println("1. Student id");
                System.out.println("2. Subject id");
                System.out.println("3. All (student & subject)");
                System.out.print("Choice: ");
                int updChoice = Integer.parseInt(sc.nextLine());
                Integer newStudentId = existing.getStudentId();
                Integer newSubjectId = existing.getSubjectId();
                switch (updChoice) {
                    case 1: {
                        System.out.print("New student id: ");
                        newStudentId = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    case 2: {
                        System.out.print("New subject id: ");
                        newSubjectId = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    case 3: {
                        System.out.print("New student id: ");
                        newStudentId = Integer.parseInt(sc.nextLine());
                        System.out.print("New subject id: ");
                        newSubjectId = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    default: {
                        System.out.println("Invalid choice");
                        break;
                    }
                }
                dao.updateEnrollment(idUpdate, newStudentId, newSubjectId);
                break;
            }
            case 5: {
                System.out.print("Enrollment id to delete: ");
                int idDel = Integer.parseInt(sc.nextLine());
                System.out.print("Are you sure you want to delete enrollment id " + idDel + "? (y/N): ");
                String confirm = sc.nextLine().trim().toLowerCase();
                if (!confirm.equals("y") && !confirm.equals("yes")) {
                    System.out.println("Deletion cancelled.");
                    break;
                }
                dao.deleteEnrollment(idDel);
                break;
            }
            case 6: {
                System.out.print("Student id to export report for: ");
                int sid = Integer.parseInt(sc.nextLine());
                System.out.print("Filename (leave empty for default in reports/): ");
                String fname = sc.nextLine().trim();
                if (fname.isEmpty()) {
                    util.ReportUtil.exportStudentReport(sid);
                } else {
                    util.ReportUtil.exportStudentReport(sid, fname);
                }
                break;
            }
            case 0: {
                // Back to main menu
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Grades Module: add/view grades and filter by student
    private static void gradesModule(Scanner sc, GradeDAO dao) {
        System.out.println("\n--- Grades Module ---");
        System.out.println("1. Add grade");
        System.out.println("2. View all grades");
        System.out.println("3. View grades by student");
        System.out.println("4. Update grade");
        System.out.println("5. Delete grade");
        System.out.println("6. Export student report");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Enrollment id: ");
                int enrId = Integer.parseInt(sc.nextLine());
                System.out.print("Grade value: ");
                String val = sc.nextLine();
                int gradeId = dao.addGrade(enrId, val);
                if (gradeId != -1) System.out.println("New grade id: " + gradeId);
                break;
            }
            case 2: {
                dao.viewGrades();
                break;
            }
            case 3: {
                System.out.print("Student id: ");
                int stId = Integer.parseInt(sc.nextLine());
                dao.viewGradesByStudent(stId);
                break;
            }
            case 4: {
                System.out.print("Grade id to update: ");
                int idUpdate = Integer.parseInt(sc.nextLine());
                model.Grade existing = dao.getGradeById(idUpdate);
                if (existing == null) {
                    System.out.println("Grade not found.");
                    break;
                }
                System.out.println("What would you like to update?");
                System.out.println("1. Enrollment id");
                System.out.println("2. Grade value");
                System.out.println("3. All (enrollment id & grade)");
                System.out.print("Choice: ");
                int updChoice = Integer.parseInt(sc.nextLine());
                Integer newEnrollmentId = existing.getEnrollmentId();
                String newGradeVal = existing.getGrade();
                switch (updChoice) {
                    case 1: {
                        System.out.print("New enrollment id: ");
                        newEnrollmentId = Integer.parseInt(sc.nextLine());
                        break;
                    }
                    case 2: {
                        System.out.print("New grade value: ");
                        newGradeVal = sc.nextLine();
                        break;
                    }
                    case 3: {
                        System.out.print("New enrollment id: ");
                        newEnrollmentId = Integer.parseInt(sc.nextLine());
                        System.out.print("New grade value: ");
                        newGradeVal = sc.nextLine();
                        break;
                    }
                    default: {
                        System.out.println("Invalid choice");
                        break;
                    }
                }
                dao.updateGrade(idUpdate, newEnrollmentId, newGradeVal);
                break;
            }
            case 5: {
                System.out.print("Grade id to delete: ");
                int idDel = Integer.parseInt(sc.nextLine());
                System.out.print("Are you sure you want to delete grade id " + idDel + "? (y/N): ");
                String confirm = sc.nextLine().trim().toLowerCase();
                if (!confirm.equals("y") && !confirm.equals("yes")) {
                    System.out.println("Deletion cancelled.");
                    break;
                }
                dao.deleteGrade(idDel);
                break;
            }
            case 6: {
                System.out.print("Student id to export report for: ");
                int sid = Integer.parseInt(sc.nextLine());
                System.out.print("Filename (leave empty for default in reports/): ");
                String fname = sc.nextLine().trim();
                if (fname.isEmpty()) {
                    util.ReportUtil.exportStudentReport(sid);
                } else {
                    util.ReportUtil.exportStudentReport(sid, fname);
                }
                break;
            }
            case 0: {
                // Back to main menu
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Admin Module: manage admins (create account, change password)
    private static void adminModule(Scanner sc, AdminDAO dao) {
        System.out.println("\n--- Admin Module ---");
        System.out.println("1. Create admin");
        System.out.println("2. Change admin password");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        int choice = Integer.parseInt(sc.nextLine());
        switch (choice) {
            case 1: {
                System.out.print("Username: ");
                String username = sc.nextLine();
                System.out.print("Password: ");
                String pw1 = sc.nextLine();
                System.out.print("Confirm password: ");
                String pw2 = sc.nextLine();
                if (!pw1.equals(pw2)) {
                    System.out.println("Passwords do not match.");
                    break;
                }
                int id = dao.createAdmin(username, pw1);
                if (id != -1) System.out.println("Admin created, id=" + id);
                break;
            }
            case 2: {
                System.out.print("Admin username to change password: ");
                String username = sc.nextLine();
                model.Admin a = dao.getAdminByUsername(username);
                if (a == null) {
                    System.out.println("Admin not found.");
                    break;
                }
                System.out.print("New password: ");
                String pw1 = sc.nextLine();
                System.out.print("Confirm new password: ");
                String pw2 = sc.nextLine();
                if (!pw1.equals(pw2)) {
                    System.out.println("Passwords do not match.");
                    break;
                }
                if (dao.changePassword(a.getId(), pw1)) System.out.println("Password updated."); else System.out.println("Failed to update password.");
                break;
            }
            case 0: {
                break;
            }
            default: {
                System.out.println("Invalid choice");
            }
        }
    }

    // Helper to create the very first admin interactively
    private static void createInitialAdmin(Scanner sc, AdminDAO dao) {
        while (true) {
            System.out.print("Initial admin username: ");
            String username = sc.nextLine();
            System.out.print("Password: ");
            String pw1 = sc.nextLine();
            System.out.print("Confirm password: ");
            String pw2 = sc.nextLine();
            if (!pw1.equals(pw2)) {
                System.out.println("Passwords do not match. Try again.");
                continue;
            }
            int id = dao.createAdmin(username, pw1);
            if (id != -1) {
                System.out.println("Initial admin created with id=" + id);
                break;
            } else {
                System.out.println("Failed to create admin. Try a different username.");
            }
        }
    }

    // Simple login with up to 3 attempts
    private static boolean adminLogin(Scanner sc, AdminDAO dao) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            System.out.print("Admin username: ");
            String username = sc.nextLine();
            System.out.print("Password: ");
            String password = sc.nextLine();
            if (dao.validateAdmin(username, password)) {
                System.out.println("Welcome, " + username + "!");
                return true;
            } else {
                System.out.println("Invalid credentials (attempt " + attempt + ").");
            }
        }
        return false;
    }
}
