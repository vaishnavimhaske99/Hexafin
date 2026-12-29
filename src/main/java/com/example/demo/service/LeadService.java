
package com.example.demo.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.demo.dto.LeadDateSummaryDTO;
import com.example.demo.dto.LeadFilterDTO;
import com.example.demo.dto.LeadRequestDTO;
import com.example.demo.dto.LeadResponseDTO;
import com.example.demo.entity.LeadImportStatus;
import com.example.demo.entity.LeadStatus;

public interface LeadService {

    // =========================================
    // CREATE LEAD
    // =========================================

    LeadResponseDTO createLead(LeadRequestDTO request);
    LeadResponseDTO updateCallOutcome(
            Long leadId,
            LeadStatus callOutcome
    );
    

    // =========================================
    // ALL LEADS
    // =========================================

    List<LeadResponseDTO> getAllLeads();

    Page<LeadResponseDTO> getAllLeads(Pageable pageable);

    Page<LeadResponseDTO> getFilteredLeads(
            LeadFilterDTO filter,
            Pageable pageable
    );

    // =========================================
    // DAILY / MONTHLY / YEARLY SUMMARY
    // =========================================

    List<LeadDateSummaryDTO> getLeadDateSummary(
            LeadFilterDTO filter,
            String groupBy
    );


    // =========================================
    // LEAD DETAILS
    // =========================================

    LeadResponseDTO getLeadById(Long id);


    // =========================================
    // ASSIGNED LEADS
    // =========================================

    List<LeadResponseDTO> getLeadsByAssignedTo(Long userId);

    Page<LeadResponseDTO> getLeadsByAssignedTo(
            Long userId,
            Pageable pageable
    );


    // =========================================
    // UPDATE / DELETE
    // =========================================

    LeadResponseDTO updateLead(Long id, LeadRequestDTO request);

    void deleteLead(Long id);


    // =========================================
    // ASSIGNMENT
    // =========================================

    LeadResponseDTO assignLead(Long leadId, Long assignedToId);
       LeadResponseDTO unassignLead(Long leadId);
    // =========================================
    // MY LEADS
    // =========================================

    List<LeadResponseDTO> getMyLeads(Long userId);

    Page<LeadResponseDTO> getMyLeads(
            Long userId,
            Pageable pageable
    );


    // =========================================
    // SALES USER LEADS
    // =========================================

    List<LeadResponseDTO> getLeadsBySalesUser(Long userId);

    Page<LeadResponseDTO> getLeadsBySalesUser(
            Long userId,
            Pageable pageable
    );


    // =========================================
    // TEAM LEADS
    // =========================================

    List<LeadResponseDTO> getTeamLeads(Long supervisorId);

    Page<LeadResponseDTO> getTeamLeads(
            Long supervisorId,
            Pageable pageable
    );


    // =========================================
    // RAW ENQUIRIES
    // =========================================

    List<LeadResponseDTO> getRawLeads();

    Page<LeadResponseDTO> getRawLeads(Pageable pageable);
    

    // =========================================
    // RAW ENQUIRIES BY IMPORT STATUS
    // =========================================

    List<LeadResponseDTO> getRawLeadsByImportStatus(
            LeadImportStatus importStatus
    );

    Page<LeadResponseDTO> getRawLeadsByImportStatus(
            LeadImportStatus importStatus,
            Pageable pageable
    );
    Page<LeadResponseDTO> getMyEnquiriesByCallStatus(
    	    String callStatus,
    	    Pageable pageable
    	);

	// =========================================
	// RAW ENQUIRY COUNT
    // =========================================

    long countRawLeads();

}
