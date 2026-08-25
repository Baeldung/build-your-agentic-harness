package com.baeldung.jiralite.task;

import java.time.LocalDate;

public record TaskFilter(
                         TaskStatus status,
                         TaskPriority priority,
                         Long assignee,
                         Long sprint,
                         Boolean backlog,
                         Long projectId,
                         LocalDate dueBefore,
                         LocalDate dueAfter,
                         String q,
                         String sort) {
}
