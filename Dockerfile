# 多阶段构建：
#   1) build 阶段用 JDK 17 编译打 jar
#   2) 运行阶段只用 JRE，最终镜像更小、不含源码和 Maven
#
# 本地（能访问 Docker Hub）:
#   docker build -t spring-demo-app:local .
#   docker compose --profile app up -d --build
#
# 服务器（Hub 不通、已有本地 temurin 镜像）用镜像 ID，避免再访问 registry：
#   ./scripts/build-on-server.sh

# 经典 builder（DOCKER_BUILDKIT=0）要求：用于 FROM 的 ARG 必须全部写在第一个 FROM 之前，
# 否则第二阶段 FROM ${JRE_IMAGE} 会展开为空（base name should not be blank）。
ARG JDK_IMAGE=eclipse-temurin:17-jdk-jammy
ARG JRE_IMAGE=eclipse-temurin:17-jre-jammy

# ---------- 构建阶段 ----------
# 可通过 --build-arg JDK_IMAGE=<本地镜像ID> 强制用已导入的基础镜像
FROM ${JDK_IMAGE} AS build
WORKDIR /workspace

# 先拷 Wrapper 和 pom，方便后面依赖层被 Docker 缓存复用
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

# 国内 Maven 中央仓可能慢/不稳，构建时走阿里云镜像
RUN ./mvnw -B -q -s .mvn/aliyun-settings.xml -DskipTests dependency:resolve

# 再拷源码并打包（-DskipTests：镜像构建阶段不跑单测）
COPY src src
RUN ./mvnw -B -s .mvn/aliyun-settings.xml -DskipTests package \
    && cp target/demo-*.jar /workspace/app.jar

# ---------- 运行阶段 ----------
FROM ${JRE_IMAGE}
WORKDIR /app

# 非 root 用户跑进程；装 curl 给 Compose healthcheck 用（探活由 root 执行，不经过 spring 用户）
RUN groupadd --system spring && useradd --system --gid spring spring \
    && apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# 只从 build 阶段带走 fat jar，并交给 spring 用户
COPY --from=build --chown=spring:spring /workspace/app.jar /app/app.jar

USER spring:spring

# 声明容器内监听端口（实际映射在 compose / -p 里配）
EXPOSE 8080

# prod 相关 MYSQL_* / JWT_SECRET 等由 compose environment 注入，不写死在镜像里
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
