#!/usr/bin/env bash
# =====================================================================
# 开发环境一键常驻启动：8 个后端 + 前端 dev server
#
#   bash scripts/dev-all.sh
#
# 与 start-all.sh 的区别：这个脚本**不退出**，会一直 wait 住，
# 适合放在后台任务/独立终端里长期跑。Ctrl+C 或关闭终端即全部退出。
#
# 日志：logs/<服务名>.log
# =====================================================================
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOGDIR="$ROOT/logs"

# 本地密钥/敏感配置（.env.dev 已被 .gitignore 的 .env.* 忽略）
if [ -f "$ROOT/.env.dev" ]; then set -a; . "$ROOT/.env.dev"; set +a; fi
mkdir -p "$LOGDIR"

C() { printf '\033[%sm%s\033[0m\n' "$1" "$2"; }
port_pid() { netstat -ano 2>/dev/null | grep LISTENING | grep ":$1 " | awk '{print $5}' | head -1; }

PIDS=()
cleanup() {
  C 33 "正在停止全部服务..."
  for p in "${PIDS[@]:-}"; do [ -n "$p" ] && kill "$p" 2>/dev/null; done
  for port in 8080 8081 8082 8083 8084 8085 8001 8002 1420; do
    p=$(port_pid "$port"); [ -n "$p" ] && taskkill //F //PID "$p" >/dev/null 2>&1
  done
  C 32 "已停止"
}
trap cleanup EXIT INT TERM

PY_BIN="$ROOT/python/rag-service/.venv/Scripts/python.exe"
[ -x "$PY_BIN" ] || { C 31 "缺少 rag-service 的 venv"; exit 1; }

C 36 "1/3 Python 执行面"
( cd "$ROOT/python/rag-service" && exec "$PY_BIN" -m uvicorn rag_service.main:app --host 127.0.0.1 --port 8002 ) > "$LOGDIR/rag-service.log" 2>&1 &
PIDS+=($!)
( cd "$ROOT/python/agent-runtime-api" && exec "$PY_BIN" -m uvicorn app.main:app --host 127.0.0.1 --port 8001 ) > "$LOGDIR/agent-runtime-api.log" 2>&1 &
PIDS+=($!)

C 36 "2/3 Java 控制面"
for spec in "loh-user-tenant:8081" "loh-agent-config:8082" "loh-conversation:8083" \
            "loh-billing-log:8085" "loh-task-scheduler:8084" "loh-gateway:8080"; do
  name="${spec%%:*}"; port="${spec##*:}"
  jar="$ROOT/$name/target/$name-1.0.0-SNAPSHOT.jar"
  if [ ! -f "$jar" ]; then C 31 "  缺少 $jar（先 mvn -o clean package -DskipTests）"; exit 1; fi
  ( env -u SERVER__PORT -u SERVER_PORT java -jar "$jar" ) > "$LOGDIR/$name.log" 2>&1 &
  PIDS+=($!)
done

C 36 "3/3 前端 dev server"
( cd "$ROOT/fronted" && exec npx vite --port 1420 ) > "$LOGDIR/frontend.log" 2>&1 &
PIDS+=($!)

C 36 "等待就绪..."
for spec in "8002:rag-service" "8001:agent-runtime" "8081:user-tenant" "8082:agent-config" \
            "8083:conversation" "8085:billing" "8084:task-scheduler" "8080:gateway" "1420:frontend"; do
  port="${spec%%:*}"; name="${spec##*:}"; n=0
  while [ $n -lt 90 ]; do
    [ -n "$(port_pid "$port")" ] && break
    sleep 1; n=$((n+1))
  done
  if [ -n "$(port_pid "$port")" ]; then
    printf '  \033[32m✓\033[0m %-16s %s\n' "$name" "$port"
  else
    printf '  \033[31m✗\033[0m %-16s %s（看 logs/%s.log）\n' "$name" "$port" "$name"
  fi
done

echo
C 32 "开发环境已就绪"
echo "  前端      http://localhost:1420"
echo "  网关      http://localhost:8080"
echo "  rag 健康  http://localhost:8002/health"
echo "  账号      platform / admin / Admin@12345"
echo
echo "  日志目录  $LOGDIR/"
echo "  按 Ctrl+C 停止全部"

# 常驻：把日志汇总到当前终端，同时保持进程存活
tail -F "$LOGDIR/frontend.log" 2>/dev/null
