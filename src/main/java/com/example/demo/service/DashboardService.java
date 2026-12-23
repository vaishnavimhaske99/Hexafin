package com.example.demo.service;

import com.example.demo.dto.DashboardResponseDTO;
import com.example.demo.dto.ManagerDashboardResponseDTO;
import com.example.demo.dto.TeamLeadDashboardSummaryDTO;

public interface DashboardService {

    DashboardResponseDTO getAdminDashboard();

    DashboardResponseDTO getSalesDashboard(Long userId);
    TeamLeadDashboardSummaryDTO getTeamLeadDashboard(Long userId);
 
    ManagerDashboardResponseDTO getManagerDashboard(Long managerId);
}