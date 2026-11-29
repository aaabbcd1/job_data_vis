# 部署与排障

## 1 启动

```bash
cd deploy
cp .env.example .env
docker compose up -d --build
docker compose ps
docker compose logs -f backend crawler
```

构建上下文指向仓库根目录下的 `backend/`、`crawler/`、`frontend/`（`web` 的上下文为仓库根），因此必须在完整的仓库目录中执行，不能只拷贝 `deploy/` 单独部署。

## 2 访问

- 大屏：`http://<host>/`
- 接口文档：`http://<host>:8080/doc.html`
- 健康检查：`http://<host>:8080/actuator/health`

## 3 常见问题

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 页面 502 | backend 未通过健康检查 | `docker compose ps` 看 backend 是否 unhealthy；`docker compose logs backend` 查启动异常 |
| 统计接口返回空 | 预聚合尚未完成或筛选过严 | 等待 1-2 分钟；`docker compose logs backend` 查看「预聚合完成」 |
| 登录 40102 | 连续失败 5 次触发锁定 | 等待 10 分钟，或按下节重置 |
| 大屏数据不更新 | 缓存未失效 | 采集成功后 `CacheEvictJob` 最多 5 分钟内清理；也可重启 backend（缓存存 Redis，重启不清） |
| 采集任务一直 PENDING | crawler 未启动 / Redis 队列不可达 | 检查 `docker compose logs crawler` 与 `redis-cli LLEN crawl:queue`；兜底扫描每 30s 会捡起漏网任务 |
| 采集瞬间报 `'cryptography' package is required` | 镜像缺少 MySQL 8 认证依赖 | 已在 `crawler/requirements.txt` 固定 `cryptography`，重新 `docker compose build crawler` |
| 中文显示为 `æ•°æ®` | 初始化导入时客户端按 latin1 解析 | 三个初始化脚本首部已声明 `SET NAMES utf8mb4`；手工导入请加 `--default-character-set=utf8mb4` |
| MySQL 初始化未执行 | 数据卷已存在 | 只会在空数据卷首次启动执行；重置见下文 |

## 4 重置演示数据（会删除全部数据）

```bash
cd deploy
docker compose down -v
docker compose up -d --build
```

`docker compose down -v` 会删除 `mysql-data` 与 `redis-data` 卷，属于破坏性操作，仅限本地演示环境。

## 5 配置

所有可调参数见 `.env.example` 与设计文档 10.4。生产环境必须修改：

- `MYSQL_ROOT_PASSWORD`
- `MYSQL_PASSWORD`
- `JWT_SECRET`（≥ 32 字节）

## 6 备份与清理

| 任务 | 归属 | 时间 |
| --- | --- | --- |
| 增量采集 | Python cron | 每日 02:00（`crawl_config.cron_expr`） |
| 预聚合 | Java | 每日 03:00 + 每小时补算 |
| 原始层清理 | Python | 每日 04:00，保留 7 天，失败样本单独保留 |
| 数据库备份 | 宿主 crontab | 建议每日 05:00，`mysqldump` 后 gzip |

备份示例（宿主执行）：

```bash
docker compose exec -T mysql mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --single-transaction --routines jobinsight | gzip > jobinsight_$(date +%F).sql.gz
```
