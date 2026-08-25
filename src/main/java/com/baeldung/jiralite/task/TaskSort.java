package com.baeldung.jiralite.task;

import java.util.Optional;

public enum TaskSort {

    ID("id"),
    TITLE("title"),
    STATUS("status"),
    PRIORITY("priority"),
    DUE_DATE("dueDate");

    private final String property;

    TaskSort(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static Optional<TaskSort> from(String value) {
        for (TaskSort sort : values()) {
            if (sort.name().equalsIgnoreCase(value)) {
                return Optional.of(sort);
            }
        }
        return Optional.empty();
    }
}
