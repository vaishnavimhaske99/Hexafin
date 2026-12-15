package com.example.demo.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.ScheduledCall;

public interface ScheduledCallRepository
        extends JpaRepository<ScheduledCall, Long> {

    // Lead Profile मधील सर्व scheduled calls
    List<ScheduledCall> findByLead_IdOrderByScheduledAtDesc(
            Long leadId
    );
    long deleteByLead_Id(Long leadId);

    // एका user ने schedule केलेले calls
    List<ScheduledCall> findByScheduledBy_IdOrderByScheduledAtDesc(
            Long userId
    );

    // Reminder साठी due झालेले calls
    List<ScheduledCall>
    findByScheduledBy_IdAndStatusAndReminderAtLessThanEqualAndReminderSentFalseOrderByReminderAtAsc(
            Long userId,
            String status,
            LocalDateTime now
    );
}