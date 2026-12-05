
package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.FollowUp;
import com.example.demo.repository.FollowUpRepository;

@Component
public class FollowUpScheduler {

    private final FollowUpRepository followUpRepository;

    public FollowUpScheduler(FollowUpRepository followUpRepository) {
        this.followUpRepository = followUpRepository;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void markOverdueFollowUpsAsMissed() {

        List<FollowUp> overdueFollowUps =
                followUpRepository.findByStatusInAndScheduledAtBefore(
                        Arrays.asList("PENDING", "RESCHEDULED"),
                        LocalDateTime.now()
                );

        for (FollowUp followUp : overdueFollowUps) {
            followUp.setStatus("MISSED");
        }

        if (!overdueFollowUps.isEmpty()) {
            followUpRepository.saveAll(overdueFollowUps);

            System.out.println(
                    "Automatic MISSED Follow-ups Updated: "
                    + overdueFollowUps.size()
            );
        }
    }
}
