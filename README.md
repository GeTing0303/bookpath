# 书径图书商城

《Web框架开发》实验课大作业。面向读者的图书货架、购物车、结算与订单，以及面向管理员和运营员的管理后台。付款是模拟操作。

## 启动

### Docker Compose

在 Docker Engine 与 Compose v2 已运行的机器上执行。Windows 的 Docker Desktop 需使用 Linux containers。首次构建需要访问镜像仓库、npm 和 Maven Central。

```text
# 可选，将 .env.example 复制为 .env 后修改数据库密码和端口
# 在此目录执行
docker compose up -d --build
docker compose ps
docker compose logs --tail=80 backend
```

打开 `http://127.0.0.1:8088`，访问 `http://127.0.0.1:8088/api/health` 应返回 `code: 0`。可直接打开 `/goods/1` 验证 history 路由。Compose 用 Nginx 托管静态文件，用健康检查等待 MySQL 初始化和后端启动，并启用 Redis。停止用 `docker compose down`，数据库和图片保留在命名卷。只有明确需要清空本机项目数据时才移除卷。已存在的数据卷不会重新执行初始化脚本。

### 本机开发和构建

后端保留 Spring Initializr 的 Maven 工程骨架与 Wrapper，依课程要求将父版本和依赖调整为 Spring Boot 3.5。

需要 Node.js 22.12+ 或 20.19+、npm、JDK 17、Maven 3.9、MySQL 8、Nginx。Git 用于版本管理，Redis 是本机可选依赖。下列命令分别在指定目录执行。

1. 在项目根目录以 MySQL 管理账号运行 `mysql -u root -p --default-character-set=utf8mb4`。在 MySQL 提示符执行：

   ```sql
   source db/init.sql;
   CREATE USER IF NOT EXISTS 'bookpath'@'localhost' IDENTIFIED BY 'bookpath_local';
   GRANT SELECT, INSERT, UPDATE, DELETE ON bookpath.* TO 'bookpath'@'localhost';
   ```

   `source` 找不到文件时使用 `/` 作为路径分隔符的绝对路径。库名 `bookpath`，字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`，默认数据库端口 `3306`。`init.sql` 创建八张表、样例图书和三种体验账号。脚本可重复执行，已有同 ID 的示例数据会保留。
2. 进入 `source/backend`，运行 `mvn test` 和 `mvn package`，也可使用同目录的 Maven Wrapper `mvnw.cmd`（Windows）或 `./mvnw`。启动 `java -jar target/bookpath-api-1.0.0.jar`，默认端口 `8080`。若数据库与默认设置不同，先设置 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USER`、`DB_PASSWORD`。本机开发可以使用 `PORT` 改服务端口。`JWT_SECRET` 可配置至少 32 字节的随机私有值；留空时使用每次启动自动生成的密钥，重启后此前登录失效。
3. 进入 `source/frontend` 运行 `npm ci`、`npm run dev`，访问 `http://127.0.0.1:5173`。Vite 默认代理到 `http://127.0.0.1:8080`，可通过环境变量 `DEV_API_TARGET` 修改。执行 `npm run lint` 检查代码和 `npm run format:check` 检查格式。
4. 本机部署时运行 `npm run build`，将 `dist` 下的内容复制到 Nginx 根目录的 `html/bookpath/`；将 `deploy/nginx.local.conf` 放在 Nginx 工作目录的 `conf/bookpath.conf`。在 Nginx 工作目录执行 `nginx -t -c conf/bookpath.conf`，验证后执行 `nginx -c conf/bookpath.conf`。从 `http://127.0.0.1:8088` 访问。关闭本项目 Nginx 用 `nginx -s stop -c conf/bookpath.conf`。

单机 Redis 可设置 `REDIS_ENABLED=true`、`REDIS_HOST` 和 `REDIS_PORT`，默认地址为 `127.0.0.1:6379`。密码可通过 `REDIS_PASSWORD` 传入。商品详情缓存 90 秒，事务提交后使旧键失效。封面默认保存于后端进程工作目录的 `uploads/`，可用 `UPLOAD_DIR` 指向有写权限的目录。若部署到公网，先更改演示数据库口令和演示账号，并由 HTTPS 入口托管。

交付时已验证 Nginx、后端 jar、MySQL 8 的本机部署。缓存命中、下架失效和恢复通过 Redis 协议测试替身联调，断连回源另行验证。独立 Redis 与 Compose 容器启动需要在 Docker 环境验收，步骤与验证记录随包提供。

## 体验账号

| 角色 | 用户名 | 演示密码 | 可见功能 |
| --- | --- | --- | --- |
| 读者 | `reader` | `ReadBook123` | 前台购物与订单，已有样例收货地址 |
| 管理员 | `admin` | `AdminBook123` | 经营看板、商品全操作、图片上传、发货 |
| 运营员 | `operator` | `OpsBook123` | 看板和订单查询，商品上下架 |

登录后可从首页选择图书。普通读者可在确认页下单并模拟付款，管理员随后在后台订单详情发货，读者回自己的订单确认收货。在另一笔订单点取消或等待 15 分钟，可验证库存回补。

## 代码目录

```text
source/frontend/       Vue、Router、Vuex、axios、Element Plus、ECharts 源码
source/backend/        Spring Boot、MyBatis、JWT、事务与 JUnit 测试
source/backend/src/main/resources/application.yml
db/init.sql            MySQL 初始化和样例数据
deploy/                Compose 和本机各自的 Nginx 配置
compose.yaml           Nginx、后端、MySQL、Redis
verification/         浏览器截图、接口验证脚本和执行结果
source-history.bundle  本地 Git 提交历史
```

离线恢复 Git 仓库：`git clone source-history.bundle bookpath-repo`。课程平台需要远程 Git URL 时，请将恢复的仓库推到自己的远程仓库后填入地址。代码包与 Git 历史均可在本地查看。

## 接口

接口公共前缀 `/api`。业务响应使用 `{code,message,data}`；分页结构为 `{items,total,page,size}`，`page` 从 1 起，`size` 从 1 到 50。受保护资源携带 `Authorization: Bearer <token>`。后台分别校验 ADMIN 和 OPERATOR 的操作权限。

| 资源 | 方法与路径 | 访问范围 |
| --- | --- | --- |
| 健康检查 | `GET /health` | 公开 |
| 注册、登录 | `POST /auth/register`、`POST /auth/login` | 公开 |
| 个人资料 | `GET /me`、`PUT /me` | 登录 |
| 分类、商品 | `GET /categories`、`GET /goods`、`GET /goods/{id}` | 公开 |
| 收货地址 | `GET /addresses`、`POST /addresses`、`PUT /addresses/{id}`、`PUT /addresses/{id}/default`、`DELETE /addresses/{id}` | 自己 |
| 购物车 | `GET /cart`、`POST /cart`、`PATCH /cart/{id}`、`DELETE /cart/{id}`、`PUT /cart/selection` | 自己 |
| 下单查询 | `POST /orders`、`GET /orders`、`GET /orders/{id}` | 自己 |
| 读者操作 | `POST /orders/{id}/pay`、`POST /orders/{id}/cancel`、`POST /orders/{id}/complete` | 自己 |
| 商品管理 | `GET /admin/goods`、`GET /admin/goods/{id}`、`PATCH /admin/goods/{id}/availability` | ADMIN / OPERATOR |
| 商品变更 | `POST /admin/goods`、`PUT /admin/goods/{id}`、`DELETE /admin/goods/{id}` | ADMIN |
| 后台订单 | `GET /admin/orders`、`GET /admin/orders/{id}` | ADMIN / OPERATOR |
| 发货 | `POST /admin/orders/{id}/ship` | ADMIN |
| 统计 | `GET /admin/dashboard` | ADMIN / OPERATOR |
| 缓存计数 | `GET /admin/cache/stats` | ADMIN |
| 上传图片 | `POST /admin/upload`，字段 `file` | ADMIN |
| 读取图片 | `GET /uploads/{file}` | 公开 |

登录密码错误为 40101，令牌缺失/失效为 40100，角色无权为 40300，资源缺失或不属于用户为 40400，用户名重复为 40901，库存冲突为 40902，状态冲突或付款超时为 40903，文件超限为 41300，非 PNG/JPEG 为 41500。图片响应走二进制 MIME。

## 测试与常见问题

- `mvn test` 运行 14 个 Service 规则测试。`python verification/smoke.py --site http://127.0.0.1:8088` 可在**独立验收数据库**回放。会注册账号、创建图书、存订单并上传图片。启用 Redis 时可加 `--redis`；配置 `ORDER_EXPIRY_MINUTES=1` 和 `ORDER_SWEEP_MS=2500` 时可加 `--timeout-order`，观察超时取消。
- 后端连接数据库失败时，先核对端口、库名、用户名和 MySQL 用户的主机限定。`/api/health` 只用于确认进程在监听，另用 `/api/goods` 验证数据库。
- `/goods/1` 从首页点击可打开而刷新为 404 时，检查 Nginx 的 `try_files`。访问静态文件正常但 `/api` 返回 502 时，检查代理目标与 jar 监听端口。
- 不登录访问 `/cart` 会跳转登录；读者访问 `/admin` 会显示访问受限。更换后端 JWT 密钥后应重新登录。
- 示例口令连接 MySQL 与商城登录对应不同账户。现有 MySQL 管理密码无需修改。
