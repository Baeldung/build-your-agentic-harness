package com.baeldung.jiralite.task;

import com.baeldung.jiralite.audit.AuditEntityType;
import com.baeldung.jiralite.audit.AuditEventType;
import com.baeldung.jiralite.audit.AuditLogger;
import com.baeldung.jiralite.audit.AuditWrite;
import com.baeldung.jiralite.config.JiraLiteProperties;
import com.baeldung.jiralite.project.Project;
import com.baeldung.jiralite.project.ProjectService;
import com.baeldung.jiralite.user.Role;
import com.baeldung.jiralite.user.User;
import com.baeldung.jiralite.web.NotFoundException;
import com.baeldung.jiralite.web.ValidationException;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskPersistence persistence;
    private final ProjectService projectService;
    private final TaskAssociations associations;
    private final AuditLogger audit;
    private final TaskPriority defaultTaskPriority;
    private final int titleMaxLength;
    private final boolean requireDueDateForCritical;
    private final boolean reopenEnabled;
    private final Set<Role> closeRoles;
    private final TaskSortField defaultTaskSort;

    public TaskService(
        TaskPersistence persistence,
        ProjectService projectService,
        TaskAssociations associations,
        AuditLogger audit,
        JiraLiteProperties properties) {
        this.persistence = persistence;
        this.projectService = projectService;
        this.associations = associations;
        this.audit = audit;
        this.defaultTaskPriority = properties.tasks().defaultPriority();
        this.titleMaxLength = properties.tasks().titleMaxLength();
        this.requireDueDateForCritical = properties.tasks().requireDueDateForCritical();
        this.reopenEnabled = properties.workflow().reopenEnabled();
        this.closeRoles = properties.workflow().closeRoles();
        this.defaultTaskSort = properties.tasks().defaultSort();
    }

    @Transactional
    public TaskResponse createTask(CreateTaskRequest request) {
        validateTitleLength(request.title());
        Project project = projectService.loadVisibleProject(request.projectId());
        User reporter = audit.currentEntity();
        TaskPriority priority = request.priority() != null ? request.priority() : defaultTaskPriority;
        validateDueDateForCritical(priority, request.dueDate() != null);
        Task task = new Task(project, request.title(), request.description(), priority, reporter);
        associations.apply(task, request.assigneeId(), request.sprintId());
        task.setDueDate(request.dueDate());
        Task saved = persistence.save(task);
        audit.log(
            new AuditWrite(AuditEventType.TASK_CREATED, AuditEntityType.TASK, saved.getId(), project.getId(), null));
        return persistence.toResponse(saved);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, UpdateTaskRequest request) {
        validateTitleLength(request.title());
        validateDueDateForCritical(request.priority(), request.dueDate() != null);
        Task task = loadVisibleTask(taskId);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        associations.apply(task, request.assigneeId(), request.sprintId());
        task.setDueDate(request.dueDate());
        audit.log(
            new AuditWrite(
                AuditEventType.TASK_UPDATED,
                AuditEntityType.TASK,
                task.getId(),
                task.getProject().getId(),
                null));
        return persistence.toResponse(task);
    }

    @Transactional
    public TaskResponse transition(Long taskId, TaskStatus to) {
        Task task = loadVisibleTask(taskId);
        TaskStatus from = task.getStatus();
        TaskWorkflow.validate(from, to, audit.currentRole(), reopenEnabled, closeRoles);
        task.setStatus(to);
        audit.log(
            new AuditWrite(
                AuditEventType.TASK_STATUS_CHANGED,
                AuditEntityType.TASK,
                task.getId(),
                task.getProject().getId(),
                from + " -> " + to));
        return persistence.toResponse(task);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(Long taskId) {
        return persistence.toResponse(loadVisibleTask(taskId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(TaskFilter filter) {
        if (filter.projectId() != null) {
            projectService.requireVisible(filter.projectId());
        }
        List<Long> filterIds = resolveProjectIdFilter(filter.projectId());
        if (filterIds != null && filterIds.isEmpty()) {
            return List.of();
        }
        TaskSortField sortField = resolveSort(filter.sort());
        TaskFilter effectiveFilter = normalizeQuery(filter);
        return persistence.findAndMapTasks(filterIds, effectiveFilter, Sort.by(sortField.property()));
    }

    private TaskFilter normalizeQuery(TaskFilter filter) {
        if (filter.q() == null || !filter.q().isBlank()) {
            return filter;
        }
        return new TaskFilter(
            filter.status(),
            filter.priority(),
            filter.assignee(),
            filter.sprint(),
            filter.backlog(),
            filter.projectId(),
            filter.dueBefore(),
            filter.dueAfter(),
            null,
            filter.sort());
    }

    private TaskSortField resolveSort(String sortParam) {
        if (sortParam == null) {
            return defaultTaskSort;
        }
        return TaskSortField.fromQueryValue(sortParam)
            .orElseThrow(() -> new ValidationException("Unknown sort value: " + sortParam));
    }

    private void validateTitleLength(String title) {
        if (title.length() > titleMaxLength) {
            throw new ValidationException("Task title must not exceed " + titleMaxLength + " characters");
        }
    }

    private void validateDueDateForCritical(TaskPriority priority, boolean hasDueDate) {
        if (requireDueDateForCritical && priority == TaskPriority.CRITICAL && !hasDueDate) {
            throw new ValidationException("Task due date is required for CRITICAL priority tasks");
        }
    }

    private List<Long> resolveProjectIdFilter(Long projectId) {
        if (audit.isAdmin()) {
            return projectId == null ? null : List.of(projectId);
        }
        List<Long> visible = projectService.visibleProjectIds();
        if (projectId == null) {
            return visible;
        }
        return visible.contains(projectId) ? List.of(projectId) : List.of();
    }

    public Task loadVisibleTask(Long taskId) {
        Task task = persistence.findByIdLoaded(taskId)
            .orElseThrow(() -> taskNotFound(taskId));
        try {
            projectService.requireVisible(task.getProject().getId());
        } catch (NotFoundException e) {
            throw taskNotFound(taskId);
        }
        return task;
    }

    private static NotFoundException taskNotFound(Long taskId) {
        return new NotFoundException("Task " + taskId + " not found");
    }
}
