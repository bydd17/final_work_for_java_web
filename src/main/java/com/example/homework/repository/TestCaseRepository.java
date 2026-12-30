package com.example.homework.repository;

import com.example.homework.domain.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findByAssignmentIdOrderBySortOrderAscIdAsc(Long assignmentId);
    void deleteByAssignmentId(Long assignmentId);
}
