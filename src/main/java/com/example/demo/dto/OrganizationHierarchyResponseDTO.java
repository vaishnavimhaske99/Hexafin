package com.example.demo.dto;

import java.util.List;

public class OrganizationHierarchyResponseDTO {

    private List<UserResponseDTO> ancestors;
    private UserResponseDTO currentUser;
    private List<UserResponseDTO> teamMembers;

    public List<UserResponseDTO> getAncestors() {
        return ancestors;
    }

    public void setAncestors(List<UserResponseDTO> ancestors) {
        this.ancestors = ancestors;
    }

    public UserResponseDTO getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserResponseDTO currentUser) {
        this.currentUser = currentUser;
    }

    public List<UserResponseDTO> getTeamMembers() {
        return teamMembers;
    }

    public void setTeamMembers(List<UserResponseDTO> teamMembers) {
        this.teamMembers = teamMembers;
    }
}