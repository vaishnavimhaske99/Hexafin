
package com.example.demo.service;

import java.util.*;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.EmailCampaignRequestDTO;
import com.example.demo.dto.EmailCampaignResponseDTO;
import com.example.demo.entity.Lead;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.UserRepository;

@Service
public class EmailCampaignService {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final EmailSendingService emailSendingService;

    public EmailCampaignService(
            LeadRepository leadRepository,
            UserRepository userRepository,
            EmailSendingService emailSendingService) {

        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.emailSendingService = emailSendingService;
    }

    @Transactional
    public EmailCampaignResponseDTO sendCampaign(
            User sender,
            EmailCampaignRequestDTO request) {

        List<Long> ids = request.getLeadIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (ids.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select valid leads"
            );
        }

        if (ids.size() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum 500 leads allowed"
            );
        }

        List<Lead> leads =
                leadRepository.findAllByIdInWithAssignedUser(ids);

        if (leads.size() != ids.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more selected leads were not found"
            );
        }

        Set<Long> visibleUserIds = getVisibleUserIds(sender);

        for (Lead lead : leads) {
            if (sender.getRole() != UserRole.ADMIN) {
                if (lead.getAssignedTo() == null
                        || !visibleUserIds.contains(
                                lead.getAssignedTo().getId())) {

                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "You are not authorized to email one or more selected leads"
                    );
                }
            }

            if (lead.getEmail() == null
                    || lead.getEmail().trim().isEmpty()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A selected lead does not have an email address"
                );
            }
        }

        int sent = 0;
        int failed = 0;

        for (Lead lead : leads) {
            try {
                String fullName = (
                        nullSafe(lead.getFirstName()) + " " +
                        nullSafe(lead.getLastName())
                ).trim();

                String personalizedSubject = replaceVariables(
                        request.getSubject(), lead, sender, fullName
                );

                String personalizedBody = replaceVariables(
                        request.getBody(), lead, sender, fullName
                );

                emailSendingService.sendEmail(
                        sender,
                        lead.getEmail().trim(),
                        personalizedSubject,
                        personalizedBody
                );

                sent++;

            } catch (Exception e) {
                failed++;
            }
        }

        return new EmailCampaignResponseDTO(
                leads.size(),
                sent,
                failed,
                "Campaign processing completed"
        );
    }

    private Set<Long> getVisibleUserIds(User sender) {

        Set<Long> visibleIds = new HashSet<>();
        visibleIds.add(sender.getId());

        if (sender.getRole() == UserRole.SALES) {
            return visibleIds;
        }

        if (sender.getRole() != UserRole.ADMIN
                && sender.getRole() != UserRole.MANAGER
                && sender.getRole() != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to send campaigns"
            );
        }

        List<User> allUsers = userRepository.findAll();

        boolean changed;
        do {
            changed = false;

            for (User candidate : allUsers) {
                if (candidate.getReportsTo() != null
                        && visibleIds.contains(
                                candidate.getReportsTo().getId())) {

                    if (visibleIds.add(candidate.getId())) {
                        changed = true;
                    }
                }
            }
        } while (changed);

        return visibleIds;
    }

    private String replaceVariables(
            String text,
            Lead lead,
            User sender,
            String fullName) {

        return text
                .replace("{{firstName}}", nullSafe(lead.getFirstName()))
                .replace("{{lastName}}", nullSafe(lead.getLastName()))
                .replace("{{fullName}}", fullName)
                .replace("{{companyName}}", nullSafe(lead.getCompanyName()))
                .replace("{{email}}", nullSafe(lead.getEmail()))
                .replace(
                        "{{senderName}}",
                        (nullSafe(sender.getFirstName()) + " " +
                         nullSafe(sender.getLastName())).trim()
                );
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
