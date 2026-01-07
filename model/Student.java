package model;

// Student model: contains contact info and age
public class Student extends Person {
    private String email;
    private int age;

    // Construct a Student instance with id, name, email and age
    public Student(int id, String name, String email, int age) {
        super(id, name);
        this.email = email;
        this.age = age;
    }
    
    public String getEmail() { return email;}
    public int getAge() { return age; }
}