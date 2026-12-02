
package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.ScheduledCall;
import com.example.demo.repository.ScheduledCallRepository;

@Service
public class ScheduledCallReminderService {

    private final ScheduledCallRepository scheduledCallRepository;

    public ScheduledCallReminderService(
            ScheduledCallRepository scheduledCallRepository) {
        this.scheduledCallRepository = scheduledCallRepository;
    }

    // =========================================
    // GET DUE REMINDERS FOR LOGGED-IN USER
    // =========================================

    @Transactional(readOnly = true)
    public List<ScheduledCall> getDueReminders(Long userId) {

        return scheduledCallRepository
                .findByScheduledBy_IdAndStatusAndReminderAtLessThanEqualAndReminderSentFalseOrderByReminderAtAsc(
                        userId,
                        "PENDING",
                        LocalDateTime.now()
                );
    }

    // =========================================
    // MARK REMINDER AS SENT
    // =========================================

    @Transactional
    public ScheduledCall markReminderSent(Long callId, Long userId) {

        ScheduledCall call = scheduledCallRepository.findById(callId)
                .orElseThrow(() ->
                        new RuntimeException("Scheduled call not found"));

        if (!call.getScheduledBy().getId().equals(userId)) {
            throw new RuntimeException(
                    "You are not allowed to update this reminder");
        }

        if (!"PENDING".equals(call.getStatus())) {
            throw new RuntimeException(
                    "Only pending calls can have reminders");
        }

        call.setReminderSent(true);

        return scheduledCallRepository.save(call);
    }
}
