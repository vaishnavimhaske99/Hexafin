package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.DashboardResponseDTO;
import com.example.demo.dto.TeamLeadDashboardSummaryDTO;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // ADMIN DASHBOARD
    @GetMapping("/admin")
    public DashboardResponseDTO getAdminDashboard() {
        return dashboardService.getAdminDashboard();
    }

    // SALES DASHBOARD
    @GetMapping("/sales/{userId}")
    public DashboardResponseDTO getSalesDashboard(
            @PathVariable Long userId) {

        return dashboardService.getSalesDashboard(userId);
    }

    // TEAM LEAD DASHBOARD SUMMARY
    @GetMapping("/team-lead/summary")
    @PreAuthorize("hasRole('TEAM_LEAD')")
    public TeamLeadDashboardSummaryDTO getTeamLeadDashboard(
            Authentication authentication) {

        if (authentication == null
                || !(authentication.getPrincipal() instanceof User)) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user not found"
            );
        }

        User loggedInUser = (User) authentication.getPrincipal();

        if (loggedInUser.getRole() != UserRole.TEAM_LEAD) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only Team Leader can access this dashboard"
            );
        }

        return dashboardService.getTeamLeadDashboard(
                loggedInUser.getId()
        );
    }
}