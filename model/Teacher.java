package model;

// Teacher model: specialization stores subject expertise
public class Teacher extends Person {
    private String specialization;

    // Construct a Teacher with id, name and specialization
    public Teacher(int id, String name, String specialization) {
        super(id, name);
        this.specialization = specialization;
    }
    
    public String getSpecialization() { return specialization; }
}
