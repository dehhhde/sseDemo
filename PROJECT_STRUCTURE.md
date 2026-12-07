# 项目结构说明

## 📂 完整目录树

```
d:\code\sseDemo\
│
├── 📄 README.md                                    # 项目说明文档
├── 📄 PROJECT_STRUCTURE.md                         # 本文件
├── 📄 start-backend.bat                            # 后端启动脚本
├── 📄 start-frontend.bat                           # 前端启动脚本
│
├── 📂 backend/                                      # Spring Boot 后端
│   ├── 📄 pom.xml                                   # Maven 配置
│   │
│   └── 📂 src/
│       ├── 📂 main/
│       │   ├── 📂 java/com/example/sse/
│       │   │   │
│       │   │   ├── 📄 SseAgentApplication.java      # 应用主类
│       │   │   │
│       │   │   ├── 📂 controller/                   # 控制器层
│       │   │   │   └── 📄 AgentController.java      # Agent API 控制器
│       │   │   │
│       │   │   ├── 📂 service/                      # 服务层
│       │   │   │   └── 📄 AgentService.java         # Agent 执行服务
│       │   │   │
│       │   │   ├── 📂 manager/                      # 管理器层
│       │   │   │   │
│       │   │   │   ├── 📂 connection/               # 连接管理
│       │   │   │   │   ├── 📄 SseConnectionManager.java
│       │   │   │   │   ├── 📄 ConnectionContext.java
│       │   │   │   │   └── 📄 HeartbeatManager.java
│       │   │   │   │
│       │   │   │   ├── 📂 run/                      # Run 管理
│       │   │   │   │   └── 📄 AgentRunManager.java
│       │   │   │   │
│       │   │   │   └── 📂 cancellation/             # 取消机制
│       │   │   │       ├── 📄 CancellationTokenSource.java
│       │   │   │       ├── 📄 CancellationToken.java
│       │   │   │       ├── 📄 CancellationListener.java
│       │   │   │       └── 📄 TaskCancelledException.java
│       │   │   │
│       │   │   ├── 📂 model/                        # 数据模型
│       │   │   │   ├── 📄 AgentRunContext.java      # Run 上下文
│       │   │   │   ├── 📄 AgentEvent.java           # 事件模型
│       │   │   │   └── 📄 RunStatus.java            # 状态枚举
│       │   │   │
│       │   │   └── 📂 metrics/                      # 监控指标
│       │   │       └── 📄 MetricsHelper.java
│       │   │
│       │   └── 📂 resources/
│       │       └── 📄 application.yml               # 应用配置
│       │
│       └── 📂 test/                                 # 测试代码（待补充）
│
├── 📂 frontend/                                     # Vue3 前端
│   ├── 📄 package.json                              # NPM 配置
│   ├── 📄 vite.config.js                            # Vite 配置
│   ├── 📄 index.html                                # HTML 入口
│   │
│   └── 📂 src/
│       ├── 📄 main.js                               # 应用入口
│       ├── 📄 App.vue                               # 主组件
│       ├── 📄 agentService.js                       # Agent 服务
│       └── 📄 style.css                             # 全局样式
│
└── 📂 文档/                                         # 设计文档
    ├── 📄 sse连接管理器设计文档.md                   # 优化版设计文档
    ├── 📄 sse连接管理器设计文档-完整版.md            # 完整版设计文档
    ├── 📄 文档分析与改进建议.md                      # 文档分析
    └── 📄 文档改进说明.md                           # 改进说明
```

## 🏗️ 架构分层

### 后端分层

```
Controller 层 (AgentController)
    ↓ 调用
Service 层 (AgentService)
    ↓ 调用
Manager 层
    ├── AgentRunManager (Run 生命周期)
    ├── SseConnectionManager (连接管理)
    └── HeartbeatManager (心跳)
    ↓ 使用
Model 层
    ├── AgentRunContext (上下文)
    ├── AgentEvent (事件)
    └── RunStatus (状态)
```

### 前端分层

```
App.vue (UI 组件)
    ↓ 调用
agentService.js (业务逻辑)
    ↓ 使用
Fetch API (HTTP 通信)
```

## 🔑 核心类说明

### 后端核心类

| 类名 | 职责 | 位置 |
|------|------|------|
| **AgentController** | HTTP 接口，处理请求 | controller/ |
| **AgentService** | Agent 执行逻辑 | service/ |
| **AgentRunManager** | Run 生命周期管理 | manager/run/ |
| **SseConnectionManager** | SSE 连接管理 | manager/connection/ |
| **HeartbeatManager** | 心跳检测 | manager/connection/ |
| **CancellationTokenSource** | 取消令牌源 | manager/cancellation/ |
| **AgentRunContext** | Run 执行上下文 | model/ |
| **MetricsHelper** | 监控指标 | metrics/ |

### 前端核心文件

| 文件 | 职责 |
|------|------|
| **App.vue** | 主界面组件 |
| **agentService.js** | SSE 连接管理 |
| **style.css** | UI 样式 |

## 📦 依赖关系

### 后端依赖

```
AgentController
    └── depends on → AgentRunManager
                  → SseConnectionManager
                  → AgentService

AgentRunManager
    └── depends on → AgentRunContext
                  → MetricsHelper

SseConnectionManager
    └── depends on → ConnectionContext
                  → AgentRunManager
                  → MetricsHelper

AgentService
    └── depends on → AgentRunContext
                  → CancellationToken
```

### 前端依赖

```
App.vue
    └── uses → agentService.js
            → style.css
```

## 🎯 数据流

### 消息发送流程

```
用户输入
    ↓
App.vue.sendMessage()
    ↓
agentService.sendMessage()
    ↓
POST /api/agent/chat/stream
    ↓
AgentController.streamChat()
    ↓
创建 AgentRunContext
    ↓
注册 SSE 连接
    ↓
异步执行 AgentService.executeAgent()
    ↓
持续发送事件到 SseEmitter
    ↓
前端解析 SSE 流
    ↓
更新 UI
```

### 取消流程

```
用户点击停止
    ↓
App.vue.stopGeneration()
    ↓
agentService.stopGeneration()
    ├── AbortController.abort()
    └── POST /api/agent/runs/{runId}/cancel
            ↓
        AgentController.cancelRun()
            ↓
        AgentRunManager.cancel()
            ↓
        CancellationTokenSource.cancel()
            ↓
        通知所有监听器
            ↓
        AgentService 检测到取消并停止
```

## 🔄 生命周期

### Run 生命周期

```
1. 创建 (CREATED)
   AgentRunManager.createRun()
   
2. 运行 (RUNNING)
   AgentService.executeAgent()
   
3. 取消/完成
   - 用户取消 → CANCELLING → CANCELLED
   - 正常完成 → COMPLETED
   - 执行失败 → FAILED
   - 执行超时 → TIMEOUT
   
4. 清理
   AgentRunContext.dispose()
   AgentRunManager.complete()
```

### 连接生命周期

```
1. 建立连接
   SseConnectionManager.register()
   
2. 心跳维持
   HeartbeatManager 每 15 秒发送心跳
   
3. 断开检测
   - 心跳失败
   - 超时
   - 错误
   
4. 清理连接
   SseConnectionManager.cleanup()
```

## 🛠️ 扩展指南

### 添加新的事件类型

1. 在 `AgentService` 中发送新事件
2. 在前端 `agentService.js` 中处理新事件
3. 在 `App.vue` 中更新 UI

### 添加真实的 LLM 集成

1. 创建 `LlmService` 类
2. 在 `AgentService` 中注入并调用
3. 传递 `CancellationToken` 以支持取消

### 添加数据持久化

1. 添加 Spring Data JPA 依赖
2. 创建 Entity 和 Repository
3. 在 Manager 中保存状态到数据库

### 添加断线重连

1. 实现事件持久化
2. 在 Controller 中添加 `lastEventId` 参数
3. 补发缺失的事件

## 📝 配置说明

### application.yml 配置项

| 配置项 | 默认值 | 说明 |
|--------|-------|------|
| `server.port` | 8080 | 服务端口 |
| `agent.run.default-timeout` | 180000 | Run 超时（毫秒） |
| `agent.run.disconnect-grace-period` | 30000 | 断线宽限期（毫秒） |
| `sse.heartbeat.interval` | 15000 | 心跳间隔（毫秒） |

### package.json 脚本

| 脚本 | 命令 | 说明 |
|------|------|------|
| `dev` | `vite` | 启动开发服务器 |
| `build` | `vite build` | 构建生产版本 |
| `preview` | `vite preview` | 预览生产构建 |

## 🎓 学习建议

### 初学者

1. 从 `README.md` 开始
2. 运行项目查看效果
3. 阅读 `AgentController` 理解请求流程
4. 阅读 `App.vue` 理解前端逻辑

### 进阶学习

1. 研究 `AgentRunManager` 的生命周期管理
2. 理解 `CancellationToken` 的实现原理
3. 学习 `MetricsHelper` 的监控指标设计
4. 阅读完整设计文档

### 高级扩展

1. 实现真实的 LLM 集成
2. 添加数据库持久化
3. 实现断线重连
4. 部署多实例并实现负载均衡

---

**文档版本**: 1.0  
**更新时间**: 2024-01
