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

三个容器就绪后启动应用：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./mvnw spring-boot:run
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

配置在 `src/main/resources/application.yml`，账号密码需与 `docker-compose.yml` 一致。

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
