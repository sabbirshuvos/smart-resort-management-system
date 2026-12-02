package com.srms.task.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.task.entity.TaskNote;

public interface TaskNoteRepository extends JpaRepository<TaskNote, Long> {

    List<TaskNote> findByTask_IdOrderByCreatedAtAscIdAsc(Long taskId);
}
