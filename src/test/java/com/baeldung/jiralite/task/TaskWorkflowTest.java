package com.baeldung.jiralite.task;

import com.baeldung.jiralite.user.Role;
import com.baeldung.jiralite.web.ConflictException;
import com.baeldung.jiralite.web.ForbiddenException;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaskWorkflowTest {

    private static final Set<Role> DEFAULT_CLOSE_ROLES = Set.of(Role.MANAGER, Role.ADMIN);

    @Test
    void forwardStepsAreAllowed() {
        assertDoesNotThrow(
            () -> TaskWorkflow
                .validate(TaskStatus.OPEN, TaskStatus.IN_PROGRESS, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
        assertDoesNotThrow(
            () -> TaskWorkflow
                .validate(TaskStatus.IN_PROGRESS, TaskStatus.IN_REVIEW, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
        assertDoesNotThrow(
            () -> TaskWorkflow
                .validate(TaskStatus.IN_REVIEW, TaskStatus.DONE, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void skippingForwardStateIsRejected() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.OPEN, TaskStatus.DONE, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.IN_PROGRESS, TaskStatus.CLOSED, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void onlyManagerOrAdminCanClose() {
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.ADMIN, true, DEFAULT_CLOSE_ROLES)
        );
        assertThrows(
            ForbiddenException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void closeRequiresDoneSource() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.IN_REVIEW, TaskStatus.CLOSED, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void closeRolesRestrictedToConfiguredSet() {
        Set<Role> adminOnly = Set.of(Role.ADMIN);
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.ADMIN, true, adminOnly)
        );
        assertThrows(
            ForbiddenException.class,
            () -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.MANAGER, true, adminOnly)
        );
    }

    @Test
    void reopenIsManagerOnly() {
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
        assertThrows(
            ForbiddenException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void reopenMustGoToOpen() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.CLOSED, TaskStatus.IN_PROGRESS, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void backwardsTransitionRejected() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.IN_PROGRESS, TaskStatus.OPEN, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void noOpRejected() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.OPEN, TaskStatus.OPEN, Role.DEVELOPER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void reopenSucceedsForManagerWhenEnabled() {
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, true, DEFAULT_CLOSE_ROLES)
        );
    }

    @Test
    void reopenRejectedWithConflictWhenDisabledEvenForManager() {
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, false, DEFAULT_CLOSE_ROLES)
        );
        assertThrows(
            ConflictException.class,
            () -> TaskWorkflow
                .validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.ADMIN, false, DEFAULT_CLOSE_ROLES)
        );
    }
}
