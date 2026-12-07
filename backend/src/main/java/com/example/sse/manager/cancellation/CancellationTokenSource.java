package com.example.sse.manager.cancellation;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 取消令牌源
 */
@Slf4j
public class CancellationTokenSource {
    
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private final List<CancellationListener> listeners = new CopyOnWriteArrayList<>();
    
    /**
     * 获取取消令牌
     */
    public CancellationToken getToken() {
        return new CancellationToken(this);
    }
    
    /**
     * 取消操作
     */
    public void cancel() {
        if (cancelled.compareAndSet(false, true)) {
            log.debug("Cancellation requested");
            listeners.forEach(listener -> {
                try {
                    listener.onCancelled();
                } catch (Exception e) {
                    log.error("Error notifying cancellation listener", e);
                }
            });
        }
    }
    
    /**
     * 检查是否已取消
     */
    public boolean isCancelled() {
        return cancelled.get();
    }
    
    /**
     * 注册取消监听器
     */
    void registerListener(CancellationListener listener) {
        if (cancelled.get()) {
            // 如果已经取消，立即通知
            listener.onCancelled();
        } else {
            listeners.add(listener);
        }
    }
}
