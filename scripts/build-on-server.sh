#!/usr/bin/env bash
# =============================================================================
# 服务器发版脚本（Hub 不通时用）
#
# 前置：
#   1. 源码已 rsync 到本目录上级（项目根，如 /opt/spring_demo）
#   2. 已 docker load 过 amd64 的 JDK/JRE，并建议打标签：
#        temurin-jdk:17-amd64
#        temurin-jre:17-amd64
#      （Mac 导出时务必 --platform linux/amd64，详见 README「发版到服务器」）
#   3. 服务器上已有 .env（不要从本机覆盖）
#
# 做什么：
#   - 选用本地基础镜像（优先 temurin-*-amd64，否则 eclipse-temurin 原 tag）
#   - 用 java -version 确认镜像可跑（避开空的 multi-arch 索引）
#   - 以镜像 ID 做 docker build（不访问 Docker Hub）
#   - 重建并启动 app 容器（MySQL/Redis/ES 数据卷保留）
#
# 用法（在服务器项目根）：
#   chmod +x scripts/build-on-server.sh
#   ./scripts/build-on-server.sh
# =============================================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# 优先用 preferred 标签；没有则用 fallback；都没有返回空串
pick_image() {
  local preferred="$1"
  local fallback="$2"
  if docker image inspect "${preferred}" >/dev/null 2>&1; then
    echo "${preferred}"
  elif docker image inspect "${fallback}" >/dev/null 2>&1; then
    echo "${fallback}"
  else
    echo ""
  fi
}

JDK_REF="$(pick_image temurin-jdk:17-amd64 eclipse-temurin:17-jdk-jammy)"
JRE_REF="$(pick_image temurin-jre:17-amd64 eclipse-temurin:17-jre-jammy)"

if [[ -z "${JDK_REF}" || -z "${JRE_REF}" ]]; then
  echo "缺少本地 JDK/JRE 镜像。请先 load temurin-jdk:17-amd64 与 temurin-jre:17-amd64。"
  exit 1
fi

# inspect 通过不等于能跑：空索引 / 错架构常见「有 tag、java 起不来」
echo "校验镜像可运行: ${JDK_REF}"
if ! docker run --rm --pull=never "${JDK_REF}" java -version >/dev/null 2>&1; then
  echo "镜像 ${JDK_REF} 无法运行 java（可能是空的 multi-arch 索引）。"
  echo "请用 Mac 重新导出单架构镜像并 docker load。"
  exit 1
fi

# 传镜像 ID 给 Dockerfile 的 ARG，避免 FROM 再去解析 registry 名
JDK_IMAGE="$(docker images -q "${JDK_REF}" | head -1)"
JRE_IMAGE="$(docker images -q "${JRE_REF}" | head -1)"
echo "使用本地基础镜像 JDK_REF=${JDK_REF} (${JDK_IMAGE}) JRE_REF=${JRE_REF} (${JRE_IMAGE})"

# 关闭 BuildKit：经典 builder + FROM 镜像 ID 才不会偷偷查 Hub 元数据
# --pull=false：即使本地缺层也不去远程拉
DOCKER_BUILDKIT=0 COMPOSE_DOCKER_CLI_BUILD=0 docker build --pull=false \
  --build-arg "JDK_IMAGE=${JDK_IMAGE}" \
  --build-arg "JRE_IMAGE=${JRE_IMAGE}" \
  -t spring-demo-app:local \
  .

# 只重建 app；依赖中间件已在跑则复用
DOCKER_BUILDKIT=0 COMPOSE_DOCKER_CLI_BUILD=0 \
  docker compose --profile app up -d --force-recreate app

echo "---- 状态 ----"
docker compose --profile app ps
# 刚 recreate 时 Spring 可能还在启动，失败可等半分钟再 curl
curl -sS http://127.0.0.1:8080/actuator/health || true
echo
curl -sS -o /dev/null -w "swagger-ui HTTP %{http_code}\n" http://127.0.0.1:8080/swagger-ui.html || true
