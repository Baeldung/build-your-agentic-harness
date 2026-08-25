package com.baeldung.jiralite.task;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public enum TaskSortField {

    ID("id"),
    TITLE("title"),
    STATUS("status"),
    PRIORITY("priority"),
    DUE_DATE("dueDate");

    private static final Map<String, TaskSortField> BY_QUERY_VALUE = Map.of(
        "id", ID,
        "title", TITLE,
        "status", STATUS,
        "priority", PRIORITY,
        "duedate", DUE_DATE);

    private final String property;

    TaskSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static Optional<TaskSortField> fromQueryValue(String value) {
        return Optional.ofNullable(BY_QUERY_VALUE.get(value.toLowerCase(Locale.ROOT)));
    }
}
