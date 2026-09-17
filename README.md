# spring_demo

Spring Boot 4 演示项目：JWT 登录、MyBatis-Plus、MySQL，以及 Redis 缓存和 Elasticsearch 搜索。

依赖服务用 Docker Compose 跑，应用在本机启动，连 `localhost` 对应端口。

## 环境

- **JDK 17**（本机如果还装着 8 / 11，必须先切到 17，否则 `spring-boot:run` 会报 `UnsupportedClassVersionError`）
- Docker Desktop（提供 MySQL / Redis / Elasticsearch）
- 项目自带 Maven Wrapper，不必单独装 Maven

本仓库有 `.java-version`（值为 `17`）。如果你用 [jenv](https://github.com/jenv/jenv)，进入项目目录后会自动切到 17。不用 jenv 时，每次开终端先执行：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
java -version   # 应看到 17.x
```

## 启动

先开 Docker Desktop，再在项目根目录执行：

```bash
docker compose up -d
docker compose ps
```

三个容器就绪后启动应用（默认 `dev` profile，连 localhost）：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./mvnw spring-boot:run
```

生产发版用同一份 jar，密钥放在 `.env`（不要提交 git），不要改 yml 再打包：

```bash
cp .env.example .env
# 编辑 .env：改 MYSQL_PASSWORD、JWT_SECRET 等（JWT 可用 openssl rand -base64 48 生成）

docker compose up -d

export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./mvnw -DskipTests package

set -a && source .env && set +a
java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

浏览器打开 [http://localhost:8080/api/hello-world](http://localhost:8080/api/hello-world)，应返回：

```json
{"code":0,"message":"ok","data":"Hello World"}
```

静态登录页在 `frontend/index.html`，用浏览器直接打开即可（接口默认指向 `http://localhost:8080`）。

停止依赖：

```bash
docker compose down
```

连数据一起清掉：

```bash
docker compose down -v
```

## 演示账号

应用启动时会自动建表并写入账号（密码已 BCrypt 加密）：

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `admin123` | `ROLE_ADMIN` |
| `user` | `user123` | `ROLE_USER` |

## 接口

统一返回 `{ "code", "message", "data" }`，`code = 0` 表示成功。需要登录的接口在 Header 里带：

```http
Authorization: Bearer <token>
```

### 公开

```bash
curl http://localhost:8080/api/hello-world
curl http://localhost:8080/api/redis/ping
curl http://localhost:8080/api/es/ping
```

### 登录 / 注册 / 当前用户

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'
```

```bash
TOKEN=把上面返回的 token 贴这里

curl -s http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer $TOKEN"

curl -s -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"alice123"}'
```

### 需要 JWT

```bash
curl -s http://localhost:8080/api/hello \
  -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/api/es/users?q=admin" \
  -H "Authorization: Bearer $TOKEN"

curl -s -X POST http://localhost:8080/api/es/users/reindex \
  -H "Authorization: Bearer $TOKEN"
```

仅管理员：

```bash
curl -s http://localhost:8080/api/admin/ping \
  -H "Authorization: Bearer $TOKEN"
```

用 `user` 账号访问 `/api/admin/ping` 会返回 403。

## 技术栈

| 部分 | 说明 |
| --- | --- |
| Spring Boot 4.1 / Java 17 | Web、Security、校验 |
| JWT | 无 Session，Header 里放 Bearer token |
| MyBatis-Plus | 访问 MySQL；表结构在 `src/main/resources/schema.sql`。`insert` 等用 `BaseMapper`，自定义 SQL 放 `src/main/resources/mapper/<业务>/XxxMapper.xml` |
| MySQL 8.4 | `localhost:3306`，库名 `demo`，root / `12345678` |
| Redis | 缓存 `/api/auth/me` 的用户信息，默认 10 分钟 |
| Elasticsearch 8.17 | 索引 `demo_users`，按用户名搜索 |

Redis / ES 没启动时，登录注册仍走 MySQL，不会把应用拖死。

## 配置拆分

| 文件 | 用途 |
| --- | --- |
| `application.yml` | 公共配置；默认 profile 为 `dev` |
| `application-dev.yml` | 本地 Docker：`localhost` MySQL / Redis / ES |
| `application-prod.yml` | 生产：用 `MYSQL_*`、`REDIS_*`、`ELASTICSEARCH_URIS`、`JWT_SECRET` 环境变量 |
| `application-test.yml` | 单元测试：内存 H2，排除 Redis / ES，并提供测试用 JWT 密钥 |

本地账号密码需与 `.env` / `docker-compose.yml` 一致。生产不要把真实密码提交进 git。

## 用 Docker Compose 管密钥（推荐操作）

1. **准备文件**（只做一次）

```bash
cp .env.example .env
```

2. **改 `.env`**，例如：

```bash
MYSQL_ROOT_PASSWORD=换成你的密码
MYSQL_PASSWORD=换成你的密码          # 给 Spring 用，本机一般和 root 密码相同
JWT_SECRET=$(openssl rand -base64 48)
```

`.env` 已在 `.gitignore` 里，**不要 git add**。仓库里只保留 `.env.example` 当模板。

3. **Compose 怎么用到这些变量**

- 项目根目录执行 `docker compose up -d` 时，Compose **自动读取**同目录 `.env`
- `docker-compose.yml` 里写成 `MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:-12345678}`  
  → 会把密码传进 MySQL 容器，缺省时仍用演示密码 `12345678`

4. **Spring Boot（本机 jar）怎么用同一份密钥**

Compose **不会**自动把 `.env` 塞进你本机的 `java` 进程，需要自己加载：

```bash
set -a && source .env && set +a
java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

`application-prod.yml` 会读环境变量 `MYSQL_URL`、`MYSQL_PASSWORD`、`JWT_SECRET` 等。

5. **注意**

| 点 | 说明 |
| --- | --- |
| 已有数据卷 | 若 MySQL 早就用旧密码初始化过，只改 `.env` 不会改库里的 root 密码，需要 `docker compose down -v` 重建（会清空数据）或手动改库密码 |
| 本机开发 | 继续 `./mvnw spring-boot:run`（`dev` profile）即可，不必强制用 `.env` |
| 以后应用也进 Compose | 给 app 服务加 `env_file: .env`，并把 `MYSQL_URL` 改成 `jdbc:mysql://mysql:3306/demo?...` |

## Mapper XML

Java 接口仍放在业务包，例如 `com.example.demo.user.UserMapper`。自定义 SQL 放在：

```
src/main/resources/mapper/user/UserMapper.xml
```

`namespace` 必须等于接口全名。以后加订单模块就是 `mapper/order/OrderMapper.xml`。`insert` / `selectById` 继续用 `BaseMapper`，不必写进 XML。

## 测试

单元测试不连 Docker 里的服务，用内存 H2，并排除 Redis / ES 自动配置：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./mvnw test
```

## 常见问题

`UnsupportedClassVersionError` / `class file version 61.0`：当前终端用的是 Java 11 或更旧版本。Spring Boot 4 的 Maven 插件是 Java 17 编译的。先执行 `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`，或确认 `java -version` 是 17。
