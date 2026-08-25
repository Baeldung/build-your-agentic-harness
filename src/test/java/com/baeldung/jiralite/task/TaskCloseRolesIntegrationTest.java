package com.baeldung.jiralite.task;

import com.baeldung.jiralite.IntegrationTestBase;
import com.baeldung.jiralite.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jiralite.workflow.close-roles=ADMIN")
class TaskCloseRolesIntegrationTest extends IntegrationTestBase {

    private long createProjectAs(String token, String name) throws Exception {
        return parse(mvc.perform(postAs("/api/projects", token, "{\"name\":\"" + name + "\"}")).andReturn())
            .get("id")
            .asLong();
    }

    private long createDoneTaskAs(String token, long projectId, String title) throws Exception {
        long taskId = parse(
            mvc.perform(
                postAs(
                    "/api/tasks",
                    token,
                    "{\"projectId\":" + projectId + ",\"title\":\"" + title + "\",\"priority\":\"LOW\"}"
                )
            )
                .andReturn()
        )
            .get("id")
            .asLong();
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", token, "{\"status\":\"IN_PROGRESS\"}"));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", token, "{\"status\":\"IN_REVIEW\"}"));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", token, "{\"status\":\"DONE\"}"));
        return taskId;
    }

    @Test
    void managerIsRejectedWhenCloseRolesRestrictedToAdmin() throws Exception {
        long mgrId = register("tmgr40", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr40", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long taskId = createDoneTaskAs(mgrToken, projectId, "T");

        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"CLOSED\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminSucceedsWhenCloseRolesRestrictedToAdmin() throws Exception {
        long mgrId = register("tmgr41", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr41", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long taskId = createDoneTaskAs(mgrToken, projectId, "T");

        long adminId = register("tadmin41", "secret123");
        setRoleDirectly(adminId, Role.ADMIN);
        String adminToken = login("tadmin41", "secret123");
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", adminToken, "{\"status\":\"CLOSED\"}"))
            .andExpect(status().isNoContent());
    }
}
