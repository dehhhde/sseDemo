package com.example.sse.manager.cancellation;

/**
 * 取消令牌
 */
public class CancellationToken {
    
    private final CancellationTokenSource source;
    
    CancellationToken(CancellationTokenSource source) {
        this.source = source;
    }
    
    /**
     * 检查是否已取消
     */
    public boolean isCancelled() {
        return source.isCancelled();
    }
    
    /**
     * 如果已取消则抛出异常
     */
    public void throwIfCancelled() {
        if (isCancelled()) {
            throw new TaskCancelledException("Operation was cancelled");
        }
    }
    
    /**
     * 注册取消监听器
     */
    public void register(CancellationListener listener) {
        source.registerListener(listener);
    }
}
