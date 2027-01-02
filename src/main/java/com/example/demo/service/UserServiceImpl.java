
package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.io.ByteArrayInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.OrganizationHierarchyResponseDTO;
import com.example.demo.dto.SignupRequestDTO;
import com.example.demo.dto.UpdateUserHierarchyRequestDTO;
import com.example.demo.dto.UserRequestDTO;
import com.example.demo.dto.UserResponseDTO;
import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.entity.UserSupervisorHistory;
import com.example.demo.repository.ChatMessageRepository;
import com.example.demo.repository.ConversationRepository;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserLocationRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.UserSupervisorHistoryRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;
@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserSupervisorHistoryRepository historyRepository;

    private final LeadRepository leadRepository;
    private final NotificationRepository notificationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ConversationRepository conversationRepository;
    private final UserLocationRepository userLocationRepository;

    public UserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            UserSupervisorHistoryRepository historyRepository,
            LeadRepository leadRepository,
            NotificationRepository notificationRepository,
            ChatMessageRepository chatMessageRepository,
            ConversationRepository conversationRepository,
            UserLocationRepository userLocationRepository) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.historyRepository = historyRepository;
        this.leadRepository = leadRepository;
        this.notificationRepository = notificationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.conversationRepository = conversationRepository;
        this.userLocationRepository = userLocationRepository;
    }
    @Value("${app.upload.profile-dir:uploads/profile-photos}")
    private String profilePhotoDirectory;
    // =========================================
    // AUTHENTICATED USER HELPER
    // =========================================
    private User getAuthenticatedUser() {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()
                || auth.getPrincipal() == null
                || "anonymousUser".equals(auth.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first");
        }

        Object principal = auth.getPrincipal();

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
                            "User not found"));
        }

        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Unable to identify user");
    }

    // =========================================
    // CREATE USER
    // =========================================
    @Override
    public UserResponseDTO createUser(UserRequestDTO request) {

        if (request == null)
            throw new IllegalArgumentException("User request is required.");

        if (request.getFirstName() == null
                || request.getFirstName().isBlank())
            throw new IllegalArgumentException("First name is required.");

        if (request.getEmail() == null
                || request.getEmail().isBlank())
            throw new IllegalArgumentException("Email is required.");

        if (request.getPassword() == null
                || request.getPassword().length() < 8)
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");

        if (request.getRole() == null
                || request.getRole().isBlank())
            throw new IllegalArgumentException("Role is required.");

        UserRole selectedRole = parseRole(request.getRole());

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
            throw new IllegalArgumentException(
                    "Email is already registered.");

        String mobile = normalizeMobile(request.getMobile());

        if (mobile != null && userRepository.existsByMobile(mobile))
            throw new IllegalArgumentException(
                    "Mobile number is already registered.");

        Role roleEntity = findRole(selectedRole);

        User user = new User();

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(normalizeName(request.getLastName()));
        user.setEmail(email);
        user.setMobile(mobile);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus("ACTIVE");
        user.setRole(selectedRole);
        user.setRoleEntity(roleEntity);
        user.setEmployeeCode(normalizeName(request.getEmployeeCode()));
        user.setDesignation(normalizeName(request.getDesignation()));
        user.setDepartment(normalizeName(request.getDepartment()));
        user.setJoiningDate(request.getJoiningDate());
        user.setEmploymentType(normalizeName(request.getEmploymentType()));
        user.setAlternateMobile(normalizeMobile(request.getAlternateMobile()));
        user.setWorkLocation(normalizeName(request.getWorkLocation()));
        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // PUBLIC SIGNUP - SALES ONLY
    // =========================================
    @Override
    public UserResponseDTO createPublicUser(SignupRequestDTO request) {

        if (request == null)
            throw new IllegalArgumentException(
                    "Signup request is required.");

        if (request.getFirstName() == null
                || request.getFirstName().isBlank())
            throw new IllegalArgumentException("First name is required.");

        if (request.getEmail() == null
                || request.getEmail().isBlank())
            throw new IllegalArgumentException("Email is required.");

        if (request.getPassword() == null
                || request.getPassword().length() < 8)
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
            throw new IllegalArgumentException(
                    "Email is already registered.");

        String mobile = normalizeMobile(request.getMobile());

        if (mobile != null && userRepository.existsByMobile(mobile))
            throw new IllegalArgumentException(
                    "Mobile number is already registered.");

        Role roleEntity = findRole(UserRole.SALES);

        User user = new User();

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(normalizeName(request.getLastName()));
        user.setEmail(email);
        user.setMobile(mobile);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus("ACTIVE");
        user.setRole(UserRole.SALES);
        user.setRoleEntity(roleEntity);

        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // GET ALL USERS
    // =========================================
    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDTO> getAllUsers() {

        User loggedInUser = getAuthenticatedUser();
        UserRole role = loggedInUser.getRole();

        List<User> users;

        if (role == UserRole.ADMIN) {

            users = userRepository.findAllWithReportsTo();

        } else if (role == UserRole.MANAGER) {

            users = getUsersInHierarchy(loggedInUser);

        } else if (role == UserRole.TEAM_LEAD) {

            List<User> mySales =
                    userRepository.findByReportsTo_Id(loggedInUser.getId())
                            .stream()
                            .filter(u -> u.getRole() == UserRole.SALES)
                            .toList();

            List<User> result = new ArrayList<>();
            result.add(loggedInUser);
            result.addAll(mySales);

            users = result;

        } else {

            users = List.of(loggedInUser);
        }

        return users.stream()
                .map(this::toUserResponseDTO)
                .toList();
    }

    // =========================================
    // GET USERS BY REPORTING MANAGER
    // =========================================
    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDTO> findByReportsToId(Long reportsToId) {

        if (reportsToId == null || reportsToId <= 0) {
            throw new IllegalArgumentException(
                    "Reports-to ID must be a positive number.");
        }

        User loggedInUser = getAuthenticatedUser();

        User supervisor = userRepository.findById(reportsToId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Supervisor not found with id: " + reportsToId));

        UserRole role = loggedInUser.getRole();

        if (role == UserRole.TEAM_LEAD
                && !supervisor.getId().equals(loggedInUser.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view your own team members");
        }

        if (role == UserRole.MANAGER
                && !isUserInMyHierarchy(supervisor, loggedInUser)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view users in your hierarchy");
        }

        List<User> members =
                userRepository.findByReportsTo_Id(reportsToId);

        return members.stream()
                .filter(u -> u.getRole() == UserRole.SALES)
                .map(this::toUserResponseDTO)
                .toList();
    }
    
    
    
 // =========================================
 // TEAM LEADER - ASSIGNABLE SALES USERS
 // =========================================
 @Override
 @Transactional(readOnly = true)
 public List<UserResponseDTO> getAssignableSalesUsers() {

     User loggedInUser = getAuthenticatedUser();

     if (loggedInUser.getRole() != UserRole.TEAM_LEAD) {
         throw new ResponseStatusException(
                 HttpStatus.FORBIDDEN,
                 "Only Team Leader can access this list"
         );
     }

     return userRepository
             .findByReportsTo_Id(loggedInUser.getId())
             .stream()
             .filter(u -> u.getRole() == UserRole.SALES)
             .filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus()))
             .map(this::toUserResponseDTO)
             .toList();
 }
//=========================================
//TEAM LEADER - MY COMPLETE ORGANIZATION
//=========================================
@Override
@Transactional(readOnly = true)
public OrganizationHierarchyResponseDTO getMyOrganization() {

  User loggedInUser = getAuthenticatedUser();

  if (loggedInUser.getRole() != UserRole.TEAM_LEAD) {
      throw new ResponseStatusException(
              HttpStatus.FORBIDDEN,
              "Only Team Leader can access this organization view"
      );
  }

  // Find Manager and Admin above Team Leader
  List<User> ancestors = new ArrayList<>();

  Set<Long> visited = new HashSet<>();
  visited.add(loggedInUser.getId());

  User current = loggedInUser.getReportsTo();

  while (current != null) {

      // Prevent circular hierarchy
      if (!visited.add(current.getId())) {
          throw new ResponseStatusException(
                  HttpStatus.CONFLICT,
                  "Circular reporting hierarchy detected"
          );
      }

      if (current.getRole() == UserRole.MANAGER
              || current.getRole() == UserRole.ADMIN) {

          ancestors.add(current);

      } else {
          throw new ResponseStatusException(
                  HttpStatus.CONFLICT,
                  "Invalid reporting hierarchy above Team Leader"
          );
      }

      current = current.getReportsTo();
  }

  // Current chain is Manager -> Admin.
  // Reverse it to display Admin -> Manager.
  Collections.reverse(ancestors);

  // Only direct Sales Users under this Team Leader
  List<UserResponseDTO> teamMembers =
          userRepository.findByReportsTo_Id(loggedInUser.getId())
                  .stream()
                  .filter(u -> u.getRole() == UserRole.SALES)
                  .map(this::toUserResponseDTO)
                  .toList();

  OrganizationHierarchyResponseDTO response =
          new OrganizationHierarchyResponseDTO();

  response.setAncestors(
          ancestors.stream()
                  .map(this::toUserResponseDTO)
                  .toList()
  );

  response.setCurrentUser(
          toUserResponseDTO(loggedInUser)
  );

  response.setTeamMembers(teamMembers);

  return response;
}
    // =========================================
    // GET USER BY ID
    // =========================================
    @Override
    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(Long id) {

        if (id == null || id <= 0)
            throw new IllegalArgumentException(
                    "User ID must be a positive number.");

        User loggedInUser = getAuthenticatedUser();

        User targetUser = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found with id: " + id));

        UserRole role = loggedInUser.getRole();

        if (role == UserRole.ADMIN)
            return toUserResponseDTO(targetUser);

        if (targetUser.getId().equals(loggedInUser.getId()))
            return toUserResponseDTO(targetUser);

        if (role == UserRole.TEAM_LEAD) {

            boolean isMySales =
                    targetUser.getReportsTo() != null
                    && targetUser.getReportsTo().getId()
                            .equals(loggedInUser.getId())
                    && targetUser.getRole() == UserRole.SALES;

            if (!isMySales)
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only view your team members");

            return toUserResponseDTO(targetUser);
        }

        if (role == UserRole.MANAGER) {

            boolean isInHierarchy =
                    isUserInMyHierarchy(targetUser, loggedInUser);

            if (!isInHierarchy)
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only view your team members");

            return toUserResponseDTO(targetUser);
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not allowed to view this user");
    }

    // =========================================
    // GET MANAGER TEAM
    // =========================================
    
 // =========================================
 // GET TEAM MEMBERS BASED ON LOGGED-IN ROLE
 // =========================================
 @Override
 @Transactional(readOnly = true)
 public List<UserResponseDTO> getManagerTeam() {

     User loggedInUser = getAuthenticatedUser();
     UserRole role = loggedInUser.getRole();

     List<User> teamMembers;

     if (role == UserRole.ADMIN || role == UserRole.MANAGER) {

         teamMembers = getUsersInHierarchy(loggedInUser)
                 .stream()
                 .filter(u -> !u.getId().equals(loggedInUser.getId()))
                 .toList();

     } else if (role == UserRole.TEAM_LEAD) {

         teamMembers = userRepository
                 .findByReportsTo_Id(loggedInUser.getId())
                 .stream()
                 .filter(u -> u.getRole() == UserRole.SALES)
                 .toList();

     } else {

         throw new ResponseStatusException(
                 HttpStatus.FORBIDDEN,
                 "You are not allowed to view team members"
         );
     }

     return teamMembers.stream()
             .map(this::toUserResponseDTO)
             .toList();
 }
    // =========================================
    // EDIT USER DETAILS
    // =========================================
    @Override
    public UserResponseDTO updateUser(
            Long userId,
            UserRequestDTO request) {

        if (userId == null || userId <= 0)
            throw new IllegalArgumentException("Invalid User ID.");

        if (request == null)
            throw new IllegalArgumentException("User request is required.");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (request.getFirstName() == null
                || request.getFirstName().isBlank())
            throw new IllegalArgumentException("First name is required.");

        if (request.getEmail() == null
                || request.getEmail().isBlank())
            throw new IllegalArgumentException("Email is required.");

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailAndIdNot(email, userId))
            throw new IllegalArgumentException(
                    "Email is already registered.");

        String mobile = normalizeMobile(request.getMobile());

        if (mobile != null
                && userRepository.existsByMobileAndIdNot(mobile, userId))
            throw new IllegalArgumentException(
                    "Mobile number is already registered.");

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(normalizeName(request.getLastName()));
        user.setEmail(email);
        user.setMobile(mobile);
        user.setEmployeeCode(normalizeName(request.getEmployeeCode()));
        user.setDesignation(normalizeName(request.getDesignation()));
        user.setDepartment(normalizeName(request.getDepartment()));
        user.setJoiningDate(request.getJoiningDate());
        user.setEmploymentType(normalizeName(request.getEmploymentType()));
        user.setAlternateMobile(normalizeMobile(request.getAlternateMobile()));
        user.setWorkLocation(normalizeName(request.getWorkLocation()));
        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // CHANGE USER ROLE
    // =========================================
    @Override
    public UserResponseDTO changeUserRole(Long userId, String role) {

        if (userId == null || userId <= 0)
            throw new IllegalArgumentException("Invalid User ID.");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        UserRole newRole = parseRole(role);

        if (user.getRole() == newRole)
            throw new IllegalArgumentException(
                    "User already has this role.");

        if (user.getRole() == UserRole.ADMIN
                && newRole != UserRole.ADMIN
                && userRepository.countByRole(UserRole.ADMIN) <= 1) {

            throw new IllegalArgumentException(
                    "Cannot change the last ADMIN role.");
        }

        User supervisor = user.getReportsTo();

        validateParentRole(newRole, supervisor);
        validateDescendantRoles(user, newRole);

        Role roleEntity = findRole(newRole);

        user.setRole(newRole);
        user.setRoleEntity(roleEntity);

        return toUserResponseDTO(userRepository.save(user));
    }

    
 // =========================================
 // CREATE USER WITH PROFILE PHOTO
 // =========================================
 @Override
 public UserResponseDTO createUserWithPhoto(
         UserRequestDTO request,
         MultipartFile photo) {

     UserResponseDTO response = createUser(request);

     if (photo == null || photo.isEmpty()) {
         return response;
     }

     return updateProfilePhoto(response.getId(), photo);
 }

 // =========================================
 // UPDATE USER WITH PROFILE PHOTO
 // =========================================
 @Override
 public UserResponseDTO updateUserWithPhoto(
         Long userId,
         UserRequestDTO request,
         MultipartFile photo) {

     updateUser(userId, request);

     if (photo == null || photo.isEmpty()) {

         User updatedUser = userRepository.findById(userId)
                 .orElseThrow(() -> new ResponseStatusException(
                         HttpStatus.NOT_FOUND,
                         "User not found."));

         return toUserResponseDTO(updatedUser);
     }

     return updateProfilePhoto(userId, photo);
 }
 // =========================================
 // UPDATE PROFILE PHOTO
 // =========================================
 @Override
 public UserResponseDTO updateProfilePhoto(
         Long userId,
         MultipartFile photo) {

     if (userId == null || userId <= 0) {
         throw new IllegalArgumentException("Invalid User ID.");
     }

     validateProfilePhoto(photo);

     User user = userRepository.findById(userId)
             .orElseThrow(() -> new ResponseStatusException(
                     HttpStatus.NOT_FOUND,
                     "User not found."));

     String oldPhotoUrl = user.getProfilePhotoUrl();

     try {
         Path uploadDirectory = Paths.get(profilePhotoDirectory)
                 .toAbsolutePath()
                 .normalize();

         Files.createDirectories(uploadDirectory);

         String extension = "image/png".equals(photo.getContentType())
                 ? ".png" : ".jpg";

         String fileName = UUID.randomUUID() + extension;

         Path targetPath = uploadDirectory.resolve(fileName).normalize();

         if (!targetPath.startsWith(uploadDirectory)) {
             throw new ResponseStatusException(
                     HttpStatus.BAD_REQUEST,
                     "Invalid photo file path.");
         }

         Files.copy(
                 photo.getInputStream(),
                 targetPath,
                 StandardCopyOption.REPLACE_EXISTING
         );

         user.setProfilePhotoUrl(
                 "/uploads/profile-photos/" + fileName
         );

         userRepository.save(user);

         // Delete previous photo only after new photo is saved.
         deleteStoredProfilePhoto(oldPhotoUrl);

         return toUserResponseDTO(user);

     } catch (IOException ex) {
         throw new ResponseStatusException(
                 HttpStatus.INTERNAL_SERVER_ERROR,
                 "Unable to upload profile photo.",
                 ex
         );
     }
 }
 private void deleteStoredProfilePhoto(String photoUrl) {

	    if (photoUrl == null || photoUrl.isBlank()) {
	        return;
	    }

	    String prefix = "/uploads/profile-photos/";

	    if (!photoUrl.startsWith(prefix)) {
	        return;
	    }

	    String fileName = photoUrl.substring(prefix.length());

	    if (fileName.isBlank()
	            || fileName.contains("/")
	            || fileName.contains("\\")
	            || fileName.contains("..")) {
	        return;
	    }

	    try {

	        Path uploadDirectory = Paths.get(profilePhotoDirectory)
	                .toAbsolutePath()
	                .normalize();

	        Path filePath = uploadDirectory.resolve(fileName).normalize();

	        if (filePath.startsWith(uploadDirectory)) {
	            Files.deleteIfExists(filePath);
	        }

	    } catch (IOException ex) {

	        // Ignore old photo deletion failure.
	    }
	}

 // =========================================
 // REMOVE PROFILE PHOTO
 // =========================================
 @Override
 public UserResponseDTO removeProfilePhoto(Long userId) {

     if (userId == null || userId <= 0) {
         throw new IllegalArgumentException("Invalid User ID.");
     }

     User user = userRepository.findById(userId)
             .orElseThrow(() -> new ResponseStatusException(
                     HttpStatus.NOT_FOUND,
                     "User not found."));

     String oldPhotoUrl = user.getProfilePhotoUrl();

     user.setProfilePhotoUrl(null);
     userRepository.save(user);

     deleteStoredProfilePhoto(oldPhotoUrl);

     return toUserResponseDTO(user);
 }private void validateProfilePhoto(MultipartFile photo) {

	    if (photo == null || photo.isEmpty()) {
	        throw new IllegalArgumentException(
	                "Profile photo is required.");
	    }

	    if (photo.getSize() > 2 * 1024 * 1024) {
	        throw new IllegalArgumentException(
	                "Profile photo size must not exceed 2 MB.");
	    }

	    String contentType = photo.getContentType();

	    if (!"image/png".equalsIgnoreCase(contentType)
	            && !"image/jpeg".equalsIgnoreCase(contentType)) {

	        throw new IllegalArgumentException(
	                "Only PNG, JPG and JPEG images are allowed.");
	    }

	    try {

	        byte[] bytes = photo.getBytes();

	        boolean validPng =
	                bytes.length >= 8
	                && (bytes[0] & 0xFF) == 0x89
	                && bytes[1] == 0x50
	                && bytes[2] == 0x4E
	                && bytes[3] == 0x47;

	        boolean validJpeg =
	                bytes.length >= 3
	                && (bytes[0] & 0xFF) == 0xFF
	                && (bytes[1] & 0xFF) == 0xD8
	                && (bytes[2] & 0xFF) == 0xFF;

	        if (!validPng && !validJpeg) {
	            throw new IllegalArgumentException(
	                    "Invalid image file.");
	        }

	        if (("image/png".equalsIgnoreCase(contentType) && !validPng)
	                || ("image/jpeg".equalsIgnoreCase(contentType) && !validJpeg)) {

	            throw new IllegalArgumentException(
	                    "Image format does not match file content.");
	        }

	        if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) {
	            throw new IllegalArgumentException(
	                    "Uploaded file is not a valid image.");
	        }

	    } catch (IOException ex) {

	        throw new IllegalArgumentException(
	                "Unable to read profile photo.");
	    }
	}
    // =========================================
    // UPDATE HIERARCHY WITH HISTORY
    // =========================================
    @Override
    public UserResponseDTO updateUserHierarchy(
            Long userId,
            UpdateUserHierarchyRequestDTO request) {

        if (userId == null || userId <= 0)
            throw new IllegalArgumentException(
                    "User ID must be a positive number.");

        if (request == null)
            throw new IllegalArgumentException(
                    "Hierarchy request is required.");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found with id: " + userId));

        UserRole newRole = parseRole(request.getRole());
        Long supervisorId = request.getReportsToId();

        if (supervisorId != null && supervisorId.equals(userId))
            throw new IllegalArgumentException(
                    "A user cannot report to themselves.");

        if (user.getRole() == UserRole.ADMIN
                && newRole != UserRole.ADMIN
                && userRepository.countByRole(UserRole.ADMIN) <= 1) {

            throw new IllegalArgumentException(
                    "Cannot demote the last ADMIN.");
        }

        User supervisor = null;

        if (supervisorId != null) {

            supervisor = userRepository.findById(supervisorId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Supervisor not found with id: " + supervisorId));

            User current = supervisor;

            while (current != null) {

                if (current.getId().equals(userId))
                    throw new IllegalArgumentException(
                            "Circular reporting hierarchy is not allowed.");

                current = current.getReportsTo();
            }
        }

        validateParentRole(newRole, supervisor);
        validateDescendantRoles(user, newRole);

        Long oldSupervisorId =
                user.getReportsTo() != null
                        ? user.getReportsTo().getId()
                        : null;

        boolean supervisorChanged =
                (oldSupervisorId == null && supervisorId != null)
                || (oldSupervisorId != null
                        && !oldSupervisorId.equals(supervisorId));

        if (supervisorChanged) {

            LocalDateTime now = LocalDateTime.now();
            User loggedInUser = getAuthenticatedUser();

            historyRepository
                    .findByUserIdAndEndedAtIsNull(user.getId())
                    .ifPresent(oldRecord -> {
                        oldRecord.setEndedAt(now);
                        historyRepository.save(oldRecord);
                    });

            if (supervisor != null) {

                UserSupervisorHistory newRecord =
                        new UserSupervisorHistory();

                newRecord.setUser(user);
                newRecord.setSupervisor(supervisor);
                newRecord.setAssignedAt(now);
                newRecord.setChangedBy(loggedInUser);
                newRecord.setReason(
                        "Hierarchy Updated by " + loggedInUser.getRole());

                historyRepository.save(newRecord);
            }
        }

        Role roleEntity = findRole(newRole);

        user.setRole(newRole);
        user.setRoleEntity(roleEntity);
        user.setReportsTo(supervisor);

        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // DEACTIVATE USER
    // =========================================
    @Override
    public UserResponseDTO deactivateUser(
            Long userId,
            String reason) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if ("INACTIVE".equalsIgnoreCase(user.getStatus()))
            throw new IllegalArgumentException(
                    "User is already deactivated.");

        List<User> subordinates =
                userRepository.findByReportsTo_Id(userId);

        if (!subordinates.isEmpty())
            throw new IllegalArgumentException(
                    "Cannot deactivate. " + subordinates.size()
                    + " user(s) report to this user. Please reassign them first.");

        user.setStatus("INACTIVE");

        user.setDeactivatedAt(LocalDateTime.now());
        user.setDeactivationReason(
                reason == null || reason.isBlank()
                        ? "No Reason"
                        : reason.trim());

        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // REACTIVATE USER
    // =========================================
    @Override
    public UserResponseDTO reactivateUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if ("ACTIVE".equalsIgnoreCase(user.getStatus()))
            throw new IllegalArgumentException(
                    "User is already active.");

        user.setStatus("ACTIVE");
        user.setDeactivatedAt(null);
        user.setDeactivationReason(null);

        return toUserResponseDTO(userRepository.save(user));
    }

    // =========================================
    // PERMANENT DELETE USER
    // =========================================
    @Override
    public void deleteUser(Long userId) {

        if (userId == null || userId <= 0)
            throw new IllegalArgumentException("Invalid User ID.");

        User loggedInUser = getAuthenticatedUser();

        if (loggedInUser.getRole() != UserRole.ADMIN)
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN can delete users.");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."));

        if (loggedInUser.getId().equals(userId))
            throw new IllegalArgumentException(
                    "You cannot delete your own account.");

        if (user.getRole() == UserRole.ADMIN
                && userRepository.countByRole(UserRole.ADMIN) <= 1)
            throw new IllegalArgumentException(
                    "Cannot delete the last ADMIN.");

        if (!userRepository.findByReportsTo_Id(userId).isEmpty())
            throw new IllegalArgumentException(
                    "Cannot delete user. Reassign reporting team members first.");

        if (leadRepository.countByAssignedTo_Id(userId) > 0)
            throw new IllegalArgumentException(
                    "Cannot delete user. Reassign assigned Enquiries first.");

        if (historyRepository.existsByUser_IdOrSupervisor_IdOrChangedBy_Id(
                userId, userId, userId))
            throw new IllegalArgumentException(
                    "Cannot delete user. Supervisor history records exist.");

        if (notificationRepository.existsByUser_IdOrActor_Id(
                userId, userId))
            throw new IllegalArgumentException(
                    "Cannot delete user. Notification records exist.");

        if (chatMessageRepository.existsBySender_Id(userId))
            throw new IllegalArgumentException(
                    "Cannot delete user. Chat message history exists.");

        if (conversationRepository.existsByUserOne_IdOrUserTwo_Id(
                userId, userId))
            throw new IllegalArgumentException(
                    "Cannot delete user. Conversation history exists.");

        if (userLocationRepository.existsByUser_Id(userId))
            userLocationRepository.deleteByUser_Id(userId);

        userRepository.delete(user);
    }

    // =========================================
    // HIERARCHY HELPER
    // =========================================
    private List<User> getUsersInHierarchy(User manager) {

        List<User> allUsers =
                userRepository.findAllWithReportsTo();

        Set<Long> visibleIds = new HashSet<>();
        visibleIds.add(manager.getId());

        boolean changed;

        do {
            changed = false;

            for (User u : allUsers) {

                if (u.getReportsTo() != null
                        && visibleIds.contains(
                                u.getReportsTo().getId())) {

                    if (visibleIds.add(u.getId()))
                        changed = true;
                }
            }

        } while (changed);

        return allUsers.stream()
                .filter(u -> visibleIds.contains(u.getId()))
                .toList();
    }

    // =========================================
    // CHECK USER HIERARCHY
    // =========================================
    private boolean isUserInMyHierarchy(
            User target,
            User supervisor) {

        User current = target;
        Set<Long> visited = new HashSet<>();

        while (current != null) {

            if (current.getId().equals(supervisor.getId()))
                return true;

            if (!visited.add(current.getId()))
                return false;

            current = current.getReportsTo();
        }

        return false;
    }

    // =========================================
    // PARSE ROLE
    // =========================================
    private UserRole parseRole(String role) {

        if (role == null || role.isBlank())
            throw new IllegalArgumentException("Role is required.");

        try {
            return UserRole.valueOf(
                    role.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "Invalid role. Allowed: ADMIN, MANAGER, TEAM_LEAD, SALES.");
        }
    }

    // =========================================
    // FIND ROLE
    // =========================================
    private Role findRole(UserRole userRole) {

        return roleRepository.findByName(userRole.name())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role not found: " + userRole.name()));
    }

    // =========================================
    // NORMALIZE MOBILE
    // =========================================
    private String normalizeMobile(String mobile) {

        if (mobile == null || mobile.isBlank())
            return null;

        return mobile.trim();
    }

    // =========================================
    // NORMALIZE NAME
    // =========================================
    private String normalizeName(String name) {

        if (name == null || name.isBlank())
            return null;

        return name.trim();
    }

    // =========================================
    // USER RESPONSE DTO
    // =========================================
    private UserResponseDTO toUserResponseDTO(User user) {

        UserResponseDTO dto = new UserResponseDTO();

        dto.setId(user.getId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setMobile(user.getMobile());
        dto.setStatus(user.getStatus());

        // Employee profile details
        dto.setEmployeeCode(user.getEmployeeCode());
        dto.setProfilePhotoUrl(user.getProfilePhotoUrl());
        dto.setDesignation(user.getDesignation());
        dto.setDepartment(user.getDepartment());
        dto.setJoiningDate(user.getJoiningDate());
        dto.setEmploymentType(user.getEmploymentType());
        dto.setAlternateMobile(user.getAlternateMobile());
        dto.setWorkLocation(user.getWorkLocation());

        dto.setRole(
                user.getRole() != null
                        ? user.getRole().name()
                        : null
        );

        if (user.getReportsTo() != null) {

            dto.setReportsToId(user.getReportsTo().getId());

            String firstName = user.getReportsTo().getFirstName();
            String lastName = user.getReportsTo().getLastName();

            dto.setReportsToName(
                    ((firstName != null) ? firstName : "")
                    + " "
                    + ((lastName != null) ? lastName : "")
            );

        } else {

            dto.setReportsToId(null);
            dto.setReportsToName(null);
        }

        return dto;
    }
@Override
public int transferTeam(
        Long sourceSupervisorId,
        Long targetSupervisorId) {

    if (sourceSupervisorId == null || targetSupervisorId == null) {
        throw new IllegalArgumentException(
                "Both supervisor IDs are required.");
    }

    if (sourceSupervisorId.equals(targetSupervisorId)) {
        throw new IllegalArgumentException(
                "Cannot transfer team to the same supervisor.");
    }

    User sourceSupervisor = userRepository.findById(sourceSupervisorId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Current supervisor not found."));

    User targetSupervisor = userRepository.findById(targetSupervisorId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "New supervisor not found."));

    // Only MANAGER and TEAM_LEAD can transfer teams
    if (sourceSupervisor.getRole() != UserRole.MANAGER
            && sourceSupervisor.getRole() != UserRole.TEAM_LEAD) {

        throw new IllegalArgumentException(
                "Only MANAGER or TEAM_LEAD can transfer a team.");
    }

    // Both supervisors must have the same role
    if (sourceSupervisor.getRole() != targetSupervisor.getRole()) {
        throw new IllegalArgumentException(
                "New supervisor must have the same role as current supervisor.");
    }

    if (!"ACTIVE".equalsIgnoreCase(sourceSupervisor.getStatus())) {
        throw new IllegalArgumentException(
                "Current supervisor is inactive.");
    }

    if (!"ACTIVE".equalsIgnoreCase(targetSupervisor.getStatus())) {
        throw new IllegalArgumentException(
                "New supervisor is inactive.");
    }

    // Get only direct reporting members
    List<User> teamMembers =
            userRepository.findByReportsTo_Id(sourceSupervisorId);

    if (teamMembers.isEmpty()) {
        throw new IllegalArgumentException(
                "No team members available for transfer.");
    }

    User loggedInUser = getAuthenticatedUser();

    LocalDateTime now = LocalDateTime.now();

    for (User member : teamMembers) {

        // Validate hierarchy compatibility
        validateParentRole(member.getRole(), targetSupervisor);

        // Close previous supervisor history
        historyRepository
                .findByUserIdAndEndedAtIsNull(member.getId())
                .ifPresent(oldRecord -> {
                    oldRecord.setEndedAt(now);
                    historyRepository.save(oldRecord);
                });

        // Create new supervisor history
        UserSupervisorHistory newRecord =
                new UserSupervisorHistory();

        newRecord.setUser(member);
        newRecord.setSupervisor(targetSupervisor);
        newRecord.setAssignedAt(now);
        newRecord.setChangedBy(loggedInUser);
        newRecord.setReason(
                "Complete Team Transfer from "
                + sourceSupervisor.getFirstName()
                + " " + sourceSupervisor.getLastName()
                + " to "
                + targetSupervisor.getFirstName()
                + " " + targetSupervisor.getLastName()
        );

        historyRepository.save(newRecord);

        // Update reporting relationship
        member.setReportsTo(targetSupervisor);
    }

    userRepository.saveAll(teamMembers);

    return teamMembers.size();
}


    // =========================================
    // VALIDATE PARENT ROLE
    // =========================================
    private void validateParentRole(
            UserRole role,
            User supervisor) {

        if (role == UserRole.ADMIN) {

            if (supervisor != null)
                throw new IllegalArgumentException(
                        "An ADMIN is top-level and must not report to any user.");

            return;
        }

        if (supervisor == null)
            return;

        UserRole parentRole = supervisor.getRole();

        if (role == UserRole.MANAGER
                && parentRole != UserRole.ADMIN)
            throw new IllegalArgumentException(
                    "A MANAGER must report to an ADMIN.");

        if (role == UserRole.TEAM_LEAD
                && parentRole != UserRole.MANAGER)
            throw new IllegalArgumentException(
                    "A TEAM_LEAD must report to a MANAGER.");

        if (role == UserRole.SALES
                && parentRole != UserRole.TEAM_LEAD
                && parentRole != UserRole.MANAGER)
            throw new IllegalArgumentException(
                    "A SALES must report to a MANAGER or a TEAM_LEAD.");
    }

    // =========================================
    // REQUIRED CHILD ROLE
    // =========================================
    private UserRole requiredChildRole(UserRole role) {

        return switch (role) {
            case ADMIN -> UserRole.MANAGER;
            case MANAGER -> UserRole.TEAM_LEAD;
            case TEAM_LEAD -> UserRole.SALES;
            case SALES -> null;
        };
    }

    // =========================================
    // VALIDATE DESCENDANT ROLES
    // =========================================
    private void validateDescendantRoles(
            User user,
            UserRole newRole) {

        UserRole requiredChild = requiredChildRole(newRole);

        List<User> children =
                userRepository.findByReportsTo_Id(user.getId());

        if (requiredChild == null) {

            if (!children.isEmpty())
                throw new IllegalArgumentException(
                        "Cannot change this user to " + newRole
                        + " because " + children.size()
                        + " user(s) report to them.");

            return;
        }

        for (User child : children) {

            if (child.getRole() != requiredChild)
                throw new IllegalArgumentException(
                        "Cannot change this user to " + newRole
                        + " because " + child.getFirstName()
                        + " " + child.getLastName()
                        + " (role " + child.getRole()
                        + ") reports to them.");
        }
    }
}
