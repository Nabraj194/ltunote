package com.example.ltunote;

/**
 * Mirrors a document in the Firestore "departments" collection.
 * Called "Faculty" in the UI (e.g. "Computer Science", "Mathematics").
 */
public class Faculty {

    private String id;
    private String name;

    // Empty constructor REQUIRED by Firestore for automatic deserialization
    public Faculty() {
    }

    public Faculty(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}