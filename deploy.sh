#!/bin/bash

# =====================================================
# 匿名聊天系统 - Linux服务器部署脚本
# 适用系统: Ubuntu 20.04+ / Debian 11+ / CentOS 8+
# =====================================================

set -e

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info() { echo -e "${GREEN}[INFO]${NC} $1"; }
log_warn() { echo -e "${YELLOW}[WARN]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

# =====================================================
# 配置区域 - 请根据实际情况修改
# =====================================================
PROJECT_DIR="/opt/opencod-chat"
DB_NAME="opencod"
DB_USER="opencod"
DB_PASS="opencod123"  # 请修改为强密码
SERVER_PORT=8080
DOMAIN="localhost"    # 改为你的域名或IP

# =====================================================
# 1. 检测系统类型
# =====================================================
detect_os() {
    if [ -f /etc/os-release ]; then
        . /etc/os-release
        OS=$ID
        VER=$VERSION_ID
    else
        log_error "无法检测操作系统类型"
        exit 1
    fi
    log_info "检测到系统: $OS $VER"
}

# =====================================================
# 2. 安装依赖
# =====================================================
install_dependencies() {
    log_info "开始安装依赖..."

    if [ "$OS" = "ubuntu" ] || [ "$OS" = "debian" ]; then
        apt-get update
        apt-get install -y curl wget git nginx

        # 安装 JDK 17
        if ! command -v java &> /dev/null; then
            log_info "安装 JDK 17..."
            apt-get install -y openjdk-17-jdk
        fi

        # 安装 Node.js 18
        if ! command -v node &> /dev/null; then
            log_info "安装 Node.js 18..."
            curl -fsSL https://deb.nodesource.com/setup_18.x | bash -
            apt-get install -y nodejs
        fi

        # 安装 MySQL
        if ! command -v mysql &> /dev/null; then
            log_info "安装 MySQL..."
            apt-get install -y mysql-server
            systemctl start mysql
            systemctl enable mysql
        fi

        # 安装 Redis
        if ! command -v redis-server &> /dev/null; then
            log_info "安装 Redis..."
            apt-get install -y redis-server
            systemctl start redis-server
            systemctl enable redis-server
        fi

        # 安装 Maven
        if ! command -v mvn &> /dev/null; then
            log_info "安装 Maven..."
            apt-get install -y maven
        fi

    elif [ "$OS" = "centos" ] || [ "$OS" = "rhel" ] || [ "$OS" = "fedora" ]; then
        yum install -y curl wget git nginx

        # 安装 JDK 17
        if ! command -v java &> /dev/null; then
            log_info "安装 JDK 17..."
            yum install -y java-17-openjdk java-17-openjdk-devel
        fi

        # 安装 Node.js 18
        if ! command -v node &> /dev/null; then
            log_info "安装 Node.js 18..."
            curl -fsSL https://rpm.nodesource.com/setup_18.x | bash -
            yum install -y nodejs
        fi

        # 安装 MySQL
        if ! command -v mysql &> /dev/null; then
            log_info "安装 MySQL..."
            yum install -y mysql-server
            systemctl start mysqld
            systemctl enable mysqld
        fi

        # 安装 Redis
        if ! command -v redis &> /dev/null; then
            log_info "安装 Redis..."
            yum install -y redis
            systemctl start redis
            systemctl enable redis
        fi

        # 安装 Maven
        if ! command -v mvn &> /dev/null; then
            log_info "安装 Maven..."
            yum install -y maven
        fi
    fi

    log_info "依赖安装完成"
    java -version
    node -v
    npm -v
    mysql --version
    redis-server --version
}

# =====================================================
# 3. 配置数据库
# =====================================================
setup_database() {
    log_info "配置数据库..."

    # 创建数据库和用户
    mysql -u root <<EOF
CREATE DATABASE IF NOT EXISTS $DB_NAME DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
GRANT ALL PRIVILEGES ON $DB_NAME.* TO '$DB_USER'@'localhost';
FLUSH PRIVILEGES;
EOF

    # 导入数据库结构
    if [ -f "$PROJECT_DIR/server/init-mysql.sql" ]; then
        mysql -u root $DB_NAME < "$PROJECT_DIR/server/init-mysql.sql"
        log_info "数据库初始化完成"
    fi
}

# =====================================================
# 4. 构建后端
# =====================================================
build_backend() {
    log_info "构建后端项目..."
    cd "$PROJECT_DIR/server"

    # 修改配置文件中的数据库密码
    sed -i "s/password: root/password: $DB_PASS/" src/main/resources/application.yml
    sed -i "s/username: root/username: $DB_USER/" src/main/resources/application.yml

    # 打包
    mvn clean package -DskipTests

    log_info "后端构建完成"
}

# =====================================================
# 5. 构建前端
# =====================================================
build_frontend() {
    log_info "构建前端项目..."
    cd "$PROJECT_DIR/web"

    npm install
    npm run build

    log_info "前端构建完成"
}

# =====================================================
# 6. 配置 Nginx
# =====================================================
setup_nginx() {
    log_info "配置 Nginx..."

    cat > /etc/nginx/conf.d/opencod.conf <<EOF
server {
    listen 80;
    server_name $DOMAIN;

    # 前端静态文件
    location / {
        root $PROJECT_DIR/web/dist;
        index index.html;
        try_files \$uri \$uri/ /index.html;
    }

    # API 代理
    location /api/ {
        proxy_pass http://127.0.0.1:$SERVER_PORT;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }

    # WebSocket 代理
    location /ws/ {
        proxy_pass http://127.0.0.1:$SERVER_PORT;
        proxy_http_version 1.1;
        proxy_set_header Upgrade \$http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_read_timeout 86400;
    }

    # 头像资源
    location /avatars/ {
        proxy_pass http://127.0.0.1:$SERVER_PORT;
    }
}
EOF

    # 测试配置
    nginx -t

    # 重启 Nginx
    systemctl restart nginx
    systemctl enable nginx

    log_info "Nginx 配置完成"
}

# =====================================================
# 7. 创建系统服务
# =====================================================
create_service() {
    log_info "创建系统服务..."

    cat > /etc/systemd/system/opencod.service <<EOF
[Unit]
Description=Anonymous Chat Server
After=network.target mysql.service redis.service

[Service]
Type=simple
User=root
WorkingDirectory=$PROJECT_DIR/server
ExecStart=/usr/bin/java -jar target/opencod-server-1.0.0.jar --server.port=$SERVER_PORT
Restart=on-failure
RestartSec=10
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
EOF

    systemctl daemon-reload
    systemctl enable opencod

    log_info "系统服务创建完成"
}

# =====================================================
# 8. 启动服务
# =====================================================
start_services() {
    log_info "启动服务..."

    # 确保数据库和Redis运行
    systemctl start mysql 2>/dev/null || systemctl start mysqld 2>/dev/null || true
    systemctl start redis-server 2>/dev/null || systemctl start redis 2>/dev/null || true

    # 启动应用
    systemctl start opencod

    log_info "服务启动完成"
}

# =====================================================
# 9. 检查状态
# =====================================================
check_status() {
    log_info "检查服务状态..."
    echo ""
    echo "==============================="
    echo "     服务状态检查"
    echo "==============================="

    echo -n "MySQL: "
    systemctl is-active mysql 2>/dev/null || systemctl is-active mysqld 2>/dev/null || echo "unknown"

    echo -n "Redis: "
    systemctl is-active redis-server 2>/dev/null || systemctl is-active redis 2>/dev/null || echo "unknown"

    echo -n "Nginx: "
    systemctl is-active nginx

    echo -n "Opencod: "
    systemctl is-active opencod

    echo ""
    echo "==============================="
    echo "     访问地址"
    echo "==============================="
    echo "前端: http://$DOMAIN"
    echo "API:  http://$DOMAIN/api"
    echo ""
    echo "管理命令:"
    echo "  启动: systemctl start opencod"
    echo "  停止: systemctl stop opencod"
    echo "  重启: systemctl restart opencod"
    echo "  日志: journalctl -u opencod -f"
    echo "==============================="
}

# =====================================================
# 主流程
# =====================================================
main() {
    log_info "开始部署匿名聊天系统..."

    # 检查是否为root
    if [ "$EUID" -ne 0 ]; then
        log_error "请使用 root 权限运行此脚本"
        exit 1
    fi

    # 检查项目目录
    if [ ! -d "$PROJECT_DIR" ]; then
        log_error "项目目录不存在: $PROJECT_DIR"
        log_info "请先将项目上传到服务器: scp -r ./opencode-chat root@server:$PROJECT_DIR"
        exit 1
    fi

    detect_os
    install_dependencies
    setup_database
    build_backend
    build_frontend
    setup_nginx
    create_service
    start_services
    check_status

    log_info "部署完成！"
}

# 运行
main "$@"
