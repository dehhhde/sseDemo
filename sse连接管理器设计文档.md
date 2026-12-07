# 企业级 OA Agent SSE 连接管理器设计文档

## 概述

企业级 OA Agent 的 SSE 设计，重点不是如何把 Token 返回给前端，而是如何管理一次完整的 Agent 执行生命周期。

### 核心问题

1. 用户点击停止生成，后端如何真正停止 Agent？
2. 用户关闭浏览器、刷新页面、网络断开，后端如何感知？
3. Agent 正在调用 MCP、RAG、LLM 时，如何取消正在执行的任务？
4. 如何释放线程、内存、连接、缓冲区？
5. 如何防止大量用户同时对话导致内存持续增长？
6. 如何处理 SSE 断线重连、重复事件和任务恢复？

本文建议将系统设计成一套：**SSE 连接管理 + Agent 任务生命周期管理 + 资源回收机制**。

### 核心原则

**SSE 连接和 Agent 任务必须解耦。**

不能认为 SSE 连接断开就等于 Agent 任务结束，也不能让一个 Agent 任务永久依赖一个 HTTP 请求的生命周期。

**典型场景：**

- 用户关闭浏览器：SSE 连接断开
- Agent 正在调用大模型：模型请求可能仍在执行
- Agent 正在执行 MCP 工具：工具可能仍在执行
- 后端如果没有取消机制，这些任务仍然会消耗线程、内存、连接池和模型 Token

**因此，需要同时管理连接、任务和资源。**
## 一、整体架构设计

### 架构分层

```
┌─────────────────────────────────────┐
│   Vue3 OA 对话窗口                   │
│   Fetch + ReadableStream            │
│   + AbortController                 │
└─────────────────────────────────────┘
                 ↓
┌─────────────────────────────────────┐
│   SSE 接入层                        │
├─────────────────────────────────────┤
│   • 连接管理器                      │
│     - 连接注册、断开检测、心跳       │
│   • 事件管理器                      │
│     - 事件封装、序号、发送           │
│   • 取消管理器                      │
│     - 中断请求、传播取消信号         │
│   • 资源管理器                      │
│     - 超时、清理、释放资源           │
└─────────────────────────────────────┘
                 ↓
┌─────────────────────────────────────┐
│   Agent Runtime / Run Manager       │
│   任务状态、执行上下文、取消令牌     │
└─────────────────────────────────────┘
                 ↓
┌──────────┬──────────┬───────────────┐
│   LLM    │   RAG    │  MCP / Tools  │
│  模型流   │ 知识检索  │   业务工具     │
└──────────┴──────────┴───────────────┘
                 ↓
┌─────────────────────────────────────┐
│   基础设施                           │
│   Redis（任务协调）                  │
│   MQ（异步任务）                     │
│   DB（任务及消息持久化）             │
└─────────────────────────────────────┘
```

### 核心管理对象

这里有两个重要的管理对象：

| 对象 | 管理什么 | 生命周期 |
|------|---------|---------|
| **SSE Connection** | HTTP 连接、响应流、发送缓冲区 | 连接建立到断开 |
| **Agent Run** | LLM、RAG、MCP、上下文、执行状态 | 任务创建到任务终止 |

**重要说明：** 一个 Agent Run 可以没有 SSE 连接，但不能因为 SSE 断开就不再管理它。
## 二、用户中断对话设计

这是整个 SSE 设计中最重要的部分。

### 场景描述

用户发送：
> "帮我查询本月考勤，并生成异常报告"

Agent 正在执行：
1. 意图识别
2. 查询考勤数据
3. 分析异常记录
4. 调用 LLM 生成报告
5. 返回前端

**此时用户点击停止生成。**

⚠️ 不能仅仅停止前端接收数据，因为后端可能还在继续执行。

### 2.1 前端中断机制

前端使用 `AbortController`：

```javascript
let controller: AbortController | null = null;

async function sendMessage(message: string) {
    controller = new AbortController();

    try {
        const response = await fetch(
            "/api/agent/chat/stream",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": `Bearer ${token}`
                },
                body: JSON.stringify({
                    conversationId,
                    message
                }),
                signal: controller.signal
            }
        );

        // 读取 SSE 流
        // 使用 ReadableStream 解析事件
    } catch (error) {
        if ((error as Error).name === "AbortError") {
            console.log("用户停止生成");
        }
    }
}

function stopGeneration() {
    controller?.abort();
    controller = null;
}
```

#### abort() 做了什么？

- ✅ 终止浏览器当前 Fetch 请求
- ✅ 关闭当前响应流读取
- ⚠️ 触发服务端连接断开检测（但不保证立即检测到）

**注意：** `AbortController` 只能保证前端取消请求，不能单独保证后端 Agent 停止执行。

### 2.2 后端任务取消机制

建议每次用户发送消息，都创建一个独立的 **Agent Run**：

```
conversationId = C001
runId          = R001
userId         = U001
tenantId       = T001
```

#### 任务状态流转

```
CREATED
   ↓
RUNNING
   ↓
CANCELLING
   ↓
CANCELLED
```

**其他正常终态：**
- `COMPLETED` - 正常完成
- `FAILED` - 执行失败
- `TIMEOUT` - 执行超时

#### 任务执行上下文

```java
public class AgentRunContext {

    private String runId;

    private String conversationId;

    private String userId;

    private String tenantId;

    private AtomicBoolean cancelled;

    private Disposable disposable;

    private Instant startTime;

    private Instant deadline;
}
```

**说明：** `Disposable` 适用于 Reactor 响应式执行模型。若使用 Java Future、Python asyncio 或其他执行框架，应使用对应的取消机制。

### 2.3 后端取消流程

```
用户点击停止生成
        ↓
前端 AbortController.abort()
        ↓
后端检测到连接断开 / 收到取消请求
        ↓
Run Manager 标记 CANCELLING
        ↓
向下游传播取消信号
        ↓
┌────────────┬──────────────┬──────────────┐
│ LLM 请求   │  RAG 检索    │  MCP 工具    │
│   取消     │    取消      │    取消      │
└────────────┴──────────────┴──────────────┘
        ↓
Agent 编排取消
        ↓
清理资源，最终状态变为 CANCELLED
```

#### ⚠️ 重要说明

**取消信号必须贯穿整个调用链：**

```
Agent
  ├── LLM
  │    └── HTTP 请求取消
  │
  ├── RAG
  │    └── 检索任务取消
  │
  └── MCP
       └── 工具执行取消
```

**有些工具不支持取消：**
- 已经提交的审批
- 已经执行的数据库事务
- 已经发送的外部通知

这种情况下不能假装操作已经撤销，需要根据业务设计补偿机制或者明确告知用户操作结果。
## 三、内存释放与泄漏防止

如何真正释放内存，防止内存泄漏？

### 资源分类

需要区分四种资源：

| 资源 | 可能出现的问题 | 处理方式 |
|------|---------------|---------|
| **SSE 连接** | 连接断开但引用未清理 | 连接生命周期回调、超时清理 |
| **Agent 任务** | 用户断开后仍然运行 | 取消信号传播、任务超时 |
| **内存对象** | Map、队列、上下文长期持有 | 主动移除引用、限制容量 |
| **线程及连接池** | 阻塞任务无法退出 | 有界线程池、超时、取消下游请求 |

### 3.1 SSE 连接断开后的清理

如果使用 Spring Boot，可以使用 `SseEmitter`。

它提供三个重要的生命周期回调：

```java
SseEmitter emitter = new SseEmitter(120_000L);

emitter.onCompletion(() -> {
    // 请求正常完成
});

emitter.onTimeout(() -> {
    // SSE 请求超时
});

emitter.onError(error -> {
    // SSE 请求发生异常
});
```

#### 统一连接清理逻辑

在企业级实现中，这三个回调都应该接入统一的连接清理逻辑：

```java
public class SseConnectionManager {

    private final ConcurrentMap<String, SseEmitter> connections
        = new ConcurrentHashMap<>();

    public void register(String runId, SseEmitter emitter) {

        connections.put(runId, emitter);

        emitter.onCompletion(() -> {
            cleanup(runId);
        });

        emitter.onTimeout(() -> {
            cleanup(runId);
        });

        emitter.onError(error -> {
            cleanup(runId);
        });
    }

    public void cleanup(String runId) {

        connections.remove(runId);
    }
}
```

#### ⚠️ 关键细节

**仅仅移除 Emitter 并不意味着 Agent 任务也被释放。**

还需要让任务管理器知道连接已经断开，并根据业务策略决定是否取消 Agent。

另外，建议实际实现中为连接分配独立的 `connectionId`，不要简单地把 `runId` 作为 Map Key。因为同一个 Run 可能发生断线重连，旧连接的清理回调不能误删新连接。

### 3.2 连接断开检测

这是一个容易被忽略的问题。

#### 场景描述

```
用户直接关闭浏览器
        ↓
TCP 连接断开
        ↓
服务端是否立即感知？
```

**答案：不一定。**

特别是 Spring MVC Servlet 模型，Servlet API 并不保证在远端客户端断开时立即通知应用程序。

Spring 官方文档建议通过**周期性发送数据**（例如 SSE 注释心跳），让服务端能够通过写入失败发现连接断开。

#### 推荐设计：心跳机制

```
每隔 15~30 秒
      ↓
服务端发送心跳
      ↓
客户端收到后忽略
      ↓
如果连接已经断开
      ↓
写入失败
      ↓
触发清理流程
```

**SSE 心跳示例：**

```
: heartbeat
```

这是 SSE 注释，不会触发业务事件。

**注意：** 心跳间隔、代理空闲超时、负载均衡器超时需要统一配置，不能只配置后端心跳。

### 3.3 Agent 任务释放

建议建立独立的 `AgentRunManager`：

```java
@Component
public class AgentRunManager {

    private final ConcurrentMap<String, AgentRunContext> runs =
        new ConcurrentHashMap<>();

    public void register(AgentRunContext context) {
        runs.put(context.getRunId(), context);
    }

    public void cancel(String runId) {

        AgentRunContext context = runs.get(runId);

        if (context == null) {
            return;
        }

        context.cancel();

    }

    public void remove(String runId) {

        runs.remove(runId);
    }
}
```

#### 任务执行完成后的清理

```java
try {
    executeAgent(context);
} finally {

    // 释放任务资源
    context.dispose();

    // 移除任务引用
    runManager.remove(context.getRunId());
}
```

#### dispose() 需要清理的内容

- Reactor Subscription / Disposable
- Future 或任务取消句柄
- 未发送的事件队列
- 临时上下文及中间结果
- 工具调用产生的临时资源
- 定时任务和监听器

#### ⚠️ JVM 内存释放原理

**强调一个基础原理：**

Java 内存释放不是调用某个方法就立即归还堆内存，而是先解除对象引用，之后由 GC 回收不可达对象。

```java
runs.remove(runId);
```

只有当其他对象也不再引用对应的 `AgentRunContext` 时，它才有机会被 GC 回收。

**因此，除了 Map，还要检查：**
- ThreadLocal 是否残留
- CompletableFuture 是否长期持有回调
- 定时任务是否持有上下文
- 阻塞线程是否还在执行
- 消息队列是否积压大量对象
## 四、防止 SSE 导致内存持续增长

这部分是高并发场景下最重要的内存设计。

### 4.1 不要无限缓存 Token

#### ❌ 错误设计

```java
List<String> allTokens = new ArrayList<>();

while (stream.hasNext()) {

    String token = stream.next();

    allTokens.add(token);

    emitter.send(token);
}
```

**为什么有问题？**

假设：
- 一个用户生成 10000 个 Token
- 每个 Token 都被保存
- 1000 个用户同时生成

那么服务端就会持有大量重复的中间数据。

#### ✅ 推荐设计

```java
while (stream.hasNext()) {

    checkCancelled(context);

    String token = stream.next();

    emitter.send(
        SseEmitter.event()
            .name("token")
            .data(token)
    );
}
```

**只保留必要的短期状态。**

如果需要保存完整 AI 回复，应该由消息持久化层负责，而不是把整个生成过程永久保存在 SSE 内存对象中。

### 4.2 限制事件缓冲区

#### 问题场景

假设 Agent 生成速度很快，但是前端网络很慢：

```
Agent 生产速度：100 条事件/秒
前端消费速度：10 条事件/秒
```

那么每秒就会积压 90 条事件。

#### 后果

```
事件队列
   ↓
持续增长
   ↓
占用 JVM Heap
   ↓
GC 压力增加
   ↓
Full GC / OOM
```

#### 建议策略

- ✅ 使用有界队列
- ✅ 限制单条事件大小
- ✅ 限制单个 Run 的待发送事件数量
- ✅ 队列满时暂停生产或取消任务
- ✅ 对可合并的 Token 做批量聚合
- ✅ 对不可丢失的业务事件进行持久化

**⚠️ 特别注意：** 不能为了控制内存而随意丢弃审批结果、权限错误、工具执行结果等关键业务事件。

对于 Token，可以考虑短时间聚合后发送，减少网络写入和对象创建。

### 4.3 使用有界线程池

如果使用 Spring MVC + SseEmitter，必须关注异步执行器配置。

**Spring 官方文档特别提醒：** MVC 流式响应的写入可能仍然是阻塞的，需要合理配置 `TaskExecutor`，默认的 `SimpleAsyncTaskExecutor` 不适合直接用于高负载场景。

#### 建议区分线程池

| 线程池 | 任务 |
|--------|------|
| **SSE Write Pool** | SSE 响应写入 |
| **Agent Executor** | Agent 编排 |
| **Tool Executor** | MCP / 业务工具 |
| **IO Executor** | 外部 HTTP 调用 |
| **CPU Executor** | 文本处理、计算 |

**不要把所有任务都放进同一个线程池。**

尤其是 Agent 执行可能涉及长时间等待 LLM、MCP、数据库，如果阻塞线程池被耗尽，会导致整个系统出现级联故障。

### 4.4 限制上下文大小

#### 问题描述

OA Agent 很容易出现另一个问题：用户持续对话，历史上下文越来越大。

```
Conversation
   ├── Message 1
   ├── Message 2
   ├── Message 3
   ├── ...
   └── Message 1000
```

如果每个 Agent Run 都把整个会话历史复制到内存中，会导致大量重复对象。

#### 建议策略

- ✅ 历史消息持久化到数据库
- ✅ 对话上下文按需加载
- ✅ 使用滑动窗口
- ✅ 对历史消息进行摘要压缩
- ✅ 限制单次 Agent Run 的最大上下文 Token
- ✅ 大型工具返回结果只保留必要摘要，完整内容按需存储

**这和 OA Agent 上下文管理直接关联：** 上下文管理不仅是控制 LLM Token 成本，也是控制服务端内存占用。
## 五、断线重连处理

企业 OA 中，用户可能出现：
- 网络短暂断开
- 浏览器刷新
- 电脑休眠
- 页面切换后重新进入
- 前端重新建立 SSE 连接

**建议采用：Run ID + Event ID + 事件持久化 + 断点续传**

### 5.1 事件增加唯一 ID

```
id: 1001
event: token
data: {"content":"本月"}

id: 1002
event: token
data: {"content":"考勤"}

id: 1003
event: tool_start
data: {"tool":"attendance.query"}

id: 1004
event: tool_result
data: {"success":true}
```

每个事件都有递增序号。

#### 服务端保存状态

```
runId: R001
lastEventId: 1004
status: RUNNING
```

#### 用户重新连接

```http
GET /api/agent/runs/R001/events?lastEventId=1004
```

服务端只补发 1004 之后的事件。

**说明：** 也可以利用 SSE 标准的 `Last-Event-ID` 请求头，但使用 Fetch 时需要自己维护和传递这个 ID。

### 5.2 事件存储设计

建议将任务状态和事件日志分开：

#### Agent Run 表

| 字段 | 说明 |
|------|------|
| run_id | 任务 ID |
| conversation_id | 会话 ID |
| user_id | 用户 ID |
| tenant_id | 租户 ID |
| status | 任务状态 |
| cancel_requested | 是否请求取消 |
| created_at | 创建时间 |
| finished_at | 结束时间 |

#### Agent Event 表

| 字段 | 说明 |
|------|------|
| event_id | 事件唯一序号 |
| run_id | 任务 ID |
| event_type | 事件类型 |
| payload | 事件内容 |
| created_at | 创建时间 |

**注意：** 不是所有 Token 都必须逐条写数据库。

#### 推荐策略

- **Token 增量：** 内存缓冲、批量持久化
- **工具调用结果：** 重要事件持久化
- **任务状态变化：** 必须持久化
- **最终 AI 消息：** 持久化

这样可以在可恢复性和数据库写入压力之间取得平衡。

### 5.3 断线后是否继续执行？

这里需要业务策略，不能一概而论。

| 场景 | 推荐策略 |
|------|---------|
| 网络短暂断开 | 保留任务，等待重连 |
| 页面刷新 | 允许通过 Run ID 恢复 |
| 用户明确点击停止 | 立即取消任务 |
| 用户长时间离线 | 超过宽限时间取消交互任务 |
| 任务已经完成 | 返回最终结果 |
| 后端节点宕机 | 根据任务持久化和执行模型决定恢复或标记失败 |

**建议设置断线宽限期：** 例如 30～60 秒，具体数值根据业务体验和资源成本压测确定。

#### ⚠️ 特别注意：幂等性

如果 Agent 正在执行审批提交等有副作用的工具，不能因为断线重连就重复执行。

**必须配合幂等键：**

```
tenantId + runId + toolCallId
```

确保同一个工具调用不会因为重试或恢复而重复产生业务副作用。
## 六、任务超时与资源回收策略

不能只依赖用户手动停止。因为总会出现用户关闭浏览器、网络异常、客户端崩溃等情况。

### 多级超时设计

| 超时类型 | 示例策略 | 处理方式 |
|---------|---------|---------|
| **SSE 空闲超时** | 60 秒无有效活动 | 检查连接 |
| **Agent 总执行超时** | 180 秒 | 取消整个 Run |
| **LLM 请求超时** | 60 秒 | 取消模型请求 |
| **MCP 工具超时** | 10～30 秒 | 取消工具调用 |
| **RAG 检索超时** | 5～10 秒 | 中止检索 |
| **断线宽限期** | 30～60 秒 | 决定是否取消任务 |
| **资源清理** | 任务终止后尽快执行 | 释放引用和临时资源 |

**说明：** 这些是设计初始值，不是通用标准，需要根据模型响应速度、工具类型和 OA 业务 SLA 调整。

### 6.1 任务资源清理机制

建议设计一个统一的清理入口：

```java
public void dispose(String runId) {

    AgentRunContext context = runs.remove(runId);

    if (context == null) {
        return;
    }

    // 1. 取消模型订阅
    context.cancelLlm();

    // 2. 取消工具调用
    context.cancelTools();

    // 3. 清理事件缓冲区
    context.clearEventBuffer();

    // 4. 取消定时任务
    context.cancelTimeoutTask();

    // 5. 清理临时上下文
    context.clearTemporaryContext();

    // 6. 释放其他资源
    context.closeResources();
}
```

**注意：**
- 如果是用户主动取消，应该先设置任务终态或进入取消状态，再执行资源清理
- 清理操作要保证幂等，防止取消、超时、异常三个回调同时触发时重复释放

**另外：** 不建议每个 SSE 连接都创建一个独立的定时线程。应该使用共享调度器，或者统一的任务超时管理机制。

### 6.2 连接与任务分离的清理规则

**推荐的生命周期设计：**

| 事件 | SSE 连接 | Agent Run |
|------|---------|-----------|
| 正常完成 | 关闭 | COMPLETED |
| 用户点击停止 | 关闭 | CANCELLED |
| 网络断开 | 清理连接 | 暂时保留 |
| 断线超过宽限期 | 已关闭 | CANCELLED |
| Agent 超时 | 关闭 | TIMEOUT |
| 任务执行异常 | 关闭 | FAILED |
| 服务实例宕机 | 连接失效 | 由任务恢复机制处理 |

这样可以避免两个极端：
- ❌ 用户断网，Agent 立即被误取消
- ❌ 用户断网，Agent 永远在后台消耗资源
## 七、多实例部署设计

如果 OA Agent 后续采用多实例部署：

### 架构示意

```
┌─────────────────────────────┐
│   Nginx / Load Balancer     │
└─────────────────────────────┘
              ↓
    ┌─────────┼─────────┐
    ↓         ↓         ↓
┌────────┐ ┌────────┐ ┌────────┐
│ Node A │ │ Node B │ │ Node C │
│ Conn A │ │ Conn B │ │ Conn C │
│ Run A  │ │ Run B  │ │ Run C  │
└────────┘ └────────┘ └────────┘
              ↓
┌─────────────────────────────┐
│    共享基础设施               │
├─────────────────────────────┤
│ Redis - 状态、路由、租约      │
│ MQ - 事件分发                │
│ DB - 任务、消息、事件         │
└─────────────────────────────┘
```

### 关键问题

**SSE 是长连接：** 它建立在哪个 Agent 节点，就由哪个节点持有对应的连接对象。

因此：
- ❌ Redis 不能直接保存 `SseEmitter`
- ✅ Redis 只保存任务状态、连接路由、租约等共享元数据
- ✅ 本地 Connection Manager 管理当前实例的连接对象
- ✅ MQ 用于跨节点分发任务事件
- ✅ DB 用于持久化任务状态和重要事件

### 跨节点事件分发

```
Run R001
   ↓
当前连接在 Node A
   ↓
Redis:
run:R001 -> node:A
   ↓
Node B 产生任务事件
   ↓
MQ 发布事件
   ↓
Node A 消费事件
   ↓
Connection Manager
   ↓
SSE 推送给前端
```

### 实际实现要考虑的问题

1. Node A 宕机后，Redis 路由失效
2. 任务租约过期后，其他节点如何接管
3. 事件序号如何保证单调递增
4. 多个节点是否会重复推送事件
5. MQ 消费重复时如何去重

### 建议

**优先保证单个 Run 只有一个有效执行者，** 使用租约、版本号或 fencing token 防止旧执行者在接管后继续提交结果。

**注意：** SSE 本身并不能让一个正在执行的 Agent 自动迁移到另一个节点。任务恢复需要 Agent 执行状态本身具备持久化能力。
## 八、监控 SSE 内存泄漏

企业级系统不能只依赖代码清理，还应该有监控和兜底机制。

### 建议监控指标

| 监控指标 | 作用 | 异常表现 |
|---------|------|---------|
| `sse_active_connections` | 当前 SSE 连接数 | 持续增长不下降 |
| `agent_active_runs` | 正在执行的 Agent 数 | 任务无法结束 |
| `agent_cancel_total` | 取消任务数量 | 取消量异常 |
| `agent_cancel_latency` | 取消耗时 | 取消信号传播过慢 |
| `sse_disconnect_total` | 断线次数 | 网络或代理异常 |
| `sse_send_failure_total` | 发送失败次数 | 客户端断开或写入异常 |
| `agent_event_queue_size` | 事件积压 | 消费速度不足 |
| `jvm_memory_used_bytes` | JVM 内存 | 内存持续增长 |
| `jvm_gc_pause_seconds` | GC 停顿 | GC 压力过大 |
| `executor_active_threads` | 活跃线程 | 线程池耗尽 |

### 告警设置建议

- ⚠️ SSE 连接数持续增长，但 Agent Run 数量没有下降
- ⚠️ 已经终止的 Run 仍然存在于本地 Map
- ⚠️ CANCELLED 任务仍然存在活跃线程
- ⚠️ 事件队列持续积压
- ⚠️ JVM Old Gen 持续增长
- ⚠️ Full GC 频率异常

### 排查工具

| 工具 | 用途 |
|------|------|
| **Prometheus + Grafana** | 指标监控 |
| **Arthas** | 线上线程、对象分析 |
| **JFR** | 分析对象分配和线程活动 |
| **MAT** | 分析 Heap Dump、GC Root 和内存泄漏 |

### MAT 排查重点

特别是 MAT，出现内存泄漏时可以重点检查：

```
ConcurrentHashMap
    ↓
AgentRunContext
    ↓
ConversationContext
    ↓
MessageHistory
    ↓
大量历史消息
```

看看是否因为某个全局 Map 或 ThreadLocal 持有了本应该释放的对象。
## 九、推荐技术方案

针对 OA Agent，建议采用以下组合：

### 技术栈选型

| 层次 | 技术方案 | 核心职责 |
|------|---------|---------|
| **前端** | Vue3 + Fetch | 读取 SSE |
| **前端取消** | AbortController | 中断 HTTP 请求 |
| **SSE 服务** | Spring WebFlux 或 Spring MVC | 管理响应流 |
| **连接管理** | Connection Manager | 连接注册、断开、清理 |
| **任务管理** | AgentRunManager | Run 生命周期 |
| **取消管理** | CancellationToken | 取消信号传播 |
| **事件管理** | Agent Event Manager | 事件封装、序号、分发 |
| **任务状态** | Redis + DB | 共享状态与持久化 |
| **事件分发** | MQ | 跨实例事件传递 |
| **监控** | Prometheus + Grafana | 资源与任务监控 |

### Spring MVC vs WebFlux 选择

#### 选择 WebFlux + Reactor

**适用场景：** Agent 是大量异步 I/O 操作，例如 LLM、RAG、MCP 都使用非阻塞调用。

**优势：** 更好的资源利用率，天然支持响应式流

#### 选择 MVC + SseEmitter

**适用场景：** 传统 Spring Boot MVC 项目，已经大量使用阻塞式业务代码。

**要求：** 必须使用有界执行器，并控制阻塞任务数量

#### ⚠️ 重要提醒

**不要误以为使用 WebFlux 就自动解决了内存泄漏、任务取消和背压问题。**
## 十、设计总结

企业级 SSE 必须做好以下 10 件事：

| 优先级 | 设计点 | 解决的问题 |
|-------|--------|-----------|
| **1** | Agent Run 生命周期管理 | 防止任务失控 |
| **2** | 取消信号传播 | 用户停止后真正停止执行 |
| **3** | SSE 连接生命周期管理 | 防止连接引用泄漏 |
| **4** | 资源统一清理 | 释放线程、队列、上下文 |
| **5** | 有界线程池和事件队列 | 防止资源耗尽 |
| **6** | 心跳与断线检测 | 及时发现失效连接 |
| **7** | 任务与连接解耦 | 支持断线恢复 |
| **8** | 事件 ID 和断点续传 | 防止事件丢失 |
| **9** | 多实例任务路由 | 支持水平扩展 |
| **10** | JVM 与业务指标监控 | 及时发现内存泄漏 |

### 核心要点强化

#### 1. AbortController.abort() ≠ 后端 Agent 取消

**必须有后端取消机制。**

#### 2. SseEmitter.complete() ≠ 释放所有资源

**必须清理任务、订阅、队列和对象引用。**

#### 3. SSE 连接断开 ≠ Agent Run 结束

**必须独立设计连接生命周期和任务生命周期。**

### 简历亮点提炼

如果将来要把这部分写进 OA 项目简历，真正有技术含量的亮点不是**使用 SSE**，而是：

> 基于 Agent Run 生命周期管理与分层取消机制，实现 SSE 连接与 Agent 执行解耦，通过取消信号传播、有界事件缓冲、资源统一回收及事件断点续传，解决长连接断开后的任务残留、内存泄漏和高并发资源耗尽问题。

---

## 参考资料

- [Spring Framework 异步请求与 SSE 官方文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html)