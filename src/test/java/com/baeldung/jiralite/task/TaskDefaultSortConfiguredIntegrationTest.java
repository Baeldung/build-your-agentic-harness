package com.baeldung.jiralite.task;

import com.baeldung.jiralite.IntegrationTestBase;
import com.baeldung.jiralite.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jiralite.tasks.default-sort=title")
class TaskDefaultSortConfiguredIntegrationTest extends IntegrationTestBase {

    private long createProjectAs(String token, String name) throws Exception {
        return parse(mvc.perform(postAs("/api/projects", token, "{\"name\":\"" + name + "\"}")).andReturn())
            .get("id")
            .asLong();
    }

    private void createTaskTitled(String token, long projectId, String title) throws Exception {
        mvc.perform(
            postAs(
                "/api/tasks",
                token,
                "{\"projectId\":" + projectId + ",\"title\":\"" + title + "\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated());
    }

    @Test
    void listWithNoSortParameterUsesTitleWhenConfiguredAsTheDefault() throws Exception {
        long mgrId = register("tmgr24", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr24", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Charlie");
        createTaskTitled(mgrToken, projectId, "Alpha");
        createTaskTitled(mgrToken, projectId, "Bravo");

        mvc.perform(getAs("/api/tasks", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Alpha"))
            .andExpect(jsonPath("$[1].title").value("Bravo"))
            .andExpect(jsonPath("$[2].title").value("Charlie"));
    }
}
