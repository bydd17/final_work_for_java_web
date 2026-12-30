package com.example.homework.config;

import java.util.List;
import java.util.Random;

/** 演示数据使用的静态素材（含编程题库、测试用例、客观题库） */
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

    static final String[] SURNAMES = {"王", "李", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗"};
    static final String[] GIVEN = {"伟", "芳", "娜", "敏", "静", "磊", "洋", "勇", "艳", "杰",
            "涛", "明", "超", "秀英", "霞", "平", "刚", "强", "婷", "文博", "思远", "子涵", "雨欣", "浩然"};

    static final String[] COMMENTS = {
            "实现思路清晰，边界条件处理得当，继续保持。",
            "基本功能完成，但异常处理与代码注释还需加强。",
            "算法复杂度分析准确，代码规范，测试点全部通过。",
            "实验报告结构完整，数据分析部分可以更深入。",
            "存在变量命名不规范的问题，请注意工程规范。",
            "按时完成，功能验证通过，建议补充单元测试。",
            "核心逻辑正确，部分边界用例还需打磨。",
            "完成度较高，可尝试进一步优化时间复杂度。"
    };

    /** 编程题模板定义 */
    record CodingProblem(
            String titleSuffix,
            String description,
            String requirement,
            String javaStarter,
            String javaAccepted,
            String javaPartial,
            String javaCompileError,
            String pythonAccepted,
            String pythonPartial,
            List<CaseDef> cases
    ) {}

    record CaseDef(String input, String expected, double weight, boolean sample) {}

    /** 客观题定义 */
    record QuestionDef(String type, String stem, List<String> options, String answer, double score, String explanation) {}

    static final List<CodingProblem> CODING_PROBLEMS = List.of(
            new CodingProblem(
                    "编程实践：两数之和索引查找",
                    "给定整数数组和目标值 target，请找出数组中和为 target 的两个整数，并按升序输出它们的下标（从 0 开始，用空格分隔）。保证每组输入恰有唯一解。",
                    "输入格式：第一行两个整数 n 和 target；第二行 n 个整数。\n输出格式：一行两个以空格分隔的下标 i j（i < j）。\n要求：时间复杂度 O(n)，支持标准输入输出（Java 主类命名为 Main）。",
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int target = sc.nextInt();
                            int[] nums = new int[n];
                            for (int i = 0; i < n; i++) nums[i] = sc.nextInt();
                            // TODO: 输出和为 target 的两个下标（空格分隔）
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int target = sc.nextInt();
                            Map<Integer, Integer> map = new HashMap<>();
                            for (int i = 0; i < n; i++) {
                                int x = sc.nextInt();
                                if (map.containsKey(target - x)) {
                                    System.out.println(map.get(target - x) + " " + i);
                                    return;
                                }
                                map.put(x, i);
                            }
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int target = sc.nextInt();
                            int[] nums = new int[n];
                            for (int i = 0; i < n; i++) nums[i] = sc.nextInt();
                            // 仅检查相邻元素，未覆盖非相邻情况
                            for (int i = 0; i < n - 1; i++) {
                                if (nums[i] + nums[i + 1] == target) {
                                    System.out.println(i + " " + (i + 1));
                                    return;
                                }
                            }
                            System.out.println("0 1");
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in)
                            int n = sc.nextInt();
                            System.out.println(n);
                        }
                    }
                    """,
                    """
                    import sys
                    data = list(map(int, sys.stdin.read().split()))
                    n, target = data[0], data[1]
                    nums = data[2:2 + n]
                    seen = {}
                    for i, x in enumerate(nums):
                        if target - x in seen:
                            print(seen[target - x], i)
                            break
                        seen[x] = i
                    """,
                    """
                    import sys
                    data = list(map(int, sys.stdin.read().split()))
                    n, target = data[0], data[1]
                    nums = data[2:2 + n]
                    for i in range(n - 1):
                        if nums[i] + nums[i + 1] == target:
                            print(i, i + 1)
                            break
                    else:
                        print(0, 1)
                    """,
                    List.of(
                            new CaseDef("4 9\n2 7 11 15\n", "0 1", 25.0, true),
                            new CaseDef("3 6\n3 2 4\n", "1 2", 25.0, true),
                            new CaseDef("5 10\n1 8 3 4 2\n", "1 4", 25.0, false),
                            new CaseDef("4 0\n-3 4 3 90\n", "0 2", 25.0, false)
                    )
            ),
            new CodingProblem(
                    "编程实践：括号匹配语法校验",
                    "给定一个只包含 '(', ')', '{', '}', '[', ']' 的字符串，请使用栈判断该字符串的括号是否有效匹配。有效输出 YES，否则输出 NO。",
                    "输入格式：一行待校验的括号字符串。\n输出格式：YES 或 NO。\n要求：使用栈结构，时间复杂度 O(n)。",
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String s = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            // TODO: 使用栈判断括号是否匹配并输出 YES 或 NO
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String s = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            Deque<Character> stack = new ArrayDeque<>();
                            for (char c : s.toCharArray()) {
                                if (c == '(') stack.push(')');
                                else if (c == '[') stack.push(']');
                                else if (c == '{') stack.push('}');
                                else if (stack.isEmpty() || stack.pop() != c) {
                                    System.out.println("NO");
                                    return;
                                }
                            }
                            System.out.println(stack.isEmpty() ? "YES" : "NO");
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String s = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            // 仅统计长度是否为偶数，未校验括号嵌套顺序
                            System.out.println(s.length() % 2 == 0 ? "YES" : "NO");
                        }
                    }
                    """,
                    """
                    public class Main {
                        public static void main(String[] args) {
                            Deque<Character> st = new ArrayDeque<>();
                            System.out.println("YES");
                        }
                    }
                    """,
                    """
                    import sys
                    s = sys.stdin.read().strip()
                    pair = {'(': ')', '[': ']', '{': '}'}
                    stack = []
                    ok = True
                    for c in s:
                        if c in pair:
                            stack.append(pair[c])
                        elif not stack or stack.pop() != c:
                            ok = False
                            break
                    print("YES" if ok and not stack else "NO")
                    """,
                    """
                    import sys
                    s = sys.stdin.read().strip()
                    print("YES" if len(s) % 2 == 0 else "NO")
                    """,
                    List.of(
                            new CaseDef("()[]{}\n", "YES", 25.0, true),
                            new CaseDef("([)]\n", "NO", 25.0, true),
                            new CaseDef("{[()]}\n", "YES", 25.0, false),
                            new CaseDef("(((\n", "NO", 25.0, false)
                    )
            ),
            new CodingProblem(
                    "编程实践：整数序列升序排序",
                    "读入 n 个整数，请使用高效排序算法将其按从小到大的顺序输出（以单个空格分隔）。",
                    "输入格式：第一行整数 n；第二行 n 个整数。\n输出格式：一行按升序排列的 n 个整数，以空格分隔。",
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int[] arr = new int[n];
                            for (int i = 0; i < n; i++) arr[i] = sc.nextInt();
                            // TODO: 排序并输出
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int[] arr = new int[n];
                            for (int i = 0; i < n; i++) arr[i] = sc.nextInt();
                            Arrays.sort(arr);
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < n; i++) {
                                if (i > 0) sb.append(' ');
                                sb.append(arr[i]);
                            }
                            System.out.println(sb);
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            int n = sc.nextInt();
                            int[] arr = new int[n];
                            for (int i = 0; i < n; i++) arr[i] = sc.nextInt();
                            // 遗漏了最后一个元素的排序边界
                            Arrays.sort(arr, 0, Math.max(0, n - 1));
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < n; i++) {
                                if (i > 0) sb.append(' ');
                                sb.append(arr[i]);
                            }
                            System.out.println(sb);
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            int n = sc.nextInt();
                            System.out.println(n);
                        }
                    }
                    """,
                    """
                    import sys
                    nums = list(map(int, sys.stdin.read().split()))
                    n = nums[0]
                    arr = sorted(nums[1:1 + n])
                    print(' '.join(map(str, arr)))
                    """,
                    """
                    import sys
                    nums = list(map(int, sys.stdin.read().split()))
                    n = nums[0]
                    arr = nums[1:1 + n]
                    print(' '.join(map(str, sorted(arr[:-1]) + arr[-1:])))
                    """,
                    List.of(
                            new CaseDef("5\n5 2 9 1 5\n", "1 2 5 5 9", 25.0, true),
                            new CaseDef("4\n-3 0 7 -1\n", "-3 -1 0 7", 25.0, true),
                            new CaseDef("6\n10 9 8 7 6 5\n", "5 6 7 8 9 10", 25.0, false),
                            new CaseDef("1\n42\n", "42", 25.0, false)
                    )
            ),
            new CodingProblem(
                    "编程实践：词频统计与最高频词",
                    "给定一行由空格分隔的英文单词（不区分大小写），统计出现次数最多的单词（转为小写输出）；若出现次数相同，输出字典序最小的单词。",
                    "输入格式：一行英文单词，空格分隔。\n输出格式：最高频单词及其出现次数，用空格分隔（如 java 3）。",
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String line = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            // TODO: 统计最高频单词并输出 "word count"
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String line = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            Map<String, Integer> freq = new TreeMap<>();
                            for (String w : line.toLowerCase().split("\\\\s+")) {
                                if (!w.isEmpty()) freq.merge(w, 1, Integer::sum);
                            }
                            String best = "";
                            int max = 0;
                            for (var e : freq.entrySet()) {
                                if (e.getValue() > max) {
                                    max = e.getValue();
                                    best = e.getKey();
                                }
                            }
                            System.out.println(best + " " + max);
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner sc = new Scanner(System.in);
                            String line = sc.hasNextLine() ? sc.nextLine().trim() : "";
                            String[] parts = line.toLowerCase().split("\\\\s+");
                            System.out.println(parts[0] + " 1");
                        }
                    }
                    """,
                    """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Map<String, Integer> m = new HashMap<>()
                            System.out.println(m);
                        }
                    }
                    """,
                    """
                    import sys
                    from collections import Counter
                    words = sys.stdin.read().lower().split()
                    cnt = Counter(words)
                    best = sorted(cnt.items(), key=lambda kv: (-kv[1], kv[0]))[0]
                    print(best[0], best[1])
                    """,
                    """
                    import sys
                    words = sys.stdin.read().lower().split()
                    print(words[0], 1)
                    """,
                    List.of(
                            new CaseDef("Java python java c++ JAVA\n", "java 3", 25.0, true),
                            new CaseDef("tcp udp tcp udp\n", "tcp 2", 25.0, true),
                            new CaseDef("data mining data warehouse data\n", "data 3", 25.0, false),
                            new CaseDef("single\n", "single 1", 25.0, false)
                    )
            )
    );

    static CodingProblem problemForCourse(String courseCode, int index) {
        return switch (courseCode) {
            case "CS201" -> index % 2 == 0 ? CODING_PROBLEMS.get(0) : CODING_PROBLEMS.get(2);
            case "CS302" -> CODING_PROBLEMS.get(1);
            case "SE301", "SE201", "SE302" -> index % 2 == 0 ? CODING_PROBLEMS.get(0) : CODING_PROBLEMS.get(3);
            case "DS301", "AI301", "AI302" -> index % 2 == 0 ? CODING_PROBLEMS.get(2) : CODING_PROBLEMS.get(3);
            default -> CODING_PROBLEMS.get((Math.abs(courseCode.hashCode()) + index) % CODING_PROBLEMS.size());
        };
    }

    /** 按课程返回配套的 5 道客观题（总分 100） */
    static List<QuestionDef> questionsForCourse(String courseCode) {
        if ("CS201".equals(courseCode)) {
            return List.of(
                    new QuestionDef("SINGLE", "在含 n 个元素的有序顺序表上进行二分查找，最坏情况下的时间复杂度为？",
                            List.of("A. O(1)", "B. O(log n)", "C. O(n)", "D. O(n log n)"),
                            "B", 20.0, "二分查找每次将区间折半，最多比较 ⌊log2 n⌋ + 1 次。"),
                    new QuestionDef("SINGLE", "以下哪种数据结构最适合用于实现函数调用栈和表达式括号匹配？",
                            List.of("A. 队列（Queue）", "B. 栈（Stack）", "C. 哈希表（HashMap）", "D. 堆（Heap）"),
                            "B", 20.0, "栈遵循后进先出（LIFO）原则，天然契合嵌套匹配与调用返回。"),
                    new QuestionDef("MULTIPLE", "下列排序算法中，属于稳定排序算法的有哪些？（多选）",
                            List.of("A. 归并排序", "B. 快速排序", "C. 插入排序", "D. 堆排序"),
                            "A,C", 25.0, "归并排序与直接插入排序保持相等元素原有相对次序，快速排序和堆排序不稳定。"),
                    new QuestionDef("JUDGE", "二叉搜索树（BST）的中序遍历序列一定是有序的。",
                            List.of("正确", "错误"),
                            "TRUE", 15.0, "BST 满足左子树 < 根 < 右子树，中序遍历结果严格递增（或非递减）。"),
                    new QuestionDef("BLANK", "含 n 个顶点的连通无向图，其生成树恰好包含 ____ 条边。",
                            List.of(),
                            "n-1|n - 1", 20.0, "任何含 n 个顶点的树均有 n-1 条边。")
            );
        }
        if ("CS302".equals(courseCode)) {
            return List.of(
                    new QuestionDef("SINGLE", "编译过程中，将源程序字符流转换为记号（Token）流的阶段是？",
                            List.of("A. 词法分析", "B. 语法分析", "C. 语义分析", "D. 代码优化"),
                            "A", 20.0, "词法分析器扫描字符流并生成 Token 序列。"),
                    new QuestionDef("SINGLE", "LL(1) 文法中的“1”表示什么含义？",
                            List.of("A. 最多允许 1 条产生式", "B. 向右超前查看 1 个输入符号", "C. 仅支持 1 层递归", "D. 只需 1 个状态栈"),
                            "B", 20.0, "LL(1) 表示从左到右扫描、最左推导、向前看 1 个符号即可决定产生式。"),
                    new QuestionDef("MULTIPLE", "下列关于上下文无关文法（CFG）与正则文法的说法中，正确的有？（多选）",
                            List.of("A. 正则语言一定是上下文无关语言", "B. 有限自动机可识别所有正则语言", "C. 括号嵌套匹配属于正则语言", "D. 下推自动机可识别上下文无关语言"),
                            "A,B,D", 25.0, "括号任意深度嵌套需要栈记忆，属于上下文无关语言而非正则语言。"),
                    new QuestionDef("JUDGE", "消除左递归是构造递归下降语法分析器的必要步骤之一。",
                            List.of("正确", "错误"),
                            "TRUE", 15.0, "直接或间接左递归会导致自顶向下递归下降分析陷入无限循环。"),
                    new QuestionDef("BLANK", "将 NFA 转换为等价 DFA 的经典算法称为 ____ 构造法。",
                            List.of(),
                            "子集|子集构造法", 20.0, "通过子集构造法（Subset Construction）可将任意 NFA 确定化为 DFA。")
            );
        }
        if ("CS203".equals(courseCode) || "DS301".equals(courseCode)) {
            return List.of(
                    new QuestionDef("SINGLE", "数据库事务的 ACID 特性中，字母 I 代表的是？",
                            List.of("A. 原子性", "B. 一致性", "C. 隔离性", "D. 持久性"),
                            "C", 20.0, "ACID 分别为 Atomicity、Consistency、Isolation、Durability。"),
                    new QuestionDef("SINGLE", "InnoDB 存储引擎默认使用的索引底层数据结构是？",
                            List.of("A. 红黑树", "B. B+ 树", "C. 跳表", "D. 散列表"),
                            "B", 20.0, "B+ 树矮胖且叶子节点构成有序链表，极适合磁盘 I/O 与范围查询。"),
                    new QuestionDef("MULTIPLE", "以下哪些 SQL 子句可以出现在 SELECT 查询语句中？（多选）",
                            List.of("A. WHERE", "B. GROUP BY", "C. HAVING", "D. ORDER BY"),
                            "A,B,C,D", 25.0, "四者均为标准 SQL SELECT 查询常用子句。"),
                    new QuestionDef("JUDGE", "在关系数据库中，主键（Primary Key）列允许存放 NULL 值。",
                            List.of("正确", "错误"),
                            "FALSE", 15.0, "实体完整性要求主键唯一且非空（NOT NULL）。"),
                    new QuestionDef("BLANK", "在 SQL 中，用于对分组聚合后的结果进行条件过滤的关键字是 ____ 。",
                            List.of(),
                            "HAVING|having", 20.0, "WHERE 在分组前过滤行，HAVING 在 GROUP BY 后过滤分组。")
            );
        }
        if ("SE301".equals(courseCode) || "SE201".equals(courseCode) || "SE302".equals(courseCode)) {
            return List.of(
                    new QuestionDef("SINGLE", "在 RESTful API 设计规范中，用于“幂等更新”资源的 HTTP 方法通常是？",
                            List.of("A. GET", "B. POST", "C. PUT", "D. OPTIONS"),
                            "C", 20.0, "PUT 用于全量替换/更新资源且具有幂等性，POST 通常用于创建。"),
                    new QuestionDef("SINGLE", "在 Spring Boot 中，标注控制器类使其所有方法默认返回 JSON 响应体的注解是？",
                            List.of("A. @Controller", "B. @RestController", "C. @Service", "D. @Repository"),
                            "B", 20.0, "@RestController 等价于 @Controller + @ResponseBody。"),
                    new QuestionDef("MULTIPLE", "以下属于 Vue 3 Composition API 常用响应式与生命周期函数的有？（多选）",
                            List.of("A. ref", "B. reactive", "C. computed", "D. onMounted"),
                            "A,B,C,D", 25.0, "ref、reactive、computed、onMounted 均为 Vue 3 组合式 API 核心函数。"),
                    new QuestionDef("JUDGE", "HTTP 状态码 401 表示身份未认证，403 表示已认证但无权限访问。",
                            List.of("正确", "错误"),
                            "TRUE", 15.0, "401 Unauthorized 对应未登录/凭证无效，403 Forbidden 对应权限不足。"),
                    new QuestionDef("BLANK", "在 Docker 中，用于编排多容器应用服务的常用配置文件名是 ____ 。",
                            List.of(),
                            "docker-compose.yml|docker-compose.yaml|compose.yml", 20.0, "docker-compose.yml 定义多容器服务、网络与卷。")
            );
        }
        return List.of(
                new QuestionDef("SINGLE", "在 TCP/IP 模型中，负责端到端可靠字节流传输的协议位于哪一层？",
                        List.of("A. 网络接口层", "B. 网络层", "C. 传输层", "D. 应用层"),
                        "C", 20.0, "TCP 与 UDP 位于传输层，其中 TCP 提供可靠连接。"),
                new QuestionDef("SINGLE", "操作系统中，多个进程因互相等待对方占有的资源而无限僵持的现象称为？",
                        List.of("A. 饥饿", "B. 死锁", "C. 抖动", "D. 竞态条件"),
                        "B", 20.0, "死锁需同时满足互斥、占有且等待、不可剥夺、循环等待四个必要条件。"),
                new QuestionDef("MULTIPLE", "下列哪些属于计算机系统常见的高速缓存或存储层次组件？（多选）",
                        List.of("A. 寄存器", "B. L1/L2 Cache", "C. 主存（RAM）", "D. 固态硬盘（SSD）"),
                        "A,B,C,D", 25.0, "存储层次按速度从快到慢依次为寄存器 → Cache → 主存 → 外存。"),
                new QuestionDef("JUDGE", "HTTPS 协议在 HTTP 与 TCP 之间引入了 TLS/SSL 加密层以保障传输安全。",
                        List.of("正确", "错误"),
                        "TRUE", 15.0, "HTTPS = HTTP over TLS，提供机密性、完整性与身份认证。"),
                new QuestionDef("BLANK", "TCP 建立连接需要经过 ____ 次握手。",
                        List.of(),
                        "3|三", 20.0, "TCP 通过三次握手（SYN → SYN+ACK → ACK）确认双方收发能力。")
        );
    }

    static String reportSample(String studentName, String title) {
        return """
                # %s

                **提交人**：%s

                ## 一、实验目的
                掌握核心理论与工程实现方法，验证不同方案在真实数据集上的性能表现。

                ## 二、实验环境
                - 操作系统：Windows 11 / Ubuntu 22.04 (Docker)
                - 运行环境：Java 21 / Python 3.12

                ## 三、核心设计
                采用分层解耦设计，结合边界条件校验与单元测试验证核心流程，确保模块在高并发与异常输入下依然稳定。

                ## 四、实验总结
                通过对比测试，验证了优化方案在时间开销与内存占用上的显著收益。
                """.formatted(title, studentName);
    }

    static String projectSample(String studentName, String title) {
        return """
                # %s

                **提交人**：%s

                ## 一、模块划分
                1. 表现层：Vue 3 + Element Plus 实现交互界面与状态管理；
                2. 控制层：Spring Boot RESTful 接口与统一异常处理；
                3. 业务与持久层：JPA 实体建模与事务一致性保障。

                ## 二、阶段交付清单
                - 需求规格说明书与 E-R 模型图；
                - 核心接口文档与自测报告；
                - 后续将持续补充集成测试用例与 Docker 部署脚本。
                """.formatted(title, studentName);
    }

    static String pickWrongAnswer(QuestionDef q, Random random) {
        return switch (q.type()) {
            case "SINGLE" -> q.answer().equals("A") ? "C" : "A";
            case "MULTIPLE" -> "A,B";
            case "JUDGE" -> q.answer().equals("TRUE") ? "FALSE" : "TRUE";
            default -> "O(n)";
        };
    }
}
