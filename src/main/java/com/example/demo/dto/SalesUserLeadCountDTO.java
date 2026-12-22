
package com.example.demo.dto;

public class SalesUserLeadCountDTO {

    private Long userId;
    private String name;
    private String role;
    private String status;

    // Total assigned enquiries
    private long leadCount;

    // Only NEW status enquiries
    private long newLeadCount;

    public SalesUserLeadCountDTO() {
    }

    public SalesUserLeadCountDTO(
            Long userId,
            String name,
            String role,
            String status,
            long leadCount) {

        this.userId = userId;
        this.name = name;
        this.role = role;
        this.status = status;
        this.leadCount = leadCount;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getLeadCount() {
        return leadCount;
    }

    public void setLeadCount(long leadCount) {
        this.leadCount = leadCount;
    }

    public long getNewLeadCount() {
        return newLeadCount;
    }

    public void setNewLeadCount(long newLeadCount) {
        this.newLeadCount = newLeadCount;
    }
}
