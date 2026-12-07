# 📦 外部依赖服务说明

## 🎯 当前版本依赖

### ✅ 当前 Demo（Phase 1-2）所需依赖

#### 必需依赖

| 依赖 | 版本要求 | 用途 | 安装方式 |
|------|---------|------|---------|
| **JDK** | 17+ | 运行后端应用 | [下载 JDK](https://adoptium.net/) |
| **Maven** | 3.6+ | 构建 Java 项目 | [下载 Maven](https://maven.apache.org/download.cgi) |
| **Node.js** | 18+ | 运行前端开发服务器 | [下载 Node.js](https://nodejs.org/) |
| **npm/pnpm** | 最新 | 前端依赖管理 | 随 Node.js 安装 |

#### 可选依赖

| 依赖 | 用途 | 是否必需 |
|------|------|---------|
| **浏览器** | 访问前端界面 | ✅ 必需（Chrome/Edge/Firefox） |
| **Git** | 版本控制 | ⚪ 可选 |
| **IDE** | 代码编辑 | ⚪ 可选（推荐 IntelliJ IDEA / VS Code） |

### ❌ 当前 Demo **不需要** 的外部服务

- ❌ **数据库**（MySQL/PostgreSQL）- 未使用持久化
- ❌ **Redis** - 未使用分布式状态管理
- ❌ **消息队列**（Kafka/RabbitMQ）- 单实例运行
- ❌ **LLM API**（OpenAI/Azure OpenAI）- 使用模拟数据
- ❌ **对象存储**（S3/MinIO）- 未存储文件
- ❌ **服务注册中心**（Nacos/Eureka）- 单体应用
- ❌ **配置中心** - 使用本地配置
- ❌ **链路追踪**（Jaeger/Zipkin）- 暂未集成

---

## 🚀 不同阶段的依赖需求

### Phase 1: MVP 阶段（当前）

```
✅ JDK 17+
✅ Maven 3.6+
✅ Node.js 18+
✅ 浏览器
```

**无需任何外部服务！开箱即用！** 🎉

---

### Phase 2: 生产就绪（当前）

```
✅ JDK 17+
✅ Maven 3.6+
✅ Node.js 18+
✅ 浏览器
⚪ Prometheus (可选，用于监控可视化)
⚪ Grafana (可选，用于监控面板)
```

**仍然无需强制的外部服务！**

监控服务是可选的：
- 不安装：指标仍然可以通过 `/actuator/prometheus` 端点访问
- 安装后：可以使用 Grafana 可视化监控面板

---

### Phase 3: 高可用（需扩展）

#### 新增必需依赖

| 服务 | 版本 | 用途 | 部署方式 |
|------|------|------|---------|
| **PostgreSQL** / **MySQL** | 最新稳定版 | 持久化任务状态和事件 | Docker / 本地安装 |
| **Redis** | 6.0+ | 分布式状态共享、任务路由 | Docker / 云服务 |

#### 新增可选依赖

| 服务 | 用途 | 是否必需 |
|------|------|---------|
| **RabbitMQ** / **Kafka** | 跨实例事件分发 | ⚪ 可选（优化项） |
| **Nginx** | 负载均衡 | ⚪ 多实例时需要 |

#### Docker Compose 快速启动

```yaml
# docker-compose-phase3.yml
version: '3.8'

services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_DB: sse_agent
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: password
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    command: redis-server --appendonly yes
    volumes:
      - redis_data:/data

volumes:
  postgres_data:
  redis_data:
```

启动命令：
```bash
docker-compose -f docker-compose-phase3.yml up -d
```

---

### Phase 4: 完整方案（企业级）

#### 新增服务

| 服务 | 版本 | 用途 | 部署方式 |
|------|------|------|---------|
| **Jaeger** / **Zipkin** | 最新 | 分布式链路追踪 | Docker |
| **Prometheus** | 2.x | 监控指标采集 | Docker |
| **Grafana** | 10.x | 监控可视化 | Docker |
| **ELK Stack** | 8.x | 日志聚合和分析 | Docker / 云服务 |
| **MinIO** / **S3** | 最新 | 对象存储（事件归档） | Docker / 云服务 |

#### 完整监控栈 Docker Compose

```yaml
# docker-compose-monitoring.yml
version: '3.8'

services:
  prometheus:
    image: prom/prometheus:latest
    ports:
      - "9090:9090"
    volumes:
      - ./prometheus.yml:/etc/prometheus/prometheus.yml
      - prometheus_data:/prometheus

  grafana:
    image: grafana/grafana:latest
    ports:
      - "3001:3000"
    environment:
      - GF_SECURITY_ADMIN_PASSWORD=admin
    volumes:
      - grafana_data:/var/lib/grafana

  jaeger:
    image: jaegertracing/all-in-one:latest
    ports:
      - "16686:16686"  # UI
      - "14268:14268"  # Collector

volumes:
  prometheus_data:
  grafana_data:
```

---

## 📋 依赖服务详细说明

### 1. 数据库（Phase 3+）

#### 用途
- 持久化 Agent Run 状态
- 存储事件历史（用于断线重连）
- 保存对话历史
- 存储用户和租户信息

#### 选择建议

| 数据库 | 优势 | 劣势 | 推荐场景 |
|--------|------|------|---------|
| **PostgreSQL** | 功能强大，JSON 支持好 | 相对重量级 | 企业级生产环境 |
| **MySQL** | 生态成熟，易用 | JSON 支持较弱 | 中小型项目 |
| **H2** | 轻量级，无需安装 | 仅适合开发 | 本地开发测试 |

#### 表结构示例

```sql
-- Agent Run 表
CREATE TABLE agent_runs (
    run_id VARCHAR(64) PRIMARY KEY,
    conversation_id VARCHAR(64),
    user_id VARCHAR(64),
    tenant_id VARCHAR(64),
    status VARCHAR(32),
    cancel_requested BOOLEAN,
    created_at TIMESTAMP,
    finished_at TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_status (status)
);

-- Agent Event 表
CREATE TABLE agent_events (
    event_id BIGINT PRIMARY KEY,
    run_id VARCHAR(64),
    event_type VARCHAR(32),
    payload JSON,
    created_at TIMESTAMP,
    INDEX idx_run (run_id),
    INDEX idx_created (created_at)
);
```

---

### 2. Redis（Phase 3+）

#### 用途
- 存储 Agent Run 状态（快速查询）
- 任务路由信息（哪个实例持有哪个连接）
- 分布式锁（防止重复执行）
- 任务租约管理

#### 数据结构示例

```redis
# Run 状态
SET run:R001:status "RUNNING"
EXPIRE run:R001:status 3600

# 连接路由（记录哪个节点持有这个 Run 的连接）
SET run:R001:node "node-A"
EXPIRE run:R001:node 3600

# 任务租约
SET run:R001:lease "node-A:timestamp"
EXPIRE run:R001:lease 60

# 活跃 Run 集合（按租户）
SADD tenant:T001:active_runs "R001" "R002"
```

#### 配置建议

```yaml
# application.yml
spring:
  redis:
    host: localhost
    port: 6379
    timeout: 2000
    lettuce:
      pool:
        max-active: 8
        max-idle: 8
        min-idle: 2
```

---

### 3. 消息队列（Phase 3+ 可选）

#### 用途
- 跨实例事件分发
- 异步任务处理
- 解耦服务间通信

#### RabbitMQ vs Kafka

| 特性 | RabbitMQ | Kafka |
|------|----------|-------|
| **延迟** | 低（<10ms） | 中（~10ms） |
| **吞吐量** | 中（万级/秒） | 高（十万级/秒） |
| **复杂度** | 低 | 高 |
| **适用场景** | 任务队列、RPC | 日志流、事件溯源 |
| **推荐** | ✅ 本项目推荐 | 高吞吐场景 |

#### 消息流示例

```
Node A 执行 Agent
    ↓
生成事件
    ↓
发布到 MQ (exchange: agent.events)
    ↓
所有节点订阅
    ↓
Node B 收到事件
    ↓
检查 Redis: run:R001:node == "node-B"?
    ↓
如果是，则推送到对应的 SSE 连接
```

---

### 4. 监控服务（Phase 2+ 可选）

#### Prometheus + Grafana

**Prometheus 配置：**

```yaml
# prometheus.yml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'sse-agent'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8080']
```

**Grafana Dashboard：**

关键面板：
- Agent Runs（活跃/完成/取消/失败）
- SSE Connections（活跃/打开/关闭）
- JVM Memory（堆内存使用）
- GC Activity（GC 频率和耗时）
- API Latency（P50/P95/P99）

---

### 5. LLM API（实际使用时）

#### 支持的 LLM 服务

| 服务 | API 端点 | 认证方式 | 流式支持 |
|------|---------|---------|---------|
| **OpenAI** | api.openai.com | API Key | ✅ |
| **Azure OpenAI** | *.openai.azure.com | API Key + Deployment | ✅ |
| **Anthropic Claude** | api.anthropic.com | API Key | ✅ |
| **本地 Ollama** | localhost:11434 | 无需认证 | ✅ |

#### 集成示例（OpenAI）

```java
@Service
public class OpenAIService {
    
    @Value("${openai.api-key}")
    private String apiKey;
    
    public Flux<String> streamCompletion(String prompt, CancellationToken token) {
        return webClient
            .post()
            .uri("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer " + apiKey)
            .bodyValue(Map.of(
                "model", "gpt-3.5-turbo",
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "stream", true
            ))
            .retrieve()
            .bodyToFlux(String.class)
            .doOnNext(chunk -> token.throwIfCancelled());
    }
}
```

---

## 🐳 Docker 一键启动

### 开发环境（Phase 3）

```bash
# 创建 docker-compose.dev.yml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: sse_agent
      POSTGRES_USER: dev
      POSTGRES_PASSWORD: dev123
    ports:
      - "5432:5432"

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  # 可选：PgAdmin
  pgadmin:
    image: dpage/pgadmin4
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com
      PGADMIN_DEFAULT_PASSWORD: admin
    ports:
      - "5050:80"

  # 可选：Redis Commander
  redis-commander:
    image: rediscommander/redis-commander
    environment:
      REDIS_HOSTS: local:redis:6379
    ports:
      - "8081:8081"
```

启动：
```bash
docker-compose -f docker-compose.dev.yml up -d
```

---

## 📊 资源需求估算

### 开发环境

| 组件 | CPU | 内存 | 磁盘 |
|------|-----|------|------|
| JDK 应用 | 1 核 | 512MB | 100MB |
| Node.js | 0.5 核 | 256MB | 100MB |
| **总计** | **1.5 核** | **768MB** | **200MB** |

### Phase 3（单实例 + 数据库 + Redis）

| 组件 | CPU | 内存 | 磁盘 |
|------|-----|------|------|
| 应用实例 | 2 核 | 2GB | 1GB |
| PostgreSQL | 1 核 | 1GB | 10GB |
| Redis | 0.5 核 | 512MB | 1GB |
| **总计** | **3.5 核** | **3.5GB** | **12GB** |

### Phase 4（3实例 + 完整监控）

| 组件 | CPU | 内存 | 磁盘 |
|------|-----|------|------|
| 应用实例 × 3 | 6 核 | 6GB | 3GB |
| PostgreSQL | 2 核 | 2GB | 50GB |
| Redis | 1 核 | 1GB | 5GB |
| Prometheus | 1 核 | 1GB | 10GB |
| Grafana | 0.5 核 | 512MB | 1GB |
| Jaeger | 1 核 | 1GB | 5GB |
| Nginx | 0.5 核 | 256MB | 100MB |
| **总计** | **12 核** | **11.7GB** | **74GB** |

---

## 🔧 安装指南

### 快速安装脚本（Windows）

```powershell
# install-dev-tools.ps1

# 检查 Chocolatey
if (!(Get-Command choco -ErrorAction SilentlyContinue)) {
    Write-Host "Installing Chocolatey..."
    Set-ExecutionPolicy Bypass -Scope Process -Force
    [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072
    iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))
}

# 安装工具
choco install -y openjdk17
choco install -y maven
choco install -y nodejs-lts
choco install -y git
choco install -y vscode

# 安装 Docker Desktop（可选）
choco install -y docker-desktop

Write-Host "Installation complete! Please restart your terminal."
```

### 快速安装脚本（Linux/Mac）

```bash
#!/bin/bash
# install-dev-tools.sh

# macOS
if [[ "$OSTYPE" == "darwin"* ]]; then
    # 安装 Homebrew
    /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
    
    brew install openjdk@17
    brew install maven
    brew install node
    brew install git
    
# Linux (Ubuntu/Debian)
elif [[ "$OSTYPE" == "linux-gnu"* ]]; then
    sudo apt update
    sudo apt install -y openjdk-17-jdk maven nodejs npm git
fi

echo "Installation complete!"
```

---

## 📝 总结

### 当前 Demo（开箱即用）✨

```
✅ JDK 17+
✅ Maven 3.6+
✅ Node.js 18+
✅ 浏览器

无需任何外部服务！
```

### Phase 3 高可用

```
上述 + 
✅ PostgreSQL/MySQL
✅ Redis
⚪ RabbitMQ (可选)
```

### Phase 4 完整方案

```
上述 + 
✅ Prometheus + Grafana
✅ Jaeger
✅ ELK Stack (可选)
✅ MinIO/S3 (可选)
```

---

**重要提示：** 
- 当前 Demo **无需任何外部服务**，可立即运行！
- 随着功能扩展，按需添加外部依赖
- 建议使用 Docker 快速启动开发环境

**文档版本**: 1.0  
**更新时间**: 2024-01
