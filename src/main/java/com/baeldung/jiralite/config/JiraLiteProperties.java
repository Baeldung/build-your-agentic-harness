package com.baeldung.jiralite.config;

import com.baeldung.jiralite.task.TaskPriority;
import com.baeldung.jiralite.task.TaskSortField;
import com.baeldung.jiralite.user.Role;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiralite")
public record JiraLiteProperties(Jwt jwt, Tasks tasks, Workflow workflow) {

    public record Jwt(String secret, long expirationMinutes) {
    }

    public record Tasks(
                        TaskPriority defaultPriority,
                        int titleMaxLength,
                        boolean requireDueDateForCritical,
                        TaskSortField defaultSort) {
    }

    public record Workflow(boolean reopenEnabled, Set<Role> closeRoles) {
    }
}
