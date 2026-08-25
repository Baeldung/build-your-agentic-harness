package com.baeldung.jiralite.task;

import com.baeldung.jiralite.IntegrationTestBase;
import com.baeldung.jiralite.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jiralite.workflow.reopen-enabled=false")
class TaskReopenDisabledIntegrationTest extends IntegrationTestBase {

    private long createProjectAs(String token, String name) throws Exception {
        return parse(mvc.perform(postAs("/api/projects", token, "{\"name\":\"" + name + "\"}")).andReturn())
            .get("id")
            .asLong();
    }

    @Test
    void managerReopenIsRejectedWhenToggleDisabledInConfiguration() throws Exception {
        long mgrId = register("tmgr20", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr20", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long taskId = parse(
            mvc.perform(
                postAs(
                    "/api/tasks",
                    mgrToken,
                    "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"LOW\"}"))
                .andReturn())
            .get("id")
            .asLong();

        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"IN_PROGRESS\"}"));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"IN_REVIEW\"}"));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"DONE\"}"));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"CLOSED\"}"));

        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"OPEN\"}"))
            .andExpect(status().isConflict());
    }
}
