package com.taskforge.taskforge_api.repository;

import com.taskforge.taskforge_api.model.Status;
import com.taskforge.taskforge_api.model.Task;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;

public interface TaskRepository extends JpaRepository<Task, Integer> {

    List<Task> findByStatus(Status status);

    @Query("select t from Task t left join fetch t.assignee")
    List<Task> findAllWithAssignee();

    @Override
    @EntityGraph(attributePaths = "assignee")
    Page<Task> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "assignee")
    Page<Task> findByStatus(Status status, Pageable pageable);
}