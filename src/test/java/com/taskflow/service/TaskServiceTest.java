package com.taskflow.service;

import com.taskflow.dto.TaskDtos.TaskRequest;
import com.taskflow.dto.TaskDtos.TaskResponse;
import com.taskflow.entity.Task;
import com.taskflow.entity.TaskStatus;
import com.taskflow.entity.User;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(UUID.randomUUID()).email("dev@taskflow.io").name("Dev").password("hashed").build();
    }

    @Test
    void create_savesTaskWithDefaultStatus() {
        TaskRequest request = new TaskRequest("Write README", "Explain the architecture", null);
        Task saved = Task.builder().id(UUID.randomUUID()).title(request.title())
                .description(request.description()).status(TaskStatus.TODO).owner(owner).build();

        when(taskRepository.save(any(Task.class))).thenReturn(saved);

        TaskResponse response = taskService.create(owner, request);

        assertThat(response.title()).isEqualTo("Write README");
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        verify(taskRepository, times(1)).save(any(Task.class));
    }

    @Test
    void getOne_throwsWhenTaskNotOwnedOrMissing() {
        UUID missingId = UUID.randomUUID();
        when(taskRepository.findByIdAndOwnerId(missingId, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getOne(owner, missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_changesFieldsOnExistingTask() {
        UUID taskId = UUID.randomUUID();
        Task existing = Task.builder().id(taskId).title("Old title").status(TaskStatus.TODO).owner(owner).build();
        TaskRequest request = new TaskRequest("New title", "Updated desc", TaskStatus.IN_PROGRESS);

        when(taskRepository.findByIdAndOwnerId(taskId, owner.getId())).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse response = taskService.update(owner, taskId, request);

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }
}
