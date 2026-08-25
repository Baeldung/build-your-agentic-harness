package com.baeldung.jiralite.task;

import com.baeldung.jiralite.user.Role;
import com.baeldung.jiralite.web.ConflictException;
import com.baeldung.jiralite.web.ForbiddenException;
import java.util.Set;

final class TaskWorkflow {

    private TaskWorkflow() {
    }

    static void validate(TaskStatus from, TaskStatus to, Role actorRole, boolean reopenEnabled, Set<Role> closeRoles) {
        if (from == to) {
            throw new ConflictException("Task is already in " + to);
        }
        if (to == TaskStatus.CLOSED) {
            validateClose(from, actorRole, closeRoles);
            return;
        }
        if (from == TaskStatus.CLOSED) {
            validateReopen(to, actorRole, reopenEnabled);
            return;
        }
        if (!isForwardStep(from, to)) {
            throw new ConflictException("Invalid transition from " + from + " to " + to);
        }
    }

    private static void validateClose(TaskStatus from, Role actorRole, Set<Role> closeRoles) {
        if (!closeRoles.contains(actorRole)) {
            throw new ForbiddenException("Only " + closeRoles + " can perform transitioning to CLOSED");
        }
        if (from != TaskStatus.DONE) {
            throw new ConflictException("Only DONE tasks can be CLOSED");
        }
    }

    private static void validateReopen(TaskStatus to, Role actorRole, boolean reopenEnabled) {
        if (to != TaskStatus.OPEN) {
            throw new ConflictException("CLOSED tasks can only be reopened to OPEN");
        }
        if (!reopenEnabled) {
            throw new ConflictException("Reopening tasks is disabled");
        }
        requireManagerOrAdmin(actorRole, "reopening a task");
    }

    private static boolean isForwardStep(TaskStatus from, TaskStatus to) {
        return nextOf(from) == to;
    }

    private static TaskStatus nextOf(TaskStatus status) {
        return switch (status) {
            case OPEN -> TaskStatus.IN_PROGRESS;
            case IN_PROGRESS -> TaskStatus.IN_REVIEW;
            case IN_REVIEW -> TaskStatus.DONE;
            default -> null;
        };
    }

    private static void requireManagerOrAdmin(Role role, String action) {
        if (role != Role.ADMIN && role != Role.MANAGER) {
            throw new ForbiddenException("Only MANAGER or ADMIN can perform " + action);
        }
    }
}
