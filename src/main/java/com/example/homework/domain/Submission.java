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

    /** 附件原始文件名 */
    @Column(length = 128)
    private String fileName;

    /** 服务端存储的文件标识 */
    @Column(length = 256)
    private String filePath;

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

    /** 相似度检测结果（百分比） */
    private Double similarity;

    /** 查重最相似的来源提交 ID */
    private Long matchedSubmissionId;

    /** 查重最相似的学生姓名 */
    @Column(length = 64)
    private String matchedStudentName;

    /** 自动判题/自动批改状态：ACCEPTED / PARTIAL / WRONG_ANSWER / COMPILE_ERROR / RUNTIME_ERROR / TIME_LIMIT / AUTO_GRADED */
    @Column(length = 32)
    private String judgeStatus;

    private Integer passedCases;

    private Integer totalCases;

    /** 自动判题或客观题自动批改参考分 */
    private Double autoScore;

    /** 判题或客观题逐题批改明细 JSON */
    @Lob
    @Column(columnDefinition = "CLOB")
    private String judgeDetail;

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
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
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
    public Long getMatchedSubmissionId() { return matchedSubmissionId; }
    public void setMatchedSubmissionId(Long matchedSubmissionId) { this.matchedSubmissionId = matchedSubmissionId; }
    public String getMatchedStudentName() { return matchedStudentName; }
    public void setMatchedStudentName(String matchedStudentName) { this.matchedStudentName = matchedStudentName; }
    public String getJudgeStatus() { return judgeStatus; }
    public void setJudgeStatus(String judgeStatus) { this.judgeStatus = judgeStatus; }
    public Integer getPassedCases() { return passedCases; }
    public void setPassedCases(Integer passedCases) { this.passedCases = passedCases; }
    public Integer getTotalCases() { return totalCases; }
    public void setTotalCases(Integer totalCases) { this.totalCases = totalCases; }
    public Double getAutoScore() { return autoScore; }
    public void setAutoScore(Double autoScore) { this.autoScore = autoScore; }
    public String getJudgeDetail() { return judgeDetail; }
    public void setJudgeDetail(String judgeDetail) { this.judgeDetail = judgeDetail; }
}
