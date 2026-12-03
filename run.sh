#!/usr/bin/env bash
# 产地检疫出证系统 - 一键启动（使用已构建的 fat jar，前端已内嵌）
# 需要 JDK 17+。数据使用 ./data 下的 H2 文件库，首次启动自动初始化演示数据。
set -euo pipefail
cd "$(dirname "$0")"

JAVA_BIN=""
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA_BIN="$JAVA_HOME/bin/java"
fi
if [ -z "$JAVA_BIN" ]; then
  for c in /opt/homebrew/opt/openjdk@17/bin/java /opt/homebrew/opt/openjdk@21/bin/java \
           /opt/homebrew/opt/openjdk/bin/java /usr/bin/java; do
    if [ -x "$c" ]; then JAVA_BIN="$c"; break; fi
  done
fi
if [ -z "$JAVA_BIN" ]; then
  echo "未找到 JDK 17+，请安装 JDK 17 或设置 JAVA_HOME。" >&2
  exit 1
fi

JAR="target/qcert-1.0.0.jar"
if [ ! -f "$JAR" ]; then
  echo "未找到 $JAR，请先执行 ./build.sh 或：mvn -DskipTests package" >&2
  exit 1
fi

echo "使用 Java: $("$JAVA_BIN" -version 2>&1 | head -1)"
echo "启动产地检疫出证系统：http://localhost:8088"
echo "演示账号：admin / vet / farmer / receiver，密码均为 123456"
exec "$JAVA_BIN" -jar "$JAR" "$@"
