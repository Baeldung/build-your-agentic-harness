package com.baeldung.jiralite.config;

import com.baeldung.jiralite.task.TaskPriority;
import com.baeldung.jiralite.task.TaskSort;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jiralite")
public record JiraLiteProperties(Jwt jwt, Tasks tasks) {

    public record Jwt(String secret, long expirationMinutes) {}

    public record Tasks(TaskPriority defaultPriority, TaskSort defaultSort, int titleMaxLength) {}
}
