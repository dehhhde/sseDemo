package com.example.sse.metrics;

import com.example.sse.model.RunStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 指标助手
 */
@Slf4j
@Component
public class MetricsHelper {
    
    private final MeterRegistry registry;
    
    // 计数器
    private final Counter runsCreated;
    private final Counter runsCompleted;
    private final Counter runsCancelled;
    private final Counter runsFailed;
    private final Counter connectionsOpened;
    private final Counter connectionsClosed;
    
    // 计时器
    private final Timer runDuration;
    
    // 仪表
    private final AtomicInteger activeRuns;
    private final AtomicInteger activeConnections;
    
    public MetricsHelper(MeterRegistry registry) {
        this.registry = registry;
        
        // 初始化指标
        this.runsCreated = Counter.builder("agent.runs.created")
                .description("Total number of agent runs created")
                .register(registry);
        
        this.runsCompleted = Counter.builder("agent.runs.completed")
                .tag("status", "completed")
                .register(registry);
        
        this.runsCancelled = Counter.builder("agent.runs.completed")
                .tag("status", "cancelled")
                .register(registry);
        
        this.runsFailed = Counter.builder("agent.runs.completed")
                .tag("status", "failed")
                .register(registry);
        
        this.connectionsOpened = Counter.builder("sse.connections.opened")
                .register(registry);
        
        this.connectionsClosed = Counter.builder("sse.connections.closed")
                .register(registry);
        
        this.runDuration = Timer.builder("agent.run.duration")
                .description("Agent run execution time")
                .register(registry);
        
        this.activeRuns = registry.gauge("agent.runs.active", new AtomicInteger(0));
        this.activeConnections = registry.gauge("sse.connections.active", new AtomicInteger(0));
    }
    
    public void recordRunCreated(String tenantId) {
        runsCreated.increment();
        activeRuns.incrementAndGet();
    }
    
    public void recordRunCompleted(RunStatus status) {
        switch (status) {
            case COMPLETED: runsCompleted.increment(); break;
            case CANCELLED: runsCancelled.increment(); break;
            case FAILED: runsFailed.increment(); break;
        }
        activeRuns.decrementAndGet();
    }
    
    public void recordRunCancelled(String reason) {
        Counter.builder("agent.runs.cancelled")
                .tag("reason", reason)
                .register(registry)
                .increment();
    }
    
    public void recordConnectionOpened() {
        connectionsOpened.increment();
        activeConnections.incrementAndGet();
    }
    
    public void recordConnectionClosed(String reason) {
        Counter.builder("sse.connections.closed")
                .tag("reason", reason)
                .register(registry)
                .increment();
        activeConnections.decrementAndGet();
    }
}
