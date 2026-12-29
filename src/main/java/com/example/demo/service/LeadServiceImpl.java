
package com.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.LeadDateSummaryDTO;
import com.example.demo.dto.LeadFilterDTO;
import com.example.demo.dto.LeadRequestDTO;
import com.example.demo.dto.LeadResponseDTO;
import com.example.demo.entity.Lead;
import com.example.demo.entity.LeadImportStatus;
import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.LeadStatusHistory;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.mapper.LeadMapper;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.LeadStatusHistoryRepository;
import com.example.demo.repository.UserRepository;

@Service
public class LeadServiceImpl implements LeadService {

    private static final int DEFAULT_PAGE_SIZE = 25;

    @PersistenceContext
    private EntityManager entityManager;

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final LeadStatusHistoryRepository leadStatusHistoryRepository;
    public LeadServiceImpl(
            LeadRepository leadRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            LeadStatusHistoryRepository leadStatusHistoryRepository) {

        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.leadStatusHistoryRepository = leadStatusHistoryRepository;
    }
    // =========================================
    // DEFAULT PAGINATION
    // =========================================

    private Pageable defaultPageable() {
        return PageRequest.of(
                0,
                DEFAULT_PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "id")
        );
    }

    private Page<LeadResponseDTO> toDTOPage(Page<Lead> leads) {
        return leads.map(LeadMapper::toResponseDTO);
    }

    // =========================================
    // GET AUTHENTICATED USER
    // =========================================

    private User getAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() == null
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first"
            );
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof User) {
            return (User) principal;
        }

        if (principal instanceof String) {

            String email = ((String) principal)
                    .trim()
                    .toLowerCase(Locale.ROOT);

            return userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Authenticated user not found"
                    ));
        }

        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Unable to identify logged-in user"
        );
    }

    // =========================================
    // GET VISIBLE USER IDS
    // Logged-in user + all hierarchy descendants
    // =========================================


private Set<Long> getVisibleUserIds(User loggedInUser) {

    Set<Long> visibleUserIds = new HashSet<>();

    if (loggedInUser == null || loggedInUser.getId() == null) {
        return visibleUserIds;
    }

    UserRole role = loggedInUser.getRole();

    visibleUserIds.add(loggedInUser.getId());

    if (role == UserRole.SALES) {
        return visibleUserIds;
    }

    if (role != UserRole.ADMIN
            && role != UserRole.MANAGER
            && role != UserRole.TEAM_LEAD) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not authorized to view leads"
        );
    }

    List<User> allUsers = userRepository.findAll();

    // TEAM_LEAD: Only direct SALES members
    if (role == UserRole.TEAM_LEAD) {

        for (User candidate : allUsers) {

            if (candidate.getRole() == UserRole.SALES
                    && candidate.getReportsTo() != null
                    && loggedInUser.getId().equals(
                            candidate.getReportsTo().getId())) {

                visibleUserIds.add(candidate.getId());
            }
        }

        return visibleUserIds;
    }

    // MANAGER / ADMIN: Include hierarchy descendants
    boolean changed;

    do {
        changed = false;

        for (User candidate : allUsers) {

            if (candidate.getReportsTo() != null
                    && visibleUserIds.contains(
                            candidate.getReportsTo().getId())) {

                if (visibleUserIds.add(candidate.getId())) {
                    changed = true;
                }
            }
        }

    } while (changed);

    return visibleUserIds;
}

    // =========================================
    // GET ALL LEADS - PAGINATED
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getAllLeads(Pageable pageable) {

        User user = getAuthenticatedUser();

        if (user.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User role is not configured"
            );
        }

        switch (user.getRole()) {

            case ADMIN:
                return toDTOPage(leadRepository.findAll(pageable));

            case SALES:
            case MANAGER:
            case TEAM_LEAD:

                Set<Long> visibleUserIds = getVisibleUserIds(user);

                if (visibleUserIds.isEmpty()) {
                    return Page.empty(pageable);
                }

                return toDTOPage(
                        leadRepository.findByAssignedTo_IdIn(
                                visibleUserIds,
                                pageable
                        )
                );

            default:
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to view leads"
                );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getAllLeads() {
        return getAllLeads(defaultPageable()).getContent();
    }

    // =========================================
    // FILTERED LEADS
    // =========================================


@Override
@Transactional(readOnly = true)
public Page<LeadResponseDTO> getFilteredLeads(
        LeadFilterDTO filter,
        Pageable pageable) {

    User loggedInUser = getAuthenticatedUser();

    if (loggedInUser.getRole() == null) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "User role is not configured"
        );
    }

    if (filter == null) {
        filter = new LeadFilterDTO();
    }

    Long idFrom = filter.getEnquiryIdFrom();
    Long idTo = filter.getEnquiryIdTo();

    if ((idFrom != null && idFrom <= 0)
            || (idTo != null && idTo <= 0)
            || (idFrom != null && idTo != null && idFrom > idTo)) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid enquiry ID range"
        );
    }

    String assignmentStatus = filter.getAssignmentStatus();

    if (assignmentStatus == null || assignmentStatus.isBlank()) {
        assignmentStatus = "ALL";
    } else {
        assignmentStatus =
                assignmentStatus.trim().toUpperCase(Locale.ROOT);
    }

    if (!assignmentStatus.equals("ALL")
            && !assignmentStatus.equals("ASSIGNED")
            && !assignmentStatus.equals("UNASSIGNED")) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid assignment status"
        );
    }

    String search = filter.getSearch();

    if (search != null) {
        search = search.trim();
        if (search.isEmpty()) {
            search = null;
        }
    }

    UserRole role = loggedInUser.getRole();

    boolean includeAll = false;
    boolean includeUnassigned = false;

    List<Long> visibleUserIds;

    switch (role) {

        case ADMIN:
            includeAll = true;
            includeUnassigned = true;
            visibleUserIds = Collections.singletonList(-1L);
            break;

        case MANAGER:
            visibleUserIds = new ArrayList<>(
                    getVisibleUserIds(loggedInUser)
            );
            includeUnassigned = true;
            break;

        case TEAM_LEAD:
            visibleUserIds = new ArrayList<>(
                    getVisibleUserIds(loggedInUser)
            );
            includeUnassigned = false;
            break;

        case SALES:
            visibleUserIds = new ArrayList<>(
                    getVisibleUserIds(loggedInUser)
            );
            includeUnassigned = false;
            break;

        default:
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view leads"
            );
    }

    // Prevent filtering by another team's user ID
    Long assignedToId = filter.getAssignedToId();

    if (assignedToId != null
            && role != UserRole.ADMIN
            && !visibleUserIds.contains(assignedToId)) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot view leads assigned to this user"
        );
    }

    Page<Lead> leads = leadRepository.findFilteredLeads(
            idFrom,
            idTo,
            assignmentStatus,
            assignedToId,
            filter.getImportBatchId(),
            filter.getStatus(),
            filter.getProduct(),
            search,
            visibleUserIds,
            includeAll,
            includeUnassigned,
            pageable
    );

    return toDTOPage(leads);
}

//=========================================
//MY ENQUIRIES - CALL STATUS FILTER
//=========================================

@Override
@Transactional(readOnly = true)
public Page<LeadResponseDTO> getMyEnquiriesByCallStatus(
     String callStatus,
     Pageable pageable) {

 User loggedInUser = getAuthenticatedUser();

 if (loggedInUser.getRole() == null) {
     throw new ResponseStatusException(
             HttpStatus.FORBIDDEN,
             "User role is not configured"
     );
 }

 if (callStatus == null || callStatus.isBlank()) {
     throw new ResponseStatusException(
             HttpStatus.BAD_REQUEST,
             "Call status is required"
     );
 }

 callStatus = callStatus.trim().toUpperCase(Locale.ROOT);

 if (!List.of(
	        "ALL",
	        "CALL_NOT_DONE",
	        "CONNECTED",
	        "NOT_CONNECTED",
	        "CALL_BACK"
	).contains(callStatus)) {
     throw new ResponseStatusException(
             HttpStatus.BAD_REQUEST,
             "Invalid call status"
     );
 }

 UserRole role = loggedInUser.getRole();

 boolean includeAll = false;
 boolean includeUnassigned = false;

 List<Long> visibleUserIds;

 switch (role) {

     case ADMIN:
         includeAll = true;
         includeUnassigned = true;
         visibleUserIds = Collections.singletonList(-1L);
         break;

     case MANAGER:
         visibleUserIds = new ArrayList<>(
                 getVisibleUserIds(loggedInUser)
         );
         includeUnassigned = true;
         break;

     case TEAM_LEAD:
     case SALES:
         visibleUserIds = new ArrayList<>(
                 getVisibleUserIds(loggedInUser)
         );
         includeUnassigned = false;
         break;

     default:
         throw new ResponseStatusException(
                 HttpStatus.FORBIDDEN,
                 "You are not authorized to view enquiries"
         );
 }

 if (visibleUserIds.isEmpty() && !includeAll) {
     return Page.empty(pageable);
 }

 Page<Lead> leads = leadRepository.findMyEnquiriesByCallStatus(
         callStatus,
         visibleUserIds,
         includeAll,
         includeUnassigned,
         pageable
 );

 return toDTOPage(leads);
}

    // =========================================
    // GET LEADS ASSIGNED TO A USER
    // =========================================


@Override
@Transactional(readOnly = true)
public Page<LeadResponseDTO> getLeadsByAssignedTo(
        Long userId,
        Pageable pageable) {

    if (userId == null || userId <= 0) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Valid User ID is required"
        );
    }

    User loggedInUser = getAuthenticatedUser();

    if (loggedInUser.getRole() == null) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "User role is not configured"
        );
    }

    UserRole role = loggedInUser.getRole();

    if (role != UserRole.ADMIN
            && role != UserRole.MANAGER
            && role != UserRole.TEAM_LEAD
            && role != UserRole.SALES) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not authorized to view assigned leads"
        );
    }

    Set<Long> visibleUserIds = getVisibleUserIds(loggedInUser);

    if (role != UserRole.ADMIN
            && !visibleUserIds.contains(userId)) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot view leads assigned to this user"
        );
    }

    return toDTOPage(
            leadRepository.findByAssignedTo_Id(userId, pageable)
    );
}

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getLeadsByAssignedTo(Long userId) {
        return getLeadsByAssignedTo(
                userId,
                defaultPageable()
        ).getContent();
    }

    // =========================================
    // GET LEADS FOR SELECTED SALES USER
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getLeadsBySalesUser(
            Long userId,
            Pageable pageable) {

        User loggedInUser = getAuthenticatedUser();
        UserRole role = loggedInUser.getRole();

        if (role != UserRole.ADMIN
                && role != UserRole.MANAGER
                && role != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN, MANAGER or TEAM_LEAD can view Sales User leads"
            );
        }

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid Sales User ID is required"
            );
        }

        User salesUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with id: " + userId
                ));

        if (salesUser.getRole() != UserRole.SALES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected user is not a SALES user"
            );
        }

        if (role != UserRole.ADMIN
                && !isUnderUserHierarchy(
                        salesUser,
                        loggedInUser.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This Sales User is not in your team"
            );
        }

        return toDTOPage(
                leadRepository.findByAssignedTo_Id(userId, pageable)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getLeadsBySalesUser(Long userId) {
        return getLeadsBySalesUser(
                userId,
                defaultPageable()
        ).getContent();
    }

 // =========================================
 // GET TEAM LEADS
 // TEAM LEADER'S OWN + ALL SUBORDINATE SALES USERS
 // ASSIGNED ENQUIRIES ONLY
 // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getTeamLeads(
            Long supervisorId,
            Pageable pageable) {

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() != UserRole.MANAGER
                && loggedInUser.getRole() != UserRole.TEAM_LEAD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only MANAGER or TEAM_LEAD can view team leads"
            );
        }

        if (supervisorId != null
                && !supervisorId.equals(loggedInUser.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view your own team's enquiries"
            );
        }

        Set<Long> teamIds = getVisibleUserIds(loggedInUser);

        System.out.println("========== TEAM LEADS DEBUG ==========");
        System.out.println("Logged In User ID: " + loggedInUser.getId());
        System.out.println("Logged In Role: " + loggedInUser.getRole());
        System.out.println("Visible User IDs: " + teamIds);

        if (teamIds.isEmpty()) {
            System.out.println("No visible user IDs found");
            return Page.empty(pageable);
        }

        long totalCount = leadRepository.countByAssignedTo_IdIn(teamIds);

        System.out.println("Total Assigned Enquiries: " + totalCount);

        Page<Lead> leads = leadRepository.findByAssignedTo_IdIn(
                teamIds,
                pageable
        );

        System.out.println("Current Page Enquiries: " + leads.getNumberOfElements());
        System.out.println("Total Pages: " + leads.getTotalPages());
        System.out.println("======================================");

        return toDTOPage(leads);
    }
    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getTeamLeads(Long supervisorId) {
        return getTeamLeads(
                supervisorId,
                defaultPageable()
        ).getContent();
    }

    // =========================================
    // CREATE LEAD
    // =========================================

    @Override
    @Transactional
    public LeadResponseDTO createLead(LeadRequestDTO request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Lead request is required"
            );
        }

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User role is not configured"
            );
        }

        UserRole role = loggedInUser.getRole();

        if (role != UserRole.ADMIN
                && role != UserRole.MANAGER
                && role != UserRole.TEAM_LEAD
                && role != UserRole.SALES) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to create enquiries"
            );
        }

        Lead lead = LeadMapper.toEntity(request);

        if (role == UserRole.SALES) {
            lead.setAssignedTo(loggedInUser);
        }

        lead.setStatus(LeadStatus.NEW);

        LocalDateTime now = LocalDateTime.now();

        lead.setCreatedAt(now);
        lead.setUpdatedAt(now);

        Lead savedLead = leadRepository.save(lead);

        return LeadMapper.toResponseDTO(savedLead);
    }

    // =========================================
    // GET LEAD BY ID
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public LeadResponseDTO getLeadById(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid lead ID is required"
            );
        }

        User user = getAuthenticatedUser();

        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lead not found with id: " + id
                ));

        if (user.getRole() != UserRole.ADMIN) {

            Set<Long> visibleUserIds = getVisibleUserIds(user);

            boolean assignedToVisibleUser =
                    lead.getAssignedTo() != null
                    && visibleUserIds.contains(
                            lead.getAssignedTo().getId()
                    );

            boolean canViewUnassigned =
                    lead.getAssignedTo() == null
                    && (user.getRole() == UserRole.MANAGER
                        || user.getRole() == UserRole.TEAM_LEAD);

            if (!assignedToVisibleUser && !canViewUnassigned) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to view this lead"
                );
            }
        }

        return LeadMapper.toResponseDTO(lead);
    }
 // =========================================
 // AUTOMATIC LEAD STATUS MAPPING
 // =========================================

 private LeadStatus getAutomaticLeadStatus(LeadStatus callStatus) {

     if (callStatus == null) {
         return null;
     }

     switch (callStatus) {

         case INTERESTED:
             return LeadStatus.QUALIFIED;

         case NOT_INTERESTED:
         case ALREADY_TAKEN_LOAN:
         case NOT_ELIGIBLE:
         case WRONG_NUMBER:
         case INVALID_NUMBER:
             return LeadStatus.LOST;

         case CALLBACK_REQUESTED:
         case CALLBACK_TODAY:
         case CALLBACK_TOMORROW:
         case CALLBACK_SCHEDULED:
         case FOLLOW_UP_REQUIRED:
         case MORE_INFORMATION_REQUIRED:
         case DISCUSS_WITH_FAMILY:
         case BRANCH_VISIT_REQUESTED:
         case DOCUMENTS_REQUIRED:
         case DOCUMENTS_PROMISED:
         case LOAN_REQUIRED_LATER:
             return LeadStatus.FOLLOW_UP;

         case NO_ANSWER:
         case BUSY:
         case SWITCHED_OFF:
         case NOT_REACHABLE:
         case CALL_REJECTED:
             return LeadStatus.CONTACTED;

         default:
             return null;
     }
 }
    // =========================================
    // UPDATE LEAD
    // =========================================

    @Override
    @Transactional
    public LeadResponseDTO updateLead(
            Long id,
            LeadRequestDTO request) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid lead ID is required"
            );
        }

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Lead request is required"
            );
        }

        User user = getAuthenticatedUser();

        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lead not found with id: " + id
                ));

        if (user.getRole() != UserRole.ADMIN) {

            Set<Long> visibleUserIds = getVisibleUserIds(user);

            boolean assignedToVisibleUser =
                    lead.getAssignedTo() != null
                    && visibleUserIds.contains(
                            lead.getAssignedTo().getId()
                    );

            boolean canUpdateUnassigned =
                    lead.getAssignedTo() == null
                    && (user.getRole() == UserRole.MANAGER
                        || user.getRole() == UserRole.TEAM_LEAD);

            if (!assignedToVisibleUser && !canUpdateUnassigned) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to update this lead"
                );
            }
        }

        lead.setFirstName(request.getFirstName());
        lead.setLastName(request.getLastName());
        lead.setCompanyName(request.getCompanyName());
        lead.setEmail(request.getEmail());
        lead.setPhone(request.getPhone());

        lead.setAddressLine1(request.getAddressLine1());
        lead.setAddressLine2(request.getAddressLine2());

        lead.setCity(request.getCity());
        lead.setState(request.getState());
        lead.setCountry(request.getCountry());
        lead.setPincode(request.getPincode());

        lead.setSource(request.getSource());
        lead.setProduct(request.getProduct());
        lead.setDescription(request.getDescription());

        lead.setUpdatedAt(LocalDateTime.now());

        Lead updatedLead = leadRepository.save(lead);

        return LeadMapper.toResponseDTO(updatedLead);
    }

    // =========================================
    // SAFE LEAD / ENQUIRY DELETE
    // =========================================

    @Override
    @Transactional
    public void deleteLead(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid Enquiry ID is required"
            );
        }

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User role is not configured"
            );
        }

        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Enquiry not found: " + id
                ));

        Number customerCount = (Number) entityManager
                .createNativeQuery(
                        "SELECT COUNT(*) FROM customers WHERE source_lead_id = :id"
                )
                .setParameter("id", id)
                .getSingleResult();

        if (customerCount.longValue() > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This enquiry is already converted to Customer and cannot be deleted"
            );
        }

        boolean isAdmin =
                loggedInUser.getRole() == UserRole.ADMIN;

        boolean isAssignedToLoggedInUser =
                lead.getAssignedTo() != null
                && loggedInUser.getId().equals(
                        lead.getAssignedTo().getId()
                );

        boolean isUnassigned =
                lead.getAssignedTo() == null;

        boolean canDeleteUnassigned =
                isUnassigned
                && (loggedInUser.getRole() == UserRole.MANAGER
                    || loggedInUser.getRole() == UserRole.TEAM_LEAD);

        if (!isAdmin
                && !isAssignedToLoggedInUser
                && !canDeleteUnassigned) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to delete this enquiry"
            );
        }

        deleteLeadChildren(id);

        leadRepository.delete(lead);

        entityManager.flush();
    }

    // =========================================
    // DELETE LEAD CHILD RECORDS
    // =========================================

    private void deleteLeadChildren(Long leadId) {

        String[] tables = {
                "crm_tasks",
                "follow_ups",
                "lead_activities",
                "lead_commercial",
                "lead_documents",
                "lead_follow_ups",
                "lead_notes",
                "lead_products",
                "lead_status_history",
                "quotations",
                "scheduled_calls",
                "tasks"
        };

        for (String table : tables) {

            entityManager.createNativeQuery(
                    "DELETE FROM " + table
                    + " WHERE lead_id = :leadId"
            )
            .setParameter("leadId", leadId)
            .executeUpdate();
        }
    }

    // =========================================
    // CHECK USER HIERARCHY
    // =========================================

    private boolean isUnderUserHierarchy(
            User targetUser,
            Long supervisorId) {

        if (targetUser == null || supervisorId == null) {
            return false;
        }

        Set<Long> visitedUserIds = new HashSet<>();

        User current = targetUser;

        while (current != null) {

            Long currentId = current.getId();

            if (currentId == null
                    || !visitedUserIds.add(currentId)) {
                return false;
            }

            User parent = current.getReportsTo();

            if (parent == null) {
                return false;
            }

            if (supervisorId.equals(parent.getId())) {
                return true;
            }

            current = parent;
        }

        return false;
    }

    // =========================================
    // GET MY LEADS
    // ONLY LOGGED-IN USER'S ASSIGNED LEADS
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getMyLeads(
            Long userId,
            Pageable pageable) {

        User user = getAuthenticatedUser();

        if (user.getRole() != UserRole.SALES
                && user.getRole() != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only SALES and TEAM_LEAD users can access their assigned leads"
            );
        }

        if (userId == null || !user.getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view your own assigned leads"
            );
        }

        return toDTOPage(
                leadRepository.findByAssignedTo_Id(
                        user.getId(),
                        pageable
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getMyLeads(Long userId) {
        return getMyLeads(
                userId,
                defaultPageable()
        ).getContent();
    }

    // =========================================
    // DAILY / MONTHLY / YEARLY LEAD SUMMARY
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public List<LeadDateSummaryDTO> getLeadDateSummary(
            LeadFilterDTO filter,
            String groupBy) {

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User role is not configured"
            );
        }

        if (filter == null) {
            filter = new LeadFilterDTO();
        }

        if (groupBy == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Grouping mode is required"
            );
        }

        groupBy = groupBy.trim().toUpperCase(Locale.ROOT);

        if (!groupBy.equals("DAY")
                && !groupBy.equals("MONTH")
                && !groupBy.equals("YEAR")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid grouping mode"
            );
        }

        Long idFrom = filter.getEnquiryIdFrom();
        Long idTo = filter.getEnquiryIdTo();

        if ((idFrom != null && idFrom <= 0)
                || (idTo != null && idTo <= 0)
                || (idFrom != null && idTo != null && idFrom > idTo)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid enquiry ID range"
            );
        }

        String assignmentStatus = filter.getAssignmentStatus();

        if (assignmentStatus == null
                || assignmentStatus.trim().isEmpty()) {
            assignmentStatus = "ALL";
        } else {
            assignmentStatus =
                    assignmentStatus.trim().toUpperCase(Locale.ROOT);
        }

        if (!assignmentStatus.equals("ALL")
                && !assignmentStatus.equals("ASSIGNED")
                && !assignmentStatus.equals("UNASSIGNED")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid assignment status"
            );
        }

        String search = filter.getSearch();

        if (search != null) {
            search = search.trim();

            if (search.isEmpty()) {
                search = null;
            }
        }

        UserRole role = loggedInUser.getRole();

        boolean includeAll = false;
        boolean includeUnassigned = false;

        List<Long> visibleUserIds;

        switch (role) {

            case ADMIN:

                includeAll = true;
                includeUnassigned = true;
                visibleUserIds = Collections.singletonList(-1L);
                break;

            case MANAGER:
            case TEAM_LEAD:

                Set<Long> teamUserIds =
                        getVisibleUserIds(loggedInUser);

                if (teamUserIds.isEmpty()) {
                    return Collections.emptyList();
                }

                visibleUserIds = new ArrayList<>(teamUserIds);
                includeUnassigned = true;
                break;

            case SALES:

                visibleUserIds = new ArrayList<>(
                        getVisibleUserIds(loggedInUser)
                );

                if (visibleUserIds.isEmpty()) {
                    return Collections.emptyList();
                }

                includeUnassigned = false;
                break;

            default:

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not authorized to view leads"
                );
        }

        List<Object[]> results =
                leadRepository.getLeadDateSummary(
                        groupBy,
                        idFrom,
                        idTo,
                        assignmentStatus,
                        filter.getAssignedToId(),
                        filter.getImportBatchId(),
                        filter.getStatus() == null
                                ? null
                                : filter.getStatus().name(),
                        filter.getProduct() == null
                                ? null
                                : filter.getProduct().name(),
                        search,
                        visibleUserIds,
                        includeAll,
                        includeUnassigned
                );

        List<LeadDateSummaryDTO> summary = new ArrayList<>();

        for (Object[] row : results) {

            if (row[0] == null) {
                continue;
            }

            String key = row[0].toString();
            Long count = ((Number) row[1]).longValue();

            String label;

            if ("DAY".equals(groupBy)) {

                label = LocalDate.parse(key)
                        .format(DateTimeFormatter.ofPattern(
                                "dd MMM yyyy",
                                Locale.ENGLISH
                        ));

            } else if ("MONTH".equals(groupBy)) {

                label = YearMonth.parse(key)
                        .format(DateTimeFormatter.ofPattern(
                                "MMM yyyy",
                                Locale.ENGLISH
                        ));

            } else {
                label = key;
            }

            summary.add(
                    new LeadDateSummaryDTO(key, label, count)
            );
        }

        return summary;
    }

    // =========================================
    // RAW ENQUIRIES
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getRawLeads(Pageable pageable) {

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() != UserRole.ADMIN
                && loggedInUser.getRole() != UserRole.MANAGER
                && loggedInUser.getRole() != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view raw leads"
            );
        }

        return toDTOPage(
                leadRepository.findByRawTrue(pageable)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getRawLeads() {
        return getRawLeads(defaultPageable()).getContent();
    }

    // =========================================
    // RAW ENQUIRIES BY IMPORT STATUS
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadResponseDTO> getRawLeadsByImportStatus(
            LeadImportStatus importStatus,
            Pageable pageable) {

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() != UserRole.ADMIN
                && loggedInUser.getRole() != UserRole.MANAGER
                && loggedInUser.getRole() != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view raw leads"
            );
        }

        if (importStatus == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Import status is required"
            );
        }

        return toDTOPage(
                leadRepository.findByRawTrueAndImportStatus(
                        importStatus,
                        pageable
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeadResponseDTO> getRawLeadsByImportStatus(
            LeadImportStatus importStatus) {

        return getRawLeadsByImportStatus(
                importStatus,
                defaultPageable()
        ).getContent();
    }

    
 // =========================================
 // UPDATE CALL OUTCOME
 // AUTOMATIC LEAD STATUS UPDATE
 // =========================================

    @Override
    @Transactional
    public LeadResponseDTO updateCallOutcome(
            Long leadId,
            LeadStatus callOutcome) {

        if (leadId == null || leadId <= 0 || callOutcome == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid Lead ID and Call Outcome are required"
            );
        }

        // Check user access
        getLeadById(leadId);

        User loggedInUser = getAuthenticatedUser();

        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lead not found"
                ));

        LeadStatus newStatus = getAutomaticLeadStatus(callOutcome);

        if (newStatus == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This status is not a valid call outcome"
            );
        }

        LeadStatus oldStatus = lead.getStatus();
        LocalDateTime now = LocalDateTime.now();

        // Save history only when status changes
        if (oldStatus != newStatus) {

            LeadStatusHistory history = new LeadStatusHistory();

            history.setLead(lead);
            history.setOldStatus(oldStatus);
            history.setNewStatus(newStatus);
            history.setChangedBy(loggedInUser);
            history.setChangedAt(now);

            leadStatusHistoryRepository.save(history);
        }

        // Update main lead status
        lead.setStatus(newStatus);
        lead.setUpdatedAt(now);

        Lead savedLead = leadRepository.save(lead);

        return LeadMapper.toResponseDTO(savedLead);
    } // =========================================
    // ASSIGN LEAD
    // =========================================


    @Override
    @Transactional
    public LeadResponseDTO assignLead(Long leadId, Long assignedToId) {

        if (leadId == null || leadId <= 0
                || assignedToId == null || assignedToId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid Lead ID and Assigned User ID are required"
            );
        }

        User loggedInUser = getAuthenticatedUser();
        UserRole role = loggedInUser.getRole();

        if (role != UserRole.ADMIN
                && role != UserRole.MANAGER
                && role != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to assign leads"
            );
        }

        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Enquiry not found"
                ));

        User assignedUser = userRepository.findById(assignedToId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assigned user not found"
                ));

        // ADMIN can assign without hierarchy restriction
        if (role != UserRole.ADMIN) {

            Set<Long> visibleUserIds = getVisibleUserIds(loggedInUser);

            // Target user must belong to the logged-in user's hierarchy
            if (role == UserRole.TEAM_LEAD) {

                if (assignedUser.getRole() != UserRole.SALES) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Team Leader can assign enquiries only to Sales Users"
                    );
                }

                // Team Leader can assign only to direct Sales team members
                if (!visibleUserIds.contains(assignedUser.getId())
                        || assignedUser.getId().equals(loggedInUser.getId())) {

                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "You can assign enquiries only to your own Sales team members"
                    );
                }

            } else if (!isUnderUserHierarchy(
                    assignedUser,
                    loggedInUser.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can assign enquiries only to users under your hierarchy"
                );
            }

            // Do not allow assigning another team's already-assigned enquiry
            Long currentAssignedUserId = lead.getAssignedTo() != null
                    ? lead.getAssignedTo().getId()
                    : null;

            if (currentAssignedUserId != null
                    && !visibleUserIds.contains(currentAssignedUserId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot reassign an enquiry belonging to another team"
                );
            }
        }

        lead.setAssignedTo(assignedUser);
        lead.setUpdatedAt(LocalDateTime.now());

        Lead savedLead = leadRepository.save(lead);

        return LeadMapper.toResponseDTO(savedLead);
    }
@Override
@Transactional
public LeadResponseDTO unassignLead(Long leadId) {

    if (leadId == null || leadId <= 0) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Valid Lead ID is required"
        );
    }

    User loggedInUser = getAuthenticatedUser();
    UserRole role = loggedInUser.getRole();

    // Only ADMIN, MANAGER and TEAM_LEAD
    if (role != UserRole.ADMIN
            && role != UserRole.MANAGER
            && role != UserRole.TEAM_LEAD) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not allowed to unassign leads"
        );
    }

    Lead lead = leadRepository.findById(leadId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Lead not found"
            ));

    if (lead.getAssignedTo() == null) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Lead is already unassigned"
        );
    }

    // ADMIN can unassign any lead
    if (role != UserRole.ADMIN) {

        if (!isUnderUserHierarchy(
                lead.getAssignedTo(),
                loggedInUser.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can unassign leads only from your team members"
            );
        }
    }

    lead.setAssignedTo(null);
    lead.setUpdatedAt(LocalDateTime.now());

    Lead savedLead = leadRepository.save(lead);

    return LeadMapper.toResponseDTO(savedLead);
}

    // =========================================
    // COUNT RAW ENQUIRIES
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public long countRawLeads() {

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() != UserRole.ADMIN
                && loggedInUser.getRole() != UserRole.MANAGER
                && loggedInUser.getRole() != UserRole.TEAM_LEAD) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to count raw leads"
            );
        }

        return leadRepository.countByRawTrue();
    }
}
