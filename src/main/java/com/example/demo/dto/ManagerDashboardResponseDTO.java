
package com.example.demo.dto;

import java.util.List;

public class ManagerDashboardResponseDTO {

    private long totalLeads;
    private long newLeads;
    private long contactedLeads;
    private long qualifiedLeads;
    private long followUpLeads;
    private long proposalLeads;
    private long wonLeads;
    private long lostLeads;

    private long totalTeamLeaders;
    private long totalSalesUsers;

    private double conversionRate;

    private List<ManagerTeamMemberDTO> teamMembers;

    public ManagerDashboardResponseDTO() {
    }

    public long getTotalLeads() {
        return totalLeads;
    }

    public void setTotalLeads(long totalLeads) {
        this.totalLeads = totalLeads;
    }

    public long getNewLeads() {
        return newLeads;
    }

    public void setNewLeads(long newLeads) {
        this.newLeads = newLeads;
    }

    public long getContactedLeads() {
        return contactedLeads;
    }

    public void setContactedLeads(long contactedLeads) {
        this.contactedLeads = contactedLeads;
    }

    public long getQualifiedLeads() {
        return qualifiedLeads;
    }

    public void setQualifiedLeads(long qualifiedLeads) {
        this.qualifiedLeads = qualifiedLeads;
    }

    public long getFollowUpLeads() {
        return followUpLeads;
    }

    public void setFollowUpLeads(long followUpLeads) {
        this.followUpLeads = followUpLeads;
    }

    public long getProposalLeads() {
        return proposalLeads;
    }

    public void setProposalLeads(long proposalLeads) {
        this.proposalLeads = proposalLeads;
    }

    public long getWonLeads() {
        return wonLeads;
    }

    public void setWonLeads(long wonLeads) {
        this.wonLeads = wonLeads;
    }

    public long getLostLeads() {
        return lostLeads;
    }

    public void setLostLeads(long lostLeads) {
        this.lostLeads = lostLeads;
    }

    public long getTotalTeamLeaders() {
        return totalTeamLeaders;
    }

    public void setTotalTeamLeaders(long totalTeamLeaders) {
        this.totalTeamLeaders = totalTeamLeaders;
    }

    public long getTotalSalesUsers() {
        return totalSalesUsers;
    }

    public void setTotalSalesUsers(long totalSalesUsers) {
        this.totalSalesUsers = totalSalesUsers;
    }

    public double getConversionRate() {
        return conversionRate;
    }

    public void setConversionRate(double conversionRate) {
        this.conversionRate = conversionRate;
    }

    public List<ManagerTeamMemberDTO> getTeamMembers() {
        return teamMembers;
    }

    public void setTeamMembers(List<ManagerTeamMemberDTO> teamMembers) {
        this.teamMembers = teamMembers;
    }
}
