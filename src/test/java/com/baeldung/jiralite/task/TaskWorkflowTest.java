package com.baeldung.jiralite.task;

import com.baeldung.jiralite.user.Role;
import com.baeldung.jiralite.web.ConflictException;
import com.baeldung.jiralite.web.ForbiddenException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaskWorkflowTest {

    @Test
    void forwardStepsAreAllowed() {
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.OPEN, TaskStatus.IN_PROGRESS, Role.DEVELOPER, true));
        assertDoesNotThrow(
            () -> TaskWorkflow.validate(TaskStatus.IN_PROGRESS, TaskStatus.IN_REVIEW, Role.DEVELOPER, true));
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.IN_REVIEW, TaskStatus.DONE, Role.DEVELOPER, true));
    }

    @Test
    void skippingForwardStateIsRejected() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.OPEN, TaskStatus.DONE, Role.MANAGER, true));
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.IN_PROGRESS, TaskStatus.CLOSED, Role.MANAGER, true));
    }

    @Test
    void onlyManagerOrAdminCanClose() {
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.MANAGER, true));
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.ADMIN, true));
        assertThrows(ForbiddenException.class,
            () -> TaskWorkflow.validate(TaskStatus.DONE, TaskStatus.CLOSED, Role.DEVELOPER, true));
    }

    @Test
    void closeRequiresDoneSource() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.IN_REVIEW, TaskStatus.CLOSED, Role.MANAGER, true));
    }

    @Test
    void reopenIsManagerOnly() {
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, true));
        assertThrows(ForbiddenException.class,
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.DEVELOPER, true));
    }

    @Test
    void reopenMustGoToOpen() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.IN_PROGRESS, Role.MANAGER, true));
    }

    @Test
    void backwardsTransitionRejected() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.IN_PROGRESS, TaskStatus.OPEN, Role.MANAGER, true));
    }

    @Test
    void noOpRejected() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.OPEN, TaskStatus.OPEN, Role.DEVELOPER, true));
    }

    @Test
    void reopenSucceedsForManagerWhenEnabled() {
        assertDoesNotThrow(() -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, true));
    }

    @Test
    void reopenRejectedWithConflictWhenDisabledEvenForManager() {
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.MANAGER, false));
        assertThrows(ConflictException.class,
            () -> TaskWorkflow.validate(TaskStatus.CLOSED, TaskStatus.OPEN, Role.ADMIN, false));
    }
}
