-- 职数洞察 · 初始化建表脚本
-- 依据：系统设计文档 6.2 完整 DDL
-- 说明：MySQL 8.0；字符集 utf8mb4 / utf8mb4_0900_ai_ci；引擎 InnoDB
-- 执行顺序：01-schema.sql -> 02-dict.sql -> 03-seed.sql

CREATE DATABASE IF NOT EXISTS jobinsight
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 显式声明客户端编码：容器初始化时 mysql 客户端默认可能是 latin1，
-- 会把文件里的 UTF-8 中文按 latin1 解释并二次编码，导致数据乱码。
SET NAMES utf8mb4;

USE jobinsight;

-- ---------- 职位明细 ----------
CREATE TABLE IF NOT EXISTS job_info (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  source           VARCHAR(32)     NOT NULL                COMMENT '数据源标识',
  source_id        VARCHAR(64)     NOT NULL                COMMENT '源站职位ID',
  title            VARCHAR(200)    NOT NULL                COMMENT '职位名称(已清洗)',
  company_name     VARCHAR(200)    NOT NULL DEFAULT ''      COMMENT '公司名称',
  company_size     VARCHAR(32)              DEFAULT NULL    COMMENT '规模档位',
  industry         VARCHAR(64)              DEFAULT NULL    COMMENT '行业',
  city_code        VARCHAR(12)              DEFAULT NULL    COMMENT '市级行政区划代码',
  district         VARCHAR(32)              DEFAULT NULL    COMMENT '区县',
  salary_min       INT                      DEFAULT NULL    COMMENT '月薪下限(元)',
  salary_max       INT                      DEFAULT NULL    COMMENT '月薪上限(元)',
  salary_median    INT                      DEFAULT NULL    COMMENT '代表薪资(元/月)',
  salary_months    TINYINT         NOT NULL DEFAULT 12      COMMENT '薪资月数',
  salary_unknown   TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '1=面议,不参与薪资统计',
  education        VARCHAR(16)              DEFAULT NULL    COMMENT '学历要求',
  experience       VARCHAR(16)              DEFAULT NULL    COMMENT '经验要求',
  job_category     VARCHAR(24)              DEFAULT NULL    COMMENT '岗位大类',
  description      TEXT                                     COMMENT '职位描述(截断500字)',
  publish_date     DATE                     DEFAULT NULL    COMMENT '源站发布时间',
  first_crawl_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次入库时间',
  last_crawl_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  content_hash     CHAR(32)                 DEFAULT NULL    COMMENT '内容指纹',
  status           TINYINT         NOT NULL DEFAULT 1       COMMENT '1正常 0软删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_source (source, source_id),
  KEY idx_city_time (city_code, first_crawl_time),
  KEY idx_category_salary (job_category, salary_median),
  KEY idx_hash (content_hash),
  KEY idx_status_time (status, first_crawl_time),
  KEY idx_company (company_name)
) ENGINE=InnoDB COMMENT='职位明细';

-- ---------- 技能关联 ----------
CREATE TABLE IF NOT EXISTS job_skill (
  id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  job_id   BIGINT UNSIGNED NOT NULL,
  skill_id INT UNSIGNED    NOT NULL,
  weight   SMALLINT        NOT NULL DEFAULT 1 COMMENT '出现次数,用于词云字号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_skill (job_id, skill_id),
  KEY idx_skill (skill_id)
) ENGINE=InnoDB COMMENT='职位-技能关联';

-- ---------- 字典 ----------
CREATE TABLE IF NOT EXISTS city_dict (
  code       VARCHAR(12) NOT NULL COMMENT '行政区划代码',
  name       VARCHAR(64) NOT NULL COMMENT '全称',
  short_name VARCHAR(32)          DEFAULT NULL COMMENT '短名(北京/杭州)',
  level      TINYINT     NOT NULL COMMENT '1省 2市 3区',
  parent_code VARCHAR(12)         DEFAULT NULL,
  PRIMARY KEY (code),
  KEY idx_parent (parent_code),
  KEY idx_name (name),
  KEY idx_short (short_name)
) ENGINE=InnoDB COMMENT='城市字典';

CREATE TABLE IF NOT EXISTS skill_dict (
  id         INT UNSIGNED NOT NULL AUTO_INCREMENT,
  name       VARCHAR(64)  NOT NULL COMMENT '标准技能名',
  category   VARCHAR(32)  NOT NULL COMMENT '编程语言/框架/数据库/中间件/工具/能力',
  aliases    VARCHAR(500) NOT NULL DEFAULT '' COMMENT '同义词,逗号分隔',
  match_mode VARCHAR(16)  NOT NULL DEFAULT 'WORD' COMMENT 'WORD=词边界,SUB=子串',
  enabled    TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name)
) ENGINE=InnoDB COMMENT='技能词典';

-- ---------- 公司维表 ----------
CREATE TABLE IF NOT EXISTS company (
  id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name      VARCHAR(200) NOT NULL,
  name_hash CHAR(32)     NOT NULL COMMENT 'MD5(清洗后名称)',
  size      VARCHAR(32)  DEFAULT NULL,
  industry  VARCHAR(64)  DEFAULT NULL,
  city_code VARCHAR(12)  DEFAULT NULL,
  job_cnt   INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name_hash (name_hash)
) ENGINE=InnoDB COMMENT='公司维表';

-- ---------- 采集配置与任务 ----------
CREATE TABLE IF NOT EXISTS crawl_config (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  source     VARCHAR(32) NOT NULL,
  keyword    VARCHAR(64) NOT NULL,
  city_code  VARCHAR(12) NOT NULL,
  salary_min INT         DEFAULT NULL,
  salary_max INT         DEFAULT NULL,
  max_page   INT         NOT NULL DEFAULT 5,
  cron_expr  VARCHAR(64) NOT NULL DEFAULT '0 2 * * *' COMMENT '5段cron: 分 时 日 月 周',
  enabled    TINYINT(1)  NOT NULL DEFAULT 1,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_enabled (enabled, source)
) ENGINE=InnoDB COMMENT='采集配置';

CREATE TABLE IF NOT EXISTS crawl_task (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_no        VARCHAR(32)     NOT NULL COMMENT '业务任务号,贯穿日志',
  config_id      BIGINT UNSIGNED          DEFAULT NULL,
  source         VARCHAR(32)     NOT NULL,
  trigger_type   VARCHAR(16)     NOT NULL COMMENT 'MANUAL/CRON',
  trigger_by     VARCHAR(64)              DEFAULT NULL COMMENT '触发人用户名',
  status         VARCHAR(16)     NOT NULL DEFAULT 'PENDING'
                 COMMENT 'PENDING/RUNNING/SUCCESS/FAILED/STOPPED',
  start_time     DATETIME                 DEFAULT NULL,
  end_time       DATETIME                 DEFAULT NULL,
  page_total     INT             NOT NULL DEFAULT 0,
  page_done      INT             NOT NULL DEFAULT 0,
  fetched_count  INT             NOT NULL DEFAULT 0,
  saved_count    INT             NOT NULL DEFAULT 0,
  fail_count     INT             NOT NULL DEFAULT 0,
  error_msg      VARCHAR(500)             DEFAULT NULL,
  heartbeat_time DATETIME                 DEFAULT NULL,
  created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_no (task_no),
  KEY idx_status_time (status, created_at),
  KEY idx_source_time (source, created_at)
) ENGINE=InnoDB COMMENT='采集任务';

CREATE TABLE IF NOT EXISTS crawl_cursor (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_id      BIGINT UNSIGNED NOT NULL,
  keyword_index INT            NOT NULL DEFAULT 0,
  keyword      VARCHAR(64)     NOT NULL,
  page_no      INT             NOT NULL DEFAULT 0 COMMENT '已完成页',
  updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_task (task_id)
) ENGINE=InnoDB COMMENT='断点游标';

CREATE TABLE IF NOT EXISTS job_raw (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_id     BIGINT UNSIGNED          DEFAULT NULL,
  source      VARCHAR(32)     NOT NULL,
  page_no     INT                      DEFAULT NULL,
  keyword     VARCHAR(64)              DEFAULT NULL,
  city_code   VARCHAR(12)              DEFAULT NULL,
  raw_type    VARCHAR(16)     NOT NULL DEFAULT 'HTML',
  raw_content MEDIUMTEXT               COMMENT '列表页区块快照',
  parse_status VARCHAR(16)    NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAIL',
  parse_error VARCHAR(500)             DEFAULT NULL,
  crawl_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_time (crawl_time),
  KEY idx_parse (parse_status, crawl_time)
) ENGINE=InnoDB COMMENT='原始层快照(保留7天)';

-- ---------- 预聚合 ----------
CREATE TABLE IF NOT EXISTS daily_stat (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  stat_date     DATE        NOT NULL,
  city_code     VARCHAR(12) NOT NULL DEFAULT '000000' COMMENT '000000=城市未知',
  job_category  VARCHAR(24) NOT NULL DEFAULT '其他',
  job_cnt       INT         NOT NULL DEFAULT 0,
  new_cnt       INT         NOT NULL DEFAULT 0,
  salary_median INT                  DEFAULT NULL,
  salary_p25    INT                  DEFAULT NULL COMMENT 'V1.1 箱线图预留',
  salary_p75    INT                  DEFAULT NULL COMMENT 'V1.1 箱线图预留',
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_stat (stat_date, city_code, job_category),
  KEY idx_date (stat_date)
) ENGINE=InnoDB COMMENT='日预聚合';

-- ---------- 用户与权限 ----------
CREATE TABLE IF NOT EXISTS sys_role (
  code VARCHAR(16) NOT NULL COMMENT 'ADMIN/USER',
  name VARCHAR(32) NOT NULL,
  PRIMARY KEY (code)
) ENGINE=InnoDB COMMENT='角色';

CREATE TABLE IF NOT EXISTS sys_user (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username      VARCHAR(64)  NOT NULL,
  password      VARCHAR(100) NOT NULL COMMENT 'BCrypt(cost=10)',
  nickname      VARCHAR(64)  DEFAULT NULL,
  role_code     VARCHAR(16)  NOT NULL DEFAULT 'USER',
  status        TINYINT(1)   NOT NULL DEFAULT 1,
  fail_count    TINYINT      NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
  lock_until    DATETIME     DEFAULT NULL COMMENT '锁定截止时间',
  last_login_time DATETIME   DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_role (role_code)
) ENGINE=InnoDB COMMENT='用户';

CREATE TABLE IF NOT EXISTS user_favorite (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id    BIGINT UNSIGNED NOT NULL,
  job_id     BIGINT UNSIGNED NOT NULL,
  created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_job (user_id, job_id),
  KEY idx_user_time (user_id, created_at)
) ENGINE=InnoDB COMMENT='收藏';

-- ---------- 审计 ----------
CREATE TABLE IF NOT EXISTS operation_log (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  trace_id    VARCHAR(32)     DEFAULT NULL,
  operator    VARCHAR(64)     NOT NULL,
  operator_ip VARCHAR(45)     NOT NULL,
  action      VARCHAR(64)     NOT NULL COMMENT 'LOGIN/DELETE/EXPORT/CRAWL_TRIGGER...',
  target      VARCHAR(128)    DEFAULT NULL,
  params      VARCHAR(1000)   DEFAULT NULL,
  result      VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS',
  error_msg   VARCHAR(500)    DEFAULT NULL,
  cost_ms     INT             DEFAULT NULL,
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_operator_time (operator, created_at),
  KEY idx_action_time (action, created_at)
) ENGINE=InnoDB COMMENT='操作审计';

CREATE TABLE IF NOT EXISTS stat_job_log (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  job_name   VARCHAR(64) NOT NULL COMMENT 'PRE_AGGREGATE/CLEAN_RAW',
  stat_date  DATE        DEFAULT NULL,
  status     VARCHAR(16) NOT NULL COMMENT 'SUCCESS/FAILED',
  cost_ms    INT         DEFAULT NULL,
  error_msg  VARCHAR(500) DEFAULT NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_time (created_at)
) ENGINE=InnoDB COMMENT='后台任务执行日志';
