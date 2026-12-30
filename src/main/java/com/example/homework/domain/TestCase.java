package com.example.homework.domain;

import jakarta.persistence.*;

/** 编程题测试用例 */
@Entity
@Table(name = "t_test_case")
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id")
    private Assignment assignment;

    private Integer sortOrder = 1;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String inputData;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String expectedOutput;

    /** 分值权重（占比或分值） */
    private Double scoreWeight = 1.0;

    /** 是否为公开样例（学生调试时可见） */
    private Boolean sample = false;

    /** 运行超时限制（毫秒） */
    private Integer timeLimitMs = 3000;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Assignment getAssignment() { return assignment; }
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getInputData() { return inputData; }
    public void setInputData(String inputData) { this.inputData = inputData; }
    public String getExpectedOutput() { return expectedOutput; }
    public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }
    public Double getScoreWeight() { return scoreWeight; }
    public void setScoreWeight(Double scoreWeight) { this.scoreWeight = scoreWeight; }
    public Boolean getSample() { return sample; }
    public void setSample(Boolean sample) { this.sample = sample; }
    public Integer getTimeLimitMs() { return timeLimitMs; }
    public void setTimeLimitMs(Integer timeLimitMs) { this.timeLimitMs = timeLimitMs; }
}
