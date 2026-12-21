
package com.example.demo.service;

import java.util.HashSet;
import java.util.Set;

import com.example.demo.dto.TeamLeadDashboardSummaryDTO;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.dto.DashboardResponseDTO;
import com.example.demo.dto.SalesUserLeadCountDTO;
import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.UserRepository;

@Service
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
             .orElseThrow(() -> new RuntimeException(
                     "Team Leader not found"
             ));

     if (teamLeader.getRole() != UserRole.TEAM_LEAD) {
         throw new RuntimeException(
                 "Only TEAM_LEAD can access this dashboard"
         );
     }

     // Own User ID
     Set<Long> allVisibleIds = new HashSet<>();
     allVisibleIds.add(userId);

     // Direct SALES team IDs
     Set<Long> salesTeamIds = new HashSet<>();

     List<User> allUsers = userRepository.findAll();

     for (User user : allUsers) {

         if (user.getRole() == UserRole.SALES
                 && user.getReportsTo() != null
                 && userId.equals(user.getReportsTo().getId())) {

             salesTeamIds.add(user.getId());
             allVisibleIds.add(user.getId());
         }
     }

     // Convert to List for repository queries
     List<Long> visibleIds = new ArrayList<>(allVisibleIds);
     List<Long> teamIds = new ArrayList<>(salesTeamIds);

     // =================================================
     // TOTAL COUNTS
     // =================================================

     long totalEnquiries =
             leadRepository.countByAssignedTo_IdIn(visibleIds);

     long myEnquiries =
             leadRepository.countByAssignedTo_Id(userId);

     long teamAssignedEnquiries = teamIds.isEmpty()
             ? 0
             : leadRepository.countByAssignedTo_IdIn(teamIds);

     // =================================================
     // STATUS COUNTS
     // =================================================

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

        long newLeads = leadRepository.countByStatus(LeadStatus.NEW);
        long contactedLeads = leadRepository.countByStatus(LeadStatus.CONTACTED);
        long qualifiedLeads = leadRepository.countByStatus(LeadStatus.QUALIFIED);
        long followUpLeads = leadRepository.countByStatus(LeadStatus.FOLLOW_UP);
        long proposalLeads = leadRepository.countByStatus(LeadStatus.PROPOSAL);
        long wonLeads = leadRepository.countByStatus(LeadStatus.WON);
        long lostLeads = leadRepository.countByStatus(LeadStatus.LOST);

        long assignedLeads = leadRepository.countByAssignedToIsNotNull();
        long unassignedLeads = leadRepository.countByAssignedToIsNull();

        // =================================================
        // GET ALL USERS - ALL ROLES
        // =================================================

        List<User> allUsers = userRepository.findAll();

        List<SalesUserLeadCountDTO> userPerformance = new ArrayList<>();

        for (User user : allUsers) {

            long leadCount =
                    leadRepository.countByAssignedTo_Id(user.getId());

            String fullName =
                    (user.getFirstName() + " " +
                     (user.getLastName() != null ? user.getLastName() : "")).trim();

            SalesUserLeadCountDTO dto =
                    new SalesUserLeadCountDTO(
                            user.getId(),
                            fullName,
                            user.getRole().name(),
                            user.getStatus(),
                            leadCount
                    );

            userPerformance.add(dto);
        }

        // Keep actual SALES user count
        long totalSalesUsers = userRepository.countByRole(UserRole.SALES);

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
    // SALES USER DASHBOARD
    // =====================================================

    @Override
    public DashboardResponseDTO getSalesDashboard(Long userId) {

        long totalLeads = leadRepository.countByAssignedTo_Id(userId);

        long newLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.NEW);
        long contactedLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.CONTACTED);
        long qualifiedLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.QUALIFIED);
        long followUpLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.FOLLOW_UP);
        long proposalLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.PROPOSAL);
        long wonLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.WON);
        long lostLeads = leadRepository.countByAssignedTo_IdAndStatus(userId, LeadStatus.LOST);

        long assignedLeads = totalLeads;
        long unassignedLeads = 0;
        long totalSalesUsers = 0;

        List<SalesUserLeadCountDTO> userPerformance = new ArrayList<>();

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
