
package com.example.demo.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.FollowUpRequestDTO;
import com.example.demo.dto.FollowUpResponsedto;
import com.example.demo.entity.User;
import com.example.demo.service.FollowUpService;

@RestController
@RequestMapping("/api/follow-ups")
@CrossOrigin
public class FollowUpController {

    private final FollowUpService followUpService;

    public FollowUpController(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof User)) {
            throw new RuntimeException("Unauthorized");
        }

        return (User) authentication.getPrincipal();
    }

    // CREATE FOLLOW-UP
    // POST /api/follow-ups

    @PostMapping
    public ResponseEntity<?> createFollowUp(
            @RequestBody FollowUpRequestDTO request) {

        try {
            User loggedInUser = getLoggedInUser();

            if (request.getLeadId() == null
                    || request.getType() == null
                    || request.getScheduledAt() == null) {

                return ResponseEntity.badRequest()
                        .body("Lead, follow-up type and schedule date/time are required");
            }

            if (request.getScheduledAt().isBefore(LocalDateTime.now())) {
                return ResponseEntity.badRequest()
                        .body("Follow-up date/time cannot be in the past");
            }

            if (request.getReminderAt() != null
                    && request.getReminderAt().isAfter(request.getScheduledAt())) {

                return ResponseEntity.badRequest()
                        .body("Reminder cannot be after scheduled time");
            }

            FollowUpResponsedto response =
                    followUpService.createFollowUp(
                            request,
                            loggedInUser.getId()
                    );

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // GET FOLLOW-UPS BY ENQUIRY
    // GET /api/follow-ups/lead/{leadId}
 // GET MY ASSIGNED FOLLOW-UPS
 // GET /api/follow-ups/my

    @GetMapping("/my")
    public ResponseEntity<?> getMyFollowUps() {
        try {
            User loggedInUser = getLoggedInUser();
            List<FollowUpResponsedto> followUps =
                    followUpService.getMyFollowUps(loggedInUser.getId());
            return ResponseEntity.ok(followUps);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
 
    @GetMapping("/lead/{leadId}")
    public ResponseEntity<?> getFollowUpsByLead(
            @PathVariable Long leadId) {

        try {
            getLoggedInUser();

            List<FollowUpResponsedto> followUps =
                    followUpService.getFollowUpsByLead(leadId);

            return ResponseEntity.ok(followUps);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
