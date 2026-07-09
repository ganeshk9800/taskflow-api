package com.taskflow.controller;

import com.taskflow.dto.TaskDtos.TaskRequest;
import com.taskflow.dto.TaskDtos.TaskResponse;
import com.taskflow.entity.TaskStatus;
import com.taskflow.entity.User;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "CRUD operations on the authenticated user's tasks")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<TaskResponse> create(@AuthenticationPrincipal User user,
                                                @Valid @RequestBody TaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.create(user, request));
    }

    @GetMapping
    public ResponseEntity<Page<TaskResponse>> list(@AuthenticationPrincipal User user,
                                                     @RequestParam(required = false) TaskStatus status,
                                                     @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(taskService.list(user, status, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getOne(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return ResponseEntity.ok(taskService.getOne(user, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> update(@AuthenticationPrincipal User user,
                                                @PathVariable UUID id,
                                                @Valid @RequestBody TaskRequest request) {
        return ResponseEntity.ok(taskService.update(user, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        taskService.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
