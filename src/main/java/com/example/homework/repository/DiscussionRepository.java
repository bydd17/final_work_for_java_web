package com.example.homework.repository;

import com.example.homework.domain.Discussion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscussionRepository extends JpaRepository<Discussion, Long> {
    List<Discussion> findByAssignmentIdOrderByCreatedAtAsc(Long assignmentId);
    long countByAssignmentId(Long assignmentId);
}
