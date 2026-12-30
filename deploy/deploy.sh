#!/usr/bin/env bash
# ============================================================================
# CSTP 校园二手物品交易平台 —— Ubuntu 一键部署脚本（以 root 执行）
#
# 用法：
#   bash deploy/deploy.sh                  # 全自动：装依赖→建库→构建→启动
#   IMPORT_SEED=0 bash deploy/deploy.sh    # 不导入演示数据（正式环境）
#   SKIP_BUILD=1 bash deploy/deploy.sh     # 跳过构建，沿用已有 jar 与 dist
#   REPO=<镜像地址> bash deploy/deploy.sh  # GitHub 拉不动时换镜像
#
# 适配：Ubuntu 22.04 / 24.04，2C4G 起步；全程不写死任何口令，随机生成后落到
#       /etc/cstp/cstp.env（600，仅 root 可读），应用通过环境变量读取。
# ============================================================================
set -euo pipefail

REPO="${REPO:-https://github.com/Tauon-massile/cstp-campus-secondhand.git}"
SRC="${SRC:-/opt/cstp-src}"
APP_DIR=/opt/cstp
WEB_DIR=/var/www/cstp
DATA_DIR=/var/lib/cstp/data
ENV_DIR=/etc/cstp
ENV_FILE=$ENV_DIR/cstp.env
DB_NAME=cstp
DB_USER=cstp_app
DB_HOST=127.0.0.1
IMPORT_SEED="${IMPORT_SEED:-1}"
SKIP_BUILD="${SKIP_BUILD:-0}"
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64

log()  { echo -e "\n\033[1;32m==> $*\033[0m"; }
warn() { echo -e "\033[1;33m[!] $*\033[0m"; }
die()  { echo -e "\033[1;31m[x] $*\033[0m"; exit 1; }

[ "$(id -u)" = "0" ] || die "请用 root 执行：sudo bash $0"

PUBLIC_IP="$(curl -s --max-time 5 http://100.100.100.200/latest/meta-data/eipv4 2>/dev/null || true)"
[ -z "${PUBLIC_IP:-}" ] && PUBLIC_IP="<服务器公网IP>"

# ---------------------------------------------------------------- 1 系统依赖
log "1/9 安装系统依赖（JDK17 / Maven / MySQL / Nginx / git）"
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq openjdk-17-jdk-headless maven mysql-server nginx git curl ca-certificates >/dev/null

if ! command -v node >/dev/null 2>&1 || [ "$(node -v | sed 's/v//; s/\..*//')" -lt 18 ]; then
  log "安装 Node.js 20（Vite 5 要求 Node >= 18，系统源自带版本过旧）"
  curl -fsSL https://deb.nodesource.com/setup_20.x | bash - >/dev/null 2>&1
  apt-get install -y -qq nodejs >/dev/null
fi
node -v; JAVA_HOME=$JAVA_HOME "$JAVA_HOME/bin/java" -version 2>&1 | head -1

# ------------------------------------------------------- 2 MySQL 与账号口令
log "2/9 启动 MySQL，调内存参数，建库建账号"
mkdir -p "$ENV_DIR"

# 口令与密钥：生成后立即落盘，避免中间步骤失败后口令只存在于已退出的进程里
write_env() {
  mkdir -p "$ENV_DIR"
  cat > "$ENV_FILE" <<ENV
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:mysql://$DB_HOST:3306/$DB_NAME?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
DB_USERNAME=$DB_USER
DB_PASSWORD=$DB_PASS
JWT_SECRET=$JWT_SECRET
ENV
  chmod 600 "$ENV_FILE"
}

if [ -f "$ENV_FILE" ] && grep -q '^DB_PASSWORD=' "$ENV_FILE"; then
  DB_PASS="$(grep '^DB_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)"
  JWT_SECRET="$(grep '^JWT_SECRET=' "$ENV_FILE" | cut -d= -f2-)"
  log "检测到已有 $ENV_FILE，复用原口令（避免重复部署后连不上库）"
else
  DB_PASS="$(openssl rand -hex 12)"
  JWT_SECRET="$(openssl rand -hex 32)"
  write_env
  log "首次部署：已生成随机口令并立即写入 $ENV_FILE"
fi

cat > /etc/mysql/mysql.conf.d/cstp.cnf <<'CNF'
[mysqld]
# 4G 内存下的保守取值：给 JVM 留出空间，避免与 MySQL 抢内存
innodb_buffer_pool_size=512M
max_connections=150
CNF

systemctl enable --now mysql >/dev/null 2>&1 || service mysql start
systemctl restart mysql

# 等 MySQL 真正可连（刚装完偶尔需要几秒），避免下一步直接失败
for _ in $(seq 1 30); do
  mysqladmin ping -uroot --silent >/dev/null 2>&1 && break
  sleep 1
done

# 同时建 localhost（走 socket）与 127.0.0.1（走 TCP）两个来源：
# mysql 命令行不加 -h 时走 socket，身份是 @localhost；应用 JDBC 走 TCP，身份是 @127.0.0.1。
mysql -uroot <<SQL
CREATE DATABASE IF NOT EXISTS $DB_NAME DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE USER IF NOT EXISTS '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
CREATE USER IF NOT EXISTS '$DB_USER'@'$DB_HOST' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'$DB_HOST' IDENTIFIED BY '$DB_PASS';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES ON $DB_NAME.* TO '$DB_USER'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES ON $DB_NAME.* TO '$DB_USER'@'$DB_HOST';
FLUSH PRIVILEGES;
SQL
log "数据库 $DB_NAME 与账号 $DB_USER（localhost / $DB_HOST 两路）就绪"

# ------------------------------------------------------------- 3 拉取代码
log "3/9 拉取代码到 $SRC"
if [ -d "$SRC/.git" ]; then
  git -C "$SRC" pull --ff-only || warn "git pull 失败，沿用现有代码继续"
else
  git clone --depth 1 "$REPO" "$SRC" || die "clone 失败：网络受限时用 REPO=<镜像地址> 重跑本脚本"
fi

# --------------------------------------------------------- 4 建表与演示数据
log "4/9 导入表结构"
# 统一加 -h $DB_HOST 强制走 TCP，身份与 JDBC 一致（避免被当成 @localhost 而拒绝）
MYSQL=(mysql -h"$DB_HOST" -u"$DB_USER" -p"$DB_PASS")
TBL_CNT="$("${MYSQL[@]}" -N -B -e \
  "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DB_NAME'" 2>/dev/null || echo 0)"
if [ "${TBL_CNT:-0}" -eq 0 ]; then
  for f in schema_m1 schema_m2 schema_m4 schema_m5 schema_m6 schema_m7; do
    "${MYSQL[@]}" "$DB_NAME" < "$SRC/cstp-server/src/main/resources/db/$f.sql"
    echo "    导入 $f.sql"
  done
else
  log "库中已有 ${TBL_CNT} 张表，跳过建表（不会覆盖现有数据）"
fi

if [ "$IMPORT_SEED" = "1" ]; then
  "${MYSQL[@]}" "$DB_NAME" < "$SRC/cstp-server/src/main/resources/db/seed_data.sql"
  log "演示基线数据已导入（可重复执行；正式运营请用 IMPORT_SEED=0 并清理演示账号）"
fi

# ------------------------------------------------------------- 5 构建后端
log "5/9 构建后端"
mkdir -p "$APP_DIR"
if [ "$SKIP_BUILD" = "1" ] && [ -f "$APP_DIR/cstp-server.jar" ]; then
  log "SKIP_BUILD=1，沿用已有 jar"
else
  ( cd "$SRC/cstp-server" && JAVA_HOME=$JAVA_HOME mvn -B -q -DskipTests package )
  JAR="$(ls -1 "$SRC"/cstp-server/target/cstp-server-*.jar | grep -v sources | head -1)"
  [ -f "$APP_DIR/cstp-server.jar" ] && cp -f "$APP_DIR/cstp-server.jar" "$APP_DIR/cstp-server.jar.prev"
  cp -f "$JAR" "$APP_DIR/cstp-server.jar"
  log "后端产物：$APP_DIR/cstp-server.jar（上一版保留为 .prev，回滚直接换回）"
fi

# ------------------------------------------------------------- 6 构建前端
log "6/9 构建前端"
if [ "$SKIP_BUILD" = "1" ] && [ -f "$WEB_DIR/index.html" ]; then
  log "SKIP_BUILD=1，沿用已有 dist"
else
  ( cd "$SRC/cstp-web" && npm ci --no-audit --no-fund --silent && npm run build --silent )
  mkdir -p "$WEB_DIR"
  find "$WEB_DIR" -mindepth 1 -maxdepth 1 -exec rm -rf {} +
  cp -r "$SRC"/cstp-web/dist/. "$WEB_DIR"/
fi
chown -R www-data:www-data "$WEB_DIR"

# ------------------------------------------------------- 7 运行用户与配置
log "7/9 写入运行配置 $ENV_FILE"
id cstp >/dev/null 2>&1 || useradd -r -s /sbin/nologin cstp
mkdir -p "$DATA_DIR/avatar" "$DATA_DIR/goods"
chown -R cstp:cstp "$DATA_DIR" "$APP_DIR"

# 第 2 步已写入；此处重写一次做兜底，值相同不会改变口令
write_env

cat > /etc/systemd/system/cstp.service <<UNIT
[Unit]
Description=CSTP campus secondhand trading platform
After=network.target mysql.service
Requires=mysql.service

[Service]
Type=simple
User=cstp
WorkingDirectory=$APP_DIR
EnvironmentFile=$ENV_FILE
ExecStart=$JAVA_HOME/bin/java -Xms256m -Xmx768m -XX:+UseG1GC -jar $APP_DIR/cstp-server.jar
Restart=on-failure
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
UNIT

# --------------------------------------------------------------- 8 Nginx
log "8/9 配置 Nginx 站点"
cat > /etc/nginx/sites-available/cstp <<NGX
server {
    listen 80 default_server;
    server_name _;
    root $WEB_DIR;
    index index.html;
    client_max_body_size 12m;

    # 前端为 history 路由，刷新子路径必须回退到 index.html
    location / {
        try_files \$uri \$uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }

    # /upload 为只读资源映射（上传走 /api），此处直读目录，少一层 Java 转发
    location /upload/ {
        alias $DATA_DIR/;
        expires 7d;
        access_log off;
    }

    location /assets/ {
        expires 30d;
        access_log off;
    }
}
NGX
rm -f /etc/nginx/sites-enabled/default
ln -sf /etc/nginx/sites-available/cstp /etc/nginx/sites-enabled/cstp
nginx -t && systemctl reload nginx

# --------------------------------------------------------- 9 启动与自检
log "9/9 启动后端并自检"
systemctl daemon-reload
systemctl enable cstp >/dev/null 2>&1 || true
systemctl restart cstp
for _ in $(seq 1 45); do
  sleep 2
  curl -fsS -m 3 http://127.0.0.1:8080/api/health >/dev/null 2>&1 && break
done

HEALTH="$(curl -s -m 5 http://127.0.0.1:8080/api/health || true)"
if [ -z "$HEALTH" ]; then
  warn "后端健康检查未通过，排查命令：journalctl -u cstp -n 80 --no-pager"
else
  echo "    健康检查：$HEALTH"
fi

cat <<EOF

============================================================
 部署完成
   页面      http://$PUBLIC_IP/
   健康检查  http://$PUBLIC_IP/api/health
   配置口令  $ENV_FILE（600，仅 root 可读）
   应用目录  $APP_DIR     图片目录  $DATA_DIR
   看日志    journalctl -u cstp -f
============================================================
 接下来三件事
 1) 云控制台的「防火墙/安全组」放行 80（有些镜像默认只开 22），否则公网打不开
 2) 用了演示数据：登录后立即改演示账号口令，或正式环境重跑 IMPORT_SEED=0
 3) 域名 + HTTPS：解析生效且已备案后执行
    certbot --nginx -d 你的域名
============================================================
EOF
