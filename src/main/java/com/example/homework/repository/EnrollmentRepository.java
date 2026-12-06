package com.example.homework.repository;

import com.example.homework.domain.Enrollment;
import com.example.homework.domain.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findByStudentIdAndStatus(Long studentId, EnrollmentStatus status);

    List<Enrollment> findByTeachingClassIdAndStatus(Long teachingClassId, EnrollmentStatus status);

    List<Enrollment> findByTeachingClassId(Long teachingClassId);

    Optional<Enrollment> findByTeachingClassIdAndStudentId(Long teachingClassId, Long studentId);

    long countByTeachingClassIdAndStatus(Long teachingClassId, EnrollmentStatus status);

    long countByStudentIdAndStatus(Long studentId, EnrollmentStatus status);
}
