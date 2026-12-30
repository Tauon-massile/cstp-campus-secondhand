# CSTP 校园二手物品交易平台

面向校园场景的二手物品交易平台，覆盖用户认证、商品发布与检索、留言/收藏/举报、下单与订单状态机、交易互评、后台处置与字典管理。

- 后端：Spring Boot 3.2.5 · Java 17 · MyBatis 3.0.3 · MySQL 8.x · JDBC 连接池
- 前端：Vue 3.4 · Vite 5 · Element Plus 2.7 · Axios
- 认证：自研 HS256 三段式令牌，口令以 BCrypt 哈希存储，不落明文

## 目录结构

```
code/
├── cstp-server/                 # 后端工程（端口 8080）
│   ├── src/main/java/com/cstp/
│   │   ├── controller/          # 接口层，统一前缀 /api
│   │   ├── service/             # 业务与状态机
│   │   ├── mapper/              # MyBatis 映射
│   │   ├── entity/  constant/  common/  security/  util/
│   ├── src/main/resources/
│   │   ├── application.yml      # 端口 / JWT 时长 / 上传目录 / 数据源占位（不含口令）
│   │   ├── application-example.yml   # 本地配置示例，复制为 application-local.yml 后填写
│   │   ├── application-local.yml     # 本机真实口令与密钥（不入库，.gitignore 已排除）
│   │   └── db/                  # 建表脚本与种子数据（无 MyBatis XML，SQL 写在 Mapper 注解中）
│   │       ├── schema_m1.sql … schema_m7.sql   # 建表 DDL（按顺序执行）
│   │       └── seed_data.sql                   # 演示基线种子数据（可重复导入）
├── cstp-web/                    # 前端工程（端口 5173）
│   ├── src/views/  src/api/  src/router/  src/composables/  src/styles/
│   └── vite.config.js           # /api、/upload 代理到后端 8080
├── start.ps1                    # 一键启动 MySQL / 后端 / 前端
├── stop.ps1                      # 一键关闭前端 / 后端 / MySQL
└── 开发交接说明.md               # 二次开发指南：代码地图、扩展落点、约定与技术债
```

## 环境依赖

| 组件 | 版本要求 | 说明 |
|---|---|---|
| JDK | 17 | 后端编译与运行 |
| Maven | 3.9+ | 后端构建 |
| MySQL | 8.x | 字符集 utf8mb4，库名 `cstp` |
| Node.js | 18 或 20 LTS | 前端构建，自带 npm |

## 一、初始化数据库

脚本位于 `cstp-server/src/main/resources/db/`。先建库，再依次执行建表脚本，最后导入种子数据。

1. 登录 MySQL 并创建数据库：

```sql
CREATE DATABASE cstp DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

2. 按顺序导入建表脚本（无 M3，浏览检索模块不单独建表）：

```
schema_m1.sql   # 用户、令牌黑名单
schema_m2.sql   # 商品、商品图片、面交时段、排除日期
schema_m4.sql   # 收藏、留言、举报
schema_m5.sql   # 订单、订单变更/处置日志
schema_m6.sql   # 交易互评
schema_m7.sql   # 字典、后台操作日志（含字典初始数据与兼容补列）
```

3. 导入演示基线种子数据 `seed_data.sql`（可重复执行，内部先按依赖反序清理再插入）。

命令行示例（在 `db` 目录所在的终端下，按需替换用户名/口令）：

```bash
# 建表（按顺序）
mysql -uroot -p cstp < schema_m1.sql
mysql -uroot -p cstp < schema_m2.sql
mysql -uroot -p cstp < schema_m4.sql
mysql -uroot -p cstp < schema_m5.sql
mysql -uroot -p cstp < schema_m6.sql
mysql -uroot -p cstp < schema_m7.sql

# 种子数据
mysql -uroot -p cstp < seed_data.sql
```

> 也可进入 `mysql -uroot -p cstp` 交互终端后，用 `source D:/路径/seed_data.sql;` 逐个执行。

**数据库口令与 JWT 密钥不写在仓库里。** 启动前先把示例配置复制为本地配置并填写：

```bash
cd cstp-server/src/main/resources
cp application-example.yml application-local.yml
# 编辑 application-local.yml，填 spring.datasource.password 与 cstp.jwt.secret（至少 32 位）
```

`application.yml` 默认激活 `local` 配置（`spring.profiles.active: ${SPRING_PROFILES_ACTIVE:local}`），因此 `application-local.yml` 会自动加载；该文件已加入 `.gitignore`，不会被提交。JWT 密钥缺失时后端按 5004 拒绝启动，属预期行为。

## 二、启动后端

```bash
cd cstp-server
# Windows PowerShell（指定 JDK17）
$env:JAVA_HOME="C:\Program Files\Microsoft\jdk-17"
mvn spring-boot:run
```

启动成功后监听 `http://localhost:8080`，健康检查：`GET http://localhost:8080/api/health`。

## 三、启动前端

```bash
cd cstp-web
npm install
npm run dev
```

访问 `http://localhost:5173`。前端通过 Vite 代理把 `/api`、`/upload` 转发到后端 `http://localhost:8080`，无需额外跨域配置。生产构建：`npm run build`。

## 四、快捷启动脚本

`code/` 目录附带两个 PowerShell 脚本，日常演示可一键拉起或关闭，无需分别开三个终端。

### 启动

在 `code/` 目录下执行（Windows 自带 PowerShell 即可，无需安装 PowerShell 7）：

```powershell
powershell -ExecutionPolicy Bypass -File .\start.ps1
```

若本机已安装 PowerShell 7，也可用 `pwsh -ExecutionPolicy Bypass -File .\start.ps1`。在 cmd 窗口中执行时，直接输入上面整行命令即可；若提示 `'pwsh' 不是内部或外部命令`，说明本机只有 Windows PowerShell 5.1，改用 `powershell` 开头的命令。

脚本按 **MySQL(3306) → 后端(8080) → 前端(5173)** 的顺序启动：

- 已在监听的端口自动跳过，不会重复启动；
- 后端启动后轮询 `GET /api/health`，返回 `code=0`（`dbName=cstp`）视为就绪；
- 前端就绪后自动打开 `http://localhost:5173`；
- 三个服务分别运行在独立窗口，关闭对应窗口即停止该服务。

### 关闭

```powershell
powershell -ExecutionPolicy Bypass -File .\stop.ps1
```

先停前端(5173)、后端(8080)，再用 `mysqladmin` 优雅关闭 MySQL(3306)；优雅关闭失败时按端口强杀监听进程。

### 局域网访问（多台电脑共用）

前端已配置为监听所有网卡（`vite.config.js` 中 `server.host: '0.0.0.0'`），同一局域网的其它电脑可直接访问，无需改代码。两步即可：

1. 查本机局域网 IPv4：`ipconfig`，取 `WLAN` / `以太网` 下形如 `192.168.x.x` 的地址（不要用 VMware 的 `192.168.x.1` 虚拟网卡地址）。
2. 放行防火墙 5173（管理员身份执行一次即可，规则持久生效）：
```powershell
netsh advfirewall firewall add rule name="CSTP-5173" dir=in action=allow protocol=TCP localport=5173 profile=any
```
然后在其它电脑浏览器打开 `http://<本机IP>:5173` 即可。

后端 8080 与 MySQL 3306 无需对外暴露：对方的请求经本机 Vite 代理转发到 `localhost:8080`，走的是同一套后端与同一份数据。

### 注意事项

- **路径为本机写死**：脚本顶部的 `mysqld.exe`、`my.ini`、`mvn.cmd`、JDK17 路径需按实际安装位置修改；换机运行前先核对这四行。
- **执行策略**：若提示脚本被禁止运行，使用上面的 `-ExecutionPolicy Bypass` 参数，或在当前 PowerShell 窗口执行 `Set-ExecutionPolicy -Scope Process Bypass`。
- **找不到 pwsh**：`pwsh` 属于 PowerShell 7，系统一般不自带；用 `powershell`（Windows PowerShell 5.1）执行脚本即可，两个脚本都兼容。
- **启动顺序**：必须先有 MySQL 再启动后端；脚本已按此顺序等待，不要跳过 MySQL 直接起后端。
- **窗口不要误关**：三个服务均为前台进程，关闭启动窗口会终止对应服务；演示期间保持窗口开启。
- **端口占用**：3306 / 8080 / 5173 被占用时脚本会判定为“已在监听”；若旧进程已异常，先运行 `stop.ps1` 释放端口再启动。
- **首次初始化**：脚本只负责启动，不建库、不导种子数据；换新环境仍需先按「一、初始化数据库」执行建表与种子脚本。
- **局域网打不开**：先确认对方连的是同一网络，再用 `Test-NetConnection <本机IP> -Port 5173` 测连通；不通多半是防火墙未放行 5173，按「局域网访问」一节补规则。本机 IP 由 DHCP 分配，断网重连后可能变化。

## 演示账号

种子数据内置以下账号，口令均为 `Abc12345`（仅本地课程演示使用）。登录账号支持学号或校园邮箱。

| 角色 | 学号 | 邮箱 | 昵称 | 说明 |
|---|---|---|---|---|
| 管理员 | 2202403997 | 123@stu.jxufe.edu.cn | Tao | 后台处置、字典与统计看板 |
| 卖家 | 2021010002 | stu002@stu.jxufe.edu.cn | 林同学 | 发布商品、响应订单 |
| 买家 | 2021010003 | stu003@stu.jxufe.edu.cn | 陈同学 | 下单、留言、收藏、评价 |
| 已注销 | 2021010099 | stu099@stu.jxufe.edu.cn | 已注销用户 | 账号状态为已注销，用于边界演示 |

## 基线演示数据

种子导入后的基线规模：用户 4、字典 32、商品 3（均已下架，无在售商品）、面交时段 3、留言 8、收藏 3、举报 3、订单 7（已完成 2 / 已取消 1 / 已失效 1 / 已关闭 3）、订单处置记录 12、评价 4。

订单状态：`0 待确认 · 1 待买家确认 · 2 待面交 · 3 已完成 · 4 已取消 · 5 已失效 · 6 已关闭`。

关闭原因：`1 卖家未响应 · 2 买家未响应 · 3 面交未达成 · 4 卖家拒绝 · 5 买家取消 · 6 管理员处置 · 7 商品已被他人预订`。

## 备注与常见问题

- **字符集**：库表统一 utf8mb4，导入脚本已 `SET NAMES utf8mb4`；若中文乱码，确认连接与库字符集均为 utf8mb4。
- **MySQL 未随开机启动**：本机若未把 MySQL 注册为 Windows 服务，重启后需先手动启动 MySQL，再启动后端。
- **上传文件**：商品图片与头像存放在后端运行目录下的 `data/`（`data/goods`、`data/avatar`），由 `application.yml` 的 `cstp.upload` 配置；该目录运行时自动创建，不纳入版本库。
- **令牌黑名单 / 后台操作日志**：属于运行期数据，不随种子初始化，登录退出与后台处置时由系统自动写入。
- **端口占用**：后端 8080、前端 5173、MySQL 3306，若被占用请先释放对应端口。
