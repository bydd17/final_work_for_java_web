package com.example.homework.repository;

import com.example.homework.domain.Submission;
import com.example.homework.domain.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    List<Submission> findByAssignmentIdOrderBySubmitTimeAsc(Long assignmentId);

    List<Submission> findByStudentIdOrderBySubmitTimeDesc(Long studentId);

    List<Submission> findByStudentIdAndAssignmentIdIn(Long studentId, Collection<Long> assignmentIds);

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    long countByAssignmentId(Long assignmentId);

    long countByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    long countByAssignmentTeachingClassTeacherIdAndStatus(Long teacherId, SubmissionStatus status);

    long countByAssignmentTeachingClassIdInAndStatus(Collection<Long> teachingClassIds, SubmissionStatus status);

    List<Submission> findByAssignmentIdIn(Collection<Long> assignmentIds);
}
