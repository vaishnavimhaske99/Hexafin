
package com.example.demo.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dto.OrganizationHierarchyResponseDTO;
import com.example.demo.dto.SignupRequestDTO;
import com.example.demo.dto.UpdateUserHierarchyRequestDTO;
import com.example.demo.dto.UserRequestDTO;
import com.example.demo.dto.UserResponseDTO;

public interface UserService {

    // CREATE USER
    UserResponseDTO createUser(UserRequestDTO request);

    UserResponseDTO createPublicUser(SignupRequestDTO request);

    // CREATE USER WITH PROFILE PHOTO
    UserResponseDTO createUserWithPhoto(
            UserRequestDTO request,
            MultipartFile photo
    );

    // GET USERS
    List<UserResponseDTO> getAllUsers();

    UserResponseDTO getUserById(Long id);

    // UPDATE USER
    UserResponseDTO updateUser(
            Long userId,
            UserRequestDTO request
    );

    UserResponseDTO updateUserWithPhoto(
            Long userId,
            UserRequestDTO request,
            MultipartFile photo
    );

    // PROFILE PHOTO
    UserResponseDTO updateProfilePhoto(
            Long userId,
            MultipartFile photo
    );

    UserResponseDTO removeProfilePhoto(Long userId);

    // ROLE MANAGEMENT
    UserResponseDTO changeUserRole(Long userId, String role);

    // REPORTING HIERARCHY
    List<UserResponseDTO> findByReportsToId(Long reportsToId);

    List<UserResponseDTO> getManagerTeam();

    UserResponseDTO updateUserHierarchy(
            Long userId,
            UpdateUserHierarchyRequestDTO request
    );

    // USER STATUS
    UserResponseDTO deactivateUser(Long userId, String reason);

    UserResponseDTO reactivateUser(Long userId);

    // TEAM MANAGEMENT
    int transferTeam(
            Long sourceSupervisorId,
            Long targetSupervisorId
    );

    OrganizationHierarchyResponseDTO getMyOrganization();

    List<UserResponseDTO> getAssignableSalesUsers();

    // DELETE USER
    void deleteUser(Long userId);
}
