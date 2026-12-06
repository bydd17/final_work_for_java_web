package com.example.homework.repository;

import com.example.homework.domain.Assignment;
import com.example.homework.domain.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByTeachingClassIdOrderByDeadlineDesc(Long teachingClassId);

    List<Assignment> findByTeachingClassIdInOrderByDeadlineDesc(Collection<Long> teachingClassIds);

    List<Assignment> findByTeachingClassTeacherIdOrderByCreatedAtDesc(Long teacherId);

    long countByTeachingClassTeacherId(Long teacherId);

    long countByTeachingClassTeacherIdAndStatus(Long teacherId, AssignmentStatus status);

    long countByStatus(AssignmentStatus status);
}
