package com.example.sse.manager.connection;

import lombok.Data;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * SSE 连接上下文
 */
@Data
public class ConnectionContext {
    
    /**
     * 连接唯一ID
     */
    private String connectionId;
    
    /**
     * 关联的 Run ID
     */
    private String runId;
    
    /**
     * 用户ID
     */
    private String userId;
    
    /**
     * SSE Emitter
     */
    private SseEmitter emitter;
    
    /**
     * 创建时间
     */
    private Instant createdAt;
    
    /**
     * 最后活动时间（用于心跳检测）
     */
    private AtomicLong lastActivityTime;
    
    /**
     * 是否已关闭
     */
    private AtomicBoolean closed;
    
    public ConnectionContext() {
        this.createdAt = Instant.now();
        this.lastActivityTime = new AtomicLong(System.currentTimeMillis());
        this.closed = new AtomicBoolean(false);
    }
}
