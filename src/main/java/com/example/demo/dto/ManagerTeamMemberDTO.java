
package com.example.demo.dto;

public class ManagerTeamMemberDTO {

    private Long userId;
    private String name;
    private String role;
    private String status;

    private Long reportsToUserId;
    private String reportsToName;

    private long leadCount;
    private long newLeadCount;
    private long wonLeadCount;

    private double conversionRate;

    public ManagerTeamMemberDTO() {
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

    public Long getReportsToUserId() {
        return reportsToUserId;
    }

    public void setReportsToUserId(Long reportsToUserId) {
        this.reportsToUserId = reportsToUserId;
    }

    public String getReportsToName() {
        return reportsToName;
    }

    public void setReportsToName(String reportsToName) {
        this.reportsToName = reportsToName;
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

    public long getWonLeadCount() {
        return wonLeadCount;
    }

    public void setWonLeadCount(long wonLeadCount) {
        this.wonLeadCount = wonLeadCount;
    }

    public double getConversionRate() {
        return conversionRate;
    }

    public void setConversionRate(double conversionRate) {
        this.conversionRate = conversionRate;
    }
}
