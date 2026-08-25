package com.baeldung.jiralite.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class TaskPersistence {

    private final TaskRepository repository;
    private final TaskMapper mapper;

    public TaskPersistence(TaskRepository repository, TaskMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public Task save(Task task) {
        return repository.save(task);
    }

    public TaskResponse toResponse(Task task) {
        return mapper.toResponse(task);
    }

    public List<TaskResponse> findAndMapTasks(List<Long> projectIds, TaskFilter filter, TaskSort sort) {
        return repository.findTasks(projectIds, filter, Sort.by(sort.property())).stream()
            .map(mapper::toResponse).toList();
    }

    public Optional<Task> findByIdLoaded(Long taskId) {
        return repository.findByIdLoaded(taskId);
    }
}
