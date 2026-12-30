package com.example.homework.domain;

import com.example.homework.domain.enums.QuestionType;
import jakarta.persistence.*;

/** 课后习题结构化题目（选择/判断/填空） */
@Entity
@Table(name = "t_assignment_question")
public class AssignmentQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id")
    private Assignment assignment;

    private Integer sortOrder = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuestionType type = QuestionType.SINGLE;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String stem;

    /** 选择题选项（JSON 字符串数组，如 ["A. ...","B. ..."]） */
    @Lob
    @Column(columnDefinition = "CLOB")
    private String optionsJson;

    /** 标准答案：单选如 "A"，多选如 "A,C"，判断如 "TRUE"/"FALSE"，填空支持 "|" 分隔多个等价答案 */
    @Column(length = 512)
    private String correctAnswer;

    private Double score = 20.0;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String explanation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Assignment getAssignment() { return assignment; }
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public QuestionType getType() { return type; }
    public void setType(QuestionType type) { this.type = type; }
    public String getStem() { return stem; }
    public void setStem(String stem) { this.stem = stem; }
    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
