# 数据库建表与测试数据脚本

本目录的脚本与项目启动时由 Hibernate + DataSeeder 建立的数据库一致：

| 文件 | 内容 |
| --- | --- |
| `schema.sql` | 11 张业务表的建表语句、外键与索引 |
| `data.sql` | 测试数据，共 1,615 行；按 `schema.sql` 的依赖顺序插入，并重置自增序列 |

## 行数

| 表 | 行数 |
| --- | ---: |
| t_major | 5 |
| t_clazz | 10 |
| t_user | 130 |
| t_course | 13 |
| t_teaching_class | 26 |
| t_enrollment | 312 |
| t_assignment | 91 |
| t_submission | 933 |
| t_discussion | 32 |
| t_announcement | 7 |
| t_notification | 56 |

## 使用

脚本为 H2 2.5.x 语法，请在空数据库中依次执行 `schema.sql`、`data.sql`。

```sql
RUNSCRIPT FROM 'sql/schema.sql';
RUNSCRIPT FROM 'sql/data.sql';
```

也可以把两个文件分别作为 SQL 脚本执行。`data.sql` 的 INSERT 都带显式列名，
因此不依赖建表脚本中的列顺序。

> 正常启动 Spring Boot 应用时不需要执行本目录脚本：`spring.jpa.hibernate.ddl-auto=create-drop`
> 与 `DataSeeder` 会自动创建同样的数据和固定随机种子。本目录用于提交验收与独立导入。
