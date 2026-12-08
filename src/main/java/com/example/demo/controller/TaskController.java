
package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.TaskRequestDTO;
import com.example.demo.dto.TaskResponseDTO;
import com.example.demo.dto.UpdateTaskRequestDTO;
import com.example.demo.dto.UpdateTaskStatusRequestDTO;
import com.example.demo.service.TaskService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // ADMIN: CREATE TASK
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaskResponseDTO> createTask(
            @Valid @RequestBody TaskRequestDTO request) {

        TaskResponseDTO response = taskService.createTask(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // ADMIN: GET ALL TASKS
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TaskResponseDTO>> getAllTasks() {

        return ResponseEntity.ok(taskService.getAllTasks());
    }

    // ADMIN / SALES: GET OWN TASKS
    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<List<TaskResponseDTO>> getMyTasks() {

        return ResponseEntity.ok(taskService.getMyTasks());
    }

    // ADMIN / SALES: GET TASK BY ID
    @GetMapping("/{id:\\d+}")
   
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<TaskResponseDTO> getTaskById(
            @PathVariable Long id) {

        return ResponseEntity.ok(taskService.getTaskById(id));
    }
    // ADMIN: UPDATE TASK DETAILS
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaskResponseDTO> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequestDTO request) {

        return ResponseEntity.ok(
                taskService.updateTask(id, request)
        );
    }

    // ADMIN: DELETE TASK
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteTask(
            @PathVariable Long id) {

        taskService.deleteTask(id);

        return ResponseEntity.ok("Task deleted successfully");
    }

    // ADMIN / SALES: UPDATE TASK STATUS
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<TaskResponseDTO> updateTaskStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskStatusRequestDTO request) {

        return ResponseEntity.ok(
                taskService.updateTaskStatus(id, request)
        );
    }
}
