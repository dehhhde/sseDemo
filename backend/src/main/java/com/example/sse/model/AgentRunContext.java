package com.example.sse.model;

import com.example.sse.manager.cancellation.CancellationTokenSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Agent Run 执行上下文
 */
@Slf4j
@Data
public class AgentRunContext {
    
    // ========== 基础信息 ==========
    private String runId;
    private String conversationId;
    private String userId;
    private String tenantId;
    
    // ========== 状态管理 ==========
    private volatile RunStatus status;
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);
    
    // ========== 时间控制 ==========
    private Instant startTime;
    private Instant deadline;
    private Duration timeout;
    
    // ========== 执行控制 ==========
    private CancellationTokenSource cancellationTokenSource;
    
    // ========== 连接管理 ==========
    private final Set<String> activeConnections = ConcurrentHashMap.newKeySet();
    
    // ========== 事件管理 ==========
    private final BlockingQueue<AgentEvent> eventQueue;
    private final AtomicLong eventSequence = new AtomicLong(0);
    
    // ========== 资源清理 ==========
    private final AtomicBoolean disposed = new AtomicBoolean(false);
    
    public AgentRunContext(String runId, Duration timeout) {
        this.runId = runId;
        this.timeout = timeout;
        this.startTime = Instant.now();
        this.deadline = startTime.plus(timeout);
        this.status = RunStatus.CREATED;
        this.cancellationTokenSource = new CancellationTokenSource();
        this.eventQueue = new ArrayBlockingQueue<>(1000); // 有界队列
    }
    
    /**
     * 请求取消
     */
    public void requestCancel() {
        if (cancelRequested.compareAndSet(false, true)) {
            log.info("Cancel requested: runId={}", runId);
            status = RunStatus.CANCELLING;
            cancellationTokenSource.cancel();
        }
    }
    
    /**
     * 检查是否已取消
     */
    public void checkCancellation() {
        if (cancelRequested.get()) {
            throw new RuntimeException("Task cancelled: " + runId);
        }
    }
    
    /**
     * 生成下一个事件ID
     */
    public long nextEventId() {
        return eventSequence.incrementAndGet();
    }
    
    /**
     * 添加事件到队列
     */
    public boolean offerEvent(AgentEvent event) {
        boolean offered = eventQueue.offer(event);
        if (!offered) {
            log.warn("Event queue full, dropping event: runId={}, eventType={}", 
                    runId, event.getEventType());
        }
        return offered;
    }
    
    /**
     * 从队列获取事件
     */
    public AgentEvent pollEvent() {
        return eventQueue.poll();
    }
    
    /**
     * 释放所有资源
     */
    public void dispose() {
        if (disposed.compareAndSet(false, true)) {
            log.info("Disposing AgentRunContext: runId={}", runId);
            
            // 取消令牌
            if (cancellationTokenSource != null) {
                cancellationTokenSource.cancel();
            }
            
            // 清理事件队列
            eventQueue.clear();
            
            // 清理连接引用
            activeConnections.clear();
        }
    }
}
