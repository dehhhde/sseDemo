package com.example.sse.manager.connection;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * SSE 心跳管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HeartbeatManager {
    
    private final SseConnectionManager connectionManager;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    @Value("${sse.heartbeat.interval:15000}")
    private long heartbeatInterval;
    
    @PostConstruct
    public void startHeartbeat() {
        log.info("Starting SSE heartbeat with interval: {}ms", heartbeatInterval);
        
        scheduler.scheduleAtFixedRate(
                this::sendHeartbeats,
                heartbeatInterval,
                heartbeatInterval,
                TimeUnit.MILLISECONDS
        );
    }
    
    /**
     * 批量发送心跳
     */
    private void sendHeartbeats() {
        
        connectionManager.getAllConnections().forEach(context -> {
            
            try {
                // SSE 注释格式，不会触发客户端事件
                context.getEmitter().send(
                        SseEmitter.event()
                                .comment("heartbeat")
                );
                
                // 更新活动时间
                context.getLastActivityTime().set(System.currentTimeMillis());
                
                log.debug("Heartbeat sent: connectionId={}", context.getConnectionId());
                
            } catch (IOException e) {
                // 心跳发送失败，说明连接已断开
                log.info("Heartbeat failed, connection broken: connectionId={}", 
                        context.getConnectionId());
                connectionManager.forceClose(context.getConnectionId());
            }
        });
    }
}
