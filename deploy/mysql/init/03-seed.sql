-- 职数洞察 · 演示种子数据（幂等）
-- 生成 5000 条职位，覆盖 24 个城市、9 个岗位类别、近 90 天，供大屏与检索演示
-- 说明：全部为合成数据，不含任何真实企业或个人信息

SET NAMES utf8mb4;

USE jobinsight;

SET SESSION cte_max_recursion_depth = 10000;

INSERT IGNORE INTO job_info
  (source, source_id, title, company_name, company_size, industry, city_code, district,
   salary_min, salary_max, salary_median, salary_months, salary_unknown,
   education, experience, job_category, description, publish_date,
   first_crawl_time, last_crawl_time, content_hash, status)
WITH RECURSIVE seq(n) AS (
  SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 5000
),
base AS (
  SELECT
    n,
    CASE n % 20
      WHEN 0  THEN '算法工程师'       WHEN 1  THEN '数据分析师'
      WHEN 2  THEN 'Java开发工程师'   WHEN 3  THEN '前端开发工程师'
      WHEN 4  THEN '测试开发工程师'   WHEN 5  THEN '运维工程师'
      WHEN 6  THEN '产品经理'         WHEN 7  THEN 'UI设计师'
      WHEN 8  THEN '运营专员'         WHEN 9  THEN '机器学习工程师'
      WHEN 10 THEN '数据开发工程师'   WHEN 11 THEN 'Python后端工程师'
      WHEN 12 THEN 'Vue前端工程师'    WHEN 13 THEN '自动化测试工程师'
      WHEN 14 THEN 'SRE工程师'        WHEN 15 THEN '交互设计师'
      WHEN 16 THEN '内容运营'        WHEN 17 THEN 'NLP算法工程师'
      WHEN 18 THEN '数仓工程师'      ELSE 'Go服务端工程师'
    END AS title,
    CASE n % 20
      WHEN 0 THEN '算法' WHEN 1 THEN '数据' WHEN 2 THEN '后端' WHEN 3 THEN '前端'
      WHEN 4 THEN '测试' WHEN 5 THEN '运维' WHEN 6 THEN '产品' WHEN 7 THEN '设计'
      WHEN 8 THEN '运营' WHEN 9 THEN '算法' WHEN 10 THEN '数据' WHEN 11 THEN '后端'
      WHEN 12 THEN '前端' WHEN 13 THEN '测试' WHEN 14 THEN '运维' WHEN 15 THEN '设计'
      WHEN 16 THEN '运营' WHEN 17 THEN '算法' WHEN 18 THEN '数据' ELSE '后端'
    END AS job_category,
    CASE n % 24
      WHEN 0 THEN '110100' WHEN 1 THEN '310100' WHEN 2 THEN '440100' WHEN 3 THEN '440300'
      WHEN 4 THEN '330100' WHEN 5 THEN '320100' WHEN 6 THEN '320500' WHEN 7 THEN '330200'
      WHEN 8 THEN '510100' WHEN 9 THEN '420100' WHEN 10 THEN '430100' WHEN 11 THEN '610100'
      WHEN 12 THEN '410100' WHEN 13 THEN '370100' WHEN 14 THEN '370200' WHEN 15 THEN '340100'
      WHEN 16 THEN '350100' WHEN 17 THEN '350200' WHEN 18 THEN '210100' WHEN 19 THEN '320200'
      WHEN 20 THEN '120100' WHEN 21 THEN '500100' WHEN 22 THEN '441900' ELSE '440600'
    END AS city_code,
    CONCAT('示例', LPAD(n % 120, 3, '0'), '科技有限公司') AS company_name,
    CASE n % 6
      WHEN 0 THEN '<20' WHEN 1 THEN '20-99' WHEN 2 THEN '100-499'
      WHEN 3 THEN '500-999' WHEN 4 THEN '1000-9999' ELSE '10000+'
    END AS company_size,
    CASE n % 5
      WHEN 0 THEN '互联网' WHEN 1 THEN '金融' WHEN 2 THEN '电商'
      WHEN 3 THEN '企业服务' ELSE '人工智能'
    END AS industry,
    CASE n % 5
      WHEN 0 THEN '不限' WHEN 1 THEN '大专' WHEN 2 THEN '本科'
      WHEN 3 THEN '本科' ELSE '硕士'
    END AS education,
    CASE n % 6
      WHEN 0 THEN '不限' WHEN 1 THEN '应届及以下' WHEN 2 THEN '1-3年'
      WHEN 3 THEN '3-5年' WHEN 4 THEN '5-10年' ELSE '10年以上'
    END AS experience,
    6000 + ((n * 137) % 22000) AS raw_min,
    6000 + ((n * 137) % 22000) + 4000 + ((n * 53) % 14000) AS raw_max,
    (n % 17 = 0) AS unknown_salary,
    (n % 50 = 0) AS today_flag,
    (n % 90) AS day_offset,
    (n % 12) AS hour_offset
  FROM seq
)
SELECT
  'offline_sample',
  CONCAT('seed-', LPAD(b.n, 6, '0')),
  b.title,
  b.company_name,
  b.company_size,
  b.industry,
  b.city_code,
  CASE b.city_code
    WHEN '110100' THEN ELT(b.n % 3 + 1, '朝阳区', '海淀区', '东城区')
    WHEN '310100' THEN '浦东新区'
    WHEN '330100' THEN ELT(b.n % 3 + 1, '西湖区', '滨江区', '余杭区')
    WHEN '440300' THEN ELT(b.n % 2 + 1, '南山区', '福田区')
    WHEN '440100' THEN '天河区'
    WHEN '510100' THEN '武侯区'
    ELSE NULL
  END,
  IF(b.unknown_salary, NULL, b.raw_min),
  IF(b.unknown_salary, NULL, b.raw_max),
  IF(b.unknown_salary, NULL, (b.raw_min + b.raw_max) DIV 2),
  12,
  IF(b.unknown_salary, 1, 0),
  b.education,
  b.experience,
  b.job_category,
  CONCAT('岗位职责：负责', b.title, '相关系统的设计、开发与优化；参与需求评审与技术方案落地。任职要求：',
         CASE b.job_category
           WHEN '算法' THEN '熟悉机器学习、深度学习框架，具备数据挖掘与模型调优经验。'
           WHEN '数据' THEN '熟悉 SQL、Hive、Spark，具备数仓建模与数据分析能力。'
           WHEN '后端' THEN '熟悉 Java、Spring Boot、MySQL、Redis，了解微服务与高并发设计。'
           WHEN '前端' THEN '熟悉 Vue、JavaScript、TypeScript，掌握前端工程化与性能优化。'
           WHEN '测试' THEN '熟悉自动化测试、接口测试，掌握 Python 或 Java 测试框架。'
           WHEN '运维' THEN '熟悉 Linux、Docker、Kubernetes，具备 CI/CD 与监控告警经验。'
           WHEN '产品' THEN '具备需求分析、产品设计与跨团队协作能力，熟悉数据指标。'
           WHEN '设计' THEN '熟悉 UI/UX 设计规范，熟练使用主流设计工具。'
           ELSE '具备良好的沟通能力与数据分析意识，熟悉内容运营与增长方法。'
         END),
  DATE_SUB(CURDATE(), INTERVAL b.day_offset DAY),
  IF(b.today_flag,
     DATE_ADD(CURDATE(), INTERVAL b.hour_offset HOUR),
     DATE_SUB(DATE_ADD(CURDATE(), INTERVAL b.hour_offset HOUR), INTERVAL b.day_offset DAY)),
  NOW(),
  MD5(CONCAT(LOWER(TRIM(b.title)), '|', LOWER(TRIM(b.company_name)), '|', b.city_code, '|',
             IF(b.unknown_salary, '', b.raw_min), '-', IF(b.unknown_salary, '', b.raw_max), '|', b.experience)),
  1
FROM base b;

-- 技能关联：每条职位 3 个技能，按岗位类别从技能池里确定性取样。
-- 这样「技能热词」与类别相关（后端偏 Java/Spring、算法偏深度学习），而不是均匀分布。
INSERT IGNORE INTO job_skill (job_id, skill_id, weight)
WITH pool (cat, ord, sid) AS (
  SELECT '后端', 1, 1   UNION ALL SELECT '后端', 2, 18  UNION ALL SELECT '后端', 3, 10
  UNION ALL SELECT '后端', 4, 13  UNION ALL SELECT '后端', 5, 19  UNION ALL SELECT '后端', 6, 16
  UNION ALL SELECT '后端', 7, 34  UNION ALL SELECT '后端', 8, 24
  UNION ALL SELECT '前端', 1, 3   UNION ALL SELECT '前端', 2, 4   UNION ALL SELECT '前端', 3, 21
  UNION ALL SELECT '前端', 4, 22  UNION ALL SELECT '前端', 5, 23  UNION ALL SELECT '前端', 6, 59
  UNION ALL SELECT '前端', 7, 61  UNION ALL SELECT '前端', 8, 58
  UNION ALL SELECT '数据', 1, 9   UNION ALL SELECT '数据', 2, 28  UNION ALL SELECT '数据', 3, 29
  UNION ALL SELECT '数据', 4, 31  UNION ALL SELECT '数据', 5, 75  UNION ALL SELECT '数据', 6, 76
  UNION ALL SELECT '数据', 7, 97  UNION ALL SELECT '数据', 8, 100
  UNION ALL SELECT '算法', 1, 2   UNION ALL SELECT '算法', 2, 62  UNION ALL SELECT '算法', 3, 63
  UNION ALL SELECT '算法', 4, 32  UNION ALL SELECT '算法', 5, 33  UNION ALL SELECT '算法', 6, 66
  UNION ALL SELECT '算法', 7, 68  UNION ALL SELECT '算法', 8, 120
  UNION ALL SELECT '测试', 1, 2   UNION ALL SELECT '测试', 2, 1   UNION ALL SELECT '测试', 3, 72
  UNION ALL SELECT '测试', 4, 73  UNION ALL SELECT '测试', 5, 70  UNION ALL SELECT '测试', 6, 71
  UNION ALL SELECT '测试', 7, 24  UNION ALL SELECT '测试', 8, 26
  UNION ALL SELECT '运维', 1, 26  UNION ALL SELECT '运维', 2, 24  UNION ALL SELECT '运维', 3, 25
  UNION ALL SELECT '运维', 4, 106 UNION ALL SELECT '运维', 5, 107 UNION ALL SELECT '运维', 6, 105
  UNION ALL SELECT '运维', 7, 89  UNION ALL SELECT '运维', 8, 101
  UNION ALL SELECT '产品', 1, 113 UNION ALL SELECT '产品', 2, 116 UNION ALL SELECT '产品', 3, 31
  UNION ALL SELECT '产品', 4, 114 UNION ALL SELECT '产品', 5, 118 UNION ALL SELECT '产品', 6, 119
  UNION ALL SELECT '产品', 7, 9   UNION ALL SELECT '产品', 8, 115
  UNION ALL SELECT '设计', 1, 117 UNION ALL SELECT '设计', 2, 114 UNION ALL SELECT '设计', 3, 113
  UNION ALL SELECT '设计', 4, 59  UNION ALL SELECT '设计', 5, 61  UNION ALL SELECT '设计', 6, 115
  UNION ALL SELECT '设计', 7, 22  UNION ALL SELECT '设计', 8, 21
  UNION ALL SELECT '运营', 1, 119 UNION ALL SELECT '运营', 2, 31  UNION ALL SELECT '运营', 3, 118
  UNION ALL SELECT '运营', 4, 114 UNION ALL SELECT '运营', 5, 115 UNION ALL SELECT '运营', 6, 9
  UNION ALL SELECT '运营', 7, 113 UNION ALL SELECT '运营', 8, 117
)
SELECT j.id, p.sid, 1 + ((j.id + k.n) % 3)
FROM job_info j
JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2) k
JOIN pool p ON p.cat = j.job_category AND p.ord = 1 + ((j.id * 7 + k.n * 11) % 8)
WHERE j.source = 'offline_sample';

-- 预聚合占位：由后端 PreAggregateJob 启动后补齐，此处不写入，避免与真实口径冲突
