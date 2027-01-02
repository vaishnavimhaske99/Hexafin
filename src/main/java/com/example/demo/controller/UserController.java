
package com.example.demo.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.OrganizationHierarchyResponseDTO;
import com.example.demo.dto.TransferTeamRequestDTO;
import com.example.demo.dto.UpdateUserHierarchyRequestDTO;
import com.example.demo.dto.UserRequestDTO;
import com.example.demo.dto.UserResponseDTO;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ADMIN - Add User
 // ADMIN - Add User without Photo
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO createUser(
            @Valid @RequestBody UserRequestDTO request) {

        return userService.createUser(request);
    }

    // ADMIN - Add User with Profile Photo
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO createUserWithPhoto(
            @Valid @RequestPart("user") UserRequestDTO request,
            @RequestPart(value = "photo", required = false) MultipartFile photo) {

        return userService.createUserWithPhoto(request, photo);
    }
 // Logged-in User - Own Profile
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UserResponseDTO getMyProfile(Authentication authentication) {
        Long userId = getAuthenticatedUserId(authentication);
        return userService.getUserById(userId);
    }

    // Logged-in User - Update Own Profile Photo
    @PutMapping(
        value = "/me/profile-photo",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("isAuthenticated()")
    public UserResponseDTO updateMyProfilePhoto(
            @RequestPart("photo") MultipartFile photo,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);
        return userService.updateProfilePhoto(userId, photo);
    }

    // Logged-in User - Remove Own Profile Photo
    @DeleteMapping("/me/profile-photo")
    @PreAuthorize("isAuthenticated()")
    public UserResponseDTO removeMyProfilePhoto(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);
        return userService.removeProfilePhoto(userId);
    }

    // Common authenticated user helper
    private Long getAuthenticatedUserId(Authentication authentication) {

        Object principal = authentication.getPrincipal();

        if (principal instanceof User) {
            return ((User) principal).getId();
        }

        throw new IllegalStateException(
            "Authenticated principal is not a User object"
        );
    }
    // ADMIN, MANAGER, TEAM_LEAD - Users by Reporting Manager
    @GetMapping("/reports-to/{teamLeadId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public List<UserResponseDTO> getUsersByReportsTo(
            @PathVariable Long teamLeadId) {
        return userService.findByReportsToId(teamLeadId);
    }

    // ADMIN, MANAGER, TEAM_LEAD - Team Members
    @GetMapping("/team")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public List<UserResponseDTO> getManagerTeam() {
        return userService.getManagerTeam();
    }

    // ADMIN, MANAGER, TEAM_LEAD - View All Users
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public List<UserResponseDTO> getAllUsers() {
        return userService.getAllUsers();
    }

    // ADMIN, MANAGER, TEAM_LEAD - View User by ID
    @GetMapping("/{id:[0-9]+}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public UserResponseDTO getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }
    // ADMIN - Edit User Details
 // ADMIN - Edit User Details without Photo
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequestDTO request) {

        return userService.updateUser(id, request);
    }

    // ADMIN - Edit User Details with Photo
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO updateUserWithPhoto(
            @PathVariable Long id,
            @Valid @RequestPart("user") UserRequestDTO request,
            @RequestPart(value = "photo", required = false) MultipartFile photo) {

        return userService.updateUserWithPhoto(id, request, photo);
    }
    // ADMIN - Change User Role
    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO changeUserRole(
            @PathVariable Long id,
            @RequestParam String role) {
        return userService.changeUserRole(id, role);
    }

    // ADMIN - Update Reporting Hierarchy
    @PutMapping("/{id}/hierarchy")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO updateUserHierarchy(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserHierarchyRequestDTO request) {
        return userService.updateUserHierarchy(id, request);
    }

    // ADMIN - Deactivate User
    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO deactivateUser(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "No Reason")
            String reason) {
        return userService.deactivateUser(id, reason);
    }

    // ADMIN - Activate User
    @PutMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO reactivateUser(@PathVariable Long id) {
        return userService.reactivateUser(id);
    }

    // ADMIN - Permanently Delete User
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
    }
 // =========================================
 // ADMIN - TRANSFER COMPLETE TEAM
 // =========================================
 @PutMapping("/{id}/transfer-team")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<?> transferTeam(
         @PathVariable Long id,
         @Valid @RequestBody TransferTeamRequestDTO request) {

     int transferredCount = userService.transferTeam(
             id,
             request.getTargetSupervisorId()
     );

     return ResponseEntity.ok(
             java.util.Map.of(
                     "message", "Team transferred successfully.",
                     "transferredCount", transferredCount
             )
     );
 }
 // =========================================
 // TEAM LEADER - MY ORGANIZATION
 // =========================================
 @GetMapping("/my-organization")
 @PreAuthorize("hasRole('TEAM_LEAD')")
 public OrganizationHierarchyResponseDTO getMyOrganization() {

     return userService.getMyOrganization();
 }
    
    @GetMapping("/team/assignable-sales")
    @PreAuthorize("hasRole('TEAM_LEAD')")
    public List<UserResponseDTO> getAssignableSalesUsers() {
        return userService.getAssignableSalesUsers();
    }
}
