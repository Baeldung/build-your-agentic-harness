package com.baeldung.jiralite.task;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.baeldung.jiralite.IntegrationTestBase;
import com.baeldung.jiralite.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "jiralite.tasks.require-due-date-for-critical=true")
class TaskRequireDueDateForCriticalIntegrationTest extends IntegrationTestBase {

    private long createProjectAs(String token, String name) throws Exception {
        return parse(mvc.perform(postAs("/api/projects", token, "{\"name\":\"" + name + "\"}")).andReturn())
            .get("id")
            .asLong();
    }

    private long createTaskAs(String token, long projectId, String priority) throws Exception {
        return parse(
            mvc.perform(
                postAs(
                    "/api/tasks",
                    token,
                    "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"" + priority + "\"}"
                )
            )
                .andReturn()
        )
            .get("id")
            .asLong();
    }

    @Test
    void criticalTaskWithNoDueDateIsRejectedOnCreate() throws Exception {
        long mgrId = register("tcrit1", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tcrit1", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"CRITICAL\"}"
            )
        )
            .andExpect(status().isBadRequest());
    }

    @Test
    void criticalTaskWithDueDateIsAcceptedOnCreate() throws Exception {
        long mgrId = register("tcrit2", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tcrit2", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"CRITICAL\",\"dueDate\":\"2026-08-01\"}"
            )
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.priority").value("CRITICAL"));
    }

    @Test
    void criticalTaskWithoutExplicitPriorityUsesConfiguredDefaultAndIsChecked() throws Exception {
        long mgrId = register("tcrit3", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tcrit3", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        // No explicit priority: relies on the configured default. Since this test's
        // application.yml default-priority is MEDIUM, this asserts non-CRITICAL
        // defaults are unaffected by the flag.
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\"}"
            )
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void criticalTaskWithNoDueDateIsRejectedOnUpdate() throws Exception {
        long mgrId = register("tcrit4", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tcrit4", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long taskId = createTaskAs(mgrToken, projectId, "LOW");

        mvc.perform(
            putAs(
                "/api/tasks/" + taskId,
                mgrToken,
                "{\"title\":\"T\",\"priority\":\"CRITICAL\"}"
            )
        )
            .andExpect(status().isBadRequest());
    }

    @Test
    void criticalTaskWithDueDateIsAcceptedOnUpdate() throws Exception {
        long mgrId = register("tcrit5", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tcrit5", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long taskId = createTaskAs(mgrToken, projectId, "LOW");

        mvc.perform(
            putAs(
                "/api/tasks/" + taskId,
                mgrToken,
                "{\"title\":\"T\",\"priority\":\"CRITICAL\",\"dueDate\":\"2026-08-01\"}"
            )
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.priority").value("CRITICAL"));
    }
}
