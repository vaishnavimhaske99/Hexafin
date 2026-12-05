
package com.example.demo.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.CrmTaskRequestDTO;
import com.example.demo.dto.CrmTaskResponseDTO;
import com.example.demo.entity.CrmTask;
import com.example.demo.entity.Lead;
import com.example.demo.entity.User;
import com.example.demo.repository.CrmTaskRepository;
import com.example.demo.repository.LeadRepository;
import com.example.demo.repository.UserRepository;

@Service
public class CrmTaskService {

    private final CrmTaskRepository taskRepository;
    private final LeadRepository leadRepository;
    private final UserRepository userRepository;

    public CrmTaskService(
            CrmTaskRepository taskRepository,
            LeadRepository leadRepository,
            UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CrmTaskResponseDTO createTask(
            CrmTaskRequestDTO request, Long currentUserId) {

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        CrmTask task = new CrmTask();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setTaskType(request.getTaskType());
        task.setStartDate(request.getStartDate());
        task.setDueDate(request.getDueDate());
        task.setReminderAt(request.getReminderAt());

        task.setPriority(
                request.getPriority() == null
                ? "MEDIUM" : request.getPriority()
        );

        task.setStatus("TODO");
        task.setCreatedBy(currentUser);

        if (request.getLeadId() != null) {
            Lead lead = leadRepository.findById(request.getLeadId())
                    .orElseThrow(() -> new RuntimeException("Lead not found"));
            task.setLead(lead);
        }

        if (request.getAssignedToId() != null) {
            User assignedUser = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new RuntimeException("Assigned user not found"));
            task.setAssignedTo(assignedUser);
        } else {
            task.setAssignedTo(currentUser);
        }

        return toResponse(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<CrmTaskResponseDTO> getMyTasks(Long userId) {
        return taskRepository.findByAssignedTo_IdOrderByDueDateAsc(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CrmTaskResponseDTO> getTasksByLead(Long leadId) {
        return taskRepository.findByLead_IdOrderByDueDateAsc(leadId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private CrmTaskResponseDTO toResponse(CrmTask task) {

        CrmTaskResponseDTO response = new CrmTaskResponseDTO();

        response.setId(task.getId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setTaskType(task.getTaskType());

        if (task.getLead() != null) {
            response.setLeadId(task.getLead().getId());

            String firstName = task.getLead().getFirstName() == null
                    ? "" : task.getLead().getFirstName();

            String lastName = task.getLead().getLastName() == null
                    ? "" : task.getLead().getLastName();

            String leadName = (firstName + " " + lastName).trim();

            if (leadName.isEmpty()) {
                leadName = task.getLead().getCompanyName();
            }

            response.setLeadName(leadName);
        }

        if (task.getAssignedTo() != null) {
            response.setAssignedToId(task.getAssignedTo().getId());
            response.setAssignedToName(getUserName(task.getAssignedTo()));
        }

        if (task.getCreatedBy() != null) {
            response.setCreatedById(task.getCreatedBy().getId());
            response.setCreatedByName(getUserName(task.getCreatedBy()));
        }

        response.setStartDate(task.getStartDate());
        response.setDueDate(task.getDueDate());
        response.setReminderAt(task.getReminderAt());
        response.setPriority(task.getPriority());
        response.setStatus(task.getStatus());
        response.setCompletedAt(task.getCompletedAt());
        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());

        return response;
    }

    private String getUserName(User user) {
        String firstName = user.getFirstName() == null
                ? "" : user.getFirstName();

        String lastName = user.getLastName() == null
                ? "" : user.getLastName();

        return (firstName + " " + lastName).trim();
    }
}
