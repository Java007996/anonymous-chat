# 匿名聊天网站

一个移动端优先的匿名聊天网站，用户通过简单注册后，根据性别、城市、年龄段进行智能匹配，与陌生人进行一对一实时聊天。

## 技术栈

- **前端**: Vue 3 + Vite + Vant 4 + Pinia
- **后端**: Spring Boot 3.2 + MyBatis + Spring Security + WebSocket (STOMP)
- **数据库**: MySQL 8.0 + Redis
- **认证**: JWT (Access Token + Refresh Token)

## 快速启动

### 环境要求

- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Redis 6+

### 数据库初始化

```bash
# 创建数据库并导入初始数据
mysql -u root -p < server/init-mysql.sql
```

### 启动后端

```bash
cd server
mvn spring-boot:run
```

后端服务将启动在 http://localhost:8080

### 启动前端

```bash
cd web
npm install
npm run dev
```

前端服务将启动在 http://localhost:3000

## 核心功能

1. **用户系统**
   - 注册/登录（支持临时用户快速体验）
   - JWT 认证（Access Token 2小时 + Refresh Token 7天）
   - IP 自动定位城市

2. **匹配系统**
   - 渐进放宽策略（4轮匹配）
   - 支持话题标签优先匹配
   - 举报屏蔽机制

3. **实时聊天**
   - WebSocket 双向通信
   - 心跳检测 + 断线重连
   - 打字状态提示
   - 快捷表情

4. **安全防护**
   - 注册/登录限流
   - 消息频率限制
   - 举报封禁机制

## API 文档

### 认证相关

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/auth/register | 注册 |
| POST | /api/auth/login | 登录 |
| POST | /api/auth/quick-entry | 快速体验 |
| POST | /api/auth/upgrade | 升级临时用户 |
| POST | /api/auth/refresh | 刷新 Token |

### 用户相关

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/user/profile | 获取个人信息 |
| PUT | /api/user/profile | 修改个人信息 |

### 匹配相关

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/match/start | 开始匹配 |
| POST | /api/match/cancel | 取消匹配 |

### 举报相关

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/report | 举报用户 |

## WebSocket 端点

- 连接地址: `ws://localhost:8080/ws/chat?token={jwt}`
- 订阅频道:
  - `/user/queue/chat` - 聊天消息
  - `/user/queue/match` - 匹配结果
  - `/user/queue/system` - 系统通知

## 项目结构

```
opencode-chat/
├── server/                    # Spring Boot 后端
│   ├── src/main/java/com/opencod/
│   │   ├── config/           # 配置类
│   │   ├── controller/       # REST API
│   │   ├── service/          # 业务逻辑
│   │   ├── mapper/           # MyBatis
│   │   ├── model/            # 实体/DTO/VO
│   │   ├── websocket/        # WebSocket处理
│   │   ├── scheduler/        # 定时任务
│   │   └── interceptor/      # 拦截器
│   └── src/main/resources/
│       ├── mapper/           # MyBatis XML
│       └── static/avatars/   # 默认头像
└── web/                       # Vue 3 前端
    ├── src/
    │   ├── views/            # 页面组件
    │   ├── components/       # 通用组件
    │   ├── stores/           # Pinia 状态
    │   ├── services/         # API/WebSocket
    │   ├── router/           # 路由配置
    │   └── utils/            # 工具函数
    └── package.json
```

## License

MIT
