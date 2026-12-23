
package com.example.demo.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.DashboardResponseDTO;
import com.example.demo.dto.ManagerDashboardResponseDTO;
import com.example.demo.entity.User;
import com.example.demo.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // =====================================================
    // MANAGER DASHBOARD
    // =====================================================

    @GetMapping("/manager")
    @PreAuthorize("hasRole('MANAGER')")
    public ManagerDashboardResponseDTO getManagerDashboard(
            @AuthenticationPrincipal User loggedInUser) {

        return dashboardService.getManagerDashboard(
                loggedInUser.getId()
        );
    }

    // =====================================================
    // ADMIN DASHBOARD
    // =====================================================

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardResponseDTO getAdminDashboard() {

        return dashboardService.getAdminDashboard();
    }

    // =====================================================
    // SALES DASHBOARD
    // =====================================================

    @GetMapping("/sales/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','TEAM_LEAD','SALES')")
    public DashboardResponseDTO getSalesDashboard(
            @PathVariable Long userId) {

        return dashboardService.getSalesDashboard(userId);
    }
}
