package com.example.ltunote;

import com.google.firebase.firestore.PropertyName;

public class Resource {

    private String id;
    private String courseId;
    private String type;     // "Syllabus", "Notes", "Exam Paper" (or SYLLABUS/NOTES/EXAM_PAPER)
    private String title;    // mapped from Firestore's "fileName" field below
    private String fileUrl;  // Google Drive link
    private String uploadedBy;
    private String examType; // "FINAL", "PREBOARD"
    private int year;
    private long downloadCount;
    private long createdAt;

    public Resource() {
        // Required empty constructor for Firestore
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    // @PropertyName tells Firestore "this Java field is called title,
    // but read/write it from the document's actual 'fileName' key."
    @PropertyName("fileName")
    public String getFileName() { return title; }

    @PropertyName("fileName")
    public void setFileName(String fileName) { this.title = fileName; }

    // Aliases for compatibility with other parts of the app
    public String getTitle() { return getFileName(); }
    public void setTitle(String title) { setFileName(title); }

    // Not a real Firestore field — just presents "year" as a String,
    // so any existing code calling getTerm() keeps working unchanged.
    public String getTerm() { return year > 0 ? String.valueOf(year) : null; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public long getDownloadCount() { return downloadCount; }
    public void setDownloadCount(long downloadCount) { this.downloadCount = downloadCount; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}