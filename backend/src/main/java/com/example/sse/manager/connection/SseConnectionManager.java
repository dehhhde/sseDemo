package com.example.sse.manager.connection;

import com.example.sse.manager.run.AgentRunManager;
import com.example.sse.metrics.MetricsHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * SSE 连接管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SseConnectionManager {
    
    private final ConcurrentMap<String, ConnectionContext> connections = new ConcurrentHashMap<>();
    private final AgentRunManager runManager;
    private final MetricsHelper metricsHelper;
    
    /**
     * 注册新连接
     */
    public String register(String runId, String userId, SseEmitter emitter) {
        
        String connectionId = generateConnectionId();
        
        ConnectionContext context = new ConnectionContext();
        context.setConnectionId(connectionId);
        context.setRunId(runId);
        context.setUserId(userId);
        context.setEmitter(emitter);
        
        connections.put(connectionId, context);
        
        // 注册生命周期回调
        emitter.onCompletion(() -> handleCompletion(connectionId));
        emitter.onTimeout(() -> handleTimeout(connectionId));
        emitter.onError(error -> handleError(connectionId, error));
        
        log.info("SSE connection registered: connectionId={}, runId={}, userId={}", 
                connectionId, runId, userId);
        
        metricsHelper.recordConnectionOpened();
        
        return connectionId;
    }
    
    /**
     * 获取连接上下文
     */
    public ConnectionContext getConnection(String connectionId) {
        return connections.get(connectionId);
    }
    
    /**
     * 获取所有连接
     */
    public Collection<ConnectionContext> getAllConnections() {
        return connections.values();
    }
    
    /**
     * 强制关闭连接
     */
    public void forceClose(String connectionId) {
        cleanup(connectionId, "forced");
    }
    
    /**
     * 统一清理入口
     */
    private void cleanup(String connectionId, String reason) {
        
        ConnectionContext context = connections.remove(connectionId);
        
        if (context == null) {
            return;
        }
        
        if (context.getClosed().compareAndSet(false, true)) {
            
            log.info("Cleaning up SSE connection: connectionId={}, runId={}, reason={}", 
                    connectionId, context.getRunId(), reason);
            
            // 通知 Run Manager 连接已断开
            runManager.onConnectionDisconnected(context.getRunId(), connectionId);
            
            // 更新指标
            metricsHelper.recordConnectionClosed(reason);
        }
    }
    
    private void handleCompletion(String connectionId) {
        cleanup(connectionId, "completion");
    }
    
    private void handleTimeout(String connectionId) {
        cleanup(connectionId, "timeout");
    }
    
    private void handleError(String connectionId, Throwable error) {
        log.warn("SSE connection error: connectionId={}, error={}", 
                connectionId, error.getMessage());
        cleanup(connectionId, "error");
    }
    
    /**
     * 生成唯一连接ID
     */
    private String generateConnectionId() {
        return "conn_" + UUID.randomUUID().toString().replace("-", "");
    }
    
    /**
     * 获取活跃连接数
     */
    public int getActiveConnectionCount() {
        return connections.size();
    }
}
