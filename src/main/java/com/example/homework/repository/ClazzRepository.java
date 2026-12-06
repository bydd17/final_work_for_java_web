package com.example.homework.repository;

import com.example.homework.domain.Clazz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClazzRepository extends JpaRepository<Clazz, Long> {
    List<Clazz> findByMajorIdOrderByGradeDesc(Long majorId);
    long countByMajorId(Long majorId);
}
