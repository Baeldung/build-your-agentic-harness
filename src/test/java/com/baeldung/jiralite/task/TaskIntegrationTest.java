package com.baeldung.jiralite.task;

import com.baeldung.jiralite.IntegrationTestBase;
import com.baeldung.jiralite.user.Role;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskIntegrationTest extends IntegrationTestBase {

    private long createProjectAs(String token, String name) throws Exception {
        return parse(mvc.perform(postAs("/api/projects", token, "{\"name\":\"" + name + "\"}")).andReturn())
            .get("id")
            .asLong();
    }

    @Test
    void memberCanCreateTask() throws Exception {
        long mgrId = register("tmgr", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T1\",\"priority\":\"HIGH\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void nonMemberCannotCreateTaskInProject() throws Exception {
        long mgrId = register("tmgr2", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr2", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        register("outsider3", "secret123");
        String outsiderToken = login("outsider3", "secret123");

        mvc.perform(
            postAs(
                "/api/tasks",
                outsiderToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"LOW\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void invalidTransitionReturns409() throws Exception {
        long mgrId = register("tmgr3", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr3", "secret123");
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

        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"DONE\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void fullWorkflowSucceeds() throws Exception {
        long mgrId = register("tmgr4", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr4", "secret123");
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

        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"IN_PROGRESS\"}"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"IN_REVIEW\"}"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"DONE\"}"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", mgrToken, "{\"status\":\"CLOSED\"}"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
    }

    @Test
    void developerCannotClose() throws Exception {
        long mgrId = register("tmgr5", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr5", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long devId = register("tdev5", "secret123");
        mvc.perform(postAs("/api/projects/" + projectId + "/members", mgrToken, "{\"userId\":" + devId + "}"))
            .andExpect(status().isNoContent());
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

        String devToken = login("tdev5", "secret123");
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", devToken, "{\"status\":\"CLOSED\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCloseTask() throws Exception {
        long mgrId = register("tmgr5b", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr5b", "secret123");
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

        long adminId = register("tadmin5b", "secret123");
        setRoleDirectly(adminId, Role.ADMIN);
        String adminToken = login("tadmin5b", "secret123");
        mvc.perform(postAs("/api/tasks/" + taskId + "/transition", adminToken, "{\"status\":\"CLOSED\"}"))
            .andExpect(status().isNoContent());
    }

    @Test
    void nonMemberCannotSeeTask() throws Exception {
        long mgrId = register("tmgr6", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr6", "secret123");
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

        register("outsider6", "secret123");
        String outToken = login("outsider6", "secret123");
        mvc.perform(getAs("/api/tasks/" + taskId, outToken)).andExpect(status().isNotFound());
    }

    @Test
    void taskListIsScopedToMembership() throws Exception {
        long mgrId = register("tmgr7", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr7", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"LOW\"}"));

        register("outsider7", "secret123");
        String outToken = login("outsider7", "secret123");
        mvc.perform(getAs("/api/tasks", outToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void backlogFilterReturnsOnlyTasksWithoutSprint() throws Exception {
        long mgrId = register("tmgr9", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr9", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long sprintId = parse(
            mvc.perform(
                postAs(
                    "/api/sprints",
                    mgrToken,
                    "{\"projectId\":" + projectId + ",\"name\":\"S1\"}"))
                .andReturn())
            .get("id")
            .asLong();
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"InSprint\",\"priority\":\"LOW\",\"sprintId\":" + sprintId + "}"))
            .andExpect(status().isCreated());
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"InBacklog\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated());

        mvc.perform(getAs("/api/tasks?backlog=true", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("InBacklog"));
    }

    @Test
    void listWithoutBacklogFilterReturnsAllTasks() throws Exception {
        long mgrId = register("tmgr10", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr10", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long sprintId = parse(
            mvc.perform(
                postAs(
                    "/api/sprints",
                    mgrToken,
                    "{\"projectId\":" + projectId + ",\"name\":\"S1\"}"))
                .andReturn())
            .get("id")
            .asLong();
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"InSprint\",\"priority\":\"LOW\",\"sprintId\":" + sprintId + "}"))
            .andExpect(status().isCreated());
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"InBacklog\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated());

        mvc.perform(getAs("/api/tasks", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void assigneeMustBeProjectMember() throws Exception {
        long mgrId = register("tmgr8", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr8", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long outsiderId = register("notmember", "secret123");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"LOW\",\"assigneeId\":" + outsiderId + "}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void taskCreatedWithoutPriorityUsesDefaultMedium() throws Exception {
        long mgrId = register("tmgr11", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr11", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void explicitPriorityOverridesDefault() throws Exception {
        long mgrId = register("tmgr12", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr12", "secret123");
        long projectId = createProjectAs(mgrToken, "P");

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"T\",\"priority\":\"HIGH\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void titleAtConfiguredMaxLengthIsAccepted() throws Exception {
        long mgrId = register("tmgr16", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr16", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        String title = "T".repeat(255);

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"" + title + "\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value(title));
    }

    @Test
    void titleOverConfiguredMaxLengthIsRejectedOnCreate() throws Exception {
        long mgrId = register("tmgr17", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr17", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        String title = "T".repeat(256);

        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"" + title + "\",\"priority\":\"LOW\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void managerCanReopenClosedTaskAtDefault() throws Exception {
        long mgrId = register("tmgr19", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr19", "secret123");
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
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
    }

    @Test
    void titleOverConfiguredMaxLengthIsRejectedOnUpdate() throws Exception {
        long mgrId = register("tmgr18", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr18", "secret123");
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
        String title = "T".repeat(256);

        mvc.perform(
            putAs(
                "/api/tasks/" + taskId,
                mgrToken,
                "{\"title\":\"" + title + "\",\"priority\":\"LOW\"}"))
            .andExpect(status().isBadRequest());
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
    void listWithNoSortParameterUsesConfiguredDefaultIdOrder() throws Exception {
        long mgrId = register("tmgr21", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr21", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Charlie");
        createTaskTitled(mgrToken, projectId, "Alpha");
        createTaskTitled(mgrToken, projectId, "Bravo");

        mvc.perform(getAs("/api/tasks", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Charlie"))
            .andExpect(jsonPath("$[1].title").value("Alpha"))
            .andExpect(jsonPath("$[2].title").value("Bravo"));
    }

    @Test
    void explicitSortParameterOverridesConfiguredDefault() throws Exception {
        long mgrId = register("tmgr22", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr22", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Charlie");
        createTaskTitled(mgrToken, projectId, "Alpha");
        createTaskTitled(mgrToken, projectId, "Bravo");

        mvc.perform(getAs("/api/tasks?sort=title", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Alpha"))
            .andExpect(jsonPath("$[1].title").value("Bravo"))
            .andExpect(jsonPath("$[2].title").value("Charlie"));
    }

    private void createTaskWithDueDate(String token, long projectId, String title, String dueDate) throws Exception {
        String dueDateJson = dueDate == null ? "" : ",\"dueDate\":\"" + dueDate + "\"";
        mvc.perform(
            postAs(
                "/api/tasks",
                token,
                "{\"projectId\":" + projectId + ",\"title\":\"" + title + "\",\"priority\":\"LOW\"" + dueDateJson +
                    "}"))
            .andExpect(status().isCreated());
    }

    @Test
    void dueBeforeExcludesTasksDueOnOrAfterThatDate() throws Exception {
        long mgrId = register("tmgr24", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr24", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskWithDueDate(mgrToken, projectId, "Earlier", "2026-01-01");
        createTaskWithDueDate(mgrToken, projectId, "OnBoundary", "2026-01-10");
        createTaskWithDueDate(mgrToken, projectId, "Later", "2026-01-20");

        mvc.perform(getAs("/api/tasks?dueBefore=2026-01-10", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Earlier"));
    }

    @Test
    void dueAfterExcludesTasksDueOnOrBeforeThatDate() throws Exception {
        long mgrId = register("tmgr25", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr25", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskWithDueDate(mgrToken, projectId, "Earlier", "2026-01-01");
        createTaskWithDueDate(mgrToken, projectId, "OnBoundary", "2026-01-10");
        createTaskWithDueDate(mgrToken, projectId, "Later", "2026-01-20");

        mvc.perform(getAs("/api/tasks?dueAfter=2026-01-10", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Later"));
    }

    @Test
    void dueBeforeAndDueAfterCombineAsARange() throws Exception {
        long mgrId = register("tmgr26", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr26", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskWithDueDate(mgrToken, projectId, "TooEarly", "2026-01-01");
        createTaskWithDueDate(mgrToken, projectId, "InRange", "2026-01-10");
        createTaskWithDueDate(mgrToken, projectId, "TooLate", "2026-01-20");

        mvc.perform(getAs("/api/tasks?dueAfter=2026-01-05&dueBefore=2026-01-15", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("InRange"));
    }

    @Test
    void taskWithNoDueDateIsExcludedWhenEitherBoundIsPresentButIncludedOtherwise() throws Exception {
        long mgrId = register("tmgr27", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr27", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskWithDueDate(mgrToken, projectId, "NoDueDate", null);

        mvc.perform(getAs("/api/tasks?dueBefore=2026-01-10", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(getAs("/api/tasks?dueAfter=2026-01-10", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(getAs("/api/tasks", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unknownSortValueIsRejected() throws Exception {
        long mgrId = register("tmgr23", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr23", "secret123");
        createProjectAs(mgrToken, "P");

        mvc.perform(getAs("/api/tasks?sort=bogus", mgrToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    void qMatchesTitleSubstringRegardlessOfCase() throws Exception {
        long mgrId = register("tmgr28", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr28", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Fix login bug");
        createTaskTitled(mgrToken, projectId, "Update docs");

        mvc.perform(getAs("/api/tasks?q=FIX", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Fix login bug"));
    }

    @Test
    void nonMatchingQReturnsNoRows() throws Exception {
        long mgrId = register("tmgr29", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr29", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Fix login bug");

        mvc.perform(getAs("/api/tasks?q=nonexistent", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void missingAndBlankQLeaveTheListUnfiltered() throws Exception {
        long mgrId = register("tmgr30", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr30", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Fix login bug");
        createTaskTitled(mgrToken, projectId, "Update docs");

        mvc.perform(getAs("/api/tasks", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(getAs("/api/tasks?q=", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(authed(get("/api/tasks").param("q", "   "), mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void qComposesWithExistingFilters() throws Exception {
        long mgrId = register("tmgr31", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr31", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        long sprintId = parse(
            mvc.perform(
                postAs(
                    "/api/sprints",
                    mgrToken,
                    "{\"projectId\":" + projectId + ",\"name\":\"S1\"}"))
                .andReturn())
            .get("id")
            .asLong();
        mvc.perform(
            postAs(
                "/api/tasks",
                mgrToken,
                "{\"projectId\":" + projectId + ",\"title\":\"Fix login bug\",\"priority\":\"LOW\",\"sprintId\":" + sprintId + "}"))
            .andExpect(status().isCreated());
        createTaskTitled(mgrToken, projectId, "Fix crash");
        createTaskTitled(mgrToken, projectId, "Update docs");

        mvc.perform(getAs("/api/tasks?q=fix&backlog=true", mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Fix crash"));
    }

    @Test
    void percentInQMatchesOnlyTitlesContainingALiteralPercent() throws Exception {
        long mgrId = register("tmgr32", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr32", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Progress 50%");
        createTaskTitled(mgrToken, projectId, "Progress complete");

        mvc.perform(authed(get("/api/tasks").param("q", "%"), mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Progress 50%"));
    }

    @Test
    void underscoreInQMatchesOnlyTitlesContainingALiteralUnderscore() throws Exception {
        long mgrId = register("tmgr33", "secret123");
        setRoleDirectly(mgrId, Role.MANAGER);
        String mgrToken = login("tmgr33", "secret123");
        long projectId = createProjectAs(mgrToken, "P");
        createTaskTitled(mgrToken, projectId, "Release_candidate");
        createTaskTitled(mgrToken, projectId, "Release candidate");

        mvc.perform(authed(get("/api/tasks").param("q", "_"), mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Release_candidate"));
    }
}
