package com.example.ltunote;

/**
 * Mirrors a document in the Firestore "courses" collection.
 */
public class Course {

    private String id;
    private String code;            // e.g. "CS101"
    private String title;           // e.g. "Intro to Computer Science"
    private String departmentId;    // reference to "departments" collection
    private String departmentName;
    private String semester;        // e.g. "Semester 1"

    // Empty constructor REQUIRED by Firestore for automatic deserialization (doc.toObject(Course.class))
    public Course() {
    }

    public Course(String id, String code, String title, String departmentId,
                  String departmentName, String semester) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.semester = semester;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
}