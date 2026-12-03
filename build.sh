#!/usr/bin/env bash
# 产地检疫出证系统 - 完整构建：前端（Vue3+Vite）→ 后端（Spring Boot 打包，前端产物内嵌）
set -euo pipefail
cd "$(dirname "$0")"

# 1) 前端
echo "==> 构建前端..."
if [ ! -d frontend/node_modules ]; then
  (cd frontend && npm install --no-audit --no-fund)
fi
(cd frontend && npm run build)

# 2) 后端
echo "==> 构建后端..."
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
MVN=""
if command -v mvn >/dev/null 2>&1; then
  MVN="mvn"
else
  CACHED_MVN="$(ls -d "$HOME"/.m2/wrapper/dists/apache-maven-3.8.6-bin/*/apache-maven-3.8.6/bin/mvn 2>/dev/null | head -1 || true)"
  if [ -n "$CACHED_MVN" ] && [ -x "$CACHED_MVN" ]; then
    MVN="$CACHED_MVN"
  fi
fi
if [ -z "$MVN" ]; then
  echo "未找到 Maven，请安装 Maven 3.8+ 或设置 PATH。" >&2
  exit 1
fi
"$MVN" clean package
echo "==> 构建完成：target/qcert-1.0.0.jar，执行 ./run.sh 启动"
