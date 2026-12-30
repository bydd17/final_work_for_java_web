-- ============================================================
-- 计算机学科在线作业系统 — 建表脚本（H2 2.5.x）
-- 与 src/main 中的实体定义一致，共 13 张业务表。
-- 使用：先执行本文件，再执行 data.sql 导入测试数据。
-- ============================================================

CREATE TABLE t_major (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(32) NOT NULL UNIQUE,
  name VARCHAR(64) NOT NULL,
  college VARCHAR(64),
  description VARCHAR(255)
);

CREATE TABLE t_clazz (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  grade INT,
  major_id BIGINT,
  advisor VARCHAR(32)
);

CREATE TABLE t_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  name VARCHAR(64) NOT NULL,
  role VARCHAR(16) NOT NULL,
  student_no VARCHAR(32),
  email VARCHAR(128),
  phone VARCHAR(32),
  title VARCHAR(32),
  clazz_id BIGINT,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP
);

CREATE TABLE t_course (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(32) NOT NULL UNIQUE,
  name VARCHAR(128) NOT NULL,
  credit DOUBLE,
  semester VARCHAR(32),
  major_id BIGINT,
  description VARCHAR(512),
  color VARCHAR(16)
);

CREATE TABLE t_teaching_class (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  course_id BIGINT NOT NULL,
  teacher_id BIGINT NOT NULL,
  clazz_id BIGINT,
  semester VARCHAR(32),
  schedule VARCHAR(64),
  classroom VARCHAR(64),
  finished BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE t_enrollment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  teaching_class_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENROLLED',
  created_at TIMESTAMP
);

CREATE TABLE t_assignment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  description CLOB,
  requirement CLOB,
  type VARCHAR(16) NOT NULL DEFAULT 'EXERCISE',
  total_score DOUBLE DEFAULT 100.0,
  allow_late BOOLEAN DEFAULT TRUE,
  publish_time TIMESTAMP,
  deadline TIMESTAMP,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  teaching_class_id BIGINT NOT NULL,
  teacher_id BIGINT,
  created_at TIMESTAMP,
  starter_code CLOB,
  default_language VARCHAR(32) DEFAULT 'java',
  show_answer_after_submit BOOLEAN DEFAULT TRUE
);

CREATE TABLE t_test_case (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  assignment_id BIGINT NOT NULL,
  sort_order INT DEFAULT 1,
  input_data CLOB,
  expected_output CLOB,
  score_weight DOUBLE DEFAULT 1.0,
  sample BOOLEAN DEFAULT FALSE,
  time_limit_ms INT DEFAULT 3000
);

CREATE TABLE t_assignment_question (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  assignment_id BIGINT NOT NULL,
  sort_order INT DEFAULT 1,
  type VARCHAR(16) NOT NULL DEFAULT 'SINGLE',
  stem CLOB,
  options_json CLOB,
  correct_answer VARCHAR(512),
  score DOUBLE DEFAULT 20.0,
  explanation CLOB
);

CREATE TABLE t_submission (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  assignment_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  content CLOB,
  code_language VARCHAR(32),
  file_name VARCHAR(128),
  file_path VARCHAR(256),
  submit_count INT NOT NULL DEFAULT 1,
  submit_time TIMESTAMP,
  late BOOLEAN DEFAULT FALSE,
  status VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED',
  score DOUBLE,
  comment CLOB,
  graded_time TIMESTAMP,
  grader_id BIGINT,
  similarity DOUBLE,
  matched_submission_id BIGINT,
  matched_student_name VARCHAR(64),
  judge_status VARCHAR(32),
  passed_cases INT,
  total_cases INT,
  auto_score DOUBLE,
  judge_detail CLOB
);

CREATE TABLE t_discussion (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  assignment_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  content CLOB,
  parent_id BIGINT,
  created_at TIMESTAMP
);

CREATE TABLE t_announcement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(128) NOT NULL,
  content CLOB,
  target_role VARCHAR(16),
  pinned BOOLEAN DEFAULT FALSE,
  publisher_id BIGINT,
  created_at TIMESTAMP
);

CREATE TABLE t_notification (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(128) NOT NULL,
  content VARCHAR(512),
  type VARCHAR(32) DEFAULT 'SYSTEM',
  read_flag BOOLEAN DEFAULT FALSE,
  link VARCHAR(128),
  created_at TIMESTAMP
);

ALTER TABLE t_clazz          ADD CONSTRAINT fk_clazz_major     FOREIGN KEY (major_id) REFERENCES t_major (id);
ALTER TABLE t_user           ADD CONSTRAINT fk_user_clazz      FOREIGN KEY (clazz_id) REFERENCES t_clazz (id);
ALTER TABLE t_course         ADD CONSTRAINT fk_course_major    FOREIGN KEY (major_id) REFERENCES t_major (id);
ALTER TABLE t_teaching_class ADD CONSTRAINT fk_tc_course       FOREIGN KEY (course_id) REFERENCES t_course (id);
ALTER TABLE t_teaching_class ADD CONSTRAINT fk_tc_teacher      FOREIGN KEY (teacher_id) REFERENCES t_user (id);
ALTER TABLE t_teaching_class ADD CONSTRAINT fk_tc_clazz        FOREIGN KEY (clazz_id) REFERENCES t_clazz (id);
ALTER TABLE t_enrollment     ADD CONSTRAINT fk_enroll_tc       FOREIGN KEY (teaching_class_id) REFERENCES t_teaching_class (id);
ALTER TABLE t_enrollment     ADD CONSTRAINT fk_enroll_student  FOREIGN KEY (student_id) REFERENCES t_user (id);
ALTER TABLE t_assignment     ADD CONSTRAINT fk_assign_tc       FOREIGN KEY (teaching_class_id) REFERENCES t_teaching_class (id);
ALTER TABLE t_assignment     ADD CONSTRAINT fk_assign_teacher  FOREIGN KEY (teacher_id) REFERENCES t_user (id);
ALTER TABLE t_test_case      ADD CONSTRAINT fk_tc_assignment   FOREIGN KEY (assignment_id) REFERENCES t_assignment (id);
ALTER TABLE t_assignment_question ADD CONSTRAINT fk_q_assignment FOREIGN KEY (assignment_id) REFERENCES t_assignment (id);
ALTER TABLE t_submission     ADD CONSTRAINT fk_sub_assignment  FOREIGN KEY (assignment_id) REFERENCES t_assignment (id);
ALTER TABLE t_submission     ADD CONSTRAINT fk_sub_student     FOREIGN KEY (student_id) REFERENCES t_user (id);
ALTER TABLE t_submission     ADD CONSTRAINT fk_sub_grader      FOREIGN KEY (grader_id) REFERENCES t_user (id);
ALTER TABLE t_discussion     ADD CONSTRAINT fk_disc_assignment FOREIGN KEY (assignment_id) REFERENCES t_assignment (id);
ALTER TABLE t_discussion     ADD CONSTRAINT fk_disc_user       FOREIGN KEY (user_id) REFERENCES t_user (id);
ALTER TABLE t_announcement   ADD CONSTRAINT fk_ann_publisher   FOREIGN KEY (publisher_id) REFERENCES t_user (id);
ALTER TABLE t_notification   ADD CONSTRAINT fk_notify_user     FOREIGN KEY (user_id) REFERENCES t_user (id);

CREATE INDEX idx_user_role      ON t_user (role);
CREATE INDEX idx_tc_teacher     ON t_teaching_class (teacher_id);
CREATE INDEX idx_assign_tc      ON t_assignment (teaching_class_id);
CREATE INDEX idx_sub_assignment ON t_submission (assignment_id);
CREATE INDEX idx_sub_student    ON t_submission (student_id);
CREATE INDEX idx_notify_user    ON t_notification (user_id, read_flag);
