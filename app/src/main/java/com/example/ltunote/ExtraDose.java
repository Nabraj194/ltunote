package com.example.ltunote;

import com.google.firebase.Timestamp;

public class ExtraDose {

    private String id;
    private String title;
    private String category;
    private String content;
    private String fileUrl;
    private String fileName;
    private boolean hasFile;
    private Timestamp createdAt;

    public ExtraDose() {
        // Needed for Firestore
    }

    public ExtraDose(String id, String title, String category, String content,
                     String fileUrl, String fileName, boolean hasFile, Timestamp createdAt) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.content = content;
        this.fileUrl = fileUrl;
        this.fileName = fileName;
        this.hasFile = hasFile;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public boolean isHasFile() {
        return hasFile;
    }

    public void setHasFile(boolean hasFile) {
        this.hasFile = hasFile;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
