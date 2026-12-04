
package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.entity.FollowUp;

@Repository
public interface FollowUpRepository extends JpaRepository<FollowUp, Long> {

    List<FollowUp> findByLead_IdOrderByScheduledAtDesc(Long leadId);

    List<FollowUp> findByAssignedTo_IdOrderByScheduledAtAsc(Long userId);

}
