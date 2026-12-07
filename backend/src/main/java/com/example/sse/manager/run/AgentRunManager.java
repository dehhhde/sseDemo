package com.example.sse.manager.run;

import com.example.sse.metrics.MetricsHelper;
import com.example.sse.model.AgentRunContext;
import com.example.sse.model.RunStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;

/**
 * Agent Run 管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentRunManager {
    
    private final ConcurrentMap<String, AgentRunContext> runs = new ConcurrentHashMap<>();
    private final ScheduledExecutorService timeoutScheduler = Executors.newScheduledThreadPool(2);
    private final MetricsHelper metricsHelper;
    
    @Value("${agent.run.default-timeout:180000}")
    private long defaultTimeout;
    
    @Value("${agent.run.disconnect-grace-period:30000}")
    private long disconnectGracePeriod;
    
    /**
     * 创建新的 Run
     */
    public AgentRunContext createRun(String conversationId, String userId, String tenantId) {
        
        String runId = generateRunId();
        Duration timeout = Duration.ofMillis(defaultTimeout);
        
        AgentRunContext context = new AgentRunContext(runId, timeout);
        context.setConversationId(conversationId);
        context.setUserId(userId);
        context.setTenantId(tenantId);
        
        runs.put(runId, context);
        
        // 注册超时任务
        scheduleTimeout(context);
        
        log.info("Agent run created: runId={}, userId={}, tenantId={}", 
                runId, userId, tenantId);
        
        metricsHelper.recordRunCreated(tenantId);
        
        return context;
    }
    
    /**
     * 获取 Run 上下文
     */
    public AgentRunContext getRunContext(String runId) {
        return runs.get(runId);
    }
    
    /**
     * 连接断开处理
     */
    public void onConnectionDisconnected(String runId, String connectionId) {
        
        AgentRunContext context = runs.get(runId);
        if (context == null) {
            return;
        }
        
        // 移除连接引用
        context.getActiveConnections().remove(connectionId);
        
        // 如果没有活跃连接了，启动宽限期
        if (context.getActiveConnections().isEmpty()) {
            
            log.info("No active connections for run, starting grace period: runId={}", runId);
            
            scheduleGracePeriodCancellation(context);
        }
    }
    
    /**
     * 安排宽限期后取消
     */
    private void scheduleGracePeriodCancellation(AgentRunContext context) {
        
        timeoutScheduler.schedule(() -> {
            
            // 宽限期后仍无连接，取消任务
            if (context.getActiveConnections().isEmpty() 
                    && context.getStatus() == RunStatus.RUNNING) {
                
                log.info("Grace period expired, cancelling run: runId={}", 
                        context.getRunId());
                
                cancel(context.getRunId(), "grace_period_expired");
            }
            
        }, disconnectGracePeriod, TimeUnit.MILLISECONDS);
    }
    
    /**
     * 取消任务
     */
    public void cancel(String runId, String reason) {
        
        AgentRunContext context = runs.get(runId);
        if (context == null) {
            return;
        }
        
        context.requestCancel();
        
        log.info("Cancelling agent run: runId={}, reason={}", runId, reason);
        
        metricsHelper.recordRunCancelled(reason);
    }
    
    /**
     * 完成任务并清理
     */
    public void complete(String runId, RunStatus finalStatus) {
        
        AgentRunContext context = runs.remove(runId);
        if (context == null) {
            return;
        }
        
        try {
            context.setStatus(finalStatus);
            context.dispose();
            
            long durationMs = Duration.between(context.getStartTime(), Instant.now()).toMillis();
            
            log.info("Agent run completed: runId={}, status={}, duration={}ms", 
                    runId, finalStatus, durationMs);
            
            metricsHelper.recordRunCompleted(finalStatus);
            
        } catch (Exception e) {
            log.error("Error completing run: runId={}", runId, e);
        }
    }
    
    /**
     * 安排超时任务
     */
    private void scheduleTimeout(AgentRunContext context) {
        
        timeoutScheduler.schedule(() -> {
            
            if (context.getStatus() == RunStatus.RUNNING) {
                log.warn("Agent run timeout: runId={}", context.getRunId());
                cancel(context.getRunId(), "timeout");
                complete(context.getRunId(), RunStatus.TIMEOUT);
            }
            
        }, context.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
    }
    
    /**
     * 生成 Run ID
     */
    private String generateRunId() {
        return "run_" + System.currentTimeMillis() + "_" + 
                ThreadLocalRandom.current().nextInt(10000);
    }
    
    /**
     * 获取活跃 Run 数量
     */
    public int getActiveRunCount() {
        return runs.size();
    }
}
