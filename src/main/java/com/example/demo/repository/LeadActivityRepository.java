
package com.example.demo.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.LeadActivity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface LeadActivityRepository
        extends JpaRepository<LeadActivity, Long> {

    List<LeadActivity> findByLeadIdOrderByActivityDateTimeDesc(
            Long leadId
    );
    @Modifying
    @Query("DELETE FROM LeadActivity a WHERE a.lead.id = :leadId")
    int deleteByLeadId(@Param("leadId") Long leadId);
    List<LeadActivity> findByCreatedBy_IdOrderByActivityDateTimeDesc(Long userId);

    
    
    // Today's activities of all users
    
    List<LeadActivity> findByActivityDateTimeBetweenOrderByActivityDateTimeDesc(
            LocalDateTime start,
            LocalDateTime end
    );
}
