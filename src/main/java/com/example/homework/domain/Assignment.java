package com.example.homework.domain;

import com.example.homework.domain.enums.AssignmentStatus;
import com.example.homework.domain.enums.AssignmentType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** 作业 */
@Entity
@Table(name = "t_assignment")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String title;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String description;

    /** 作业要求 / 评分标准 */
    @Lob
    @Column(columnDefinition = "CLOB")
    private String requirement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AssignmentType type = AssignmentType.EXERCISE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teaching_class_id")
    private TeachingClass teachingClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id")
    private User teacher;

    private Double totalScore = 100.0;

    /** 允许迟交 */
    private Boolean allowLate = true;

    private LocalDateTime publishTime;

    private LocalDateTime deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AssignmentStatus status = AssignmentStatus.DRAFT;

    private LocalDateTime createdAt = LocalDateTime.now();

    /** 编程题初始代码模板 */
    @Lob
    @Column(columnDefinition = "CLOB")
    private String starterCode;

    /** 默认编程语言（java / python） */
    @Column(length = 32)
    private String defaultLanguage = "java";

    /** 课后习题提交后是否公布参考答案与解析 */
    private Boolean showAnswerAfterSubmit = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }
    public AssignmentType getType() { return type; }
    public void setType(AssignmentType type) { this.type = type; }
    public TeachingClass getTeachingClass() { return teachingClass; }
    public void setTeachingClass(TeachingClass teachingClass) { this.teachingClass = teachingClass; }
    public User getTeacher() { return teacher; }
    public void setTeacher(User teacher) { this.teacher = teacher; }
    public Double getTotalScore() { return totalScore; }
    public void setTotalScore(Double totalScore) { this.totalScore = totalScore; }
    public Boolean getAllowLate() { return allowLate; }
    public void setAllowLate(Boolean allowLate) { this.allowLate = allowLate; }
    public LocalDateTime getPublishTime() { return publishTime; }
    public void setPublishTime(LocalDateTime publishTime) { this.publishTime = publishTime; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public AssignmentStatus getStatus() { return status; }
    public void setStatus(AssignmentStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getStarterCode() { return starterCode; }
    public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
    public String getDefaultLanguage() { return defaultLanguage; }
    public void setDefaultLanguage(String defaultLanguage) { this.defaultLanguage = defaultLanguage; }
    public Boolean getShowAnswerAfterSubmit() { return showAnswerAfterSubmit; }
    public void setShowAnswerAfterSubmit(Boolean showAnswerAfterSubmit) { this.showAnswerAfterSubmit = showAnswerAfterSubmit; }
}
