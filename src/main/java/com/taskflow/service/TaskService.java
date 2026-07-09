package com.taskflow.service;

import com.taskflow.dto.TaskDtos.TaskRequest;
import com.taskflow.dto.TaskDtos.TaskResponse;
import com.taskflow.entity.Task;
import com.taskflow.entity.TaskStatus;
import com.taskflow.entity.User;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;

    @Transactional
    public TaskResponse create(User owner, TaskRequest request) {
        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .status(request.status() != null ? request.status() : TaskStatus.TODO)
                .owner(owner)
                .build();

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> list(User owner, TaskStatus status, Pageable pageable) {
        Page<Task> page = status != null
                ? taskRepository.findByOwnerIdAndStatus(owner.getId(), status, pageable)
                : taskRepository.findByOwnerId(owner.getId(), pageable);

        return page.map(TaskResponse::from);
    }

    @Transactional(readOnly = true)
    public TaskResponse getOne(User owner, UUID taskId) {
        return TaskResponse.from(findOwnedTaskOrThrow(owner, taskId));
    }

    @Transactional
    public TaskResponse update(User owner, UUID taskId, TaskRequest request) {
        Task task = findOwnedTaskOrThrow(owner, taskId);

        task.setTitle(request.title());
        task.setDescription(request.description());
        if (request.status() != null) {
            task.setStatus(request.status());
        }

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public void delete(User owner, UUID taskId) {
        Task task = findOwnedTaskOrThrow(owner, taskId);
        taskRepository.delete(task);
    }

    private Task findOwnedTaskOrThrow(User owner, UUID taskId) {
        return taskRepository.findByIdAndOwnerId(taskId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + taskId));
    }
}
