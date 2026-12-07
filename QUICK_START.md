# 🚀 快速启动指南

## ✅ 前置检查

在开始之前，请确保已安装：

```bash
# 检查 Java 版本（需要 17+）
java -version

# 检查 Maven 版本（需要 3.6+）
mvn -version

# 检查 Node.js 版本（需要 18+）
node -version

# 检查 npm 版本
npm -version
```

## 🎯 三步启动

### 方法一：使用启动脚本（Windows）

#### 1️⃣ 启动后端

双击运行 `start-backend.bat`

或在命令行中：
```bash
start-backend.bat
```

等待看到类似输出：
```
Started SseAgentApplication in X.XXX seconds
```

#### 2️⃣ 启动前端

双击运行 `start-frontend.bat`

或在新的命令行窗口中：
```bash
start-frontend.bat
```

等待看到类似输出：
```
  ➜  Local:   http://localhost:3000/
```

#### 3️⃣ 访问应用

打开浏览器访问：**http://localhost:3000**

---

### 方法二：手动启动

#### 1️⃣ 启动后端

```bash
# 进入后端目录
cd backend

# 构建项目
mvn clean package -DskipTests

# 运行应用
java -jar target\sse-agent-demo-1.0.0-SNAPSHOT.jar

# 或者直接使用 Maven 运行
mvn spring-boot:run
```

#### 2️⃣ 启动前端

打开新的命令行窗口：

```bash
# 进入前端目录
cd frontend

# 安装依赖（首次运行）
npm install

# 启动开发服务器
npm run dev
```

#### 3️⃣ 访问应用

打开浏览器访问：**http://localhost:3000**

---

## 🎮 功能演示

### 1. 基本对话

1. 在输入框输入: `你好`
2. 点击"发送"按钮或按 Enter
3. 观察流式生成效果

### 2. 工具调用

1. 输入包含查询意图的消息（任意文本）
2. 观察工具调用过程：
   - 🔧 显示工具调用信息
   - ⏳ 执行中...
   - ✅ 完成

### 3. 取消生成

1. 发送消息开始生成
2. 点击"停止"按钮
3. 观察生成立即停止

### 4. 监控指标

访问: **http://localhost:8080/actuator/prometheus**

查看实时指标：
- `agent_runs_active` - 活跃任务数
- `sse_connections_active` - 活跃连接数
- 其他性能指标

---

## 🐛 常见问题

### ❌ 后端启动失败

**问题1: 端口被占用**
```
Error: Port 8080 is already in use
```

**解决方案:**
```bash
# 查找占用进程
netstat -ano | findstr :8080

# 结束进程（替换 PID）
taskkill /PID <PID> /F

# 或者修改端口
# 编辑 backend/src/main/resources/application.yml
server:
  port: 8081  # 改为其他端口
```

**问题2: Java 版本不正确**
```
Error: Java version must be 17 or higher
```

**解决方案:**
- 下载并安装 JDK 17+
- 配置 JAVA_HOME 环境变量

---

### ❌ 前端启动失败

**问题1: 依赖安装失败**
```
npm ERR! code ENETWORK
```

**解决方案:**
```bash
# 使用国内镜像
npm config set registry https://registry.npmmirror.com

# 重新安装
npm install
```

**问题2: 端口被占用**
```
Error: Port 3000 is already in use
```

**解决方案:**
```bash
# 修改 vite.config.js
server: {
  port: 3001  # 改为其他端口
}
```

---

### ❌ 连接失败

**问题: 前端无法连接后端**

**检查清单:**
1. ✅ 后端是否正常启动？
2. ✅ 访问 http://localhost:8080/actuator/health 是否返回 `{"status":"UP"}`？
3. ✅ 浏览器控制台是否有错误？
4. ✅ 检查 vite.config.js 中的代理配置

---

## 📊 验证安装

### 1. 后端健康检查

```bash
# 检查应用状态
curl http://localhost:8080/actuator/health

# 应该返回
{"status":"UP"}
```

### 2. 指标端点

```bash
# 查看 Prometheus 指标
curl http://localhost:8080/actuator/prometheus

# 应该看到类似输出
# HELP agent_runs_created Total number of agent runs created
# TYPE agent_runs_created counter
agent_runs_created 0.0
```

### 3. 前端访问

打开浏览器开发者工具（F12）：
- **Console** 标签应该没有错误
- **Network** 标签可以看到 SSE 连接

---

## 🎯 下一步

### 学习路径

1. ✅ **已完成**: 成功启动项目
2. 📖 **阅读**: [README.md](./README.md) - 了解项目功能
3. 🏗️ **学习**: [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md) - 理解架构
4. 📚 **深入**: [sse连接管理器设计文档-完整版.md](./sse连接管理器设计文档-完整版.md) - 完整设计

### 实践任务

1. ⭐ **简单**: 修改欢迎消息
   - 编辑 `frontend/src/App.vue`
   - 修改 `onMounted` 中的文本

2. ⭐⭐ **中等**: 修改超时时间
   - 编辑 `backend/src/main/resources/application.yml`
   - 修改 `agent.run.default-timeout`
   - 重启后端

3. ⭐⭐⭐ **困难**: 添加新的事件类型
   - 在 `AgentService.java` 中发送新事件
   - 在 `agentService.js` 中处理
   - 在 `App.vue` 中显示

---

## 📞 获取帮助

### 文档资源

- 📖 [README.md](./README.md) - 项目说明
- 🏗️ [PROJECT_STRUCTURE.md](./PROJECT_STRUCTURE.md) - 架构说明
- 📚 [完整设计文档](./sse连接管理器设计文档-完整版.md)

### 日志位置

- **后端日志**: 控制台输出
- **前端日志**: 浏览器开发者工具 Console

### 调试技巧

**后端调试:**
```bash
# 增加日志级别
# 编辑 application.yml
logging:
  level:
    com.example.sse: DEBUG
```

**前端调试:**
```javascript
// 在浏览器控制台中
// 查看服务实例
console.log(agentService)

// 查看当前状态
console.log({
  messages: messages.value,
  isGenerating: isGenerating.value
})
```

---

## ✨ 成功提示

如果您看到类似的界面，说明启动成功！

```
┌──────────────────────────────────┐
│  🤖 SSE Agent Demo        就绪   │
├──────────────────────────────────┤
│                                  │
│  你好！我是 SSE Agent Demo。     │
│  我可以模拟流式生成和工具调用。  │
│  请输入消息开始对话。            │
│                                  │
├──────────────────────────────────┤
│  [输入框]              [发送]    │
└──────────────────────────────────┘
```

**恭喜！您已经成功搭建企业级 SSE 连接管理器！** 🎉

---

**文档版本**: 1.0  
**更新时间**: 2024-01
