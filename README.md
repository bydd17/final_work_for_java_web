# 计算机学科在线作业系统

面向高校教学场景的在线作业系统：管理员维护组织与用户，教师建课、布置作业、批阅与成绩分析，学生选课、提交作业、提问与查看成绩。

- 后端：**Spring Boot 4.2.0**（Java 21）+ Spring Data JPA + H2 + 自研 HMAC 令牌鉴权
- 前端：**Vue 3.5** + Vite 6 + Element Plus + ECharts + Pinia + Vue Router（构建产物打进 Spring Boot 静态资源，单进程部署）
- 部署：**Docker 多阶段构建**，一条 `docker compose up -d --build` 起服务

---

## 一、演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `123456` | 组织、用户、课程、全局数据 |
| 教师 | `t_zhang` | `123456` | 张明教授：发布作业、批阅、成绩分析 |
| 学生 | `2023010101` | `123456` | 计算机科学与技术 2023 级 |

> 其余教师账号为 `t_li` / `t_wang` / `t_zhao` / `t_chen` / `t_liu` / `t_zhou` / `t_sun`，学生账号为 `20230101xx` 形式，密码统一 `123456`。

## 二、演示数据规模

由 `config/DataSeeder.java` 在启动时生成，覆盖多角色、多专业、多班级、多课程的全量业务记录：

| 维度 | 数量 |
| --- | --- |
| 学生 / 教师 | 120 / 8 |
| 专业 / 行政班级 | 5 / 10 |
| 课程 / 教学班 | 13 / 26 |
| 作业 | 91 |
| 提交与批阅记录 | 933 |
| 公告 / 讨论 / 通知 | 7 / 若干 / 300+ |

数据带固定随机种子（`new Random(20261205)`），每次启动结果一致，便于答辩演示复现。

## 三、功能一览

| 模块 | 管理员 | 教师 | 学生 |
| --- | --- | :-: | :-: |
| 工作台（角色化统计卡片 + 图表） | 是 | 是 | 是 |
| 专业 / 班级管理 | 是 | — | — |
| 用户管理（增改、停用、重置密码） | 是 | — | — |
| 课程库 | 是 | 可建可改 | 只读 |
| 教学班（选课名单、结课状态） | 是 | 本人任教 | 可选/退课 |
| 作业（草稿→发布→关闭） | 是 | 本人任教 | 查看、提交 |
| 批阅中心（评分、评语、退回修改、查重相似度） | 是 | 本人任教 | — |
| 我的提交 | — | — | 是 |
| 成绩分析 / 成绩单 | 全校 | 本人任教 | 本人 |
| 讨论答疑（作业下问答） | 是 | 是 | 是 |
| 通知公告 / 消息中心 | 是 | 是 | 是 |
| 个人中心（档案 + 改密） | 是 | 是 | 是 |

## 四、本地运行

### 1. 只跑后端

前端静态资源是构建产物，不随源码入库，首次运行前先构建一次：

```bash
cd frontend
npm install
npm run build     # 产物写入 ../src/main/resources/static
cd ..
```

然后启动后端：

```bash
# Windows 命令提示符 cmd
mvnw.cmd spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run

# Git Bash / macOS / Linux
./mvnw spring-boot:run
```

打开 <http://localhost:8080> 即可，健康检查可用 `GET /api/public/health` 验证（注意不是 `/api/health`）。（若用 Docker 部署则无需此步，镜像内会自动构建前端。）

### 2. 前后端分离开发

```bash
# 终端一：后端（cmd 用 mvnw.cmd，PowerShell 用 .\mvnw.cmd，Git Bash 用 ./mvnw）
mvnw.cmd spring-boot:run

# 终端二：前端（Vite dev server，/api 已代理到 8080）
cd frontend
npm install
npm run dev
```

前端开发地址 <http://localhost:5173>。

### 3. 重新构建前端静态资源

```bash
cd frontend
npm run build     # 产物写入 ../src/main/resources/static
```

## 五、Docker 部署

```bash
docker compose up -d --build
docker compose ps            # 等 STATUS 变成 healthy
```

浏览器打开 <http://localhost:8080>。停止与清理：

```bash
docker compose down
```

镜像为三阶段构建：Node 打包前端 → Maven 打 Spring Boot jar → JRE 运行，最终镜像不含源码与 Node/Maven。

> 数据库使用 H2 内存库（`jdbc:h2:mem:homework`），容器重启会重新初始化演示数据；如需持久化，把 `application.yml` 的 datasource 换成文件型或 MySQL/PostgreSQL 即可。

## 六、测试

```bash
./mvnw test        # cmd 用 mvnw.cmd test；PowerShell 用 .\mvnw.cmd test
```

- `src/test/java/com/example/homework/BugRegressionTest.java`：15 个缺陷回归用例，覆盖越权、数据覆盖、空指针、参数校验、状态重置、NaN 统计等问题。
- `src/test/java/com/example/homework/ProfileLazyInitTest.java`：复现「拦截器在事务外加载实体」的真实链路，保证个人中心不因延迟加载报错。
- 共 16 个自动化测试，全部通过。

## 七、数据库建表与测试数据脚本

源码包内 `sql/` 目录提供数据库初始化脚本：

- `sql/schema.sql`：11 张业务表的建表语句（含外键、索引）；
- `sql/data.sql`：由 DataSeeder 实际种子库导出的测试数据，共 1,615 行（5 个专业、10 个班级、130 个用户、13 门课程、26 个教学班、91 个作业、933 条提交记录、32 条讨论、7 条公告、56 条通知）；
- `sql/README.md`：导入说明。

应用默认启动时会由 Hibernate `create-drop` + DataSeeder 自动建表并写入种子数据，无需手动执行这两个脚本；它们用于提交验收或在空的 H2 库中复现数据（H2 2.5.x 语法）。

## 八、接口约定

所有接口统一前缀 `/api`，统一响应体：

```json
{ "code": 0, "message": "ok", "data": {} }
```

- `code = 0` 成功；`400/401/403/404` 对应参数错误、未登录、无权限、资源不存在；`500` 服务端异常。
- 鉴权头：`Authorization: Bearer <token>`，令牌为 `base64url(userId:role:expireAt)` + HMAC-SHA256 签名，默认 12 小时有效。
- 角色控制由 `@RequireRole` 注解在拦截器中统一校验，服务层再做数据归属校验（避免越权读写他人数据）。

## 九、目录结构

```
.
├── Dockerfile                  # 三阶段构建
├── docker-compose.yml
├── pom.xml
├── sql/                        # 建表与测试数据 SQL 脚本
├── frontend/                   # Vue 3 源码
│   ├── src/api                 # axios 封装与接口定义
│   ├── src/views               # 14 个业务视图
│   ├── src/layouts             # 主框架（响应式侧边栏 + 抽屉）
│   └── vite.config.js          # outDir 直指后端 static
└── src/main
    ├── java/com/example/homework
    │   ├── common              # 统一响应、异常、DTO 工具
    │   ├── config              # 演示数据、Web 配置
    │   ├── controller          # 12 个 REST 控制器
    │   ├── domain              # 实体与枚举
    │   ├── repository
    │   ├── security            # 令牌、拦截器、用户上下文
    │   └── service             # 业务逻辑
    └── resources
        ├── application.yml
        └── static              # 前端构建产物（由 vite build 生成）
```

## 十、已知限制

- H2 内存库 + `ddl-auto: create-drop`，仅适合演示，不适合生产。
- 口令为加盐 SHA-256（非 BCrypt），令牌不可吊销。
- 未实现文件上传的服务端存储（`app.upload-dir` 预留但未使用），提交以文本/代码内容为主。
