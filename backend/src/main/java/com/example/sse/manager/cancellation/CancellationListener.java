package com.example.sse.manager.cancellation;

/**
 * 取消监听器接口
 */
@FunctionalInterface
public interface CancellationListener {
    
    /**
     * 当操作被取消时调用
     */
    void onCancelled();
}
