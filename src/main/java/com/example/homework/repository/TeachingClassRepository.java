package com.example.homework.repository;

import com.example.homework.domain.TeachingClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeachingClassRepository extends JpaRepository<TeachingClass, Long> {
    List<TeachingClass> findByTeacherId(Long teacherId);
    List<TeachingClass> findByClazzId(Long clazzId);
    List<TeachingClass> findByCourseId(Long courseId);
    long countByTeacherId(Long teacherId);
    long countByCourseId(Long courseId);
}
