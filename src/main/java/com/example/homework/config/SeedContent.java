package com.example.homework.config;

import java.util.Random;

/** 演示数据使用的静态素材 */
final class SeedContent {

    private SeedContent() {
    }

    static final String[][] MAJORS = {
            {"CS", "计算机科学与技术", "计科"},
            {"SE", "软件工程", "软工"},
            {"AI", "人工智能", "智能"},
            {"NE", "网络工程", "网工"},
            {"DS", "数据科学与大数据技术", "数科"}
    };

    static final String[][] TEACHERS = {
            {"t_zhang", "张明", "教授"},
            {"t_li", "李慧", "副教授"},
            {"t_wang", "王强", "副教授"},
            {"t_zhao", "赵敏", "讲师"},
            {"t_chen", "陈涛", "讲师"},
            {"t_liu", "刘芳", "副教授"},
            {"t_zhou", "周杰", "教授"},
            {"t_sun", "孙丽", "讲师"}
    };

    static final String[][] COURSES = {
            {"CS201", "数据结构", "3.5", "CS", "t_zhang", "线性表、树、图等经典数据组织方式与算法分析"},
            {"CS202", "计算机组成原理", "4.0", "CS", "t_wang", "从数字逻辑到 CPU 数据通路与存储层次"},
            {"CS203", "数据库系统原理", "3.0", "CS", "t_li", "关系模型、SQL、事务与查询优化"},
            {"CS301", "操作系统", "4.0", "CS", "t_li", "进程调度、内存管理、文件系统与并发控制"},
            {"CS302", "编译原理", "3.0", "CS", "t_zhang", "词法分析、语法分析、语义分析与代码生成"},
            {"SE201", "软件工程导论", "3.0", "SE", "t_zhao", "软件过程模型、需求工程与结构化设计方法"},
            {"SE301", "Java Web 开发", "3.5", "SE", "t_chen", "Spring Boot、RESTful 接口与前端工程化实践"},
            {"SE302", "软件测试技术", "2.5", "SE", "t_zhao", "黑盒白盒测试、单元测试与自动化测试框架"},
            {"AI301", "机器学习", "3.5", "AI", "t_liu", "监督学习、模型评估与特征工程基础"},
            {"AI302", "深度学习", "3.5", "AI", "t_liu", "神经网络、卷积与循环网络、训练技巧"},
            {"NE201", "计算机网络", "3.5", "NE", "t_zhou", "分层协议体系、TCP/IP 与路由交换"},
            {"NE301", "网络安全", "3.0", "NE", "t_zhou", "密码学基础、攻防对抗与安全协议"},
            {"DS301", "数据挖掘与数据仓库", "3.5", "DS", "t_sun", "关联规则、聚类、OLAP 与数据仓库建模"}
    };

    static final String[][] ASSIGNMENT_TEMPLATES = {
            {"编程实现线性表的插入与删除", "CODING"},
            {"第 3 章课后习题", "EXERCISE"},
            {"实验报告：算法性能对比", "REPORT"},
            {"课程项目阶段一：需求与设计", "PROJECT"},
            {"编程实现二叉树遍历", "CODING"},
            {"期中综合练习", "EXERCISE"}
    };

    static final String[] SURNAMES = {"王", "李", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗"};
    static final String[] GIVEN = {"伟", "芳", "娜", "敏", "静", "磊", "洋", "勇", "艳", "杰",
            "涛", "明", "超", "秀英", "霞", "平", "刚", "强", "婷", "文博", "思远", "子涵", "雨欣", "浩然"};

    static final String[] COMMENTS = {
            "实现思路清晰，边界条件处理得当，继续保持。",
            "基本功能完成，但异常处理与代码注释还需加强。",
            "算法复杂度分析准确，代码规范，给满分。",
            "实验报告结构完整，数据分析部分可以更深入。",
            "存在变量命名不规范的问题，请注意工程规范。",
            "按时完成，功能验证通过，建议补充单元测试。",
            "核心逻辑正确，界面细节稍显粗糙。",
            "完成度较高，可尝试进一步优化性能。"
    };

    static String codeSample(String studentName, String title, boolean java, Random random) {
        if (java) {
            return """
                    // 作者：%s   题目：%s
                    public class Solution {
                        public static int[] process(int[] data) {
                            int[] result = new int[data.length];
                            int pivot = 0;
                            for (int i = 0; i < data.length; i++) {
                                if (data[i] >= 0) {
                                    pivot++;
                                }
                            }
                            int left = 0, right = pivot;
                            for (int value : data) {
                                if (value >= 0) {
                                    result[left++] = value;
                                } else {
                                    result[right++] = value;
                                }
                            }
                            return result;
                        }
                    }
                    /* 时间复杂度 O(n)，空间复杂度 O(n)，采用双指针一次遍历完成分区。 */
                    """.formatted(studentName, title);
        }
        return """
                # 作者：%s   题目：%s
                def process(data):
                    positive = [x for x in data if x >= 0]
                    negative = [x for x in data if x < 0]
                    return positive + negative

                if __name__ == '__main__':
                    print(process([1, -2, 3, -4, 5, 0]))
                # 时间复杂度 O(n)，空间复杂度 O(n)
                """.formatted(studentName, title);
    }

    static String reportSample(String studentName, String title) {
        return """
                # %s

                **提交人**：%s

                ## 一、实验目的
                掌握核心算法的设计与分析方法，理解数据结构在真实问题中的取舍。

                ## 二、实验环境
                - 操作系统：Windows 11
                - 开发工具：IntelliJ IDEA / VS Code
                - 运行环境：JDK 21、Python 3.12

                ## 三、实验过程
                1. 分析题目需求，确定输入输出与边界条件；
                2. 设计算法流程并给出复杂度分析；
                3. 编码实现并使用随机数据验证正确性；
                4. 对比不同规模下的运行时间。

                ## 四、结果与结论
                在小规模数据下算法表现稳定，复杂度与理论分析一致；
                后续可引入并行化进一步提升大数据量场景下的吞吐能力。
                """.formatted(title, studentName);
    }
}
