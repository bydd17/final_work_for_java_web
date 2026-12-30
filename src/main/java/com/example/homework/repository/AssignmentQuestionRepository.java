package com.example.homework.repository;

import com.example.homework.domain.AssignmentQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssignmentQuestionRepository extends JpaRepository<AssignmentQuestion, Long> {
    List<AssignmentQuestion> findByAssignmentIdOrderBySortOrderAscIdAsc(Long assignmentId);
    void deleteByAssignmentId(Long assignmentId);
}
