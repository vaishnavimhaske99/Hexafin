
package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.FollowUpRequestDTO;
import com.example.demo.dto.FollowUpResponsedto;
import com.example.demo.entity.FollowUp;
import com.example.demo.entity.Lead;
import com.example.demo.entity.User;
import com.example.demo.repository.FollowUpRepository;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.UserRepository;

@Service
public class FollowUpService {

    private final FollowUpRepository followUpRepository;
    private final LeadRepository leadRepository;
    private final UserRepository userRepository;

    public FollowUpService(
            FollowUpRepository followUpRepository,
            LeadRepository leadRepository,
            UserRepository userRepository) {

        this.followUpRepository = followUpRepository;
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public FollowUpResponsedto createFollowUp(
            FollowUpRequestDTO request,
            Long currentUserId) {

        Lead lead = leadRepository.findById(request.getLeadId())
                .orElseThrow(() -> new RuntimeException("Enquiry not found"));

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        FollowUp followUp = new FollowUp();

        followUp.setLead(lead);
        followUp.setCreatedBy(currentUser);

        if (request.getAssignedToId() != null) {
            User assignedUser = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new RuntimeException("Assigned user not found"));

            followUp.setAssignedTo(assignedUser);
        } else {
            followUp.setAssignedTo(currentUser);
        }

        followUp.setType(request.getType());
        followUp.setScheduledAt(request.getScheduledAt());
        followUp.setReminderAt(request.getReminderAt());
        followUp.setPurpose(request.getPurpose());
        followUp.setNotes(request.getNotes());
        followUp.setStatus("PENDING");

        FollowUp saved = followUpRepository.save(followUp);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FollowUpResponsedto> getMyFollowUps(Long userId) {

        return followUpRepository
                .findByAssignedTo_IdOrderByScheduledAtAsc(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<FollowUpResponsedto> getFollowUpsByLead(Long leadId) {

        return followUpRepository
                .findByLead_IdOrderByScheduledAtDesc(leadId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private FollowUpResponsedto toResponse(FollowUp followUp) {

        FollowUpResponsedto response = new FollowUpResponsedto();

        response.setId(followUp.getId());

        response.setLeadId(followUp.getLead().getId());

        String firstName = followUp.getLead().getFirstName() == null
                ? "" : followUp.getLead().getFirstName();

        String lastName = followUp.getLead().getLastName() == null
                ? "" : followUp.getLead().getLastName();

        String leadName = (firstName + " " + lastName).trim();

        if (leadName.isEmpty()) {
            leadName = followUp.getLead().getCompanyName();
        }

        response.setLeadName(leadName);

        response.setCreatedById(followUp.getCreatedBy().getId());
        response.setCreatedByName(getUserName(followUp.getCreatedBy()));

        if (followUp.getAssignedTo() != null) {
            response.setAssignedToId(followUp.getAssignedTo().getId());
            response.setAssignedToName(getUserName(followUp.getAssignedTo()));
        }

        response.setType(followUp.getType());
        response.setScheduledAt(followUp.getScheduledAt());
        response.setReminderAt(followUp.getReminderAt());
        response.setPurpose(followUp.getPurpose());
        response.setNotes(followUp.getNotes());
        response.setStatus(followUp.getStatus());
        response.setReminderSent(followUp.isReminderSent());
        response.setCompletedAt(followUp.getCompletedAt());
        response.setCreatedAt(followUp.getCreatedAt());

        return response;
    }
    private String getUserName(User user) {

        String firstName = user.getFirstName() == null ? "" : user.getFirstName();
        String lastName = user.getLastName() == null ? "" : user.getLastName();

        return (firstName + " " + lastName).trim();
    }
}
