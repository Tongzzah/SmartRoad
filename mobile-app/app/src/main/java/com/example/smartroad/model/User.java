package com.example.smartroad.model;

import com.google.gson.annotations.SerializedName;

public class User {
    @SerializedName("id")
    private int id;

    @SerializedName("username")
    private String username;

    @SerializedName("full_name")
    private String fullName;

    @SerializedName("email")
    private String email;

    @SerializedName("is_admin")
    private boolean isAdmin;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("total_reports")
    private int totalReports;

    @SerializedName("resolved_reports")
    private int resolvedReports;

    // Default Constructor
    public User() {}

    public User(int id, String username, String fullName, String email, boolean isAdmin, String createdAt) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.isAdmin = isAdmin;
        this.createdAt = createdAt;
    }

    public User(int id, String username, String fullName, String email, boolean isAdmin, String createdAt, int totalReports, int resolvedReports) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.isAdmin = isAdmin;
        this.createdAt = createdAt;
        this.totalReports = totalReports;
        this.resolvedReports = resolvedReports;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isAdmin() {
        return isAdmin;
    }

    public void setAdmin(boolean admin) {
        isAdmin = admin;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public int getTotalReports() {
        return totalReports;
    }

    public void setTotalReports(int totalReports) {
        this.totalReports = totalReports;
    }

    public int getResolvedReports() {
        return resolvedReports;
    }

    public void setResolvedReports(int resolvedReports) {
        this.resolvedReports = resolvedReports;
    }
}
