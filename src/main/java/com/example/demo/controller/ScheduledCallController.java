
package com.example.demo.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.example.demo.entity.Lead;
import com.example.demo.entity.ScheduledCall;
import com.example.demo.entity.User;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.ScheduledCallRepository;
import com.example.demo.service.ScheduledCallReminderService;

@RestController
@RequestMapping("/api/scheduled-calls")
@CrossOrigin
public class ScheduledCallController {
    private final ScheduledCallReminderService reminderService;
    private final ScheduledCallRepository scheduledCallRepository;
    private final LeadRepository leadRepository;

    public ScheduledCallController(
            ScheduledCallRepository scheduledCallRepository,
            LeadRepository leadRepository,
            ScheduledCallReminderService reminderService) {

        this.scheduledCallRepository = scheduledCallRepository;
        this.leadRepository = leadRepository;
        this.reminderService = reminderService;
    }
    // =========================================
    // LOGGED-IN USER
    // =========================================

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

    // =========================================
    // CREATE SCHEDULED CALL
    // POST /api/scheduled-calls
    // =========================================

    @PostMapping
    public ResponseEntity<?> createScheduledCall(
            @RequestBody ScheduledCallRequest request) {

        try {
            User loggedInUser = getLoggedInUser();

            if (request.getLeadId() == null
                    || request.getScheduledAt() == null
                    || request.getReminderAt() == null) {
                return ResponseEntity.badRequest()
                        .body("Lead, schedule date/time and reminder time are required");
            }

            if (request.getScheduledAt().isBefore(LocalDateTime.now())) {
                return ResponseEntity.badRequest()
                        .body("Scheduled time cannot be in the past");
            }

            if (request.getReminderAt().isAfter(request.getScheduledAt())) {
                return ResponseEntity.badRequest()
                        .body("Reminder time cannot be after scheduled time");
            }

            Lead lead = leadRepository.findById(request.getLeadId())
                    .orElse(null);

            if (lead == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Lead not found");
            }

            ScheduledCall call = new ScheduledCall();

            call.setLead(lead);
            call.setScheduledBy(loggedInUser);
            call.setScheduledAt(request.getScheduledAt());
            call.setReminderAt(request.getReminderAt());
            call.setNotes(request.getNotes());
            call.setStatus("PENDING");
            call.setReminderSent(false);

            ScheduledCall saved =
                    scheduledCallRepository.save(call);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(toResponse(saved));

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(e.getMessage());
        }
    }
 // =========================================
 // GET MY DUE REMINDERS
 // GET /api/scheduled-calls/my-reminders/due
 // =========================================

 @GetMapping("/my-reminders/due")
 public ResponseEntity<?> getMyDueReminders() {

     try {
         User loggedInUser = getLoggedInUser();

         List<ScheduledCall> calls =
                 reminderService.getDueReminders(loggedInUser.getId());

         return ResponseEntity.ok(
                 calls.stream()
                         .map(this::toResponse)
                         .toList()
         );

     } catch (RuntimeException e) {
         return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                 .body(e.getMessage());
     }
 }


 // =========================================
 // MARK REMINDER AS SENT
 // PUT /api/scheduled-calls/{id}/reminder-sent
 // =========================================

 @PutMapping("/{id}/reminder-sent")
 public ResponseEntity<?> markReminderSent(@PathVariable Long id) {

     try {
         User loggedInUser = getLoggedInUser();

         ScheduledCall call =
                 reminderService.markReminderSent(
                         id,
                         loggedInUser.getId()
                 );

         return ResponseEntity.ok(toResponse(call));

     } catch (RuntimeException e) {
         return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                 .body(e.getMessage());
     }
 }

    // =========================================
    // GET CALLS FOR A LEAD
    // GET /api/scheduled-calls/lead/{leadId}
    // =========================================

    @GetMapping("/lead/{leadId}")
    public ResponseEntity<?> getCallsByLead(
            @PathVariable Long leadId) {

        try {
            getLoggedInUser();

            if (!leadRepository.existsById(leadId)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Lead not found");
            }

            List<ScheduledCall> calls =
                    scheduledCallRepository
                    .findByLead_IdOrderByScheduledAtDesc(leadId);

            return ResponseEntity.ok(
                    calls.stream()
                            .map(this::toResponse)
                            .toList()
            );

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(e.getMessage());
        }
    }

    // =========================================
    // UPDATE SCHEDULED CALL
    // PUT /api/scheduled-calls/{id}
    // =========================================

    @PutMapping("/{id}")
    public ResponseEntity<?> updateScheduledCall(
            @PathVariable Long id,
            @RequestBody ScheduledCallRequest request) {

        try {
            User loggedInUser = getLoggedInUser();

            ScheduledCall call = scheduledCallRepository
                    .findById(id)
                    .orElse(null);

            if (call == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Scheduled call not found");
            }

            if (!call.getScheduledBy().getId()
                    .equals(loggedInUser.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Only the scheduler can update this call");
            }

            if (!"PENDING".equals(call.getStatus())) {
                return ResponseEntity.badRequest()
                        .body("Only pending calls can be updated");
            }

            if (request.getScheduledAt() == null
                    || request.getReminderAt() == null) {
                return ResponseEntity.badRequest()
                        .body("Schedule date/time and reminder time are required");
            }

            if (request.getScheduledAt().isBefore(LocalDateTime.now())
                    || request.getReminderAt().isAfter(request.getScheduledAt())) {
                return ResponseEntity.badRequest()
                        .body("Invalid schedule or reminder time");
            }

            call.setScheduledAt(request.getScheduledAt());
            call.setReminderAt(request.getReminderAt());
            call.setNotes(request.getNotes());
            call.setReminderSent(false);

            ScheduledCall updated =
                    scheduledCallRepository.save(call);

            return ResponseEntity.ok(toResponse(updated));

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(e.getMessage());
        }
    }

    // =========================================
    // CANCEL SCHEDULED CALL
    // DELETE /api/scheduled-calls/{id}
    // =========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<?> cancelScheduledCall(
            @PathVariable Long id) {

        try {
            User loggedInUser = getLoggedInUser();

            ScheduledCall call = scheduledCallRepository
                    .findById(id)
                    .orElse(null);

            if (call == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Scheduled call not found");
            }

            if (!call.getScheduledBy().getId()
                    .equals(loggedInUser.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Only the scheduler can cancel this call");
            }

            if (!"PENDING".equals(call.getStatus())) {
                return ResponseEntity.badRequest()
                        .body("Only pending calls can be cancelled");
            }

            call.setStatus("CANCELLED");
            scheduledCallRepository.save(call);

            return ResponseEntity.ok("Scheduled call cancelled");

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(e.getMessage());
        }
    }

    // =========================================
    // COMPLETE SCHEDULED CALL
    // PUT /api/scheduled-calls/{id}/complete
    // =========================================

    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completeScheduledCall(
            @PathVariable Long id) {

        try {
            User loggedInUser = getLoggedInUser();

            ScheduledCall call = scheduledCallRepository
                    .findById(id)
                    .orElse(null);

            if (call == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Scheduled call not found");
            }

            if (!call.getScheduledBy().getId()
                    .equals(loggedInUser.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Only the scheduler can complete this call");
            }

            if (!"PENDING".equals(call.getStatus())) {
                return ResponseEntity.badRequest()
                        .body("This call is not pending");
            }

            call.setStatus("COMPLETED");
            scheduledCallRepository.save(call);

            return ResponseEntity.ok(toResponse(call));

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(e.getMessage());
        }
    }

    // =========================================
    // RESPONSE MAPPER
    // =========================================

    private ScheduledCallResponse toResponse(ScheduledCall call) {

        ScheduledCallResponse response =
                new ScheduledCallResponse();

        response.setId(call.getId());
        response.setLeadId(call.getLead().getId());
        response.setScheduledById(call.getScheduledBy().getId());
        response.setScheduledAt(call.getScheduledAt());
        response.setReminderAt(call.getReminderAt());
        response.setNotes(call.getNotes());
        response.setStatus(call.getStatus());
        response.setReminderSent(call.isReminderSent());

        return response;
    }

    // =========================================
    // REQUEST DTO
    // =========================================

    public static class ScheduledCallRequest {

        private Long leadId;
        private LocalDateTime scheduledAt;
        private LocalDateTime reminderAt;
        private String notes;

        public Long getLeadId() {
            return leadId;
        }

        public void setLeadId(Long leadId) {
            this.leadId = leadId;
        }

        public LocalDateTime getScheduledAt() {
            return scheduledAt;
        }

        public void setScheduledAt(LocalDateTime scheduledAt) {
            this.scheduledAt = scheduledAt;
        }

        public LocalDateTime getReminderAt() {
            return reminderAt;
        }

        public void setReminderAt(LocalDateTime reminderAt) {
            this.reminderAt = reminderAt;
        }

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }
    }

    // =========================================
    // RESPONSE DTO
    // =========================================

    public static class ScheduledCallResponse {

        private Long id;
        private Long leadId;
        private Long scheduledById;
        private LocalDateTime scheduledAt;
        private LocalDateTime reminderAt;
        private String notes;
        private String status;
        private boolean reminderSent;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Long getLeadId() {
            return leadId;
        }

        public void setLeadId(Long leadId) {
            this.leadId = leadId;
        }

        public Long getScheduledById() {
            return scheduledById;
        }

        public void setScheduledById(Long scheduledById) {
            this.scheduledById = scheduledById;
        }

        public LocalDateTime getScheduledAt() {
            return scheduledAt;
        }

        public void setScheduledAt(LocalDateTime scheduledAt) {
            this.scheduledAt = scheduledAt;
        }

        public LocalDateTime getReminderAt() {
            return reminderAt;
        }

        public void setReminderAt(LocalDateTime reminderAt) {
            this.reminderAt = reminderAt;
        }

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public boolean isReminderSent() {
            return reminderSent;
        }

        public void setReminderSent(boolean reminderSent) {
            this.reminderSent = reminderSent;
        }
    }
}
