# spring_demo

Spring Boot 4 演示项目：JWT 登录、MyBatis-Plus、MySQL，以及 Redis 缓存和 Elasticsearch 搜索。

依赖服务用 Docker Compose 跑；应用可本机启动（连 `localhost`），也可用 `--profile app` 一并容器化。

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

### 方式 A：本机跑应用（默认）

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



### 方式 B：应用也放进 Docker

```bash
cp .env.example .env   # 若还没有
docker compose --profile app up -d --build
```

会构建 `Dockerfile` 镜像并启动 `demo-app`，容器内通过服务名连 `mysql` / `redis` / `elasticsearch`（不是 localhost）。浏览器访问 [http://localhost:8080/api/hello-world](http://localhost:8080/api/hello-world)。

改代码后重新构建应用：

```bash
docker compose --profile app up -d --build app
```



### 方式 C：本机 jar + prod（密钥用 `.env`）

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

停止（含应用容器时加 `--profile app`）：

```bash
docker compose --profile app down
```

连数据一起清掉：

```bash
docker compose --profile app down -v
```



## 发版到服务器（源码拷贝）

不经过镜像仓库：本机 `rsync` 源码 → 服务器上用 Docker 编译并启动。服务器只需 **Docker**（含 Compose），不必单独装 JDK / Maven。

阿里云等环境常访问不了 Docker Hub，**推荐始终用** `scripts/build-on-server.sh`（用已导入的 amd64 基础镜像 ID 构建，不拉 Hub；Maven 走阿里云）。

下面把 `root@你的服务器`、`/opt/spring_demo` 换成你的 SSH 账号与目录。

### 1. 本机：同步源码

```bash
# 在项目根目录执行；不要传 .env（密钥只在服务器上维护）
rsync -avz --delete \
  --exclude target \
  --exclude .git \
  --exclude .env \
  --exclude .idea \
  --exclude .vscode \
  ./ root@你的服务器:/opt/spring_demo/
```

没有 `rsync` 时，也可打 zip 再 `scp`（同样排除 `target`、`.git`、`.env`）。

### 2. 服务器：首次发版

#### 2.1 一次性：导入 JDK/JRE 基础镜像（Hub 不通时必做）

在本机（能访问 Docker Hub）导出 **linux/amd64** 单架构镜像，再传到服务器：

```bash
# Mac（Apple Silicon 也要加 --platform，否则可能是 arm64 / 空索引）
docker pull --platform linux/amd64 eclipse-temurin:17-jdk-jammy
docker pull --platform linux/amd64 eclipse-temurin:17-jre-jammy

docker save eclipse-temurin:17-jdk-jammy | gzip > /tmp/temurin-jdk-17-amd64.tar.gz
docker save eclipse-temurin:17-jre-jammy | gzip > /tmp/temurin-jre-17-amd64.tar.gz

scp /tmp/temurin-jdk-17-amd64.tar.gz /tmp/temurin-jre-17-amd64.tar.gz root@你的服务器:/tmp/
```

服务器上 load 并打固定标签（脚本会优先找这两个名字）：

```bash
gunzip -c /tmp/temurin-jdk-17-amd64.tar.gz | docker load
gunzip -c /tmp/temurin-jre-17-amd64.tar.gz | docker load

# load 后的原始 tag 可能是 eclipse-temurin:...，再打脚本用的别名：
docker tag eclipse-temurin:17-jdk-jammy temurin-jdk:17-amd64
docker tag eclipse-temurin:17-jre-jammy temurin-jre:17-amd64

# 确认能跑（Architecture 为空但 java -version 正常也算可用）
docker run --rm --pull=never temurin-jdk:17-amd64 java -version
docker run --rm --pull=never temurin-jre:17-amd64 java -version
```

MySQL / Redis / Elasticsearch 镜像若服务器上也没有，同样用本机 `docker pull` → `save` → `scp` → `load` 导入一次即可（之后很少再动）。

#### 2.2 配置 `.env` 与系统参数

```bash
ssh root@你的服务器
cd /opt/spring_demo

cp .env.example .env
```

`.env` 是隐藏文件，用 `ls -la .env` 确认。生成 JWT 密钥并编辑：

```bash
openssl rand -base64 48
nano .env
```

至少改这几项（把 `openssl` 输出贴进 `JWT_SECRET`，不要留着 `$(...)`）：

```bash
MYSQL_ROOT_PASSWORD=换成强密码      # MySQL 容器的 root 密码
MYSQL_USER=root
MYSQL_PASSWORD=换成同一个强密码     # Spring 连库用，一般与 root 相同
JWT_SECRET=刚生成的那串             # 至少 32 字符
```

`MYSQL_URL`、`REDIS_HOST`、`ELASTICSEARCH_URIS` 等可保持示例里的 `localhost`。`app` 服务会在 compose 里覆盖成容器服务名 `mysql` / `redis` / `elasticsearch`。

`nano`：`Ctrl+O` 回车保存，`Ctrl+X` 退出。

Elasticsearch 需要足够的内存映射上限（Ubuntu / 阿里云常见默认不够）：

```bash
sysctl vm.max_map_count
# 若小于 262144：
sudo sysctl -w vm.max_map_count=262144
echo 'vm.max_map_count=262144' | sudo tee -a /etc/sysctl.conf
```

#### 2.3 首次构建并启动

```bash
cd /opt/spring_demo
chmod +x scripts/build-on-server.sh
./scripts/build-on-server.sh
```

开放防火墙 / 安全组的 **8080**（或前面再挂 Nginx 反代）。不要对公网开放 3306 / 6379 / 9200。

若服务器**能稳定访问 Docker Hub**，也可直接：

```bash
docker compose --profile app up -d --build
```

### 3. 以后发版（日常操作，两步）

本机改完代码、测过之后：

**① 本机同步源码**（不要覆盖服务器 `.env`）：

```bash
cd /Users/你的路径/spring_demo
rsync -avz --delete \
  --exclude target \
  --exclude .git \
  --exclude .env \
  --exclude .idea \
  --exclude .vscode \
  ./ root@你的服务器:/opt/spring_demo/
```

**② 服务器重建应用**（MySQL / Redis / ES 数据卷保留，只重建 `app`）：

```bash
ssh root@你的服务器
cd /opt/spring_demo
./scripts/build-on-server.sh
```

脚本会：校验本地 `temurin-*-amd64` → 用镜像 ID 多阶段构建 `spring-demo-app:local` → `compose up --force-recreate app`。Maven 依赖走阿里云，不访问 Docker Hub。

构建日志里若出现连不上 `archive.ubuntu.com` 的警告，只要后面有 `Successfully built` 一般可忽略（当前运行镜像里已有 `curl`）。脚本末尾立刻 curl 可能得到 `Connection reset` / HTTP `000`，等 Spring 冷启动 30～60 秒再查一次即可。

只改了个别文件时，也可只同步相关路径，例如：

```bash
rsync -avz Dockerfile scripts/build-on-server.sh root@你的服务器:/opt/spring_demo/
rsync -avz src/ root@你的服务器:/opt/spring_demo/src/
```

再在服务器执行 `./scripts/build-on-server.sh`。

### 4. 部署后检查



#### 容器状态

```bash
cd /opt/spring_demo
docker compose --profile app ps
```

期望 `mysql` / `redis` / `elasticsearch` / `app` 均为 `Up`，且 `app` 为 `healthy`（JVM 冷启动可能要等 1～2 分钟）。

#### 健康检查与公开接口

```bash
# 服务器本机
curl -s http://127.0.0.1:8080/actuator/health
# 期望 status=UP，且 components 含 db / diskSpace / ping（均为 UP）

curl -s http://127.0.0.1:8080/actuator/info
# 期望含 app.name 等元信息

curl -s http://127.0.0.1:8080/api/hello-world

# 外网（换成服务器 IP 或域名）
curl -s http://服务器IP:8080/actuator/health
curl -s http://服务器IP:8080/actuator/info
curl -s http://服务器IP:8080/api/hello-world
```

本机通、外网不通时，先查安全组 / 防火墙是否放行 **8080**。

#### 应用日志

```bash
docker compose --profile app logs --tail=100 -t app
docker compose --profile app logs -f app
```

启动成功一般能看到 `Started ...`；若 `app` 反复重启或不健康，看这里的异常栈。

#### 业务冒烟（可选）

```bash
curl -s -X POST http://服务器IP:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'

TOKEN=把上面返回的 token 贴这里

curl -s http://服务器IP:8080/api/auth/me \
  -H "Authorization: Bearer $TOKEN"

curl -s http://服务器IP:8080/api/redis/ping
curl -s http://服务器IP:8080/api/es/ping

# Swagger（演示环境已在 prod 打开；正式上线可再关掉）
curl -s -o /dev/null -w "swagger-ui HTTP %{http_code}\n" http://服务器IP:8080/swagger-ui.html
# 浏览器：http://服务器IP:8080/swagger-ui.html
```



#### 常见现象


| 现象                                | 常见原因                                   |
| --------------------------------- | -------------------------------------- |
| `app` 一直 `starting` / `unhealthy` | 还在冷启动，或 `logs app` 里连不上 MySQL / JWT 未配 |
| 本机 curl 通、外网不通                    | 安全组 / 防火墙未放行 8080                      |
| 登录失败 / 401                        | `.env` 与库不一致、空库未写入演示账号，或 JWT 配置问题      |
| Swagger 500                       | `application-prod.yml` 里关掉了 `springdoc.api-docs` |
| 构建时 `archive.ubuntu.com` 超时       | 国内 ECS 常见；curl 已在基础镜像里则可忽略             |
| `缺少本地 JDK/JRE 镜像` / java 跑不起来     | 重新按「2.1」导入 amd64 并打 `temurin-*-amd64` 标签 |


最快验收：`ps` 里 `app` 为 `healthy`，且 `/actuator/health` 返回 `UP`。

### 5. 查看日志

各服务使用 `json-file` 驱动，并限制单文件 `10m`、最多 `5` 份滚动。应用日志：

```bash
# 查看终端能显示的日志
docker compose --profile app logs -f app
# 只查看错误开头的日志
docker compose --profile app logs --no-color app 2>&1 | grep -E "ERROR|WARN|Exception"
# 把应用最近 400 行日志交给 less 显示
# 空格或f：往下翻一页
# b：往上翻一页
# 方向键或j/k：上下移动一行
# /未处理异常 然后回车：向下搜索这几个字，跳到错误开头
# n：跳到下一个匹配
# q：退出 less，回到普通命令行
docker compose --profile app logs --no-color --tail 400 app 2>&1 | less
```

改过 `logging` 配置后，需要**重建容器**才会生效（例如再跑一次 `./scripts/build-on-server.sh`，或 `docker compose --profile app up -d --force-recreate app`）。

### 6. 回滚 / 停服


| 操作                      | 命令                                             |
| ----------------------- | ---------------------------------------------- |
| 停掉全部容器（保留数据）            | `docker compose --profile app down`            |
| 停掉并清空 MySQL/Redis/ES 数据 | `docker compose --profile app down -v`（会丢库，慎用） |
| 回滚                      | 本机切到旧提交 → `rsync` → 服务器 `./scripts/build-on-server.sh` |




### 7. 注意


| 点            | 说明                                                                                        |
| ------------ | ----------------------------------------------------------------------------------------- |
| 日常发版         | 本机 `rsync`（排除 `.env`）→ 服务器 `./scripts/build-on-server.sh`；不要用会拉 Hub 的 `--build`（Hub 不通时） |
| `.env`       | 只在服务器上维护，不要从本机覆盖过去，也不要提交 git                                                              |
| 已有 MySQL 数据卷 | 只改 `.env` 里的密码不会自动改库内 root 密码                                                             |
| 基础镜像         | `temurin-jdk:17-amd64` / `temurin-jre:17-amd64` 只需导入一次，丢了再按「2.1」重做                           |
| 构建耗时         | 首次要下 Maven 依赖较慢；以后有 Docker 层缓存会快很多                                                          |
| 静态页          | `frontend/index.html` 需把接口地址改成服务器 IP/域名，或用 Nginx 同源代理                                     |
| 日志与容器        | `json-file` 日志随容器；`docker compose down` 删容器后旧日志一般也没了，滚动只防磁盘撑满                             |
| 应用探活         | Compose 通过 `/actuator/health` 判定 `app` 是否 healthy；详情见下文 Actuator；Redis / ES 不参与总体 UP/DOWN |




## 演示账号

应用启动时 Flyway 先迁移表结构，再由 `DataInitializer` 写入演示账号（密码已 BCrypt 加密）：


| 用户名     | 密码         | 角色           |
| ------- | ---------- | ------------ |
| `admin` | `admin123` | `ROLE_ADMIN` |
| `user`  | `user123`  | `ROLE_USER`  |




## 接口

统一返回 `{ "code", "message", "data" }`，`code = 0` 表示成功。需要登录的接口在 Header 里带：

```http
Authorization: Bearer <token>
```



### Swagger UI

本地启动后打开：

- UI：[http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON：[http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

用法：先在文档里调用 `POST /api/auth/login`（演示账号 `admin` / `admin123`），复制返回的 `token`，点右上角 **Authorize**，填入 token（可带或不带 `Bearer`  前缀）后调试需登录接口。

生产若不希望暴露文档，在 `application-prod.yml` 增加：

```yaml
springdoc:
  api-docs:
    enabled: false
```



### 公开

```bash
curl http://localhost:8080/api/hello-world
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/info
curl http://localhost:8080/api/redis/ping
curl http://localhost:8080/api/es/ping
```

`/actuator/health` 给 Docker Compose 探活用，详情含 `db` / `diskSpace` / `ping`；Redis / ES 不参与总体 UP/DOWN（与业务降级一致）。`/actuator/info` 返回应用名等元信息。不开放 `env`、`beans` 等敏感端点。

### Actuator（健康与信息）

依赖 `spring-boot-starter-actuator`。当前对外只暴露 `health`、`info`（匿名可访问）；其它端点默认需登录，且未列入 `management.endpoints.web.exposure.include`。

#### `/actuator/health`

`show-details: always`，响应里除总 `status` 外还有 `components`：


| 组件          | 含义                        | 是否影响总体 UP/DOWN |
| ----------- | ------------------------- | -------------- |
| `db`        | 数据源（本地 MySQL / 测试 H2）能否连通 | 是              |
| `diskSpace` | 磁盘剩余空间是否够用                | 是（过低会 DOWN）    |
| `ping`      | 应用进程存活                    | 是              |


**故意关闭**（配置里 `management.health.redis/elasticsearch.enabled: false`）：

- Redis、Elasticsearch 挂了时业务可降级，若它们把总 status 打成 DOWN，Compose 会反复重启 `app`。
- 中间件是否通可用 `/api/redis/ping`、`/api/es/ping` 单独查。

Compose 探活只认总 status 是否为 `UP`（见 `docker-compose.yml` 里 `app` 的 healthcheck）。

#### `/actuator/info`

返回 `info.app.*`（应用名、描述、Java 版本等），配置在 `application.yml` 的 `info:` 与 `management.info.env.enabled`。

```bash
curl -s http://localhost:8080/actuator/info
# 示例：{"app":{"name":"demo","description":"...","java":"17.0.x"}}
```

生产若不想对外暴露详情，可将 `management.endpoint.health.show-details` 改为 `never` 或 `when_authorized`，并视需要关掉 `info` 的匿名访问。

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

商品（详情走 MySQL，并用 Spring Cache 注解缓存到 Redis，cache 名 `products`；搜索走 Elasticsearch。ES 没开时搜索返回 503，添加和详情仍可用）：

```bash
curl -s -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"红茶","description":"一盒","price":19.90}'

curl -s http://localhost:8080/api/products/1 \
  -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/api/products/search?q=茶&minPrice=10&maxPrice=30" \
  -H "Authorization: Bearer $TOKEN"

curl -s -X DELETE http://localhost:8080/api/products/1 \
  -H "Authorization: Bearer $TOKEN"
```

订单（关联当前登录用户和商品；可查详情。普通用户只能查、改、删、搜自己的订单，管理员可以操作全部。详情用编程式 Redis 缓存；ES 没开时搜索返回 503）：

```bash
curl -s -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":1,"quantity":2}]}'

curl -s http://localhost:8080/api/orders/1 \
  -H "Authorization: Bearer $TOKEN"

curl -s -X PUT http://localhost:8080/api/orders/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"status":"PAID"}'

curl -s "http://localhost:8080/api/orders/search?q=红茶" \
  -H "Authorization: Bearer $TOKEN"

curl -s -X DELETE http://localhost:8080/api/orders/1 \
  -H "Authorization: Bearer $TOKEN"
```

仅管理员：

```bash
curl -s http://localhost:8080/api/admin/ping \
  -H "Authorization: Bearer $TOKEN"
```

用 `user` 账号访问 `/api/admin/ping` 会返回 403。

## 目录结构

Java 按业务分包，不按全局的 `controller` / `service` / `mapper` 拆。一个业务的接口、实体、数据访问和搜索放在同一个包里。

```text
src/main/java/com/example/demo
├── DemoApplication.java     # 启动入口
├── api/                     # 演示接口：hello、Redis/ES 探活、用户重建索引
├── auth/                    # 登录、注册
│   └── dto/                 # 只给接口收发的对象，不对应数据库表
├── user/                    # 用户、Redis 缓存
│   └── search/              # 用户名搜索（Elasticsearch）
├── product/                 # 商品
│   ├── dto/
│   └── search/
├── order/                   # 订单，关联用户和商品
│   ├── dto/
│   └── search/
├── security/                # JWT、未登录 401、无权限 403
├── config/                  # Security、启动灌入演示账号、配置项
└── common/                  # 统一返回、业务异常、全局异常处理

src/main/resources
├── application.yml          # 公共配置
├── application-dev.yml      # 本机
├── application-prod.yml     # 生产环境变量
├── db/migration/            # Flyway：当前只有 V1__init_schema.sql
└── mapper/user/             # 自定义 SQL，和 user 包对应

src/test/                    # 单元测试，内存 H2，不连 Redis / ES
frontend/                    # 静态登录页
```

约定：

- `dto` 是接口的请求和响应，例如登录参数、下单参数。表对应的类是 `User`、`Product`、`Order`。
- 搜索只服务当前业务，所以放在 `user/search`、`product/search`、`order/search`，不单独做全局 `search` 包。
- 以后再加店铺，就新建同级的 `shop/` 包，不要往 `api` 里堆。



## 技术栈


| 部分                        | 说明                                                                                         |
| ------------------------- | ------------------------------------------------------------------------------------------ |
| Spring Boot 4.1 / Java 17 | Web、Security、校验                                                                            |
| JWT                       | 无 Session，Header 里放 Bearer token                                                           |
| MyBatis-Plus              | 访问 MySQL。`insert` 等用 `BaseMapper`，自定义 SQL 放 `src/main/resources/mapper/<业务>/XxxMapper.xml` |
| Flyway                    | 表结构版本化迁移，脚本在 `src/main/resources/db/migration/`                                            |
| MySQL 8.4                 | `localhost:3306`，库名 `demo`，root / `12345678`                                               |
| Redis                     | 用户信息（编程）、商品详情（`@Cacheable`）、订单详情（`OrderCacheService`）；TTL 见 `app.redis.*`，默认各 10 分钟        |
| Elasticsearch 8.17        | 索引 `demo_users`（用户名）、`demo_products`（商品名）、`demo_orders`（订单里的商品名）                           |
| Actuator                  | 暴露 `health`（`db` / `diskSpace` / `ping`）与 `info`；Redis、ES 健康指示器关闭，避免拖垮探活                   |


Redis / ES 没启动时，登录注册仍走 MySQL，不会把应用拖死。

## 配置拆分


| 文件                     | 用途                                                              |
| ---------------------- | --------------------------------------------------------------- |
| `application.yml`      | 公共配置；默认 profile 为 `dev`；Flyway、Actuator（health/info）、springdoc  |
| `application-dev.yml`  | 本地 Docker：`localhost` MySQL / Redis / ES                        |
| `application-prod.yml` | 生产：用 `MYSQL_*`、`REDIS_*`、`ELASTICSEARCH_URIS`、`JWT_SECRET` 环境变量 |
| `application-test.yml` | 单元测试：内存 H2，排除 Redis / ES；商品注解缓存落到内存 `CacheManager`；提供测试用 JWT 密钥 |
| `db/migration/V*.sql`  | Flyway 迁移脚本；应用启动时自动执行未跑过的版本                                     |


本地账号密码需与 `.env` / `docker-compose.yml` 一致。生产不要把真实密码提交进 git。

## 用 Docker Compose 管密钥（推荐操作）

1. **准备文件**（只做一次）

```bash
cp .env.example .env
```

1. **改** `.env`，例如：

```bash
MYSQL_ROOT_PASSWORD=换成你的密码
MYSQL_PASSWORD=换成你的密码          # 给 Spring 用，本机一般和 root 密码相同
JWT_SECRET=$(openssl rand -base64 48)
```

`.env` 已在 `.gitignore` 里，**不要 git add**。仓库里只保留 `.env.example` 当模板。

1. **Compose 怎么用到这些变量**

- 项目根目录执行 `docker compose up -d` 时，Compose **自动读取**同目录 `.env`
- `docker-compose.yml` 里写成 `MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:-12345678}`  
→ 会把密码传进 MySQL 容器，缺省时仍用演示密码 `12345678`

1. **Spring Boot（本机 jar）怎么用同一份密钥**

Compose **不会**自动把 `.env` 塞进你本机的 `java` 进程，需要自己加载：

```bash
set -a && source .env && set +a
java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

`application-prod.yml` 会读环境变量 `MYSQL_URL`、`MYSQL_PASSWORD`、`JWT_SECRET` 等。

1. **注意**


| 点                | 说明                                                                                                        |
| ---------------- | --------------------------------------------------------------------------------------------------------- |
| 已有数据卷            | 若 MySQL 早就用旧密码初始化过，只改 `.env` 不会改库里的 root 密码，需要 `docker compose down -v` 重建（会清空数据）或手动改库密码                  |
| 本机开发             | 继续 `./mvnw spring-boot:run`（`dev` profile）即可，不必强制用 `.env`                                                 |
| 应用进 Compose / 发版 | 本地：`docker compose --profile app up -d --build`；服务器（Hub 不通）：`rsync` + `./scripts/build-on-server.sh`，详见「发版到服务器」 |




## 数据库迁移（Flyway）

表结构由 Flyway 在**应用启动时**自动迁移，不再使用 `schema.sql` / `spring.sql.init`。

脚本目录：

```
src/main/resources/db/migration/
  V1__init_schema.sql           # 初始：users / products / orders / order_items
  V2__add_xxx.sql               # 以后正式环境改表：新增文件，不要改已发布的 V1
```

约定：

- 文件名：`V<版本>__<描述>.sql`（两个下划线）
- **不要修改**已经在任何环境执行过的脚本；要改结构就加新版本
- 空库：启动时执行尚未跑过的脚本
- 以前用 `schema.sql` 建过表、还没有 `flyway_schema_history` 的库：会 baseline 到 V1，避免重复建表失败
- 本机已跑过旧的 V1/V2/V3 时，合并后需重建库（会清空数据）：`docker compose --profile app down -v` 后再启动

本地若要「从零重建库」（会清空数据）：

```bash
docker compose --profile app down -v
docker compose --profile app up -d --build
```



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