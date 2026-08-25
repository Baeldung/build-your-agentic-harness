package com.baeldung.jiralite.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = { "project", "assignee", "reporter", "sprint" })
    @Query("select t from Task t" + " where (:projectIds is null or t.project.id in :projectIds)" +
        " and (:#{#filter.status} is null or t.status = :#{#filter.status})" + " and (:#{#filter.priority} is null or t.priority = :#{#filter.priority})" +
        " and (:#{#filter.assignee} is null or t.assignee.id = :#{#filter.assignee})" +
        " and (:#{#filter.sprint} is null or t.sprint.id = :#{#filter.sprint})" +
        " and (:#{#filter.backlog} is null or :#{#filter.backlog} = false or t.sprint is null)" +
        " and (:#{#filter.dueBefore} is null or t.dueDate < :#{#filter.dueBefore})" +
        " and (:#{#filter.dueAfter} is null or t.dueDate > :#{#filter.dueAfter})" +
        " and (:#{#filter.q} is null or locate(lower(:#{#filter.q}), lower(t.title)) > 0)")
    List<Task> findTasks(
        @Param("projectIds") List<Long> projectIds,
        @Param("filter") TaskFilter filter,
        Sort sort);

    @EntityGraph(attributePaths = { "project", "assignee", "reporter", "sprint" })
    @Query("select t from Task t where t.id = :id")
    Optional<Task> findByIdLoaded(@Param("id") Long id);
}
