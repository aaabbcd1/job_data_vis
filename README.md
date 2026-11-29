# 职数洞察 · 招聘信息数据可视化平台

面向招聘数据的采集、清洗、统计与可视化平台。采集层 Python 与 服务层 Spring Boot 通过 MySQL + Redis 单向协作，展示层为 Vue 3 单页应用。

## 1 技术栈

| 层 | 技术 |
| --- | --- |
| 展示层 | Vue 3、Vite、Pinia、Vue Router、Element Plus、ECharts（按需引入） |
| 服务层 | Java 17、Spring Boot 3.2、Spring Security + JWT、MyBatis-Plus、Redis |
| 采集层 | Python 3.11、requests、PyMySQL、redis-py、固定窗口 cron 调度 |
| 存储 | MySQL 8.0（utf8mb4）、Redis 7（队列 / 进度 / 缓存 / 限流） |
| 部署 | Docker Compose + Nginx |

## 2 目录结构

```text
job_data_vis/
├─ backend/                 # Spring Boot 服务（common / config / security / module）
├─ crawler/                 # Python 采集服务（fetcher / parser / cleaner / repository / scheduler）
├─ frontend/                # Vue 3 应用（api / stores / composables / components / views）
├─ deploy/
│  ├─ docker-compose.yml
│  ├─ nginx/default.conf
│  └─ mysql/init/{01-schema.sql, 02-dict.sql, 03-seed.sql}
├─ docs/开发规范.md
├─ 招聘信息数据可视化平台_PRD_V1.0.md
└─ 招聘信息数据可视化平台_系统设计文档_V1.0.md
```

## 3 一键启动

前置条件：Docker Desktop 已启动，4 核 8G 以上。

```bash
cd deploy
cp .env.example .env        # 生产环境必须修改 MYSQL_ROOT_PASSWORD 与 JWT_SECRET
docker compose up -d --build
docker compose ps
```

首次启动 MySQL 会自动执行 `deploy/mysql/init` 下三个脚本：建表、字典（120 个技能 / 34 条城市）、5000 条演示职位。三个脚本均可重复执行（`CREATE TABLE IF NOT EXISTS` + `ON DUPLICATE KEY UPDATE` / `INSERT IGNORE`），不会产生重复数据。

`web` 容器会等待 `backend` 通过 `/actuator/health` 检查后再启动，首次访问无需刷新等待。

| 服务 | 地址 |
| --- | --- |
| 数据大屏 | http://localhost/ |
| 职位检索 | http://localhost/jobs |
| 接口文档 | http://localhost:8080/doc.html |
| 健康检查 | http://localhost:8080/actuator/health |

默认账号（首次启动由后端创建，密码可用 `ADMIN_INIT_PASSWORD` / `DEMO_INIT_PASSWORD` 覆盖，登录后请修改）：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `Abc12345` | ADMIN |
| `demo` | `Abc12345` | USER |

启动后后端会异步预聚合最近 30 天的 `daily_stat`，首次大屏请求在预聚合完成前会走明细兜底，属预期行为。

## 4 本地开发

### 4.1 基础服务

```bash
cd deploy
docker compose up -d mysql redis
```

### 4.2 后端

```bash
cd backend
mvn spring-boot:run
```

默认连接 `127.0.0.1:3306` 与 `127.0.0.1:6379`，可用 `MYSQL_*` / `REDIS_*` 环境变量覆盖。

### 4.3 采集服务

在仓库根目录执行（包路径为 `crawler.main`，不能在 `crawler/` 内执行）：

```bash
pip install -r crawler/requirements.txt
python -m crawler.main
```

离线数据源 `offline_sample` 不发起网络请求，读取固定 HTML 快照，用于断网演示与联调。触发一次采集：后台 → 采集任务 → 选择配置 → 立即采集，或直接调用：

```bash
curl -X POST http://localhost:8080/api/admin/crawl/tasks \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"configId":1}'
```

### 4.4 前端

```bash
cd frontend
npm install
npm run dev
```

Vite 将 `/api` 代理到 `http://localhost:8080`。需要改后端地址或轮询间隔时，复制 `frontend/.env.example` 为 `frontend/.env` 后调整 `VITE_API_BASE` / `VITE_POLL_INTERVAL`。

## 5 已实现能力

| 模块 | 内容 |
| --- | --- |
| 采集 | 限速（1.5-3.5s 抖动）、UA 池、重试退避、解析器注册、清洗管道、三层去重、幂等写入、断点游标、心跳、取消、cron 增量与 PENDING 兜底扫描、原始层清理 |
| 清洗算法 | 薪资解析（K/千/万/年/天/时、14 薪、单边区间、面议、异常拦截）、学历/经验/规模映射、城市三级匹配、岗位类别规则、技能词边界匹配、内容指纹 |
| 统计 | overview / salary / city / skills / education / category / trend / salary-factor（8 个接口共用筛选参数组） |
| 缓存 | `stats:{维度}:{filterHash}`，TTL 600-3600s，SCAN + UNLINK 失效，Redis 故障时 fail-open |
| 预聚合 | `daily_stat` 按日 × 城市 × 类别幂等重算，每日 03:00 补算 30 天，每小时补算昨日与今日 |
| 鉴权 | JWT access/refresh、BCrypt、连续失败锁定、路径 + `@PreAuthorize` 双保险 |
| 限流 | Redis 固定窗口：只读 100/min/IP、写 20/min/用户、登录 10/min/IP、导出 5/min 全局，超限 42901 + `Retry-After` |
| 管理 | 采集任务触发/停止/进度、配置编辑、职位软删除、Excel 流式导出、质量看板、审计日志 |
| 前端 | 8 个面板联动、URL 可复现、请求取消与 seq 竞态处理、空态/错误态/骨架、图表导出由 `getDataURL` 能力预留 |

## 6 测试

```bash
# 采集层：薪资、枚举、城市、技能、指纹、清洗管道、cron
python -m unittest discover -s crawler/tests -t . -v

# 后端：FilterHash、分页与排序白名单
cd backend && mvn test

# 前端构建校验
cd frontend && npm run build
```

## 7 接口速览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 access/refresh |
| POST | `/api/auth/refresh` | 刷新 accessToken |
| GET | `/api/stats/overview` | 指标卡 |
| GET | `/api/stats/salary` | 薪资分布（7 桶 + 面议） |
| GET | `/api/stats/city?top=10` | 城市对比 |
| GET | `/api/stats/skills?top=20` | 技能热度 |
| GET | `/api/stats/education` | 学历与经验 |
| GET | `/api/stats/category` | 岗位类别 |
| GET | `/api/stats/trend` | 日新增与薪资趋势 |
| GET | `/api/stats/salary-factor?dimension=experience` | 经验/学历与薪资 |
| GET | `/api/jobs` | 职位检索 |
| GET | `/api/jobs/{id}` | 职位详情 |
| POST | `/api/user/favorites/{jobId}` | 收藏 |
| POST | `/api/admin/crawl/tasks` | 触发采集 |
| GET | `/api/admin/crawl/tasks/{id}/progress` | 任务进度 |
| POST | `/api/admin/crawl/tasks/{id}/stop` | 停止任务 |
| GET | `/api/admin/jobs/export` | Excel 导出 |
| GET | `/api/admin/quality/overview` | 质量看板 |
| GET | `/api/admin/logs` | 审计日志 |

筛选参数组：`range | startDate/endDate | cities | education | experience | salaryMin/salaryMax | keyword | skillId | jobCategory`。薪资筛选为区间重叠（`job.salary_max >= salaryMin AND job.salary_min <= salaryMax`）。

## 8 设计取舍与已知限制

| 项 | 说明 |
| --- | --- |
| 预聚合加权中位数 | `daily_stat` 只存分组中位数，聚合路径按 `job_cnt` 加权近似；当预聚合未覆盖完整时间范围时自动回退明细，保证口径不缺失 |
| 技能 / 关键词 / 学历 / 经验 / 薪资筛选 | 不参与预聚合，固定走明细并依赖相应索引 |
| 在线解析测试 | 设计文档 7.6 的 `POST /api/admin/crawl/configs/{id}/test` 未在 V1.0 实现：服务层禁止解析 HTML，在线测试应由采集进程提供，列入 V1.1 |
| 导出 | 同步写响应 + 信号量限并发 2（设计目标为独立线程池异步导出，V1.1 完善）；上限 5 万行 |
| 前端包体 | Element Plus 全量引入，首屏 chunk 约 960KB（gzip 321KB）；后续可用 unplugin 按需引入 |
| 城市/技能字典 | 前端 `stores/meta.js` 与 `02-dict.sql` 双份维护，新增城市需同步两处 |
| 登录注销 | 无状态注销，服务端黑名单预留未实现 |
| 初始密码 | 由 `ADMIN_INIT_PASSWORD` / `DEMO_INIT_PASSWORD` 注入，V1.0 未做首次登录强制改密 |

## 9 文档地图

| 文档 | 用途 |
| --- | --- |
| `招聘信息数据可视化平台_PRD_V1.0.md` | 需求、验收口径、优先级 |
| `招聘信息数据可视化平台_系统设计文档_V1.0.md` | 架构、接口契约、DDL、算法、部署 |
| `docs/开发规范.md` | 分支、提交、评审与变更流程 |
| `deploy/README.md` | 部署排障与数据重置 |
