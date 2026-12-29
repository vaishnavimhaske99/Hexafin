
package com.example.demo.repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.Lead;
import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.LoanProductType;
import com.example.demo.entity.LeadImportStatus;

public interface LeadRepository extends JpaRepository<Lead, Long> {

    // =========================================
    // DUPLICATE CHECKS
    // =========================================

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);
    List<Lead> findByIdIn(Collection<Long> ids);

    // =========================================
    // IMPORT BATCH QUERIES
    // =========================================

    List<Lead> findByImportBatch_Id(Long batchId);

    Page<Lead> findByImportBatch_Id(Long batchId, Pageable pageable);

    long countByImportBatch_Id(Long batchId);


    // =========================================
    // ASSIGNED LEADS
    // =========================================

    List<Lead> findByAssignedTo_Id(Long assignedToId);

    Page<Lead> findByAssignedTo_Id(Long assignedToId, Pageable pageable);

    Page<Lead> findByAssignedTo_IdIn(
            Collection<Long> userIds,
            Pageable pageable
    );

    boolean existsByIdAndAssignedTo_Id(Long id, Long assignedToId);

    boolean existsByIdAndAssignedTo_IdIn(
            Long id,
            Collection<Long> userIds
    );

    Page<Lead> findByAssignedTo_IdInOrAssignedToIsNull(
            Set<Long> userIds,
            Pageable pageable
    );
    // =========================================
    // ASSIGNED / UNASSIGNED PAGINATION
    // =========================================

    Page<Lead> findByAssignedToIsNotNull(Pageable pageable);

    Page<Lead> findByAssignedToIsNull(Pageable pageable);


    // =========================================
    // DASHBOARD COUNTS
    // =========================================

    long countByStatus(LeadStatus status);

    long countByAssignedToIsNotNull();

    long countByAssignedToIsNull();

    long countByAssignedTo_Id(Long userId);

    long countByAssignedTo_IdAndStatus(
            Long userId,
            LeadStatus status
    );

    long countByAssignedTo_IdIn(Collection<Long> userIds);

    long countByAssignedTo_IdInAndStatus(
            Collection<Long> userIds,
            LeadStatus status
    );


    // =========================================
    // RAW ENQUIRY QUERIES
    // =========================================

    List<Lead> findByRawTrue();

    List<Lead> findByRawTrueAndImportStatus(
            LeadImportStatus importStatus
    );

    Page<Lead> findByRawTrue(Pageable pageable);

    Page<Lead> findByRawTrueAndImportStatus(
            LeadImportStatus importStatus,
            Pageable pageable
    );

    long countByRawTrue();

    long countByRawTrueAndImportStatus(
            LeadImportStatus importStatus
    );


    // =========================================
    // FILTERED LEADS
    // =========================================

    @Query("""
        SELECT l FROM Lead l
        WHERE
            (:idFrom IS NULL OR l.id >= :idFrom)
            AND (:idTo IS NULL OR l.id <= :idTo)

            AND (
                :assignmentStatus IS NULL
                OR :assignmentStatus = 'ALL'
                OR (
                    :assignmentStatus = 'ASSIGNED'
                    AND l.assignedTo IS NOT NULL
                )
                OR (
                    :assignmentStatus = 'UNASSIGNED'
                    AND l.assignedTo IS NULL
                )
            )

            AND (
                :assignedToId IS NULL
                OR l.assignedTo.id = :assignedToId
            )

            AND (
                :batchId IS NULL
                OR l.importBatch.id = :batchId
            )

            AND (:status IS NULL OR l.status = :status)

            AND (:product IS NULL OR l.product = :product)

            AND (
                :includeAll = true
                OR l.assignedTo.id IN :visibleUserIds
                OR (
                    :includeUnassigned = true
                    AND l.assignedTo IS NULL
                )
            )

            AND (
                :search IS NULL
                OR LOWER(COALESCE(l.firstName, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(l.lastName, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(l.companyName, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(l.email, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(l.phone, ''))
                    LIKE LOWER(CONCAT('%', :search, '%'))
            )
        """)
    Page<Lead> findFilteredLeads(
            @Param("idFrom") Long idFrom,
            @Param("idTo") Long idTo,
            @Param("assignmentStatus") String assignmentStatus,
            @Param("assignedToId") Long assignedToId,
            @Param("batchId") Long batchId,
            @Param("status") LeadStatus status,
            @Param("product") LoanProductType product,
            @Param("search") String search,
            @Param("visibleUserIds") List<Long> visibleUserIds,
            @Param("includeAll") boolean includeAll,
            @Param("includeUnassigned") boolean includeUnassigned,
            Pageable pageable
    );


    // =========================================
    // DAILY / MONTHLY / YEARLY LEAD SUMMARY
    // =========================================

    @Query(
        value = """
            SELECT
                CASE
                    WHEN :groupBy = 'DAY'
                        THEN DATE_FORMAT(l.created_at, '%Y-%m-%d')
                    WHEN :groupBy = 'MONTH'
                        THEN DATE_FORMAT(l.created_at, '%Y-%m')
                    WHEN :groupBy = 'YEAR'
                        THEN DATE_FORMAT(l.created_at, '%Y')
                END AS groupKey,

                COUNT(*) AS totalCount

            FROM leads l

            WHERE
                (:idFrom IS NULL OR l.id >= :idFrom)
                AND (:idTo IS NULL OR l.id <= :idTo)

                AND (
                    :assignmentStatus = 'ALL'
                    OR (
                        :assignmentStatus = 'ASSIGNED'
                        AND l.assigned_to IS NOT NULL
                    )
                    OR (
                        :assignmentStatus = 'UNASSIGNED'
                        AND l.assigned_to IS NULL
                    )
                )

                AND (
                    :assignedToId IS NULL
                    OR l.assigned_to = :assignedToId
                )

                AND (
                    :batchId IS NULL
                    OR l.import_batch_id = :batchId
                )

                AND (:status IS NULL OR l.status = :status)

                AND (:product IS NULL OR l.product = :product)

                AND (
                    :includeAll = true
                    OR l.assigned_to IN (:visibleUserIds)
                    OR (
                        :includeUnassigned = true
                        AND l.assigned_to IS NULL
                    )
                )

                AND (
                    :search IS NULL
                    OR LOWER(COALESCE(l.first_name, ''))
                        LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(l.last_name, ''))
                        LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(l.company_name, ''))
                        LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(l.email, ''))
                        LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(l.phone, ''))
                        LIKE LOWER(CONCAT('%', :search, '%'))
                )

                AND l.created_at IS NOT NULL

            GROUP BY groupKey
            ORDER BY groupKey DESC
            """,
        nativeQuery = true
    )
    List<Object[]> getLeadDateSummary(
            @Param("groupBy") String groupBy,
            @Param("idFrom") Long idFrom,
            @Param("idTo") Long idTo,
            @Param("assignmentStatus") String assignmentStatus,
            @Param("assignedToId") Long assignedToId,
            @Param("batchId") Long batchId,
            @Param("status") String status,
            @Param("product") String product,
            @Param("search") String search,
            @Param("visibleUserIds") List<Long> visibleUserIds,
            @Param("includeAll") boolean includeAll,
            @Param("includeUnassigned") boolean includeUnassigned
    );

@Query("""
    SELECT l FROM Lead l
    WHERE l.importBatch.id = :batchId
    AND (
        :enquiryId IS NULL
        OR l.id = :enquiryId
    )
    AND (
        :search IS NULL
        OR LOWER(COALESCE(l.firstName, ''))
            LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(COALESCE(l.lastName, ''))
            LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(CONCAT(
            COALESCE(l.firstName, ''),
            ' ',
            COALESCE(l.lastName, '')
        )) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(COALESCE(l.companyName, ''))
            LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(COALESCE(l.email, ''))
            LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(COALESCE(l.phone, ''))
            LIKE LOWER(CONCAT('%', :search, '%'))
    )
    """)
Page<Lead> searchBatchLeads(
        @Param("batchId") Long batchId,
        @Param("enquiryId") Long enquiryId,
        @Param("search") String search,
        Pageable pageable
);

@Query("""
	    SELECT l FROM Lead l
	    LEFT JOIN FETCH l.assignedTo
	    WHERE l.id IN :ids
	    """)
	List<Lead> findAllByIdInWithAssignedUser(
	        @Param("ids") Collection<Long> ids
	);

@Modifying
@Transactional
@Query(value = "DELETE FROM lead_products WHERE lead_id = :leadId",
       nativeQuery = true)
int deleteLeadProducts(@Param("leadId") Long leadId);


@Query(value = """
SELECT id
FROM leads
WHERE import_batch_id = :batchId
  AND id > :lastId
ORDER BY id ASC
LIMIT :batchSize
""", nativeQuery = true)
List<Long> findNextBatchLeadIds(
    @Param("batchId") Long batchId,
    @Param("lastId") Long lastId,
    @Param("batchSize") int batchSize
);

@Query(value = """
SELECT COUNT(*)
FROM customers c
INNER JOIN leads l ON l.id = c.source_lead_id
WHERE l.import_batch_id = :batchId
""", nativeQuery = true)
long countConvertedCustomersInBatch(
    @Param("batchId") Long batchId
);
@Query("""
	    SELECT COUNT(l)
	    FROM Lead l
	    WHERE l.assignedTo.id = :userId
	    AND l.status = :status
	""")
	long countAssignedLeadsByStatus(
	        @Param("userId") Long userId,
	        @Param("status") LeadStatus status
	);




@Query(
    value = """
        SELECT l.*
        FROM leads l
        WHERE
            (
                :includeAll = true
                OR l.assigned_to IN (:visibleUserIds)
                OR (
                    :includeUnassigned = true
                    AND l.assigned_to IS NULL
                )
            )
            AND (
                :callStatus = 'ALL'

                OR (
                    :callStatus = 'CALL_NOT_DONE'
                    AND NOT EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                    )
                )

                OR (
                    :callStatus = 'CALL_DONE'
                    AND EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                    )
                )

                OR (
                    :callStatus IN (
                        'CONNECTED',
                        'NOT_CONNECTED',
                        'CALL_BACK'
                    )
                    AND EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                          AND NOT EXISTS (
                              SELECT 1
                              FROM lead_activities a2
                              WHERE a2.lead_id = a.lead_id
                                AND a2.type = 'CALL'
                                AND (
                                    a2.activity_date_time > a.activity_date_time
                                    OR (
                                        a2.activity_date_time = a.activity_date_time
                                        AND a2.id > a.id
                                    )
                                )
                          )
                          AND (
                              (
                                  :callStatus = 'CONNECTED'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (INTERESTED|NOT INTERESTED|MORE INFORMATION REQUIRED|DISCUSS WITH FAMILY|ALREADY TAKEN LOAN|NOT ELIGIBLE) '
                              )
                              OR
                              (
                                  :callStatus = 'NOT_CONNECTED'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (NO ANSWER|BUSY|SWITCHED OFF|NOT REACHABLE|CALL REJECTED|WRONG NUMBER|INVALID NUMBER) '
                              )
                              OR
                              (
                                  :callStatus = 'CALL_BACK'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (CALLBACK REQUESTED|CALLBACK TODAY|CALLBACK TOMORROW|CALLBACK SCHEDULED|FOLLOW UP REQUIRED|BRANCH VISIT REQUESTED|DOCUMENTS REQUIRED|DOCUMENTS PROMISED|LOAN REQUIRED LATER) '
                              )
                          )
                    )
                )
            )
        ORDER BY l.created_at DESC, l.id DESC
        """,

    countQuery = """
        SELECT COUNT(*)
        FROM leads l
        WHERE
            (
                :includeAll = true
                OR l.assigned_to IN (:visibleUserIds)
                OR (
                    :includeUnassigned = true
                    AND l.assigned_to IS NULL
                )
            )
            AND (
                :callStatus = 'ALL'

                OR (
                    :callStatus = 'CALL_NOT_DONE'
                    AND NOT EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                    )
                )

                OR (
                    :callStatus = 'CALL_DONE'
                    AND EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                    )
                )

                OR (
                    :callStatus IN (
                        'CONNECTED',
                        'NOT_CONNECTED',
                        'CALL_BACK'
                    )
                    AND EXISTS (
                        SELECT 1
                        FROM lead_activities a
                        WHERE a.lead_id = l.id
                          AND a.type = 'CALL'
                          AND NOT EXISTS (
                              SELECT 1
                              FROM lead_activities a2
                              WHERE a2.lead_id = a.lead_id
                                AND a2.type = 'CALL'
                                AND (
                                    a2.activity_date_time > a.activity_date_time
                                    OR (
                                        a2.activity_date_time = a.activity_date_time
                                        AND a2.id > a.id
                                    )
                                )
                          )
                          AND (
                              (
                                  :callStatus = 'CONNECTED'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (INTERESTED|NOT INTERESTED|MORE INFORMATION REQUIRED|DISCUSS WITH FAMILY|ALREADY TAKEN LOAN|NOT ELIGIBLE) '
                              )
                              OR
                              (
                                  :callStatus = 'NOT_CONNECTED'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (NO ANSWER|BUSY|SWITCHED OFF|NOT REACHABLE|CALL REJECTED|WRONG NUMBER|INVALID NUMBER) '
                              )
                              OR
                              (
                                  :callStatus = 'CALL_BACK'
                                  AND UPPER(a.description) REGEXP
                                  'CALL OUTCOME: (CALLBACK REQUESTED|CALLBACK TODAY|CALLBACK TOMORROW|CALLBACK SCHEDULED|FOLLOW UP REQUIRED|BRANCH VISIT REQUESTED|DOCUMENTS REQUIRED|DOCUMENTS PROMISED|LOAN REQUIRED LATER) '
                              )
                          )
                    )
                )
            )
        """,
    nativeQuery = true
)
Page<Lead> findMyEnquiriesByCallStatus(
    @Param("callStatus") String callStatus,
    @Param("visibleUserIds") List<Long> visibleUserIds,
    @Param("includeAll") boolean includeAll,
    @Param("includeUnassigned") boolean includeUnassigned,
    Pageable pageable
);



}
