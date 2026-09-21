# 多阶段构建：
#   1) build 阶段用 JDK 17 编译打 jar
#   2) 运行阶段只用 JRE，最终镜像更小、不含源码和 Maven
#
# 本地构建示例：
#   docker build -t spring-demo-app:local .
# Compose 里一般用：
#   docker compose --profile app up -d --build

# ---------- 构建阶段 ----------
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace

# 先拷 Wrapper 和 pom，方便后面依赖层被 Docker 缓存复用
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

# 只解析依赖、不编译业务代码；src 没变时重建镜像可跳过重新下依赖
RUN ./mvnw -B -q -DskipTests dependency:resolve

# 再拷源码并打包（-DskipTests：镜像构建阶段不跑单测）
COPY src src
RUN ./mvnw -B -DskipTests package \
    && cp target/demo-*.jar /workspace/app.jar

# ---------- 运行阶段 ----------
FROM eclipse-temurin:17-jre-jammy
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
