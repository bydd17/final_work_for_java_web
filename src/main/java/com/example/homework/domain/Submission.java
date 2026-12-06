package com.example.homework.domain;

import com.example.homework.domain.enums.SubmissionStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** 作业提交记录 */
@Entity
@Table(name = "t_submission",
        uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id"}))
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id")
    private Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String content;

    /** 编程语言或作业形式说明 */
    @Column(length = 32)
    private String codeLanguage;

    /** 附件名称（演示用，仅存文件名） */
    @Column(length = 128)
    private String fileName;

    /** 提交次数，支持反复修改 */
    private Integer submitCount = 1;

    private LocalDateTime submitTime;

    private Boolean late = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SubmissionStatus status = SubmissionStatus.SUBMITTED;

    private Double score;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String comment;

    private LocalDateTime gradedTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grader_id")
    private User grader;

    /** 相似度检测结果（百分比，演示字段） */
    private Double similarity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Assignment getAssignment() { return assignment; }
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCodeLanguage() { return codeLanguage; }
    public void setCodeLanguage(String codeLanguage) { this.codeLanguage = codeLanguage; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Integer getSubmitCount() { return submitCount; }
    public void setSubmitCount(Integer submitCount) { this.submitCount = submitCount; }
    public LocalDateTime getSubmitTime() { return submitTime; }
    public void setSubmitTime(LocalDateTime submitTime) { this.submitTime = submitTime; }
    public Boolean getLate() { return late; }
    public void setLate(Boolean late) { this.late = late; }
    public SubmissionStatus getStatus() { return status; }
    public void setStatus(SubmissionStatus status) { this.status = status; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public LocalDateTime getGradedTime() { return gradedTime; }
    public void setGradedTime(LocalDateTime gradedTime) { this.gradedTime = gradedTime; }
    public User getGrader() { return grader; }
    public void setGrader(User grader) { this.grader = grader; }
    public Double getSimilarity() { return similarity; }
    public void setSimilarity(Double similarity) { this.similarity = similarity; }
}
