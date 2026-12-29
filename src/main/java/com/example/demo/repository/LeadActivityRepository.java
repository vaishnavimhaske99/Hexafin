package com.example.demo.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.LeadActivity;

public interface LeadActivityRepository
        extends JpaRepository<LeadActivity, Long> {

    @Query("SELECT l FROM LeadActivity l WHERE l.lead.id = :leadId ORDER BY l.activityDateTime desc")
	List<LeadActivity> findByLeadIdOrderByActivityDateTimeDesc(
            Long leadId
    );

    @Modifying
    @Query("DELETE FROM LeadActivity a WHERE a.lead.id = :leadId")
    int deleteByLeadId(@Param("leadId") Long leadId);

    List<LeadActivity> findByCreatedBy_IdOrderByActivityDateTimeDesc(
            Long userId
    );

    // Today's activities of all users
    List<LeadActivity> findByActivityDateTimeBetweenOrderByActivityDateTimeDesc(
            LocalDateTime start,
            LocalDateTime end
    );

    // Latest CALL activity for selected lead IDs
    @Query("""
        SELECT a
        FROM LeadActivity a
        WHERE a.lead.id IN :leadIds
          AND a.type = com.example.demo.entity.ActivityType.CALL
          AND NOT EXISTS (
              SELECT a2.id
              FROM LeadActivity a2
              WHERE a2.lead.id = a.lead.id
                AND a2.type = com.example.demo.entity.ActivityType.CALL
                AND (
                    a2.activityDateTime > a.activityDateTime
                    OR (
                        a2.activityDateTime = a.activityDateTime
                        AND a2.id > a.id
                    )
                )
          )
        """)
    List<LeadActivity> findLatestCallActivitiesByLeadIds(
            @Param("leadIds") List<Long> leadIds
    );
    
 // Leads on which at least one CALL activity is done
    @Query("""
        SELECT DISTINCT a.lead.id
        FROM LeadActivity a
        WHERE a.type = com.example.demo.entity.ActivityType.CALL
    """)
    List<Long> findLeadIdsWithCallDone();


    // Leads on which no CALL activity is done
    @Query("""
        SELECT l.id
        FROM Lead l
        WHERE NOT EXISTS (
            SELECT a.id
            FROM LeadActivity a
            WHERE a.lead.id = l.id
              AND a.type = com.example.demo.entity.ActivityType.CALL
        )
    """)
    List<Long> findLeadIdsWithCallNotDone();
}