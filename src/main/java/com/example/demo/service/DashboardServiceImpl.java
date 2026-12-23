
package com.example.demo.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.DashboardResponseDTO;
import com.example.demo.dto.ManagerDashboardResponseDTO;
import com.example.demo.dto.ManagerTeamMemberDTO;
import com.example.demo.dto.SalesUserLeadCountDTO;
import com.example.demo.dto.TeamLeadDashboardSummaryDTO;

import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;

import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;

    public DashboardServiceImpl(
            LeadRepository leadRepository,
            UserRepository userRepository) {

        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
    }

    // =====================================================
    // TEAM LEAD DASHBOARD SUMMARY
    // =====================================================

    @Override
    public TeamLeadDashboardSummaryDTO getTeamLeadDashboard(Long userId) {

        User teamLeader = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Team Leader not found"));

        if (teamLeader.getRole() != UserRole.TEAM_LEAD) {
            throw new RuntimeException(
                    "Only TEAM_LEAD can access this dashboard");
        }

        Set<Long> allVisibleIds = new HashSet<>();
        allVisibleIds.add(userId);

        Set<Long> salesTeamIds = new HashSet<>();

        List<User> allUsers =
                userRepository.findByReportsTo_Id(userId);

        for (User user : allUsers) {

            if (user.getRole() == UserRole.SALES) {
                salesTeamIds.add(user.getId());
                allVisibleIds.add(user.getId());
            }
        }

        List<Long> visibleIds =
                new ArrayList<>(allVisibleIds);

        List<Long> teamIds =
                new ArrayList<>(salesTeamIds);

        long totalEnquiries =
                leadRepository.countByAssignedTo_IdIn(visibleIds);

        long myEnquiries =
                leadRepository.countByAssignedTo_Id(userId);

        long teamAssignedEnquiries = teamIds.isEmpty()
                ? 0
                : leadRepository.countByAssignedTo_IdIn(teamIds);

        long newEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.NEW);

        long contactedEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.CONTACTED);

        long qualifiedEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.QUALIFIED);

        long followUpEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.FOLLOW_UP);

        long proposalEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.PROPOSAL);

        long wonEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.WON);

        long lostEnquiries =
                leadRepository.countByAssignedTo_IdInAndStatus(
                        visibleIds, LeadStatus.LOST);

        long activeEnquiries =
                contactedEnquiries
                + qualifiedEnquiries
                + followUpEnquiries
                + proposalEnquiries;

        return new TeamLeadDashboardSummaryDTO(
                totalEnquiries,
                myEnquiries,
                teamAssignedEnquiries,
                newEnquiries,
                contactedEnquiries,
                qualifiedEnquiries,
                followUpEnquiries,
                proposalEnquiries,
                activeEnquiries,
                wonEnquiries,
                lostEnquiries
        );
    }

    // =====================================================
    // ADMIN DASHBOARD
    // =====================================================

    @Override
    public DashboardResponseDTO getAdminDashboard() {

        long totalLeads = leadRepository.count();

        long newLeads =
                leadRepository.countByStatus(LeadStatus.NEW);

        long contactedLeads =
                leadRepository.countByStatus(LeadStatus.CONTACTED);

        long qualifiedLeads =
                leadRepository.countByStatus(LeadStatus.QUALIFIED);

        long followUpLeads =
                leadRepository.countByStatus(LeadStatus.FOLLOW_UP);

        long proposalLeads =
                leadRepository.countByStatus(LeadStatus.PROPOSAL);

        long wonLeads =
                leadRepository.countByStatus(LeadStatus.WON);

        long lostLeads =
                leadRepository.countByStatus(LeadStatus.LOST);

        long assignedLeads =
                leadRepository.countByAssignedToIsNotNull();

        long unassignedLeads =
                leadRepository.countByAssignedToIsNull();

        List<User> allUsers = userRepository.findAll();

        List<SalesUserLeadCountDTO> userPerformance =
                new ArrayList<>();

        for (User user : allUsers) {

            long leadCount =
                    leadRepository.countByAssignedTo_Id(user.getId());

            long newLeadCount =
                    leadRepository.countAssignedLeadsByStatus(
                            user.getId(),
                            LeadStatus.NEW
                    );

            String fullName = getFullName(user);

            SalesUserLeadCountDTO dto =
                    new SalesUserLeadCountDTO(
                            user.getId(),
                            fullName,
                            user.getRole().name(),
                            user.getStatus(),
                            leadCount
                    );

            dto.setNewLeadCount(newLeadCount);

            userPerformance.add(dto);
        }

        long totalSalesUsers =
                userRepository.countByRole(UserRole.SALES);

        return new DashboardResponseDTO(
                totalLeads,
                newLeads,
                contactedLeads,
                qualifiedLeads,
                followUpLeads,
                proposalLeads,
                wonLeads,
                lostLeads,
                assignedLeads,
                unassignedLeads,
                totalSalesUsers,
                userPerformance
        );
    }

    // =====================================================
    // MANAGER DASHBOARD
    // =====================================================

    @Override
    public ManagerDashboardResponseDTO getManagerDashboard(
            Long managerId) {

        User manager = userRepository.findById(managerId)
                .orElseThrow(() ->
                        new RuntimeException("Manager not found"));

        if (manager.getRole() != UserRole.MANAGER) {
            throw new RuntimeException(
                    "Only MANAGER can access this dashboard");
        }

        // -------------------------------------------------
        // 1. MANAGER'S COMPLETE HIERARCHY
        // -------------------------------------------------

        Set<Long> visibleUserIds = new HashSet<>();

        // Manager's own enquiries
        visibleUserIds.add(managerId);

        List<User> directReports =
                userRepository.findByReportsTo_Id(managerId);

        List<User> teamLeaders = new ArrayList<>();
        List<User> salesUsers = new ArrayList<>();

        // Direct Team Leaders and Direct Sales Users
        for (User user : directReports) {

            if (user.getRole() == UserRole.TEAM_LEAD) {

                teamLeaders.add(user);
                visibleUserIds.add(user.getId());

            } else if (user.getRole() == UserRole.SALES) {

                salesUsers.add(user);
                visibleUserIds.add(user.getId());
            }
        }

        // Sales Users under Manager's direct Team Leaders
        for (User teamLeader : teamLeaders) {

            List<User> teamLeaderReports =
                    userRepository.findByReportsTo_Id(
                            teamLeader.getId());

            for (User user : teamLeaderReports) {

                if (user.getRole() == UserRole.SALES) {

                    salesUsers.add(user);
                    visibleUserIds.add(user.getId());
                }
            }
        }

        List<Long> visibleIds =
                new ArrayList<>(visibleUserIds);

        // -------------------------------------------------
        // 2. TOTAL ENQUIRY COUNTS
        // -------------------------------------------------

        long totalLeads =
                leadRepository.countByAssignedTo_IdIn(visibleIds);

        long newLeads =
                countByStatus(visibleIds, LeadStatus.NEW);

        long contactedLeads =
                countByStatus(visibleIds, LeadStatus.CONTACTED);

        long qualifiedLeads =
                countByStatus(visibleIds, LeadStatus.QUALIFIED);

        long followUpLeads =
                countByStatus(visibleIds, LeadStatus.FOLLOW_UP);

        long proposalLeads =
                countByStatus(visibleIds, LeadStatus.PROPOSAL);

        long wonLeads =
                countByStatus(visibleIds, LeadStatus.WON);

        long lostLeads =
                countByStatus(visibleIds, LeadStatus.LOST);

        double conversionRate = totalLeads == 0
                ? 0.0
                : (wonLeads * 100.0) / totalLeads;

        // -------------------------------------------------
        // 3. TEAM MEMBER PERFORMANCE
        // -------------------------------------------------

        List<ManagerTeamMemberDTO> teamMembers =
                new ArrayList<>();

        // Team Leaders
        for (User teamLeader : teamLeaders) {

            teamMembers.add(
                    buildTeamMemberDTO(teamLeader)
            );
        }

        // Direct and Team Leader's Sales Users
        for (User salesUser : salesUsers) {

            teamMembers.add(
                    buildTeamMemberDTO(salesUser)
            );
        }

        // -------------------------------------------------
        // 4. RESPONSE
        // -------------------------------------------------

        ManagerDashboardResponseDTO response =
                new ManagerDashboardResponseDTO();

        response.setTotalLeads(totalLeads);
        response.setNewLeads(newLeads);
        response.setContactedLeads(contactedLeads);
        response.setQualifiedLeads(qualifiedLeads);
        response.setFollowUpLeads(followUpLeads);
        response.setProposalLeads(proposalLeads);
        response.setWonLeads(wonLeads);
        response.setLostLeads(lostLeads);

        response.setTotalTeamLeaders(teamLeaders.size());
        response.setTotalSalesUsers(salesUsers.size());

        response.setConversionRate(
                Math.round(conversionRate * 100.0) / 100.0
        );

        response.setTeamMembers(teamMembers);

        return response;
    }

    // =====================================================
    // MANAGER TEAM MEMBER DTO BUILDER
    // =====================================================

    private ManagerTeamMemberDTO buildTeamMemberDTO(User user) {

        long total =
                leadRepository.countByAssignedTo_Id(user.getId());

        long newCount =
                leadRepository.countByAssignedTo_IdAndStatus(
                        user.getId(),
                        LeadStatus.NEW
                );

        long wonCount =
                leadRepository.countByAssignedTo_IdAndStatus(
                        user.getId(),
                        LeadStatus.WON
                );

        double conversionRate = total == 0
                ? 0.0
                : (wonCount * 100.0) / total;

        ManagerTeamMemberDTO dto =
                new ManagerTeamMemberDTO();

        dto.setUserId(user.getId());
        dto.setName(getFullName(user));
        dto.setRole(user.getRole().name());
        dto.setStatus(user.getStatus());

        if (user.getReportsTo() != null) {

            dto.setReportsToUserId(
                    user.getReportsTo().getId());

            dto.setReportsToName(
                    getFullName(user.getReportsTo()));
        }

        dto.setLeadCount(total);
        dto.setNewLeadCount(newCount);
        dto.setWonLeadCount(wonCount);

        dto.setConversionRate(
                Math.round(conversionRate * 100.0) / 100.0
        );

        return dto;
    }

    // =====================================================
    // COMMON STATUS COUNT
    // =====================================================

    private long countByStatus(
            List<Long> userIds,
            LeadStatus status) {

        return leadRepository.countByAssignedTo_IdInAndStatus(
                userIds,
                status
        );
    }

    // =====================================================
    // COMMON FULL NAME
    // =====================================================

    private String getFullName(User user) {

        return (
                user.getFirstName() + " " +
                (user.getLastName() != null
                        ? user.getLastName()
                        : "")
        ).trim();
    }

    // =====================================================
    // SALES USER DASHBOARD
    // =====================================================

    @Override
    public DashboardResponseDTO getSalesDashboard(Long userId) {

        long totalLeads =
                leadRepository.countByAssignedTo_Id(userId);

        long newLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.NEW);

        long contactedLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.CONTACTED);

        long qualifiedLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.QUALIFIED);

        long followUpLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.FOLLOW_UP);

        long proposalLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.PROPOSAL);

        long wonLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.WON);

        long lostLeads =
                leadRepository.countByAssignedTo_IdAndStatus(
                        userId, LeadStatus.LOST);

        long assignedLeads = totalLeads;
        long unassignedLeads = 0;
        long totalSalesUsers = 0;

        List<SalesUserLeadCountDTO> userPerformance =
                new ArrayList<>();

        return new DashboardResponseDTO(
                totalLeads,
                newLeads,
                contactedLeads,
                qualifiedLeads,
                followUpLeads,
                proposalLeads,
                wonLeads,
                lostLeads,
                assignedLeads,
                unassignedLeads,
                totalSalesUsers,
                userPerformance
        );
    }
}
