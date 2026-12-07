# SSE Agent 连接管理器 Demo

企业级 SSE 连接管理器演示项目，展示了如何实现 Agent Run 生命周期管理、SSE 连接管理、取消机制等核心功能。

## 🎯 项目特点

- ✅ **连接与任务解耦** - SSE 连接和 Agent Run 独立管理
- ✅ **完整取消机制** - 支持前端取消并传播到后端
- ✅ **心跳检测** - 自动检测断开连接
- ✅ **资源清理** - 自动释放内存和资源
- ✅ **监控指标** - Prometheus 指标导出
- ✅ **流式生成** - 模拟 LLM 流式输出
- ✅ **工具调用** - 模拟工具执行过程

## 📁 项目结构

```
sseDemo/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/example/sse/
│   │   ├── controller/         # 控制器
│   │   ├── service/            # 服务层
│   │   ├── manager/            # 管理器
│   │   │   ├── connection/     # 连接管理
│   │   │   ├── run/            # Run 管理
│   │   │   ├── cancellation/   # 取消机制
│   │   │   └── event/          # 事件管理
│   │   ├── model/              # 数据模型
│   │   ├── metrics/            # 监控指标
│   │   └── SseAgentApplication.java
│   └── src/main/resources/
│       └── application.yml     # 配置文件
│
├── frontend/                   # Vue3 前端
│   ├── src/
│   │   ├── App.vue             # 主组件
│   │   ├── agentService.js     # Agent 服务
│   │   ├── main.js             # 入口文件
│   │   └── style.css           # 样式
│   ├── package.json
│   └── vite.config.js
│
└── 文档/
    ├── sse连接管理器设计文档.md
    ├── sse连接管理器设计文档-完整版.md
    └── 文档改进说明.md
```

## 🚀 快速开始

### 前置要求

- **后端**: JDK 17+, Maven 3.6+
- **前端**: Node.js 18+, npm/pnpm

### 1. 启动后端

```bash
cd backend

# 使用 Maven 构建
mvn clean package

# 运行
java -jar target/sse-agent-demo-1.0.0-SNAPSHOT.jar

# 或者直接使用 Maven 运行
mvn spring-boot:run
```

后端将在 `http://localhost:8080` 启动

### 2. 启动前端

```bash
cd frontend

# 安装依赖
npm install
# 或
pnpm install

# 启动开发服务器
npm run dev
# 或
pnpm dev
```

前端将在 `http://localhost:3000` 启动

### 3. 访问应用

打开浏览器访问: http://localhost:3000

## 📊 监控指标

访问 Prometheus 指标端点: http://localhost:8080/actuator/prometheus

核心指标:
- `agent_runs_created` - 创建的 Run 总数
- `agent_runs_active` - 活跃的 Run 数量
- `agent_runs_completed{status="completed|cancelled|failed"}` - 完成的 Run 数量
- `sse_connections_active` - 活跃的 SSE 连接数
- `sse_connections_opened` - 打开的连接总数
- `sse_connections_closed{reason="..."}` - 关闭的连接总数

## 🧪 功能测试

### 测试取消功能

1. 输入消息并发送
2. 等待开始生成
3. 点击"停止"按钮
4. 观察后台日志，确认任务被取消

### 测试断线恢复（宽限期）

1. 输入消息并发送
2. 关闭浏览器标签页（模拟断线）
3. 等待 30 秒（宽限期）
4. 查看后台日志，确认任务被自动取消

### 测试心跳机制

1. 建立连接后保持页面打开
2. 观察浏览器开发者工具的 Network 标签
3. 每 15 秒会收到心跳注释: `: heartbeat`

## 🔧 配置说明

### 后端配置 (application.yml)

```yaml
agent:
  run:
    default-timeout: 180000       # Run 超时时间（3分钟）
    disconnect-grace-period: 30000 # 断线宽限期（30秒）

sse:
  heartbeat:
    interval: 15000               # 心跳间隔（15秒）
```

### 前端配置 (vite.config.js)

```javascript
server: {
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

## 📖 核心概念

### 1. SSE 连接 vs Agent Run

- **SSE Connection**: HTTP 长连接，用于推送事件
- **Agent Run**: Agent 执行任务，可以没有连接

### 2. 生命周期管理

**Run 状态流转:**
```
CREATED → RUNNING → [CANCELLING] → 终态
                                    ↓
                              COMPLETED
                              CANCELLED
                              FAILED
                              TIMEOUT
```

### 3. 取消机制

```
用户点击停止
    ↓
前端 AbortController.abort()
    ↓
后端 /api/agent/runs/{runId}/cancel
    ↓
CancellationTokenSource.cancel()
    ↓
取消信号传播到所有下游操作
```

### 4. 资源清理

- 连接断开 → 清理连接对象
- Run 完成 → 清理上下文、队列、取消令牌
- 超时 → 自动取消并清理

## 🐛 故障排查

### 问题：后端启动失败

**解决方案:**
1. 检查 JDK 版本是否为 17+
2. 检查端口 8080 是否被占用
3. 查看日志输出

### 问题：前端连接失败

**解决方案:**
1. 确认后端已启动
2. 检查浏览器控制台错误
3. 验证代理配置

### 问题：停止按钮无效

**解决方案:**
1. 打开浏览器开发者工具
2. 查看 Network 标签
3. 确认 `/cancel` 请求已发送
4. 查看后端日志是否有取消记录

## 📚 参考文档

- [完整设计文档](./sse连接管理器设计文档-完整版.md)
- [改进说明](./文档改进说明.md)
- [Spring SSE 官方文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html)

## 🎓 学习路径

1. **理解核心概念** - 阅读设计文档第 1-2 章
2. **运行 Demo** - 按快速开始步骤启动项目
3. **阅读源码** - 从 `AgentController` 开始
4. **测试功能** - 测试取消、心跳、资源清理
5. **扩展功能** - 参考完整文档实现更多特性

## 🔗 相关链接

- [Spring Boot](https://spring.io/projects/spring-boot)
- [Vue 3](https://vuejs.org/)
- [Vite](https://vitejs.dev/)
- [Micrometer](https://micrometer.io/)

## 📄 许可

MIT License

---

**作者**: Agent Team  
**版本**: 1.0.0  
**更新时间**: 2024-01
