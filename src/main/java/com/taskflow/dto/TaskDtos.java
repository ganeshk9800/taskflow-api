package com.taskflow.dto;

import com.taskflow.entity.Task;
import com.taskflow.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public class TaskDtos {

    public record TaskRequest(
            @NotBlank(message = "Title is required") String title,
            String description,
            TaskStatus status
    ) {}

    public record TaskResponse(
            UUID id,
            String title,
            String description,
            TaskStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static TaskResponse from(Task task) {
            return new TaskResponse(
                    task.getId(),
                    task.getTitle(),
                    task.getDescription(),
                    task.getStatus(),
                    task.getCreatedAt(),
                    task.getUpdatedAt()
            );
        }
    }
}
