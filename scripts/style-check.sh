#!/usr/bin/env bash
# 代码规范自查：零依赖版本（不联网、不装包）
#   bash scripts/style-check.sh            全量检查
#   bash scripts/style-check.sh --json     机器可读
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PY="$ROOT/python/rag-service/.venv/Scripts/python.exe"
[ -x "$PY" ] || PY="python"
"$PY" "$ROOT/tools/style_check.py" "$@"
