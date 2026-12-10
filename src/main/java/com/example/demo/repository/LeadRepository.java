
package com.example.demo.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.Lead;
import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.LoanProductType;
import com.example.demo.entity.LeadImportStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface LeadRepository extends JpaRepository<Lead, Long> {

    // =========================================
    // DUPLICATE CHECKS
    // =========================================

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);


    // =========================================
    // IMPORT BATCH QUERIES
    // =========================================

    List<Lead> findByImportBatch_Id(Long batchId);

    Page<Lead> findByImportBatch_Id(Long batchId, Pageable pageable);

    long countByImportBatch_Id(Long batchId);


    // =========================================
    // ASSIGNED LEADS
    // =========================================

    // Existing list method - preserve for compatibility
    List<Lead> findByAssignedTo_Id(Long assignedToId);

    // Paginated assigned leads
    Page<Lead> findByAssignedTo_Id(Long assignedToId, Pageable pageable);

    // Paginated leads assigned to multiple users
    Page<Lead> findByAssignedTo_IdIn(
            Collection<Long> userIds,
            Pageable pageable
    );

    // Check lead visibility without loading all leads
    boolean existsByIdAndAssignedTo_Id(Long id, Long assignedToId);

    boolean existsByIdAndAssignedTo_IdIn(
            Long id,
            Collection<Long> userIds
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

    // Existing list methods - preserve for compatibility
    List<Lead> findByRawTrue();

    List<Lead> findByRawTrueAndImportStatus(
            LeadImportStatus importStatus
    );

    // Paginated RAW enquiries
    Page<Lead> findByRawTrue(Pageable pageable);

    // Paginated RAW enquiries by import status
    Page<Lead> findByRawTrueAndImportStatus(
            LeadImportStatus importStatus,
            Pageable pageable
    );
    

    // RAW enquiry counts
    long countByRawTrue();

    long countByRawTrueAndImportStatus(
            LeadImportStatus importStatus
    );
    

    @Query("""
    	      SELECT l FROM Lead l
    WHERE
    (:idFrom IS NULL OR l.id >= :idFrom)
    AND (:idFrom IS NULL OR l.id >= :idFrom)
    	        AND (:idTo IS NULL OR l.id <= :idTo)

    	        AND (
    	            :assignmentStatus IS NULL
    	            OR :assignmentStatus = 'ALL'
    	            OR (:assignmentStatus = 'ASSIGNED' AND l.assignedTo IS NOT NULL)
    	            OR (:assignmentStatus = 'UNASSIGNED' AND l.assignedTo IS NULL)
    	        )

    	        AND (:assignedToId IS NULL OR l.assignedTo.id = :assignedToId)
    	        AND (:batchId IS NULL OR l.importBatch.id = :batchId)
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
    	            OR LOWER(COALESCE(l.firstName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    	            OR LOWER(COALESCE(l.lastName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    	            OR LOWER(COALESCE(l.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    	            OR LOWER(COALESCE(l.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    	            OR LOWER(COALESCE(l.phone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    	        )

    	        AND (
    	            :visibleUserIds IS NULL
    	            OR l.assignedTo.id IN :visibleUserIds
    	            OR (
    	                :includeUnassigned = true
    	                AND l.assignedTo IS NULL
    	            )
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

@Query(value = """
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
    LEFT JOIN users u ON u.id = l.assigned_to
    WHERE
        (:idFrom IS NULL OR l.id >= :idFrom)
        AND (:idTo IS NULL OR l.id <= :idTo)

        AND (
            :assignmentStatus = 'ALL'
            OR (:assignmentStatus = 'ASSIGNED' AND l.assigned_to IS NOT NULL)
            OR (:assignmentStatus = 'UNASSIGNED' AND l.assigned_to IS NULL)
        )

        AND (:assignedToId IS NULL OR l.assigned_to = :assignedToId)
        AND (:batchId IS NULL OR l.import_batch_id = :batchId)
        AND (:status IS NULL OR l.status = :status)
        AND (:product IS NULL OR l.product = :product)

        AND (
            :includeAll = true
            OR l.assigned_to IN (:visibleUserIds)
            OR (:includeUnassigned = true AND l.assigned_to IS NULL)
        )

        AND (
            :search IS NULL
            OR LOWER(COALESCE(l.first_name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(COALESCE(l.last_name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(COALESCE(l.company_name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(COALESCE(l.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(COALESCE(l.phone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
        )

    GROUP BY groupKey
    ORDER BY groupKey DESC
    """, nativeQuery = true)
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

}


