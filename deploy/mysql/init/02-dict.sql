-- 职数洞察 · 字典与基础配置
-- 可重复执行（ON DUPLICATE KEY UPDATE）

SET NAMES utf8mb4;

USE jobinsight;

-- ---------- 角色 ----------
INSERT INTO sys_role (code, name) VALUES
  ('ADMIN', '管理员'),
  ('USER',  '普通用户')
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- ---------- 城市字典（直辖市按市级计 1，区县保留） ----------
INSERT INTO city_dict (code, name, short_name, level, parent_code) VALUES
  ('110100', '北京市', '北京', 2, '110000'),
  ('120100', '天津市', '天津', 2, '120000'),
  ('310100', '上海市', '上海', 2, '310000'),
  ('500100', '重庆市', '重庆', 2, '500000'),
  ('330100', '杭州市', '杭州', 2, '330000'),
  ('320100', '南京市', '南京', 2, '320000'),
  ('320500', '苏州市', '苏州', 2, '320000'),
  ('330200', '宁波市', '宁波', 2, '330000'),
  ('440100', '广州市', '广州', 2, '440000'),
  ('440300', '深圳市', '深圳', 2, '440000'),
  ('441900', '东莞市', '东莞', 2, '440000'),
  ('440600', '佛山市', '佛山', 2, '440000'),
  ('510100', '成都市', '成都', 2, '510000'),
  ('420100', '武汉市', '武汉', 2, '420000'),
  ('430100', '长沙市', '长沙', 2, '430000'),
  ('610100', '西安市', '西安', 2, '610000'),
  ('410100', '郑州市', '郑州', 2, '410000'),
  ('370100', '济南市', '济南', 2, '370000'),
  ('370200', '青岛市', '青岛', 2, '370000'),
  ('340100', '合肥市', '合肥', 2, '340000'),
  ('350100', '福州市', '福州', 2, '350000'),
  ('350200', '厦门市', '厦门', 2, '350000'),
  ('210100', '沈阳市', '沈阳', 2, '210000'),
  ('320200', '无锡市', '无锡', 2, '320000')
ON DUPLICATE KEY UPDATE name = VALUES(name), short_name = VALUES(short_name);

INSERT INTO city_dict (code, name, short_name, level, parent_code) VALUES
  ('110105', '朝阳区', '朝阳', 3, '110100'),
  ('110108', '海淀区', '海淀', 3, '110100'),
  ('310115', '浦东新区', '浦东', 3, '310100'),
  ('330106', '西湖区', '西湖', 3, '330100'),
  ('330108', '滨江区', '滨江', 3, '330100'),
  ('330110', '余杭区', '余杭', 3, '330100'),
  ('440304', '福田区', '福田', 3, '440300'),
  ('440305', '南山区', '南山', 3, '440300'),
  ('440106', '天河区', '天河', 3, '440100'),
  ('510107', '武侯区', '武侯', 3, '510100')
ON DUPLICATE KEY UPDATE name = VALUES(name), parent_code = VALUES(parent_code);

-- ---------- 技能词典 ----------
INSERT INTO skill_dict (name, category, aliases, match_mode) VALUES
  ('Java',        '编程语言', 'java,jdk',                 'WORD'),
  ('Python',      '编程语言', 'python,py3',               'WORD'),
  ('JavaScript',  '编程语言', 'javascript,js,es6',        'WORD'),
  ('TypeScript',  '编程语言', 'typescript,ts',            'WORD'),
  ('Go',          '编程语言', 'golang',                   'WORD'),
  ('C++',         '编程语言', 'cpp,c++',                  'SUB'),
  ('C#',          '编程语言', 'csharp,c#',                'SUB'),
  ('PHP',         '编程语言', 'php',                      'WORD'),
  ('SQL',         '数据库',   'sql',                      'WORD'),
  ('MySQL',       '数据库',   'mysql',                    'WORD'),
  ('PostgreSQL',  '数据库',   'postgresql,postgres,pgsql','WORD'),
  ('Oracle',      '数据库',   'oracle',                   'WORD'),
  ('Redis',       '数据库',   'redis',                    'WORD'),
  ('MongoDB',     '数据库',   'mongodb,mongo',            'WORD'),
  ('Elasticsearch','数据库',  'elasticsearch,es',         'WORD'),
  ('Kafka',       '中间件',   'kafka',                    'WORD'),
  ('RabbitMQ',    '中间件',   'rabbitmq',                 'WORD'),
  ('Spring Boot', '框架',     'spring boot,springboot',   'WORD'),
  ('Spring Cloud','框架',     'spring cloud,springcloud', 'WORD'),
  ('MyBatis',     '框架',     'mybatis',                  'WORD'),
  ('Vue',         '框架',     'vue,vue.js,vuejs',         'WORD'),
  ('React',       '框架',     'react,react.js',           'WORD'),
  ('Node.js',     '框架',     'node.js,nodejs,node js',   'WORD'),
  ('Docker',      '工具',     'docker,容器化',            'WORD'),
  ('Kubernetes',  '工具',     'kubernetes,k8s',           'WORD'),
  ('Linux',       '工具',     'linux,centos,ubuntu',      'WORD'),
  ('Git',         '工具',     'git,gitlab',               'WORD'),
  ('Hive',        '大数据',   'hive',                     'WORD'),
  ('Spark',       '大数据',   'spark',                    'WORD'),
  ('Flink',       '大数据',   'flink',                    'WORD'),
  ('数据分析',    '能力',     '数据分析,数据洞察',        'WORD'),
  ('机器学习',    '能力',     '机器学习,machine learning','WORD'),
  ('数据挖掘',    '能力',     '数据挖掘',                 'WORD'),
  ('微服务',      '能力',     '微服务,microservice',      'WORD'),
  ('高并发',      '能力',     '高并发,高可用',            'WORD'),
  ('分布式',      '能力',     '分布式,distributed',       'WORD'),
  -- ---------- 扩充至 120 个技能（对齐 PRD「初始化约 120 个技能」） ----------
  ('Kotlin',      '编程语言', 'kotlin',                   'WORD'),
  ('Scala',       '编程语言', 'scala',                    'WORD'),
  ('R',           '编程语言', 'r语言,r',                  'WORD'),
  ('Rust',        '编程语言', 'rust',                     'WORD'),
  ('Swift',       '编程语言', 'swift',                    'WORD'),
  ('Objective-C', '编程语言', 'objective-c,objc',         'WORD'),
  ('Ruby',        '编程语言', 'ruby',                     'WORD'),
  ('Perl',        '编程语言', 'perl',                     'WORD'),
  ('Lua',         '编程语言', 'lua',                      'WORD'),
  ('Dart',        '编程语言', 'dart',                     'WORD'),
  ('Shell',       '编程语言', 'shell,bash',               'WORD'),
  ('MATLAB',      '编程语言', 'matlab',                   'WORD'),
  ('Spring MVC',  '框架',     'spring mvc,springmvc',     'WORD'),
  ('Spring Security','框架',  'spring security',          'WORD'),
  ('Hibernate',   '框架',     'hibernate',                'WORD'),
  ('Django',      '框架',     'django',                   'WORD'),
  ('Flask',       '框架',     'flask',                    'WORD'),
  ('FastAPI',     '框架',     'fastapi',                  'WORD'),
  ('Gin',         '框架',     'gin,gin框架',              'WORD'),
  ('Express',     '框架',     'express,express.js',       'WORD'),
  ('Angular',     '框架',     'angular',                  'WORD'),
  ('Tailwind CSS','框架',     'tailwind,tailwindcss',     'WORD'),
  ('Element Plus','框架',     'element plus,element-ui',  'WORD'),
  ('Ant Design',  '框架',     'ant design,antd',          'WORD'),
  ('ECharts',     '框架',     'echarts',                  'WORD'),
  ('PyTorch',     '框架',     'pytorch',                  'WORD'),
  ('TensorFlow',  '框架',     'tensorflow,tf',            'WORD'),
  ('scikit-learn','框架',     'scikit-learn,sklearn',     'WORD'),
  ('Keras',       '框架',     'keras',                    'WORD'),
  ('XGBoost',     '框架',     'xgboost,xgb',              'WORD'),
  ('LightGBM',    '框架',     'lightgbm,lgb',             'WORD'),
  ('LangChain',   '框架',     'langchain',                'WORD'),
  ('Transformers','框架',     'transformers,huggingface', 'WORD'),
  ('JUnit',       '工具',     'junit',                    'WORD'),
  ('TestNG',      '工具',     'testng',                   'WORD'),
  ('Pytest',      '工具',     'pytest',                   'WORD'),
  ('Selenium',    '工具',     'selenium',                 'WORD'),
  ('SQL Server',  '数据库',   'sql server,sqlserver,mssql','WORD'),
  ('TiDB',        '数据库',   'tidb',                     'WORD'),
  ('ClickHouse',  '数据库',   'clickhouse,ck',            'WORD'),
  ('HBase',       '数据库',   'hbase',                    'WORD'),
  ('Neo4j',       '数据库',   'neo4j',                    'WORD'),
  ('SQLite',      '数据库',   'sqlite',                   'WORD'),
  ('InfluxDB',    '数据库',   'influxdb',                 'WORD'),
  ('StarRocks',   '数据库',   'starrocks',                'WORD'),
  ('RocketMQ',    '中间件',   'rocketmq,rmq',             'WORD'),
  ('ActiveMQ',    '中间件',   'activemq',                 'WORD'),
  ('Nacos',       '中间件',   'nacos',                    'WORD'),
  ('ZooKeeper',   '中间件',   'zookeeper,zk',             'WORD'),
  ('Sentinel',    '中间件',   'sentinel',                 'WORD'),
  ('Dubbo',       '中间件',   'dubbo',                    'WORD'),
  ('gRPC',        '中间件',   'grpc',                     'WORD'),
  ('Nginx',       '中间件',   'nginx',                    'WORD'),
  ('Tomcat',      '中间件',   'tomcat',                   'WORD'),
  ('Netty',       '中间件',   'netty',                    'WORD'),
  ('Hadoop',      '大数据',   'hadoop',                   'WORD'),
  ('MapReduce',   '大数据',   'mapreduce,mr',             'WORD'),
  ('HDFS',        '大数据',   'hdfs',                     'WORD'),
  ('Trino',       '大数据',   'trino,presto',             'WORD'),
  ('Iceberg',     '大数据',   'iceberg',                  'WORD'),
  ('Airflow',     '大数据',   'airflow',                  'WORD'),
  ('DolphinScheduler','大数据','dolphinscheduler',        'WORD'),
  ('Kylin',       '大数据',   'kylin',                    'WORD'),
  ('DataX',       '大数据',   'datax',                    'WORD'),
  ('AWS',         '工具',     'aws,亚马逊云',             'WORD'),
  ('阿里云',      '工具',     'aliyun,阿里云',            'WORD'),
  ('腾讯云',      '工具',     'tencent cloud,腾讯云',     'WORD'),
  ('华为云',      '工具',     'huaweicloud,华为云',       'WORD'),
  ('Jenkins',     '工具',     'jenkins',                  'WORD'),
  ('Prometheus',  '工具',     'prometheus',               'WORD'),
  ('Grafana',     '工具',     'grafana',                  'WORD'),
  ('SkyWalking',  '工具',     'skywalking,链路追踪',      'WORD'),
  ('Maven',       '工具',     'maven',                    'WORD'),
  ('Gradle',      '工具',     'gradle',                   'WORD'),
  ('Vite',        '工具',     'vite',                     'WORD'),
  ('Postman',     '工具',     'postman',                  'WORD'),
  ('需求分析',    '能力',     '需求分析,需求调研',        'WORD'),
  ('沟通能力',    '能力',     '沟通能力,沟通协调',        'WORD'),
  ('团队协作',    '能力',     '团队协作,跨团队协作',      'WORD'),
  ('项目管理',    '能力',     '项目管理,项目推进',        'WORD'),
  ('数据可视化',  '能力',     '数据可视化,可视化',        'WORD'),
  ('A/B测试',     '能力',     'ab测试,abtest',            'WORD'),
  ('用户增长',    '能力',     '用户增长,增长黑客',        'WORD'),
  ('推荐系统',    '能力',     '推荐系统,推荐算法',        'WORD')
ON DUPLICATE KEY UPDATE aliases = VALUES(aliases), category = VALUES(category), match_mode = VALUES(match_mode);

-- ---------- 采集配置种子 ----------
INSERT INTO crawl_config (source, keyword, city_code, max_page, cron_expr, enabled)
SELECT 'offline_sample', '数据分析', '330100', 3, '0 2 * * *', 1
WHERE NOT EXISTS (
  SELECT 1 FROM crawl_config WHERE source = 'offline_sample' AND keyword = '数据分析' AND city_code = '330100'
);

INSERT INTO crawl_config (source, keyword, city_code, max_page, cron_expr, enabled)
SELECT 'offline_sample', 'Java', '110100', 3, '0 2 * * *', 1
WHERE NOT EXISTS (
  SELECT 1 FROM crawl_config WHERE source = 'offline_sample' AND keyword = 'Java' AND city_code = '110100'
);

INSERT INTO crawl_config (source, keyword, city_code, max_page, cron_expr, enabled)
SELECT 'offline_sample', '前端', '310100', 3, '0 2 * * *', 1
WHERE NOT EXISTS (
  SELECT 1 FROM crawl_config WHERE source = 'offline_sample' AND keyword = '前端' AND city_code = '310100'
);
