package com.example.demo.dto;

public class TeamLeadDashboardSummaryDTO {

    private long totalEnquiries;
    private long myEnquiries;
    private long teamAssignedEnquiries;

    private long newEnquiries;
    private long contactedEnquiries;
    private long qualifiedEnquiries;
    private long followUpEnquiries;
    private long proposalEnquiries;

    private long activeEnquiries;
    private long wonEnquiries;
    private long lostEnquiries;

    public TeamLeadDashboardSummaryDTO(
            long totalEnquiries,
            long myEnquiries,
            long teamAssignedEnquiries,
            long newEnquiries,
            long contactedEnquiries,
            long qualifiedEnquiries,
            long followUpEnquiries,
            long proposalEnquiries,
            long activeEnquiries,
            long wonEnquiries,
            long lostEnquiries) {

        this.totalEnquiries = totalEnquiries;
        this.myEnquiries = myEnquiries;
        this.teamAssignedEnquiries = teamAssignedEnquiries;
        this.newEnquiries = newEnquiries;
        this.contactedEnquiries = contactedEnquiries;
        this.qualifiedEnquiries = qualifiedEnquiries;
        this.followUpEnquiries = followUpEnquiries;
        this.proposalEnquiries = proposalEnquiries;
        this.activeEnquiries = activeEnquiries;
        this.wonEnquiries = wonEnquiries;
        this.lostEnquiries = lostEnquiries;
    }

    public long getTotalEnquiries() {
        return totalEnquiries;
    }

    public long getMyEnquiries() {
        return myEnquiries;
    }

    public long getTeamAssignedEnquiries() {
        return teamAssignedEnquiries;
    }

    public long getNewEnquiries() {
        return newEnquiries;
    }

    public long getContactedEnquiries() {
        return contactedEnquiries;
    }

    public long getQualifiedEnquiries() {
        return qualifiedEnquiries;
    }

    public long getFollowUpEnquiries() {
        return followUpEnquiries;
    }

    public long getProposalEnquiries() {
        return proposalEnquiries;
    }

    public long getActiveEnquiries() {
        return activeEnquiries;
    }

    public long getWonEnquiries() {
        return wonEnquiries;
    }

    public long getLostEnquiries() {
        return lostEnquiries;
    }
}