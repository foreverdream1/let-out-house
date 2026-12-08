# sql/ — 历史手工迁移脚本（已归档）

> **自 V12 起，数据库迁移由 Flyway 接管**，脚本位于：
> `loh-user-tenant/src/main/resources/db/migration/`

## 为什么不把这些脚本搬进 Flyway

`V1~V11` 里有大量动态 DDL（`SET @sql := ...` + `PREPARE/EXECUTE` 做幂等判断），
塞进 Flyway 的语句解析器容易踩坑；而库里已经执行过，重写历史收益为零。

采用业界常见的「**平滑接管**」方式：

| 场景 | 做法 |
|---|---|
| 现有环境（已执行过 V1~V11） | Flyway `baseline-version=11`，只自动执行 V12+ |
| 全新环境 | 先手工按序执行本目录 `V1~V11`，再启动 `loh-user-tenant`，Flyway 从 V12 接上 |

## 新环境首次初始化

```bash
for f in V1__*.sql V2__*.sql V3__*.sql V4__*.sql V5__*.sql V6__*.sql V7__*.sql V8__*.sql V9__*.sql V10__*.sql V11__*.sql; do
  mysql -h <host> -u loh_migrate -p < "$f"
done
# 之后正常启动 user-tenant，Flyway 会自动创建 flyway_schema_history 并执行 V12+
```

## 账号约定

| 账号 | 用途 |
|---|---|
| `loh_migrate` | **仅 DDL**（Flyway 使用的账号，见 `spring.flyway.user`） |
| `loh_app` | 业务 DML（各服务 `spring.datasource`） |
| `loh_ro` | 只读（rag-service 检索回查） |

## 校验迁移状态

```sql
SELECT installed_rank, version, description, type, success, installed_on
FROM flyway_schema_history ORDER BY installed_rank;
```
