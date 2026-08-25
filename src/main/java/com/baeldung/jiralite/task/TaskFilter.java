package com.baeldung.jiralite.task;

public record TaskFilter(
                         TaskStatus status,
                         TaskPriority priority,
                         Long assignee,
                         Long sprint,
                         Boolean backlog,
                         Long projectId,
                         String sort) {
}
