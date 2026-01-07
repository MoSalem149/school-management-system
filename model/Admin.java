package model;

import java.sql.Timestamp;

// Admin model: represents an administrative user account
public class Admin {
    private int id;
    private String username;
    private Timestamp createdAt;

    // Construct an Admin with id, username and creation timestamp
    public Admin(int id, String username, Timestamp createdAt) {
        this.id = id;
        this.username = username;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public Timestamp getCreatedAt() { return createdAt; }
}