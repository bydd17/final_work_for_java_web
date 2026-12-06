package com.example.homework.domain;

import com.example.homework.domain.enums.EnrollmentStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** 选课记录 */
@Entity
@Table(name = "t_enrollment",
        uniqueConstraints = @UniqueConstraint(columnNames = {"teaching_class_id", "student_id"}))
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_class_id")
    private TeachingClass teachingClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EnrollmentStatus status = EnrollmentStatus.ENROLLED;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public TeachingClass getTeachingClass() { return teachingClass; }
    public void setTeachingClass(TeachingClass teachingClass) { this.teachingClass = teachingClass; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public EnrollmentStatus getStatus() { return status; }
    public void setStatus(EnrollmentStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
